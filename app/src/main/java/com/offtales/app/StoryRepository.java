package com.offtales.app;

import android.content.Context;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

public final class StoryRepository {
    private static final String TAG = "StoryRepository";
    private static final String[] BUNDLED_STORIES = {
            "sample_story.json",
            "sample_story_relojes.json",
            "sample_story_jardin.json",
            "stories/la-senal.json",
            "stories/el-ultimo-tren.json",
            "stories/el-bosque-sin-nombre.json"
    };
    private static final Pattern SAFE_STORY_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,79}");

    private final Context context;
    private final File directory;

    public StoryRepository(Context context) {
        this.context = context.getApplicationContext();
        this.directory = new File(context.getFilesDir(), "stories");
    }

    public void ensureBundledStories() throws IOException {
        for (String asset : BUNDLED_STORIES) {
            Story story = StoryJson.fromJson(readAsset(asset));
            Story existing = getOfflineStory(story.getId());
            if (existing == null || !StoryJson.toJson(existing).equals(StoryJson.toJson(story))) {
                saveOffline(story);
            }
        }
    }

    public void saveOffline(Story story) throws IOException {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("No se pudo crear el almacenamiento de historias");
        }
        File target = fileFor(story.getId());
        File temporary = new File(directory, story.getId() + ".tmp");
        write(temporary, StoryJson.toJson(story));
        if (target.exists() && !target.delete()) {
            throw new IOException("No se pudo reemplazar la historia guardada");
        }
        if (!temporary.renameTo(target)) {
            throw new IOException("No se pudo guardar la historia");
        }
    }

    public Story getOfflineStory(String storyId) {
        if (storyId == null || !SAFE_STORY_ID.matcher(storyId).matches()) {
            return null;
        }
        File file = fileFor(storyId);
        if (!file.exists()) {
            return null;
        }
        try {
            return StoryJson.fromJson(read(file));
        } catch (IOException | IllegalArgumentException error) {
            Log.w(TAG, "No se pudo leer la historia " + storyId, error);
            return null;
        }
    }

    public List<Story> listOffline() {
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".json"));
        List<Story> stories = new ArrayList<>();
        if (files == null) {
            return stories;
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File file : files) {
            try {
                stories.add(StoryJson.fromJson(read(file)));
            } catch (IOException | IllegalArgumentException error) {
                Log.w(TAG, "Se ignoró un archivo de historia inválido", error);
            }
        }
        stories.sort(Comparator.comparing(Story::getTitle, String.CASE_INSENSITIVE_ORDER));
        return stories;
    }

    private File fileFor(String storyId) {
        return new File(directory, storyId + ".json");
    }

    private String readAsset(String name) throws IOException {
        try (InputStream input = context.getAssets().open(name)) {
            return read(input);
        }
    }

    private static String read(File file) throws IOException {
        try (InputStream input = new FileInputStream(file)) {
            return read(input);
        }
    }

    private static String read(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }

    private static void write(File file, String content) throws IOException {
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
