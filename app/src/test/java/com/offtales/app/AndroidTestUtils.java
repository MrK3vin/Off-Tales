package com.offtales.app;

import android.app.Application;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

final class AndroidTestUtils {
    private AndroidTestUtils() {
    }

    static void resetApp() {
        Application application = RuntimeEnvironment.getApplication();
        application.getSharedPreferences("chat_sessions", Context.MODE_PRIVATE).edit().clear().commit();
        application.getSharedPreferences("reader_preferences", Context.MODE_PRIVATE).edit().clear().commit();
        deleteRecursively(new File(application.getFilesDir(), "stories"));
    }

    static List<TextView> textViews(View root) {
        List<TextView> result = new ArrayList<>();
        collectTextViews(root, result);
        return result;
    }

    static List<String> texts(View root) {
        List<String> result = new ArrayList<>();
        for (TextView view : textViews(root)) {
            result.add(view.getText().toString());
        }
        return result;
    }

    static TextView findText(View root, String text) {
        for (TextView view : textViews(root)) {
            if (view.getText().toString().equals(text)) {
                return view;
            }
        }
        return null;
    }

    static Button findButton(View root, String text) {
        for (TextView view : textViews(root)) {
            if (view instanceof Button && view.getText().toString().equals(text)) {
                return (Button) view;
            }
        }
        return null;
    }

    static EditText findInputByHint(View root, String hint) {
        for (TextView view : textViews(root)) {
            if (view instanceof EditText && hint.contentEquals(view.getHint())) {
                return (EditText) view;
            }
        }
        return null;
    }

    static List<EditText> editTexts(View root) {
        List<EditText> result = new ArrayList<>();
        for (TextView view : textViews(root)) {
            if (view instanceof EditText) {
                result.add((EditText) view);
            }
        }
        return result;
    }

    static int countText(View root, String text) {
        int count = 0;
        for (TextView view : textViews(root)) {
            if (view.getText().toString().equals(text)) {
                count++;
            }
        }
        return count;
    }

    private static void collectTextViews(View view, List<TextView> result) {
        if (view instanceof TextView) {
            result.add((TextView) view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectTextViews(group.getChildAt(i), result);
            }
        }
    }

    private static void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        file.delete();
    }
}
