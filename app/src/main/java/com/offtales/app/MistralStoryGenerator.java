package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class MistralStoryGenerator implements StoryGenerator {
    private static final String ENDPOINT = "https://api.mistral.ai/v1/chat/completions";
    private static final String MODEL = "mistral-small-latest";

    private final String apiKey;
    private final String endpoint;

    public MistralStoryGenerator(String apiKey) {
        this(apiKey, ENDPOINT);
    }

    MistralStoryGenerator(String apiKey, String endpoint) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
    }

    @Override
    public String getProviderName() {
        return "Mistral";
    }

    @Override
    public Story generate(String genre, String theme, String tone) throws IOException {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Falta MISTRAL_API_KEY en local.properties; puedes usar la historia de ejemplo sin conexión"
            );
        }

        HttpURLConnection connection = null;
        try {
            JSONObject request = new JSONObject();
            request.put("model", MODEL);
            request.put("temperature", 0.9);
            request.put("response_format", new JSONObject().put("type", "json_object"));

            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", StoryPrompt.systemPrompt()));
            messages.put(new JSONObject()
                    .put("role", "user")
                    .put("content", "Género: " + genre + "\nTema: " + theme + "\nTono: " + tone));
            request.put("messages", messages);

            connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(60000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            try (java.io.OutputStream output = connection.getOutputStream()) {
                output.write(request.toString().getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("Mistral respondió HTTP " + status);
            }

            JSONObject response = new JSONObject(read(connection.getInputStream()));
            JSONObject choice = response.getJSONArray("choices").getJSONObject(0);
            if ("length".equals(choice.optString("finish_reason"))) {
                throw new IOException("Mistral cortó la historia por el límite de tokens");
            }
            String content = choice.getJSONObject("message").getString("content");
            return StoryPrompt.parse(content);
        } catch (JSONException error) {
            throw new IOException("Respuesta de Mistral con formato inválido", error);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String read(InputStream input) throws IOException {
        try (InputStream stream = input) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }
}
