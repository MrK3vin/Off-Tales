package com.offtales.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CreateStoryActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private EditText genreInput;
    private EditText themeInput;
    private EditText toneInput;
    private Button generateButton;
    private Button copyErrorButton;
    private TextView status;
    private LinearLayout preview;
    private Story generatedStory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout content = Ui.column(this);
        content.addView(Ui.backButton(this, view -> goToLibrary()));
        content.addView(Ui.title(this, "Nueva historia"));
        content.addView(Ui.subtitle(
                this,
                "Describe la idea. La IA creará todos los nodos, decisiones y finales antes de descargarla."
        ));
        content.addView(Ui.status(this,
                "Sin cuenta: OVHcloud y AI Horde. Si fallan, se usará Mistral solo si ya está configurada."));

        content.addView(Ui.status(this, "Género"));
        genreInput = Ui.input(this, "Ej. fantasía", "Fantasía maritima");
        content.addView(genreInput);
        content.addView(Ui.status(this, "Tema"));
        themeInput = Ui.input(this, "Ej. un faro abandonado", "Un faro abandonado durante la última tormenta del año");
        content.addView(themeInput);
        content.addView(Ui.status(this, "Tono"));
        toneInput = Ui.input(this, "Ej. misterioso", "Misterioso y esperanzador");
        content.addView(toneInput);

        generateButton = Ui.primaryButton(this, "Generar historia", view -> generate());
        content.addView(generateButton);
        status = Ui.status(
                this,
                "La generación usa internet. Al descargar, toda la historia queda disponible sin conexión."
        );
        content.addView(status);
        copyErrorButton = Ui.secondaryButton(this, "Copiar error", view -> copyError());
        copyErrorButton.setVisibility(View.GONE);
        content.addView(copyErrorButton);
        preview = Ui.card(this);
        preview.setVisibility(View.GONE);
        content.addView(preview);
        setContentView(Ui.scroll(this, content));
    }

    private void goToLibrary() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
        super.onDestroy();
    }

    private void generate() {
        copyErrorButton.setVisibility(View.GONE);
        String genre = text(genreInput);
        String theme = text(themeInput);
        String tone = text(toneInput);
        if (genre.isEmpty() || theme.isEmpty() || tone.isEmpty()) {
            status.setText(getString(R.string.status_complete_fields));
            copyErrorButton.setVisibility(View.VISIBLE);
            return;
        }

        generateButton.setEnabled(false);
        status.setText(getString(R.string.status_generating));
        executor.execute(() -> {
            try {
                Story story = new AiStoryGenerator(BuildConfig.MISTRAL_API_KEY)
                        .generate(genre, theme, tone);
                mainHandler.post(() -> showPreview(story));
            } catch (Exception error) {
                mainHandler.post(() -> showError(error));
            }
        });
    }

    private void showPreview(Story story) {
        if (isDestroyed()) {
            return;
        }
        generatedStory = story;
        generateButton.setEnabled(true);
        copyErrorButton.setVisibility(View.GONE);
        status.setText(getString(R.string.status_ready));
        preview.removeAllViews();
        preview.setVisibility(View.VISIBLE);
        preview.addView(Ui.sectionTitle(this, story.getTitle()));
        preview.addView(Ui.body(this, story.getSummary()));
        preview.addView(Ui.status(
                this,
                story.getNodes().size() + " nodos · " + story.getEndingCount()
                        + " finales · decisiones predefinidas"
        ));
        preview.addView(Ui.primaryButton(this, "Descargar para jugar sin conexión", view -> downloadAndPlay()));
    }

    private void showError(Exception error) {
        if (isDestroyed()) {
            return;
        }
        generateButton.setEnabled(true);
        String message = error.getMessage();
        status.setText(getString(
                R.string.status_generation_error,
                message == null ? getString(R.string.retry) : message
        ));
        copyErrorButton.setVisibility(View.VISIBLE);
    }

    private void copyError() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard == null) {
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(
                "Error de Off-Tales",
                status.getText().toString()
        ));
        Toast.makeText(this, "Error copiado", Toast.LENGTH_SHORT).show();
    }

    private void downloadAndPlay() {
        if (generatedStory == null) {
            return;
        }
        try {
            new StoryRepository(this).saveOffline(generatedStory);
            Toast.makeText(this, "Historia descargada para jugar sin conexión", Toast.LENGTH_SHORT).show();
            startActivity(ReaderActivity.intent(this, generatedStory.getId()));
        } catch (IOException error) {
            status.setText(getString(R.string.status_download_error, error.getMessage()));
            copyErrorButton.setVisibility(View.VISIBLE);
        }
    }

    private static String text(EditText input) {
        return input.getText().toString().trim();
    }
}
