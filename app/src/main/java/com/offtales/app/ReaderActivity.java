package com.offtales.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
    private static final String CHAT_PREFERENCES = "chat_sessions";
    private static final String READER_PREFERENCES = "reader_preferences";
    private static final String KEY_TEXT_SIZE = "message_text_size";

    private final List<ChatMessage> messages = new ArrayList<>();
    private Story story;
    private StoryPlayer player;
    private LinearLayout messagesContainer;
    private LinearLayout choicesContainer;
    private ScrollView chatScroll;
    private SharedPreferences chatPreferences;
    private SharedPreferences readerPreferences;
    private float messageTextSize = 16;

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

        chatPreferences = getSharedPreferences(CHAT_PREFERENCES, MODE_PRIVATE);
        readerPreferences = getSharedPreferences(READER_PREFERENCES, MODE_PRIVATE);
        messageTextSize = clampTextSize(readerPreferences.getFloat(KEY_TEXT_SIZE, 16));
        player = new StoryPlayer(story);
        buildChatLayout();

        String savedNode = null;
        String savedMessages = null;
        if (savedInstanceState != null) {
            savedNode = savedInstanceState.getString(STATE_NODE);
            savedMessages = savedInstanceState.getString(STATE_MESSAGES);
        } else {
            savedNode = chatPreferences.getString(storyKey("node"), null);
            savedMessages = chatPreferences.getString(storyKey("messages"), null);
        }
        if (savedNode != null || savedMessages != null) {
            try {
                player.restore(savedNode);
                restoreMessages(savedMessages);
            } catch (IllegalArgumentException | NullPointerException error) {
                resetChat();
            }
        }
        if (messages.isEmpty()) {
            appendMessage(new ChatMessage(false, player.getCurrentNode().getText()));
        }
        renderChoices();
        saveSession();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (player != null) {
            outState.putString(STATE_NODE, player.getCurrentNodeId());
            outState.putString(STATE_MESSAGES, messagesToJson());
            saveSession();
        }
        super.onSaveInstanceState(outState);
    }

    private void showUnavailableStory() {
        LinearLayout content = Ui.column(this);
        content.addView(Ui.title(this, "Historia no disponible"));
        content.addView(Ui.body(
                this,
                "Descarga la historia desde la pantalla de creación antes de abrir el chat sin conexión."
        ));
        content.addView(Ui.primaryButton(this, "Volver a la biblioteca", view -> goToLibrary()));
        setContentView(Ui.scroll(this, content));
    }

    private void goToLibrary() {
        saveSession();
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void buildChatLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.background));

        LinearLayout header = Ui.column(this);
        header.setBackgroundColor(getColor(R.color.surface));
        header.addView(Ui.backButton(this, view -> goToLibrary()));
        header.addView(Ui.title(this, story.getTitle()));
        header.addView(Ui.status(this, "Conversación sin conexión · el historial se conserva"));
        header.addView(Ui.textSizeControls(
                this,
                view -> changeTextSize(-2),
                view -> changeTextSize(2)
        ));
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
        messagesContainer.addView(Ui.chatBubble(
                this,
                message.text,
                message.fromUser,
                messageTextSize
        ));
        scrollToBottom();
    }

    private void selectChoice(Choice choice) {
        player.choose(choice.getId());
        appendMessage(new ChatMessage(true, choice.getLabel()));
        appendMessage(new ChatMessage(false, player.getCurrentNode().getText()));
        renderChoices();
        saveSession();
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
            choicesContainer.addView(Ui.primaryButton(this, "Reiniciar historia", view -> restartStory()));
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

    private void restartStory() {
        if (!player.getCurrentNode().isEnding()) {
            return;
        }
        player.restart();
        appendMessage(new ChatMessage(false, player.getCurrentNode().getText()));
        renderChoices();
        saveSession();
    }

    private void renderMessages() {
        messagesContainer.removeAllViews();
        for (ChatMessage message : messages) {
            messagesContainer.addView(Ui.chatBubble(
                    this,
                    message.text,
                    message.fromUser,
                    messageTextSize
            ));
        }
    }

    private void changeTextSize(float delta) {
        messageTextSize = clampTextSize(messageTextSize + delta);
        readerPreferences.edit().putFloat(KEY_TEXT_SIZE, messageTextSize).apply();
        renderMessages();
        scrollToBottom();
    }

    private void saveSession() {
        if (player == null || chatPreferences == null) {
            return;
        }
        chatPreferences.edit()
                .putString(storyKey("node"), player.getCurrentNodeId())
                .putString(storyKey("messages"), messagesToJson())
                .apply();
    }

    private void resetChat() {
        player = new StoryPlayer(story);
        messages.clear();
        messagesContainer.removeAllViews();
        if (chatPreferences != null) {
            chatPreferences.edit()
                    .remove(storyKey("node"))
                    .remove(storyKey("messages"))
                    .apply();
        }
    }

    private String storyKey(String suffix) {
        return story.getId() + "." + suffix;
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
            renderMessages();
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
            renderMessages();
        } catch (JSONException error) {
            throw new IllegalArgumentException("No se pudo restaurar el chat", error);
        }
    }

    private static float clampTextSize(float size) {
        return Math.max(14, Math.min(24, size));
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
