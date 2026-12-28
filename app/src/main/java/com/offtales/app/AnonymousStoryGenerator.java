package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public final class AnonymousStoryGenerator implements StoryGenerator {
    public enum Provider {
        OVH_CLOUD,
        AI_HORDE
    }

    private static final String OVH_BASE_URL = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1";
    private static final String HORDE_BASE_URL = "https://oai.aihorde.net/v1";
    private static final int MAX_TOKENS = 2048;
    private static final int MIN_CONTEXT = 8192;

    private final Provider provider;
    private final String baseUrl;

    AnonymousStoryGenerator(Provider provider, String baseUrl) {
        this.provider = provider;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public static AnonymousStoryGenerator ovhCloud() {
        return new AnonymousStoryGenerator(Provider.OVH_CLOUD, OVH_BASE_URL);
    }

    public static AnonymousStoryGenerator aiHorde() {
        return new AnonymousStoryGenerator(Provider.AI_HORDE, HORDE_BASE_URL);
    }

    @Override
    public String getProviderName() {
        return provider == Provider.OVH_CLOUD ? "OVHcloud" : "AI Horde";
    }

    @Override
    public Story generate(String genre, String theme, String tone) throws IOException {
        try {
            List<JSONObject> models = selectModels();
            JSONObject request = new JSONObject();
            if (provider == Provider.AI_HORDE) {
                JSONArray modelIds = new JSONArray();
                for (JSONObject model : models) {
                    modelIds.put(model.getString("id"));
                }
                request.put("models", modelIds);
            } else {
                request.put("model", models.get(0).getString("id"));
            }
            request.put("temperature", 0.9);
            request.put("max_tokens", MAX_TOKENS);
            request.put("reasoning_effort", "none");

            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", StoryPrompt.systemPrompt()));
            messages.put(new JSONObject()
                    .put("role", "user")
                    .put("content", "Género: " + genre + "\nTema: " + theme + "\nTono: " + tone));
            request.put("messages", messages);

            HttpResponse response = httpRequest("POST", baseUrl + "/chat/completions", request);
            if (!isSuccess(response.status)) {
                throw httpError("generar la historia", response);
            }
            JSONObject root = new JSONObject(response.body);
            JSONObject choice = root.getJSONArray("choices").getJSONObject(0);
            String content = choice.getJSONObject("message").getString("content");
            if ("length".equals(choice.optString("finish_reason"))) {
                throw new IOException(getProviderName() + " cortó la historia por el límite de tokens");
            }
            if (content.trim().isEmpty()) {
                throw new IOException(getProviderName() + " devolvió una respuesta vacía");
            }
            return StoryPrompt.parse(content);
        } catch (JSONException error) {
            throw new IOException(getProviderName() + " devolvió una respuesta con formato inválido", error);
        }
    }

    private List<JSONObject> selectModels() throws IOException, JSONException {
        HttpResponse response = httpRequest("GET", baseUrl + "/models", null);
        if (!isSuccess(response.status)) {
            throw httpError("consultar modelos", response);
        }
        JSONArray data = new JSONObject(response.body).getJSONArray("data");
        List<JSONObject> candidates = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject model = data.optJSONObject(i);
            if (model != null && isCandidate(model)) {
                candidates.add(model);
            }
        }
        if (candidates.isEmpty()) {
            throw new IOException(getProviderName() + " no tiene modelos disponibles para esta generación");
        }

        if (provider == Provider.OVH_CLOUD) {
            candidates.sort((left, right) -> {
                int score = Integer.compare(ovhScore(right), ovhScore(left));
                if (score != 0) {
                    return score;
                }
                return left.optString("id").compareTo(right.optString("id"));
            });
            return new ArrayList<>(Collections.singletonList(candidates.get(0)));
        }

        candidates.sort((left, right) -> {
            int workers = Integer.compare(hordeWorkers(right), hordeWorkers(left));
            if (workers != 0) {
                return workers;
            }
            return left.optString("id").compareTo(right.optString("id"));
        });
        return new ArrayList<>(candidates.subList(0, Math.min(5, candidates.size())));
    }

    private boolean isCandidate(JSONObject model) {
        String id = model.optString("id");
        if (id.trim().isEmpty() || id.contains(":") || isRestricted(id) || model.optInt("context_length") < MIN_CONTEXT) {
            return false;
        }
        if (provider == Provider.OVH_CLOUD) {
            return model.optInt("max_completion_tokens") >= MAX_TOKENS && isFree(model);
        }
        JSONObject topProvider = model.optJSONObject("top_provider");
        JSONObject horde = model.optJSONObject("x_horde");
        return topProvider != null
                && topProvider.optInt("max_completion_tokens") >= MAX_TOKENS
                && horde != null
                && horde.optInt("workers") > 0
                && supportsReasoningControl(model);
    }

    private static boolean isFree(JSONObject model) {
        JSONObject pricing = model.optJSONObject("pricing");
        if (pricing == null) {
            return false;
        }
        Iterator<String> keys = pricing.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if ("currency_unit".equals(key)) {
                continue;
            }
            Object value = pricing.opt(key);
            if (value == null || value == JSONObject.NULL) {
                return false;
            }
            try {
                if (Double.parseDouble(value.toString()) > 0) {
                    return false;
                }
            } catch (NumberFormatException error) {
                return false;
            }
        }
        return true;
    }

    private static boolean isRestricted(String id) {
        String value = id.toLowerCase(Locale.ROOT);
        return value.contains("uncensored")
                || value.contains("heretic")
                || value.contains("abiterated")
                || value.contains("debug")
                || value.contains("guard")
                || value.contains("moderation")
                || value.contains("embedding")
                || value.contains("whisper")
                || value.contains("tts")
                || value.contains("stable-diffusion");
    }

    private static int ovhScore(JSONObject model) {
        String id = model.optString("id").toLowerCase(Locale.ROOT);
        int score = 0;
        if (id.contains("mini")) {
            score += 100;
        }
        if (id.contains("instruct") || id.contains("chat")) {
            score += 50;
        }
        return score;
    }

    private static boolean supportsReasoningControl(JSONObject model) {
        JSONArray parameters = model.optJSONArray("supported_parameters");
        if (parameters == null) {
            return false;
        }
        for (int i = 0; i < parameters.length(); i++) {
            if ("reasoning_effort".equals(parameters.optString(i))) {
                return true;
            }
        }
        return false;
    }

    private static int hordeWorkers(JSONObject model) {
        JSONObject horde = model.optJSONObject("x_horde");
        return horde == null ? 0 : horde.optInt("workers");
    }

    private HttpResponse httpRequest(String method, String url, JSONObject body) throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(90000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "Off-Tales/0.1.0");
            if (provider == Provider.AI_HORDE) {
                connection.setRequestProperty("X-Title", "Off-Tales");
            }
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new HttpResponse(status, read(stream));
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private IOException httpError(String action, HttpResponse response) {
        if (response.status == 429) {
            return new IOException(getProviderName()
                    + " alcanzó el límite anónimo (HTTP 429); no se repite la misma solicitud");
        }
        return new IOException(getProviderName() + " no pudo " + action + " (HTTP " + response.status + ")");
    }

    private static boolean isSuccess(int status) {
        return status >= 200 && status < 300;
    }

    private static String read(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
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

    private static final class HttpResponse {
        private final int status;
        private final String body;

        private HttpResponse(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }
}
