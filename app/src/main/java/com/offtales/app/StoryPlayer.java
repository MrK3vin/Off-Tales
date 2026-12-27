package com.offtales.app;

public final class StoryPlayer {
    private final Story story;
    private String currentNodeId;

    public StoryPlayer(Story story) {
        this.story = story;
        this.currentNodeId = story.getStartNodeId();
    }

    public StoryNode getCurrentNode() {
        StoryNode node = story.getNode(currentNodeId);
        if (node == null) {
            throw new IllegalStateException("El nodo actual no existe: " + currentNodeId);
        }
        return node;
    }

    public String getCurrentNodeId() {
        return currentNodeId;
    }

    public void choose(String choiceId) {
        StoryNode current = getCurrentNode();
        for (Choice choice : current.getChoices()) {
            if (choice.getId().equals(choiceId)) {
                currentNodeId = choice.getNextNodeId();
                return;
            }
        }
        throw new IllegalArgumentException("La decisión no pertenece al nodo actual");
    }

    public void restart() {
        currentNodeId = story.getStartNodeId();
    }

    public void restore(String currentNodeId) {
        if (story.getNode(currentNodeId) == null) {
            throw new IllegalArgumentException("El nodo restaurado no existe");
        }
        this.currentNodeId = currentNodeId;
    }
}
