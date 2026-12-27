package com.offtales.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String TAG = "MainActivity";

    private final List<Story> stories = new ArrayList<>();
    private StoryRepository repository;
    private LinearLayout library;
    private EditText searchInput;
    private Button sortButton;
    private boolean sortAscending = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new StoryRepository(this);
        try {
            repository.ensureBundledStories();
        } catch (IOException | IllegalArgumentException error) {
            Log.e(TAG, "No se pudieron preparar las historias incluidas", error);
            Toast.makeText(this, "No se pudieron preparar las historias incluidas", Toast.LENGTH_LONG).show();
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
        content.addView(Ui.status(this, "Buscar por título, género o tema"));
        searchInput = Ui.input(this, "Buscar historias", "");
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                renderStories();
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
        content.addView(searchInput);
        sortButton = Ui.secondaryButton(this, "Ordenar: título A-Z", view -> {
            sortAscending = !sortAscending;
            updateSortButton();
            renderStories();
        });
        content.addView(sortButton);
        library = Ui.column(this);
        library.setPadding(0, 0, 0, 0);
        content.addView(library);
        setContentView(Ui.scroll(this, content));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (library != null) {
            stories.clear();
            stories.addAll(repository.listOffline());
            renderStories();
        }
    }

    private void renderStories() {
        if (library == null) {
            return;
        }
        library.removeAllViews();
        String query = searchInput == null
                ? ""
                : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Story> filtered = new ArrayList<>();
        for (Story story : stories) {
            if (query.isEmpty()
                    || story.getTitle().toLowerCase(Locale.ROOT).contains(query)
                    || story.getGenre().toLowerCase(Locale.ROOT).contains(query)
                    || story.getTheme().toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(story);
            }
        }
        filtered.sort((first, second) -> {
            int comparison = String.CASE_INSENSITIVE_ORDER.compare(first.getTitle(), second.getTitle());
            return sortAscending ? comparison : -comparison;
        });

        if (filtered.isEmpty()) {
            library.addView(Ui.body(
                    this,
                    stories.isEmpty()
                            ? "Aún no hay historias descargadas."
                            : "No hay historias que coincidan con la búsqueda."
            ));
            return;
        }
        for (Story story : filtered) {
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

    private void updateSortButton() {
        if (sortButton != null) {
            sortButton.setText(sortAscending ? "Ordenar: título A-Z" : "Ordenar: título Z-A");
        }
    }
}
