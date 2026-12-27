package com.offtales.app;

import org.junit.Test;

import java.nio.file.Files;
import java.util.ArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StoryPlayerTest {
    @Test
    public void choiceMovesForwardAndBackReturns() throws Exception {
        StoryPlayer player = new StoryPlayer(sampleStory());
        String start = player.getCurrentNodeId();
        Choice choice = player.getCurrentNode().getChoices().get(0);

        player.choose(choice.getId());

        assertEquals(choice.getNextNodeId(), player.getCurrentNodeId());
        assertTrue(player.canGoBack());
        player.goBack();
        assertEquals(start, player.getCurrentNodeId());
        assertFalse(player.canGoBack());
    }

    @Test
    public void playerCanReachAnEndingAndRestart() throws Exception {
        StoryPlayer player = new StoryPlayer(sampleStory());

        player.choose("buscar_guardiana");
        player.choose("ayudar_guardiana");
        player.choose("encender_faro");

        assertEquals("final_luz", player.getCurrentNodeId());
        assertTrue(player.getCurrentNode().isEnding());
        assertTrue(player.getCurrentNode().getChoices().isEmpty());

        player.restart();
        assertEquals("faro_inicio", player.getCurrentNodeId());
        assertFalse(player.canGoBack());
    }

    @Test
    public void restoreKeepsOfflinePosition() throws Exception {
        StoryPlayer player = new StoryPlayer(sampleStory());
        player.choose("subir_faro");
        String current = player.getCurrentNodeId();
        ArrayList<String> history = new ArrayList<>(player.getHistory());

        StoryPlayer restored = new StoryPlayer(sampleStory());
        restored.restore(current, history);

        assertEquals(current, restored.getCurrentNodeId());
        assertEquals(history, restored.getHistory());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsChoiceFromAnotherNode() throws Exception {
        new StoryPlayer(sampleStory()).choose("encender_faro");
    }

    private static Story sampleStory() throws Exception {
        String json = new String(
                Files.readAllBytes(java.nio.file.Paths.get("src/main/assets/sample_story.json")),
                java.nio.charset.StandardCharsets.UTF_8
        );
        return StoryJson.fromJson(json);
    }
}
