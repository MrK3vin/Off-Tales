package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AnonymousStoryGeneratorTest {
    private LocalApiServer server;

    @After
    public void tearDown() throws Exception {
        if (server != null) {
            server.close();
        }
    }

    @Test
    public void ovhUsesAnonymousFreeModelAndParsesMarkdown() throws Exception {
        Story sample = sampleStory();
        server = new LocalApiServer();
        server.enqueue(200, new JSONObject().put("data", new JSONArray()
                .put(ovhModel("Olala-v1.0-summarise", "0", "0", 8192))
                .put(ovhModel("Olala-v1.0-mini-7A1B", "0", "0", 16384))
                .put(ovhModel("Paid-mini", "0.1", "0.2", 16384)))
                .toString());
        server.enqueue(200, chatResponse("```json\n" + StoryJson.toJson(sample) + "\n```"));

        Story generated = new AnonymousStoryGenerator(
                AnonymousStoryGenerator.Provider.OVH_CLOUD,
                server.baseUrl()
        ).generate("Fantasía", "Prueba", "Suspense");

        assertEquals(sample.getNodes().size(), generated.getNodes().size());
        List<LocalApiServer.RecordedRequest> requests = server.requests();
        assertEquals(2, requests.size());
        LocalApiServer.RecordedRequest post = requests.get(1);
        assertEquals("POST", post.method());
        assertEquals("/v1/chat/completions", post.path());
        assertNull(post.header("authorization"));
        JSONObject body = new JSONObject(post.body());
        assertEquals("Olala-v1.0-mini-7A1B", body.getString("model"));
        assertEquals(2048, body.getInt("max_tokens"));
        assertEquals("none", body.getString("reasoning_effort"));
        assertFalse(body.has("models"));
        assertTrue(body.getJSONArray("messages").toString().contains("6 a 8"));
    }

    @Test
    public void aiHordeUsesAnonymousModelsAndAttributionHeader() throws Exception {
        Story sample = sampleStory();
        server = new LocalApiServer();
        server.enqueue(200, new JSONObject().put("data", new JSONArray()
                .put(hordeModel("test/Small", 512, 5))
                .put(hordeModel("test/Story", 4096, 2))
                .put(hordeModel("test/Other", 4096, 1))
                .put(hordeModel("test/NoReasoning", 4096, 5).put("supported_parameters", new JSONArray()))
                .put(hordeModel("test:variant", 4096, 5)))
                .toString());
        server.enqueue(200, chatResponse(StoryJson.toJson(sample)));

        Story generated = new AnonymousStoryGenerator(
                AnonymousStoryGenerator.Provider.AI_HORDE,
                server.baseUrl()
        ).generate("Fantasía", "Prueba", "Suspense");

        assertEquals(sample.getNodes().size(), generated.getNodes().size());
        LocalApiServer.RecordedRequest post = server.requests().get(1);
        assertNull(post.header("authorization"));
        assertEquals("Off-Tales", post.header("x-title"));
        JSONObject body = new JSONObject(post.body());
        assertEquals("none", body.getString("reasoning_effort"));
        assertFalse(body.has("model"));
        JSONArray models = body.getJSONArray("models");
        assertEquals(2, models.length());
        assertTrue(models.toString().contains("test/Story"));
        assertFalse(models.toString().contains("test/Small"));
        assertFalse(models.toString().contains("test/NoReasoning"));
        assertFalse(models.toString().contains("test:variant"));
    }

    @Test
    public void rateLimitIsReportedWithoutRetryingTheSameRequest() throws Exception {
        server = new LocalApiServer();
        server.enqueue(200, new JSONObject().put("data", new JSONArray()
                .put(ovhModel("Olala-v1.0-mini-7A1B", "0", "0", 16384)))
                .toString());
        server.enqueue(429, "{\"error\":\"rate limit\"}");

        try {
            new AnonymousStoryGenerator(
                    AnonymousStoryGenerator.Provider.OVH_CLOUD,
                    server.baseUrl()
            ).generate("Fantasía", "Prueba", "Suspense");
            fail("Debe informarse del límite de solicitudes");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("429"));
        }
        assertEquals(2, server.requests().size());
    }

    @Test
    public void truncatedResponseIsReportedWithoutParsingOrExposingJson() throws Exception {
        server = new LocalApiServer();
        server.enqueue(200, new JSONObject().put("data", new JSONArray()
                .put(ovhModel("Olala-v1.0-mini-7A1B", "0", "0", 16384)))
                .toString());
        server.enqueue(200, chatResponse("{\"nodes\":[", "length"));

        try {
            new AnonymousStoryGenerator(
                    AnonymousStoryGenerator.Provider.OVH_CLOUD,
                    server.baseUrl()
            ).generate("Fantasía", "Prueba", "Suspense");
            fail("Debe detectar una respuesta truncada");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("límite de tokens"));
            assertFalse(error.getMessage().contains("nodes"));
        }
        assertEquals(2, server.requests().size());
    }

    @Test
    public void paidOnlyCatalogIsRejected() throws Exception {
        server = new LocalApiServer();
        server.enqueue(200, new JSONObject().put("data", new JSONArray()
                .put(ovhModel("Paid-model", "0.1", "0.2", 16384)))
                .toString());

        try {
            new AnonymousStoryGenerator(
                    AnonymousStoryGenerator.Provider.OVH_CLOUD,
                    server.baseUrl()
            ).generate("Fantasía", "Prueba", "Suspense");
            fail("No debe usar un modelo de pago");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("modelos disponibles"));
        }
        assertEquals(1, server.requests().size());
    }

    private static JSONObject ovhModel(String id, String prompt, String completion, int maxTokens) throws Exception {
        return new JSONObject()
                .put("id", id)
                .put("context_length", 32768)
                .put("max_completion_tokens", maxTokens)
                .put("pricing", new JSONObject()
                        .put("currency_unit", "USD")
                        .put("prompt", prompt)
                        .put("completion", completion)
                        .put("request", "0")
                        .put("image", "0"));
    }

    private static JSONObject hordeModel(String id, int maxTokens, int workers) throws Exception {
        return new JSONObject()
                .put("id", id)
                .put("context_length", 16384)
                .put("top_provider", new JSONObject().put("max_completion_tokens", maxTokens))
                .put("x_horde", new JSONObject().put("workers", workers))
                .put("supported_parameters", new JSONArray().put("reasoning_effort"));
    }

    private static String chatResponse(String content) throws Exception {
        return chatResponse(content, "stop");
    }

    private static String chatResponse(String content, String finishReason) throws Exception {
        return new JSONObject()
                .put("choices", new JSONArray().put(new JSONObject()
                        .put("finish_reason", finishReason)
                        .put("message", new JSONObject().put("content", content))))
                .toString();
    }

    private static Story sampleStory() throws Exception {
        String json = new String(
                Files.readAllBytes(Paths.get("src/main/assets/sample_story.json")),
                StandardCharsets.UTF_8
        );
        return StoryJson.fromJson(json);
    }
}
