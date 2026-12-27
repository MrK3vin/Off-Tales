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

    @Test(expected = IllegalArgumentException.class)
    public void rejectsDecisionWithoutFourOptions() throws Exception {
        JSONObject root = sampleJson();
        JSONObject firstNode = root.getJSONArray("nodes").getJSONObject(0);
        JSONArray originalChoices = firstNode.getJSONArray("choices");
        JSONArray twoChoices = new JSONArray();
        twoChoices.put(originalChoices.getJSONObject(0));
        twoChoices.put(originalChoices.getJSONObject(1));
        firstNode.put("choices", twoChoices);

        StoryJson.fromJson(root.toString());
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
    public void sampleHasFourOptionsPerDecision() throws Exception {
        Story story = sampleStory();

        for (StoryNode node : story.getNodes()) {
            assertEquals(node.isEnding() ? 0 : 4, node.getChoices().size());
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
                assertEquals(asset, node.isEnding() ? 0 : 4, node.getChoices().size());
            }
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
