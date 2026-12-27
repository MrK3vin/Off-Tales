package com.offtales.app;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AiStoryGeneratorTest {
    @Test
    public void fallsBackToTheNextProviderWithoutRetryingTheFirst() throws Exception {
        Story sample = sampleStory();
        FakeGenerator first = new FakeGenerator("OVHcloud", null, new IOException("HTTP 429"));
        FakeGenerator second = new FakeGenerator("AI Horde", sample, null);
        FakeGenerator third = new FakeGenerator("Mistral", sample, null);

        Story generated = new AiStoryGenerator(Arrays.asList(first, second, third))
                .generate("Fantasía", "Prueba", "Suspense");

        assertEquals(sample.getNodes().size(), generated.getNodes().size());
        assertEquals(1, first.calls);
        assertEquals(1, second.calls);
        assertEquals(0, third.calls);
    }

    @Test
    public void allProviderErrorsAreIncluded() throws Exception {
        FakeGenerator first = new FakeGenerator("OVHcloud", null, new IOException("HTTP 429"));
        FakeGenerator second = new FakeGenerator("AI Horde", null, new IOException("sin workers"));

        try {
            new AiStoryGenerator(Arrays.asList(first, second)).generate("Fantasía", "Prueba", "Suspense");
            fail("Debe fallar cuando todos los proveedores fallan");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("OVHcloud"));
            assertTrue(error.getMessage().contains("AI Horde"));
            assertTrue(error.getMessage().contains("429"));
            assertEquals("OVHcloud: HTTP 429 | AI Horde: sin workers", error.getMessage());
        }
        assertEquals(1, first.calls);
        assertEquals(1, second.calls);
    }

    private static Story sampleStory() throws Exception {
        String json = new String(
                Files.readAllBytes(Paths.get("src/main/assets/sample_story.json")),
                StandardCharsets.UTF_8
        );
        return StoryJson.fromJson(json);
    }

    private static final class FakeGenerator implements StoryGenerator {
        private final String name;
        private final Story result;
        private final IOException failure;
        private int calls;

        private FakeGenerator(String name, Story result, IOException failure) {
            this.name = name;
            this.result = result;
            this.failure = failure;
        }

        @Override
        public Story generate(String genre, String theme, String tone) throws IOException {
            calls++;
            if (failure != null) {
                throw failure;
            }
            return result;
        }

        @Override
        public String getProviderName() {
            return name;
        }
    }
}
