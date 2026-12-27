package com.offtales.app;

import android.content.Intent;
import android.widget.Button;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class CreateStoryActivityTest {
    @Before
    public void setUp() {
        AndroidTestUtils.resetApp();
    }

    @Test
    public void backButtonOpensTheLibrary() {
        ActivityController<CreateStoryActivity> controller = Robolectric.buildActivity(CreateStoryActivity.class).setup();
        try {
            CreateStoryActivity activity = controller.get();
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

    @Test
    public void emptyFieldsShowValidationMessage() {
        ActivityController<CreateStoryActivity> controller = Robolectric.buildActivity(CreateStoryActivity.class).setup();
        try {
            List<EditText> inputs = AndroidTestUtils.editTexts(
                    controller.get().getWindow().getDecorView()
            );
            assertEquals(3, inputs.size());
            for (EditText input : inputs) {
                input.setText("");
            }
            Button generate = AndroidTestUtils.findButton(
                    controller.get().getWindow().getDecorView(),
                    "Generar historia"
            );
            assertNotNull(generate);

            generate.performClick();

            assertNotNull(AndroidTestUtils.findText(
                    controller.get().getWindow().getDecorView(),
                    "Completa género, tema y tono antes de generar."
            ));
        } finally {
            controller.destroy();
        }
    }
}
