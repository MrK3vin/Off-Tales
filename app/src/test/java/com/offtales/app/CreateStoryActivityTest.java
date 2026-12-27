package com.offtales.app;

import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import java.io.IOException;
import java.lang.reflect.Method;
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

    @Test
    public void errorShowsCopyButtonAndCopiesEntireMessage() throws Exception {
        ActivityController<CreateStoryActivity> controller = Robolectric.buildActivity(CreateStoryActivity.class).setup();
        try {
            CreateStoryActivity activity = controller.get();
            Button copy = AndroidTestUtils.findButton(
                    activity.getWindow().getDecorView(),
                    "Copiar error"
            );
            assertNotNull(copy);
            assertEquals(View.GONE, copy.getVisibility());

            String detail = "Error de prueba\n{\"nodes\":[";
            Method showError = CreateStoryActivity.class.getDeclaredMethod("showError", Exception.class);
            showError.setAccessible(true);
            showError.invoke(activity, new IOException(detail));

            assertEquals(View.VISIBLE, copy.getVisibility());
            copy.performClick();

            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            assertNotNull(clipboard);
            assertNotNull(clipboard.getPrimaryClip());
            assertEquals(
                    "No se pudo generar la historia. " + detail,
                    clipboard.getPrimaryClip().getItemAt(0).getText().toString()
            );
        } finally {
            controller.destroy();
        }
    }
}
