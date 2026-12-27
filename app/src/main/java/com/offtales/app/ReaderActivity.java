package com.offtales.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import java.util.ArrayList;

public final class ReaderActivity extends Activity {
    private static final String EXTRA_STORY_ID = "com.offtales.app.extra.STORY_ID";
    private static final String STATE_NODE = "currentNode";
    private static final String STATE_HISTORY = "history";

    private Story story;
    private StoryPlayer player;
    private LinearLayout content;

    public static Intent intent(Context context, String storyId) {
        return new Intent(context, ReaderActivity.class).putExtra(EXTRA_STORY_ID, storyId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        content = Ui.column(this);
        setContentView(Ui.scroll(this, content));

        String storyId = getIntent().getStringExtra(EXTRA_STORY_ID);
        story = new StoryRepository(this).getOfflineStory(storyId);
        if (story == null) {
            content.addView(Ui.title(this, "Historia no disponible"));
            content.addView(Ui.body(
                    this,
                    "Descarga la historia desde la pantalla de creación antes de abrir el lector offline."
            ));
            return;
        }

        player = new StoryPlayer(story);
        if (savedInstanceState != null) {
            try {
                player.restore(
                        savedInstanceState.getString(STATE_NODE),
                        savedInstanceState.getStringArrayList(STATE_HISTORY)
                );
            } catch (IllegalArgumentException | NullPointerException error) {
                player.restart();
            }
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (player != null) {
            outState.putString(STATE_NODE, player.getCurrentNodeId());
            outState.putStringArrayList(STATE_HISTORY, new ArrayList<>(player.getHistory()));
        }
    }

    private void render() {
        content.removeAllViews();
        StoryNode node = player.getCurrentNode();
        content.addView(Ui.title(this, story.getTitle()));
        content.addView(Ui.subtitle(
                this,
                "Offline · " + (node.isEnding() ? "Final alcanzado" : "Toma una decisión")
        ));
        content.addView(Ui.body(this, node.getText()));

        if (node.isEnding()) {
            content.addView(Ui.sectionTitle(this, "Has llegado a un final"));
        } else {
            for (Choice choice : node.getChoices()) {
                content.addView(Ui.secondaryButton(this, choice.getLabel(), view -> {
                    player.choose(choice.getId());
                    render();
                }));
            }
        }

        Button back = Ui.secondaryButton(this, "Volver a la decisión anterior", view -> {
            player.goBack();
            render();
        });
        back.setEnabled(player.canGoBack());
        content.addView(back);
        content.addView(Ui.secondaryButton(this, "Reiniciar historia", view -> {
            player.restart();
            render();
        }));
    }
}
