package com.offtales.app;

public final class Choice {
    private final String id;
    private final String label;
    private final String nextNodeId;

    public Choice(String id, String label, String nextNodeId) {
        this.id = id;
        this.label = label;
        this.nextNodeId = nextNodeId;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getNextNodeId() {
        return nextNodeId;
    }
}
