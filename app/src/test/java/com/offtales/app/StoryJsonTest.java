package com.offtales.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StoryJsonTest {
    @Test
    public void sampleStoryContainsCompleteBranchingGraph() throws Exception {
        Story story = sampleStory();

        assertEquals(13, story.getNodes().size());
        assertEquals(3, story.getEndingCount());
        assertEquals("faro_inicio", story.getStartNodeId());
    }

    @Test
    public void jsonRoundTripPreservesStory() throws Exception {
        Story story = sampleStory();

        Story restored = StoryJson.fromJson(StoryJson.toJson(story));

        assertEquals(story.getId(), restored.getId());
        assertEquals(story.getNodes().size(), restored.getNodes().size());
        assertEquals(story.getEndingCount(), restored.getEndingCount());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsChoicePointingToMissingNode() throws Exception {
        JSONObject root = sampleJson();
        root.getJSONArray("nodes")
                .getJSONObject(0)
                .getJSONArray("choices")
                .getJSONObject(0)
                .put("nextNodeId", "missing_node");

        StoryJson.fromJson(root.toString());
    }

    @Test
    public void acceptsDecisionWithTwoOptions() throws Exception {
        JSONObject root = sampleJson();
        JSONObject firstNode = root.getJSONArray("nodes").getJSONObject(0);
        JSONArray originalChoices = firstNode.getJSONArray("choices");
        JSONArray twoChoices = new JSONArray();
        twoChoices.put(originalChoices.getJSONObject(0));
        twoChoices.put(originalChoices.getJSONObject(1));
        firstNode.put("choices", twoChoices);

        Story story = StoryJson.fromJson(root.toString());

        assertEquals(2, story.getNode(story.getStartNodeId()).getChoices().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnreachableNodes() throws Exception {
        JSONObject root = sampleJson();
        root.getJSONArray("nodes").put(new JSONObject()
                .put("id", "orphan")
                .put("text", "Nodo que nadie puede alcanzar")
                .put("choices", new JSONArray()));

        StoryJson.fromJson(root.toString());
    }

    @Test
    public void sampleHasValidDecisionCounts() throws Exception {
        Story story = sampleStory();

        for (StoryNode node : story.getNodes()) {
            if (node.isEnding()) {
                assertEquals(0, node.getChoices().size());
            } else {
                assertTrue(node.getChoices().size() >= 1 && node.getChoices().size() <= 4);
            }
        }
    }

    @Test
    public void bundledStoriesContainCompleteBranchingGraphs() throws Exception {
        String[] assets = {
                "sample_story.json",
                "sample_story_relojes.json",
                "sample_story_jardin.json"
        };

        for (String asset : assets) {
            Story story = StoryJson.fromJson(storyJson(asset).toString());

            assertTrue(asset, story.getEndingCount() >= 2);
            for (StoryNode node : story.getNodes()) {
                if (node.isEnding()) {
                    assertEquals(asset, 0, node.getChoices().size());
                } else {
                    assertTrue(asset, node.getChoices().size() >= 1 && node.getChoices().size() <= 4);
                }
            }
        }
    }

    @Test
    public void malformedJsonDoesNotExposeSource() {
        try {
            StoryJson.fromJson("{\"schemaVersion\":1,\"nodes\":[");
            throw new AssertionError("Debe rechazar JSON incompleto");
        } catch (IllegalArgumentException error) {
            assertEquals("JSON de historia inválido o incompleto", error.getMessage());
        }
    }

    private static Story sampleStory() throws Exception {
        return StoryJson.fromJson(sampleJson().toString());
    }

    private static JSONObject sampleJson() throws Exception {
        return storyJson("sample_story.json");
    }

    private static JSONObject storyJson(String asset) throws Exception {
        return new JSONObject(new String(
                Files.readAllBytes(java.nio.file.Paths.get("src/main/assets", asset)),
                java.nio.charset.StandardCharsets.UTF_8
        ));
    }
}
