package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public final class StoryJson {
    public static final int SCHEMA_VERSION = 1;
    private static final Pattern SAFE_STORY_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,79}");

    private StoryJson() {
    }

    public static Story fromJson(String json) {
        try {
            JSONObject root = new JSONObject(json);
            int schemaVersion = root.getInt("schemaVersion");
            if (schemaVersion != SCHEMA_VERSION) {
                throw new IllegalArgumentException("Versión de historia no compatible: " + schemaVersion);
            }

            String id = requiredString(root, "id");
            if (!SAFE_STORY_ID.matcher(id).matches()) {
                throw new IllegalArgumentException("El identificador de la historia no es válido");
            }

            String title = requiredString(root, "title");
            String summary = requiredString(root, "summary");
            String genre = requiredString(root, "genre");
            String theme = requiredString(root, "theme");
            String tone = requiredString(root, "tone");
            String startNodeId = requiredString(root, "startNodeId");
            JSONArray nodesJson = root.getJSONArray("nodes");
            if (nodesJson.length() < 2 || nodesJson.length() > 40) {
                throw new IllegalArgumentException("La historia debe tener entre 2 y 40 nodos");
            }

            List<StoryNode> nodes = new ArrayList<>();
            Set<String> nodeIds = new HashSet<>();
            for (int i = 0; i < nodesJson.length(); i++) {
                StoryNode node = readNode(nodesJson.getJSONObject(i));
                if (!nodeIds.add(node.getId())) {
                    throw new IllegalArgumentException("El identificador de nodo está duplicado: " + node.getId());
                }
                nodes.add(node);
            }

            Story story = new Story(
                    schemaVersion,
                    id,
                    title,
                    summary,
                    genre,
                    theme,
                    tone,
                    startNodeId,
                    nodes
            );
            validate(story);
            return story;
        } catch (JSONException error) {
            throw new IllegalArgumentException("JSON de historia inválido: " + error.getMessage(), error);
        }
    }

    public static String toJson(Story story) {
        try {
            JSONObject root = new JSONObject();
            root.put("schemaVersion", story.getSchemaVersion());
            root.put("id", story.getId());
            root.put("title", story.getTitle());
            root.put("summary", story.getSummary());
            root.put("genre", story.getGenre());
            root.put("theme", story.getTheme());
            root.put("tone", story.getTone());
            root.put("startNodeId", story.getStartNodeId());

            JSONArray nodesJson = new JSONArray();
            for (StoryNode node : story.getNodes()) {
                JSONObject nodeJson = new JSONObject();
                nodeJson.put("id", node.getId());
                nodeJson.put("text", node.getText());
                nodeJson.put("choices", new JSONArray());
                JSONArray choicesJson = nodeJson.getJSONArray("choices");
                for (Choice choice : node.getChoices()) {
                    JSONObject choiceJson = new JSONObject();
                    choiceJson.put("id", choice.getId());
                    choiceJson.put("label", choice.getLabel());
                    choiceJson.put("nextNodeId", choice.getNextNodeId());
                    choicesJson.put(choiceJson);
                }
                nodesJson.put(nodeJson);
            }
            root.put("nodes", nodesJson);
            return root.toString(2);
        } catch (JSONException error) {
            throw new IllegalStateException("No se pudo serializar la historia", error);
        }
    }

    private static StoryNode readNode(JSONObject nodeJson) throws JSONException {
        String id = requiredString(nodeJson, "id");
        String text = requiredString(nodeJson, "text");
        JSONArray choicesJson = nodeJson.getJSONArray("choices");
        if (choicesJson.length() != 0 && choicesJson.length() != 4) {
            throw new IllegalArgumentException("Cada decisión debe tener exactamente 4 opciones");
        }

        List<Choice> choices = new ArrayList<>();
        Set<String> choiceIds = new HashSet<>();
        for (int i = 0; i < choicesJson.length(); i++) {
            JSONObject choiceJson = choicesJson.getJSONObject(i);
            String choiceId = requiredString(choiceJson, "id");
            if (!choiceIds.add(choiceId)) {
                throw new IllegalArgumentException("Identificador de decisión duplicado en el nodo " + id);
            }
            String label = requiredString(choiceJson, "label");
            String nextNodeId = requiredString(choiceJson, "nextNodeId");
            choices.add(new Choice(choiceId, label, nextNodeId));
        }
        return new StoryNode(id, text, choices);
    }

    private static String requiredString(JSONObject object, String key) throws JSONException {
        String value = object.getString(key);
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo " + key + " no puede estar vacío");
        }
        return value;
    }

    private static void validate(Story story) {
        if (story.getNode(story.getStartNodeId()) == null) {
            throw new IllegalArgumentException("El nodo inicial no existe");
        }
        if (story.getEndingCount() == 0) {
            throw new IllegalArgumentException("La historia debe incluir al menos un final");
        }

        boolean hasBranch = false;
        Set<String> reachable = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>();
        pending.add(story.getStartNodeId());

        while (!pending.isEmpty()) {
            String nodeId = pending.removeFirst();
            if (!reachable.add(nodeId)) {
                continue;
            }
            StoryNode node = story.getNode(nodeId);
            if (node.getChoices().size() >= 2) {
                hasBranch = true;
            }
            for (Choice choice : node.getChoices()) {
                if (story.getNode(choice.getNextNodeId()) == null) {
                    throw new IllegalArgumentException(
                            "La decisión " + choice.getId() + " apunta a un nodo inexistente"
                    );
                }
                pending.addLast(choice.getNextNodeId());
            }
        }

        if (!hasBranch) {
            throw new IllegalArgumentException("La historia debe incluir al menos una decisión con varias opciones");
        }
        if (reachable.size() != story.getNodes().size()) {
            throw new IllegalArgumentException("La historia contiene nodos inaccesibles desde el inicio");
        }
    }
}
