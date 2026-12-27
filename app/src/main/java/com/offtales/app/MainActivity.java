package com.offtales.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String TAG = "MainActivity";

    private StoryRepository repository;
    private LinearLayout library;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new StoryRepository(this);
        try {
            repository.ensureSampleStory();
        } catch (IOException error) {
            Log.e(TAG, "No se pudo preparar la historia de ejemplo", error);
            Toast.makeText(this, "No se pudo preparar la historia de ejemplo", Toast.LENGTH_LONG).show();
        }

        LinearLayout content = Ui.column(this);
        content.addView(Ui.title(this, "Off-Tales"));
        content.addView(Ui.subtitle(
                this,
                "Historias interactivas generadas con IA y listas para jugar sin conexión."
        ));
        content.addView(Ui.primaryButton(
                this,
                "Crear una historia con IA",
                view -> startActivity(new Intent(this, CreateStoryActivity.class))
        ));
        content.addView(Ui.sectionTitle(this, "Tus historias sin conexión"));
        library = Ui.column(this);
        library.setPadding(0, 0, 0, 0);
        content.addView(library);
        setContentView(Ui.scroll(this, content));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (library != null) {
            showStories();
        }
    }

    private void showStories() {
        library.removeAllViews();
        List<Story> stories = repository.listOffline();
        if (stories.isEmpty()) {
            library.addView(Ui.body(this, "Aún no hay historias descargadas."));
            return;
        }
        for (Story story : stories) {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.sectionTitle(this, story.getTitle()));
            card.addView(Ui.status(
                    this,
                    story.getGenre() + " · " + story.getNodes().size() + " nodos · "
                            + story.getEndingCount() + " finales"
            ));
            card.addView(Ui.secondaryButton(this, "Jugar sin conexión", view ->
                    startActivity(ReaderActivity.intent(this, story.getId()))
            ));
            library.addView(card);
        }
    }
}
