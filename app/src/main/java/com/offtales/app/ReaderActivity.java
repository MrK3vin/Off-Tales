package com.offtales.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class ReaderActivity extends Activity {
    private static final String EXTRA_STORY_ID = "com.offtales.app.extra.STORY_ID";
    private static final String STATE_NODE = "currentNode";
    private static final String STATE_MESSAGES = "messages";

    private final List<ChatMessage> messages = new ArrayList<>();
    private Story story;
    private StoryPlayer player;
    private LinearLayout messagesContainer;
    private LinearLayout choicesContainer;
    private ScrollView chatScroll;

    public static Intent intent(Context context, String storyId) {
        return new Intent(context, ReaderActivity.class).putExtra(EXTRA_STORY_ID, storyId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String storyId = getIntent().getStringExtra(EXTRA_STORY_ID);
        story = new StoryRepository(this).getOfflineStory(storyId);
        if (story == null) {
            showUnavailableStory();
            return;
        }

        player = new StoryPlayer(story);
        buildChatLayout();
        if (savedInstanceState != null) {
            try {
                player.restore(savedInstanceState.getString(STATE_NODE));
                restoreMessages(savedInstanceState.getString(STATE_MESSAGES));
            } catch (IllegalArgumentException | NullPointerException error) {
                player = new StoryPlayer(story);
                messages.clear();
                messagesContainer.removeAllViews();
            }
        }
        if (messages.isEmpty()) {
            appendMessage(new ChatMessage(false, player.getCurrentNode().getText()));
        }
        renderChoices();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (player != null) {
            outState.putString(STATE_NODE, player.getCurrentNodeId());
            outState.putString(STATE_MESSAGES, messagesToJson());
        }
    }

    private void showUnavailableStory() {
        LinearLayout content = Ui.column(this);
        content.addView(Ui.title(this, "Historia no disponible"));
        content.addView(Ui.body(
                this,
                "Descarga la historia desde la pantalla de creación antes de abrir el chat sin conexión."
        ));
        setContentView(Ui.scroll(this, content));
    }

    private void buildChatLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.background));

        LinearLayout header = Ui.column(this);
        header.setBackgroundColor(getColor(R.color.surface));
        header.addView(Ui.title(this, story.getTitle()));
        header.addView(Ui.status(this, "Conversación sin conexión · el historial se conserva"));
        root.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout chatContent = Ui.column(this);
        int padding = Ui.dp(this, 12);
        chatContent.setPadding(padding, padding, padding, padding);
        messagesContainer = Ui.column(this);
        messagesContainer.setPadding(0, 0, 0, 0);
        choicesContainer = Ui.card(this);
        chatContent.addView(messagesContainer);
        chatContent.addView(choicesContainer);

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chatScroll.setBackgroundColor(getColor(R.color.background));
        chatScroll.addView(chatContent, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));
        root.addView(chatScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
        ));
        setContentView(root);
    }

    private void appendMessage(ChatMessage message) {
        messages.add(message);
        messagesContainer.addView(Ui.chatBubble(this, message.text, message.fromUser));
        scrollToBottom();
    }

    private void selectChoice(Choice choice) {
        player.choose(choice.getId());
        appendMessage(new ChatMessage(true, choice.getLabel()));
        appendMessage(new ChatMessage(false, player.getCurrentNode().getText()));
        renderChoices();
    }

    private void renderChoices() {
        choicesContainer.removeAllViews();
        StoryNode node = player.getCurrentNode();
        if (node.isEnding()) {
            choicesContainer.addView(Ui.sectionTitle(this, "Final alcanzado"));
            choicesContainer.addView(Ui.status(
                    this,
                    "El chat conserva todo el recorrido de la historia."
            ));
        } else {
            choicesContainer.addView(Ui.sectionTitle(this, "¿Qué quieres hacer?"));
            for (Choice choice : node.getChoices()) {
                choicesContainer.addView(Ui.secondaryButton(this, choice.getLabel(), view ->
                        selectChoice(choice)
                ));
            }
        }
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (chatScroll != null) {
            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    private String messagesToJson() {
        try {
            JSONArray array = new JSONArray();
            for (ChatMessage message : messages) {
                array.put(new JSONObject()
                        .put("fromUser", message.fromUser)
                        .put("text", message.text));
            }
            return array.toString();
        } catch (JSONException error) {
            return "[]";
        }
    }

    private void restoreMessages(String json) {
        messages.clear();
        if (json == null) {
            return;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                messages.add(new ChatMessage(
                        object.getBoolean("fromUser"),
                        object.getString("text")
                ));
            }
            messagesContainer.removeAllViews();
            for (ChatMessage message : messages) {
                messagesContainer.addView(Ui.chatBubble(this, message.text, message.fromUser));
            }
        } catch (JSONException error) {
            throw new IllegalArgumentException("No se pudo restaurar el chat", error);
        }
    }

    private static final class ChatMessage {
        private final boolean fromUser;
        private final String text;

        private ChatMessage(boolean fromUser, String text) {
            this.fromUser = fromUser;
            this.text = text;
        }
    }
}
