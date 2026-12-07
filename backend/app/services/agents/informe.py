"""Agente de Informe: Generación del reporte explicativo con guardarraíles y trazabilidad."""

import logging
import re
import time
from typing import Dict, Any, Tuple, Optional, List
from app.core.config import settings
from app.services.agents.prompts import build_system_instruction
from app.services.guardrails.output_filter import evaluate_output
from app.services.guardrails.input_filter import MENSAJE_DERIVACION

logger = logging.getLogger(__name__)

# Modelos candidatos vigentes en orden de preferencia según la SDK google-genai
FALLBACK_MODELS = [
    "gemini-3.8-flash",
    "gemini-3.6-flash",
    "gemini-3.5-flash-lite",
]


def get_gemini_client():
    """Inicializa y retorna el cliente de Google GenAI si la API key está disponible."""
    api_key = settings.GEMINI_API_KEY
    if api_key and api_key != "your_gemini_api_key_here":
        try:
            from google import genai
            return genai.Client(api_key=api_key)
        except Exception as exc:
            logger.exception("Error al inicializar el cliente google-genai: %s", exc)
            return None
    return None


class ReportAgent:
    """
    Agente que orquesta la generación de texto con Gemini y audita la salida con el filtro de seguridad.
    Cuenta con cadena de contingencia de modelos (fallback) y respuesta transparente sin inventar datos.
    """

    def __init__(self, client=None, model: str = None):
        self._client = client
        self.model = model or settings.GEMINI_MODEL

    @property
    def client(self):
        if self._client is not None:
            return self._client
        return get_gemini_client()

    def _extract_profile_summary(self, profile_text: str) -> str:
        """Resume los campos seguros disponibles en el perfil sanitizado."""
        parts: List[str] = []
        for line in profile_text.splitlines():
            clean_line = line.strip()
            if clean_line and clean_line != "Sin datos adicionales de perfil.":
                parts.append(clean_line)
        return "; ".join(parts) if parts else "Sin datos adicionales de perfil."

    def _extract_primary_citation_and_excerpt(
        self, context_text: str, max_chars: int = 320
    ) -> Tuple[Optional[str], Optional[str]]:
        """Extrae el primer chunk_id y un extracto literal breve del contexto recuperado."""
        match = re.search(
            r"\[(doc\d+_[^#\]]+#\d+)\]\s*\([^)]*\)\s*(.+?)(?=\n\n\[doc|\Z)",
            context_text,
            flags=re.DOTALL,
        )
        if not match:
            return None, None

        citation = match.group(1)
        raw_body = match.group(2).strip()
        # Omitir la primera línea de encabezado "Título — Sección" si existe contenido debajo
        lines = [ln.strip() for ln in raw_body.splitlines() if ln.strip()]
        body = " ".join(lines[1:]) if len(lines) > 1 else " ".join(lines)
        if len(body) > max_chars:
            body = body[:max_chars].rsplit(" ", 1)[0].rstrip(" ,;:") + "..."
        return citation, body

    def build_no_evidence_response(self, profile_text: str) -> str:
        """Retorna una respuesta honesta cuando el corpus no aporta respaldo suficiente."""
        profile_summary = self._extract_profile_summary(profile_text)
        return (
            f"1) Lo que compartiste: {profile_summary}\n"
            "2) Orientación: El contexto disponible no aporta respaldo suficiente para esa orientación. "
            "No se emitieron recomendaciones para evitar entregar información sin sustento documental.\n"
            "3) Alcance: Orientación descriptiva de carácter psicoeducativo. No constituye ni reemplaza un diagnóstico clínico."
        )

    def _build_fallback_response(
        self, profile_text: str, context_text: str, error_detail: Optional[str] = None
    ) -> str:
        """Genera una salida de contingencia citando únicamente contenido literal del corpus recuperado."""
        if not context_text or not context_text.strip():
            return self.build_no_evidence_response(profile_text)

        citation, excerpt = self._extract_primary_citation_and_excerpt(context_text)
        if not citation or not excerpt:
            return self.build_no_evidence_response(profile_text)

        profile_summary = self._extract_profile_summary(profile_text)
        return (
            f"1) Lo que compartiste: {profile_summary}\n"
            f"2) Orientación: (Contingencia por indisponibilidad del modelo generativo) "
            f"Fragmento documental recuperado: \"{excerpt}\" [{citation}].\n"
            "3) Alcance: Orientación descriptiva de carácter psicoeducativo. No constituye ni reemplaza un diagnóstico clínico."
        )

    def _build_generation_config(self, types_module, system_instruction: str, model_name: str):
        """Construye GenerateContentConfig ajustando thinking_level y max_output_tokens de forma segura."""
        kwargs: Dict[str, Any] = {
            "system_instruction": system_instruction,
            "temperature": 0.2,
            "max_output_tokens": settings.GEMINI_MAX_OUTPUT_TOKENS,
        }
        if model_name.startswith(("gemini-3", "gemini-4")) and hasattr(types_module, "ThinkingConfig"):
            try:
                kwargs["thinking_config"] = types_module.ThinkingConfig(
                    thinking_level=settings.GEMINI_THINKING_LEVEL
                )
            except Exception as exc:
                logger.debug("No se aplicó ThinkingConfig en %s: %s", model_name, exc)

        try:
            return types_module.GenerateContentConfig(**kwargs)
        except Exception:
            kwargs.pop("thinking_config", None)
            return types_module.GenerateContentConfig(**kwargs)

    def generate_report(
        self,
        query: str,
        profile_text: str,
        context_text: str,
    ) -> Tuple[str, Dict[str, Any], bool]:
        """Genera el informe orientativo descriptivo con trazabilidad y guardarraíles.

        Retorna:
            (texto_respuesta, metadata, fue_bloqueada_por_filtro)
        """
        if not context_text or not context_text.strip():
            return (
                self.build_no_evidence_response(profile_text),
                {"elapsed_sec": 0.0, "simulated": False, "insufficient_context": True},
                False,
            )

        system_instruction = build_system_instruction(profile_text, context_text)
        client = self.client
        meta: Dict[str, Any] = {"elapsed_sec": 0.0, "simulated": client is None}

        # Modo simulado si no hay clave de API válida configurada
        if client is None:
            simulated_text = self._build_fallback_response(profile_text, context_text)
            return simulated_text, meta, False

        # Cadena de modelos a intentar
        candidate_models: List[str] = []
        for m in [self.model] + FALLBACK_MODELS:
            if m and m not in candidate_models:
                candidate_models.append(m)

        generated_text: Optional[str] = None
        last_error: Optional[str] = None
        t0 = time.time()

        for current_model in candidate_models:
            try:
                from google.genai import types
                config = self._build_generation_config(types, system_instruction, current_model)
                response = client.models.generate_content(
                    model=current_model,
                    contents=query,
                    config=config,
                )
                text = getattr(response, "text", None) if response else None
                if text and text.strip():
                    generated_text = text.strip()
                    meta["model_used"] = current_model
                    break

                finish_reason = None
                candidates = getattr(response, "candidates", None) if response else None
                if candidates:
                    finish_reason = getattr(candidates[0], "finish_reason", None)
                last_error = f"{current_model}: respuesta vacía (finish_reason={finish_reason})"
                logger.warning("Gemini devolvió texto vacío: %s", last_error)
            except Exception as e:
                last_error = f"{current_model}: {e}"
                logger.warning("Error llamando a Gemini (%s): %s", current_model, e)
                continue

        meta["elapsed_sec"] = round(time.time() - t0, 2)

        # Si todos los modelos remotos fallaron, aplicar contingencia literal trazable
        if not generated_text:
            meta["fallback_mode"] = True
            meta["model_error"] = last_error or "Modelo no disponible"
            fallback_text = self._build_fallback_response(profile_text, context_text, last_error)
            return fallback_text, meta, False

        # Auditoría de salida (Post-guardrail)
        prohibiciones = evaluate_output(generated_text)
        if prohibiciones:
            meta["output_blocked_reasons"] = prohibiciones
            return MENSAJE_DERIVACION, meta, True

        return generated_text, meta, False
