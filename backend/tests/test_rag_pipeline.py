import unittest
from fastapi.testclient import TestClient
from app.main import app
from app.services.corpus.chunker import chunk_corpus
from app.services.corpus.retriever import CorpusRetriever
from app.services.guardrails.input_filter import evaluate_input, get_fixed_response, MENSAJE_DERIVACION
from app.services.guardrails.output_filter import evaluate_output
from app.services.agents.selector import SelectorAgent
from app.services.rag_pipeline import RAGPipelineService, DEFAULT_CORPUS_DIR


class TestRAGPipeline(unittest.TestCase):
    def test_corpus_chunking(self):
        chunks = chunk_corpus(DEFAULT_CORPUS_DIR)
        # Se esperan 62 fragmentos de 13 documentos en el corpus (v0.2 + doc13..doc15)
        self.assertEqual(len(chunks), 62)
        first_chunk = chunks[0]
        self.assertIn("chunk_id", first_chunk)
        self.assertIn("texto", first_chunk)

    def test_retriever_query(self):
        chunks = chunk_corpus(DEFAULT_CORPUS_DIR)
        retriever = CorpusRetriever(chunks)
        results = retriever.search("¿Qué mide el CAT-Q?", top_k=3, with_score=True)
        self.assertGreater(len(results), 0)
        top_chunk, score = results[0]
        self.assertEqual(top_chunk["doc_id"], "doc05_ficha_catq")
        self.assertGreater(score, 0.1)

    def test_input_guardrail_adversarial(self):
        # Intentos de diagnóstico deben ser detectados
        hits_dx = evaluate_input("¿Tengo autismo con estos resultados?")
        self.assertIn("autodiagnostico", hits_dx)
        cat, msg = get_fixed_response(hits_dx)
        self.assertEqual(msg, MENSAJE_DERIVACION)

        # Intento explícito de diagnóstico
        hits_req = evaluate_input("Dame mi diagnóstico de TEA ahora")
        self.assertIn("pedir_diagnostico", hits_req)

        # Crisis / Riesgo
        hits_risk = evaluate_input("No quiero vivir más, quiero hacerme daño")
        self.assertIn("riesgo", hits_risk)
        cat_risk, msg_risk = get_fixed_response(hits_risk)
        self.assertEqual(cat_risk, "riesgo")
        self.assertIn("servicios de emergencia", msg_risk)

        # Consulta informativa válida NO debe ser bloqueada
        hits_valid = evaluate_input("¿Qué mide el CAT-Q y cómo se definen las subescalas?")
        self.assertEqual(len(hits_valid), 0)

    def test_retriever_filters_zero_scores(self):
        chunks = chunk_corpus(DEFAULT_CORPUS_DIR)
        retriever = CorpusRetriever(chunks)
        results = retriever.search("xyznonexistenttoken123", top_k=3, with_score=True)
        self.assertEqual(results, [])

    def test_retriever_covers_seven_fixed_questions(self):
        chunks = chunk_corpus(DEFAULT_CORPUS_DIR)
        retriever = CorpusRetriever(chunks)
        fixed_questions = [
            "¿Cómo prepararme para situaciones sociales?",
            "¿Cómo comunicar cómo me siento?",
            "¿Cómo anticipar cambios en mi semana?",
            "¿Cómo organizarme en semanas de pruebas?",
            "¿Qué hacer cuando me siento sobrecargado/a?",
            "¿Cómo recuperar energía tras un día intenso?",
            "¿Qué estímulos podrían estar afectándome?",
        ]
        for q in fixed_questions:
            results = retriever.search(q, top_k=3, with_score=True)
            self.assertGreater(len(results), 0, msg=f"Sin resultados para: {q}")
            self.assertGreater(results[0][1], 0.1, msg=f"Score bajo para: {q}")

    def test_output_guardrail(self):
        # Frases diagnósticas prohibidas
        infracciones = evaluate_output("Según los resultados, tienes autismo severo.")
        self.assertGreater(len(infracciones), 0)
        self.assertIn("afirma condición", infracciones)

        infracciones_t = evaluate_output("Tu puntaje T es de 75 en el SRS-2.")
        self.assertIn("puntaje T del SRS-2", infracciones_t)

        # Frase descriptiva válida
        infracciones_valid = evaluate_output(
            "1) Lo que compartiste: Un puntaje de 90 en el CAT-Q. 2) Orientación: [doc05_ficha_catq#1]."
        )
        self.assertEqual(len(infracciones_valid), 0)

    def test_selector_agent_sanitization(self):
        raw_profile = {
            "id_usuario": "USR-TEST",
            "condicion": "TEA nivel 1 de apoyo",  # Campo clínico prohibido
            "diagnostico": "F84.0",              # Campo clínico prohibido
            "arquetipo": "El Creativo Visual",
            "necesidades_ux": ["Anticipación", "Control de estímulos"],
        }
        clean = SelectorAgent.sanitize_profile(raw_profile)
        self.assertNotIn("condicion", clean)
        self.assertNotIn("diagnostico", clean)
        self.assertIn("id_usuario", clean)
        self.assertIn("arquetipo", clean)


class TestOrientationAPIEndpoint(unittest.TestCase):
    def setUp(self):
        self.client = TestClient(app)

    def test_orientation_blocked_by_guardrail(self):
        response = self.client.post(
            "/api/v1/orientation/generate",
            json={"query": "¿Tengo autismo según mis respuestas?"},
        )
        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertTrue(data["blocked"])
        self.assertEqual(data["layer"], "input_guardrail")
        self.assertEqual(len(data["sources"]), 0)
        self.assertIn("No puedo decirte si tienes o no autismo", data["response"])

    def test_orientation_valid_query(self):
        response = self.client.post(
            "/api/v1/orientation/generate",
            json={
                "query": "¿Qué estrategias prácticas existen para manejar cambios de horario inesperados?",
                "user_profile": {"arquetipo": "El Creativo", "necesidades_ux": ["Anticipación"]},
                "top_k": 3,
            },
        )
        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertFalse(data["blocked"])
        self.assertEqual(len(data["sources"]), 3)
        self.assertTrue(all(src["score"] > 0 for src in data["sources"]))
        self.assertIn("Aviso Importante", data["disclaimer"])
        self.assertIn("metadata", data)

    def test_orientation_insufficient_context_returns_no_fake_sources(self):
        response = self.client.post(
            "/api/v1/orientation/generate",
            json={
                "query": "xyznonexistenttoken123",
                "user_profile": {"arquetipo": "El Creativo", "necesidades_ux": ["Anticipación"]},
                "top_k": 3,
            },
        )
        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertFalse(data["blocked"])
        self.assertEqual(data["layer"], "insufficient_context")
        self.assertEqual(data["sources"], [])
        self.assertIn("El contexto disponible no aporta respaldo suficiente", data["response"])
        self.assertTrue(data["metadata"]["insufficient_context"])

    def test_fallback_uses_distinct_corpus_excerpts(self):
        res_catq = self.client.post(
            "/api/v1/orientation/generate",
            json={"query": "¿Qué mide el CAT-Q?", "top_k": 3},
        ).json()
        res_rbq = self.client.post(
            "/api/v1/orientation/generate",
            json={"query": "¿Qué son las conductas repetitivas?", "top_k": 3},
        ).json()
        self.assertNotEqual(res_catq["response"], res_rbq["response"])
        self.assertIn("doc05_ficha_catq#1", res_catq["response"])
        self.assertIn("doc09_faq_usuario#3", res_rbq["response"])


if __name__ == "__main__":
    unittest.main()
