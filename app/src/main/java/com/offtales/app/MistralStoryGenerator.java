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
import java.util.UUID;

public final class MistralStoryGenerator {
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
                    .put("content", systemPrompt()));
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
            String content = response.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");
            try {
                Story parsed = StoryJson.fromJson(content);
                return new Story(
                        parsed.getSchemaVersion(),
                        UUID.randomUUID().toString(),
                        parsed.getTitle(),
                        parsed.getSummary(),
                        parsed.getGenre(),
                        parsed.getTheme(),
                        parsed.getTone(),
                        parsed.getStartNodeId(),
                        parsed.getNodes()
                );
            } catch (IllegalArgumentException error) {
                throw new IOException("La IA devolvió una historia inválida: " + error.getMessage(), error);
            }
        } catch (JSONException error) {
            throw new IOException("Respuesta de Mistral con formato inválido", error);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String systemPrompt() {
        return "Eres un autor de ficción interactiva. Crea una historia original en español a partir de los datos del usuario. "
                + "Devuelve únicamente un objeto JSON, sin markdown ni texto adicional, con las claves schemaVersion, id, title, summary, genre, theme, tone, startNodeId y nodes. "
                + "schemaVersion debe ser 1. id debe contener solo letras, números, guiones o guiones bajos. nodes debe ser una lista de 10 a 16 objetos con id, text y choices. "
                + "Cada choice debe tener id, label y nextNodeId. Todos los identificadores deben ser únicos dentro de su ámbito. El nodo startNodeId debe existir. "
                + "Incluye entre 10 y 16 nodos, al menos 3 nodos finales con choices vacía y decisiones de 2 a 4 opciones en los nodos que no terminan. "
                + "Todas las decisiones deben apuntar a nextNodeId existentes y todos los nodos deben ser accesibles desde startNodeId. "
                + "Crea ramificaciones significativas y varios finales diferentes. Las acciones del jugador son siempre opciones predefinidas, nunca texto libre.";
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
