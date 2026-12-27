package com.offtales.app;

import android.app.Application;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

@RunWith(RobolectricTestRunner.class)
public class StoryRepositoryTest {
    @Before
    public void setUp() {
        AndroidTestUtils.resetApp();
    }

    @Test
    public void bundledStoriesAreSavedAndListed() throws Exception {
        StoryRepository repository = new StoryRepository(RuntimeEnvironment.getApplication());

        repository.ensureBundledStories();

        assertEquals(6, repository.listOffline().size());
        String[] ids = {
                "sample-faro-mareas",
                "sample-estacion-relojes",
                "sample-jardin-cristal",
                "story-la-senal",
                "story-el-ultimo-tren",
                "story-el-bosque-sin-nombre"
        };
        for (String id : ids) {
            assertNotNull(repository.getOfflineStory(id));
        }
    }

    @Test
    public void invalidStoryIdsAreRejected() {
        StoryRepository repository = new StoryRepository(RuntimeEnvironment.getApplication());

        assertNull(repository.getOfflineStory(null));
        assertNull(repository.getOfflineStory("../sample"));
    }

    @Test
    public void changedBundledStoryIsRestored() throws Exception {
        Application application = RuntimeEnvironment.getApplication();
        StoryRepository repository = new StoryRepository(application);
        repository.ensureBundledStories();
        Story original = repository.getOfflineStory("sample-faro-mareas");
        Story modified = new Story(
                original.getSchemaVersion(),
                original.getId(),
                "Título alterado",
                original.getSummary(),
                original.getGenre(),
                original.getTheme(),
                original.getTone(),
                original.getStartNodeId(),
                original.getNodes()
        );
        repository.saveOffline(modified);

        repository.ensureBundledStories();

        assertEquals("El faro de las mareas", repository.getOfflineStory(original.getId()).getTitle());
    }
}
