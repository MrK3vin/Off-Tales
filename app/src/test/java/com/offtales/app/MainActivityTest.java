package com.offtales.app;

import android.widget.Button;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class MainActivityTest {
    private static final List<String> TITLES = Arrays.asList(
            "El faro de las mareas",
            "La estación de los relojes",
            "El jardín de cristal",
            "La señal",
            "El último tren",
            "El bosque sin nombre"
    );

    @Before
    public void setUp() {
        AndroidTestUtils.resetApp();
    }

    @Test
    public void searchFiltersTheLibrary() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            EditText search = AndroidTestUtils.findInputByHint(
                    controller.get().getWindow().getDecorView(),
                    "Buscar historias"
            );
            assertNotNull(search);

            search.setText("La señal");

            assertNotNull(AndroidTestUtils.findText(controller.get().getWindow().getDecorView(), "La señal"));
            assertNull(AndroidTestUtils.findText(controller.get().getWindow().getDecorView(), "El faro de las mareas"));
        } finally {
            controller.destroy();
        }
    }

    @Test
    public void sortButtonReversesTheLibraryOrder() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            List<String> before = storyTitles(controller.get().getWindow().getDecorView());
            assertTrue(before.indexOf("El faro de las mareas") < before.indexOf("La señal"));
            Button sort = AndroidTestUtils.findButton(
                    controller.get().getWindow().getDecorView(),
                    "Ordenar: título A-Z"
            );
            assertNotNull(sort);

            sort.performClick();

            assertNotNull(AndroidTestUtils.findButton(
                    controller.get().getWindow().getDecorView(),
                    "Ordenar: título Z-A"
            ));
            List<String> after = storyTitles(controller.get().getWindow().getDecorView());
            assertTrue(after.indexOf("La señal") < after.indexOf("El faro de las mareas"));
        } finally {
            controller.destroy();
        }
    }

    private static List<String> storyTitles(android.view.View root) {
        List<String> result = new ArrayList<>();
        for (String text : AndroidTestUtils.texts(root)) {
            if (TITLES.contains(text)) {
                result.add(text);
            }
        }
        return result;
    }
}
