package com.offtales.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Story {
    private final int schemaVersion;
    private final String id;
    private final String title;
    private final String summary;
    private final String genre;
    private final String theme;
    private final String tone;
    private final String startNodeId;
    private final List<StoryNode> nodes;
    private final Map<String, StoryNode> nodesById;

    public Story(
            int schemaVersion,
            String id,
            String title,
            String summary,
            String genre,
            String theme,
            String tone,
            String startNodeId,
            List<StoryNode> nodes
    ) {
        this.schemaVersion = schemaVersion;
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.genre = genre;
        this.theme = theme;
        this.tone = tone;
        this.startNodeId = startNodeId;
        this.nodes = Collections.unmodifiableList(new ArrayList<>(nodes));
        this.nodesById = new HashMap<>();
        for (StoryNode node : nodes) {
            if (nodesById.put(node.getId(), node) != null) {
                throw new IllegalArgumentException("El identificador de nodo está duplicado: " + node.getId());
            }
        }
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getGenre() {
        return genre;
    }

    public String getTheme() {
        return theme;
    }

    public String getTone() {
        return tone;
    }

    public String getStartNodeId() {
        return startNodeId;
    }

    public List<StoryNode> getNodes() {
        return nodes;
    }

    public StoryNode getNode(String nodeId) {
        return nodesById.get(nodeId);
    }

    public int getEndingCount() {
        int count = 0;
        for (StoryNode node : nodes) {
            if (node.isEnding()) {
                count++;
            }
        }
        return count;
    }
}
