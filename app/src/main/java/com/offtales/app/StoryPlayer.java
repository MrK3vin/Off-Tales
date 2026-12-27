package com.offtales.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StoryPlayer {
    private final Story story;
    private final List<String> history = new ArrayList<>();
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

    public List<String> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    public boolean canGoBack() {
        return !history.isEmpty();
    }

    public void choose(String choiceId) {
        StoryNode current = getCurrentNode();
        for (Choice choice : current.getChoices()) {
            if (choice.getId().equals(choiceId)) {
                history.add(currentNodeId);
                currentNodeId = choice.getNextNodeId();
                return;
            }
        }
        throw new IllegalArgumentException("La decisión no pertenece al nodo actual");
    }

    public void goBack() {
        if (history.isEmpty()) {
            throw new IllegalStateException("No hay una decisión anterior");
        }
        currentNodeId = history.remove(history.size() - 1);
    }

    public void restart() {
        currentNodeId = story.getStartNodeId();
        history.clear();
    }

    public void restore(String currentNodeId, List<String> history) {
        if (story.getNode(currentNodeId) == null) {
            throw new IllegalArgumentException("El nodo restaurado no existe");
        }
        for (String nodeId : history) {
            if (story.getNode(nodeId) == null) {
                throw new IllegalArgumentException("El historial restaurado contiene un nodo inexistente");
            }
        }
        this.currentNodeId = currentNodeId;
        this.history.clear();
        this.history.addAll(history);
    }
}
