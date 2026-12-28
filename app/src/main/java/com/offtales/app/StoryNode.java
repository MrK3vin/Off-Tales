package com.offtales.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StoryNode {
    private final String id;
    private final String text;
    private final List<Choice> choices;

    public StoryNode(String id, String text, List<Choice> choices) {
        this.id = id;
        this.text = text;
        this.choices = Collections.unmodifiableList(new ArrayList<>(choices));
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public List<Choice> getChoices() {
        return choices;
    }

    public boolean isEnding() {
        return choices.isEmpty();
    }
}
