package com.offtales.app;

import org.junit.Test;

import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BundledStoriesTest {
    @Test
    public void addedStoriesHaveCompleteBranchingGraphs() throws Exception {
        assertStory("la-senal.json", 20, 11);
        assertStory("el-ultimo-tren.json", 16, 9);
        assertStory("el-bosque-sin-nombre.json", 22, 12);
    }

    private static void assertStory(String fileName, int expectedNodes, int expectedEndings) throws Exception {
        String json = new String(
                Files.readAllBytes(java.nio.file.Paths.get("src/main/assets/stories/" + fileName)),
                java.nio.charset.StandardCharsets.UTF_8
        );
        Story story = StoryJson.fromJson(json);

        assertEquals(expectedNodes, story.getNodes().size());
        assertEquals(expectedEndings, story.getEndingCount());
        assertTrue(story.getNodes().stream().anyMatch(node ->
                node.getChoices().size() == 2 || node.getChoices().size() == 3
        ));
    }
}
