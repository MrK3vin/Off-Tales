package com.offtales.app;

import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class ReaderActivityTest {
    private StoryRepository repository;
    private Story story;

    @Before
    public void setUp() throws Exception {
        AndroidTestUtils.resetApp();
        repository = new StoryRepository(RuntimeEnvironment.getApplication());
        repository.ensureBundledStories();
        story = repository.getOfflineStory("sample-faro-mareas");
    }

    @Test
    public void chatKeepsPreviousMessagesAndShowsChoices() {
        ActivityController<ReaderActivity> controller = startReader();
        try {
            ReaderActivity activity = controller.get();
            View root = activity.getWindow().getDecorView();
            assertEquals(1, AndroidTestUtils.countText(root, "Off-Tales"));
            StoryNode current = repository.getOfflineStory(story.getId()).getNode(story.getStartNodeId());
            assertEquals(4, current.getChoices().size());
            Choice choice = current.getChoices().get(0);
            Button choiceButton = AndroidTestUtils.findButton(root, choice.getLabel());
            assertNotNull(choiceButton);

            choiceButton.performClick();

            assertEquals(2, AndroidTestUtils.countText(root, "Off-Tales"));
            assertEquals(1, AndroidTestUtils.countText(root, "Tú"));
            assertNotNull(AndroidTestUtils.findText(root, choice.getLabel()));
        } finally {
            controller.destroy();
        }
    }

    @Test
    public void chatSessionSurvivesReopening() {
        ActivityController<ReaderActivity> first = startReader();
        try {
            StoryNode current = repository.getOfflineStory(story.getId()).getNode(story.getStartNodeId());
            AndroidTestUtils.findButton(
                    first.get().getWindow().getDecorView(),
                    current.getChoices().get(0).getLabel()
            ).performClick();
        } finally {
            first.destroy();
        }

        ActivityController<ReaderActivity> second = startReader();
        try {
            View root = second.get().getWindow().getDecorView();
            assertEquals(2, AndroidTestUtils.countText(root, "Off-Tales"));
            assertEquals(1, AndroidTestUtils.countText(root, "Tú"));
        } finally {
            second.destroy();
        }
    }

    @Test
    public void textSizeChangesWithoutDeletingMessages() {
        ActivityController<ReaderActivity> controller = startReader();
        try {
            ReaderActivity activity = controller.get();
            View root = activity.getWindow().getDecorView();
            StoryNode current = repository.getOfflineStory(story.getId()).getNode(story.getStartNodeId());
            TextView body = AndroidTestUtils.findText(root, current.getText());
            assertNotNull(body);
            float originalSize = body.getTextSize();
            Button increase = AndroidTestUtils.findButton(root, "A+");
            assertNotNull(increase);

            increase.performClick();

            TextView resized = AndroidTestUtils.findText(root, current.getText());
            assertNotNull(resized);
            assertTrue(resized.getTextSize() > originalSize);
            assertEquals(1, AndroidTestUtils.countText(root, "Off-Tales"));
        } finally {
            controller.destroy();
        }
    }

    @Test
    public void restartButtonRestartsOnlyAfterAnEnding() {
        ActivityController<ReaderActivity> controller = startReader();
        try {
            ReaderActivity activity = controller.get();
            View root = activity.getWindow().getDecorView();
            assertNull(AndroidTestUtils.findButton(root, "Reiniciar historia"));

            clickChoice(controller, "Buscar a la guardiana entre las rocas");
            clickChoice(controller, "Ayudarla a preparar el faro");
            clickChoice(controller, "Encender el faro para ahuyentar la tormenta");

            Button restart = AndroidTestUtils.findButton(root, "Reiniciar historia");
            assertNotNull(restart);
            int messagesBeforeRestart = AndroidTestUtils.countText(root, "Off-Tales");

            restart.performClick();

            assertEquals(messagesBeforeRestart + 1, AndroidTestUtils.countText(root, "Off-Tales"));
            assertNotNull(AndroidTestUtils.findButton(root, "Buscar a la guardiana entre las rocas"));
            assertNull(AndroidTestUtils.findButton(root, "Reiniciar historia"));
        } finally {
            controller.destroy();
        }
    }

    @Test
    public void backButtonOpensTheLibrary() {
        ActivityController<ReaderActivity> controller = startReader();
        try {
            ReaderActivity activity = controller.get();
            Button back = AndroidTestUtils.findButton(
                    activity.getWindow().getDecorView(),
                    "Volver a la biblioteca"
            );
            assertNotNull(back);

            back.performClick();

            Intent next = shadowOf(activity).getNextStartedActivity();
            assertNotNull(next);
            assertEquals(MainActivity.class.getName(), next.getComponent().getClassName());
            assertTrue(activity.isFinishing());
        } finally {
            controller.destroy();
        }
    }

    private static void clickChoice(ActivityController<ReaderActivity> controller, String label) {
        Button choice = AndroidTestUtils.findButton(
                controller.get().getWindow().getDecorView(),
                label
        );
        assertNotNull(choice);
        choice.performClick();
    }

    private ActivityController<ReaderActivity> startReader() {
        Intent intent = ReaderActivity.intent(RuntimeEnvironment.getApplication(), story.getId());
        return Robolectric.buildActivity(ReaderActivity.class, intent).setup();
    }
}
