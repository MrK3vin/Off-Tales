package com.offtales.app;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class Ui {
    private Ui() {
    }

    public static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 20);
        layout.setPadding(padding, padding, padding, padding);
        return layout;
    }

    public static TextView title(Context context, String text) {
        TextView view = textView(context, text, 30, context.getColor(R.color.text));
        view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        setMargins(view, 0, dp(context, 8));
        return view;
    }

    public static TextView sectionTitle(Context context, String text) {
        TextView view = textView(context, text, 22, context.getColor(R.color.text));
        view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        setMargins(view, dp(context, 12), dp(context, 8));
        return view;
    }

    public static TextView subtitle(Context context, String text) {
        TextView view = textView(context, text, 16, context.getColor(R.color.muted));
        setMargins(view, 0, dp(context, 20));
        return view;
    }

    public static TextView body(Context context, String text) {
        TextView view = textView(context, text, 17, context.getColor(R.color.text));
        view.setLineSpacing(dp(context, 4), 1.0f);
        setMargins(view, 0, dp(context, 18));
        return view;
    }

    public static TextView status(Context context, String text) {
        TextView view = textView(context, text, 14, context.getColor(R.color.muted));
        setMargins(view, dp(context, 8), dp(context, 12));
        return view;
    }

    public static EditText input(Context context, String hint, String value) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setHintTextColor(context.getColor(R.color.muted));
        input.setText(value);
        input.setSelection(value.length());
        input.setTextSize(16);
        input.setTextColor(context.getColor(R.color.text));
        int padding = dp(context, 12);
        input.setPadding(padding, padding, padding, padding);
        input.setMinLines(1);
        input.setMaxLines(3);
        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(R.color.surface));
        background.setCornerRadius(dp(context, 12));
        background.setStroke(dp(context, 1), context.getColor(R.color.border));
        input.setBackground(background);
        input.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        return input;
    }

    public static Button primaryButton(Context context, String text, View.OnClickListener listener) {
        Button button = button(context, text, listener);
        button.setTextColor(context.getColor(R.color.on_primary));
        button.setTypeface(button.getTypeface(), android.graphics.Typeface.BOLD);
        styleButton(button, context.getColor(R.color.accent), 0);
        return button;
    }

    public static Button secondaryButton(Context context, String text, View.OnClickListener listener) {
        Button button = button(context, text, listener);
        button.setTextColor(context.getColor(R.color.primary));
        styleButton(button, context.getColor(R.color.surface), context.getColor(R.color.border));
        return button;
    }

    public static Button backButton(Context context, View.OnClickListener listener) {
        Button button = secondaryButton(context, "Volver a la biblioteca", listener);
        setCompactButtonParams(button);
        return button;
    }

    public static LinearLayout chatBubble(Context context, String text, boolean fromUser) {
        return chatBubble(context, text, fromUser, 16);
    }

    public static LinearLayout chatBubble(Context context, String text, boolean fromUser, float textSize) {
        LinearLayout bubble = new LinearLayout(context);
        bubble.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 14);
        bubble.setPadding(padding, padding, padding, padding);

        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(fromUser ? R.color.primary : R.color.surface));
        background.setCornerRadius(dp(context, 18));
        if (!fromUser) {
            background.setStroke(dp(context, 1), context.getColor(R.color.border));
        }
        bubble.setBackground(background);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        if (fromUser) {
            params.leftMargin = dp(context, 48);
        } else {
            params.rightMargin = dp(context, 48);
        }
        params.bottomMargin = dp(context, 10);
        bubble.setLayoutParams(params);

        int labelColor = context.getColor(fromUser ? R.color.on_primary : R.color.muted);
        TextView label = textView(
                context,
                fromUser ? "Tú" : "Off-Tales",
                Math.max(12, textSize - 4),
                labelColor
        );
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        bubble.addView(label);
        TextView body = textView(
                context,
                text,
                textSize,
                context.getColor(fromUser ? R.color.on_primary : R.color.text)
        );
        body.setLineSpacing(dp(context, 3), 1.0f);
        bubble.addView(body);
        return bubble;
    }

    public static LinearLayout textSizeControls(
            Context context,
            View.OnClickListener decrease,
            View.OnClickListener increase
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView label = textView(context, "Tamaño del texto", 14, context.getColor(R.color.muted));
        LinearLayout.LayoutParams labelParams = (LinearLayout.LayoutParams) label.getLayoutParams();
        labelParams.width = 0;
        labelParams.weight = 1;
        label.setLayoutParams(labelParams);
        row.addView(label);

        Button decreaseButton = secondaryButton(context, "A−", decrease);
        setCompactButtonParams(decreaseButton);
        row.addView(decreaseButton);
        Button increaseButton = secondaryButton(context, "A+", increase);
        setCompactButtonParams(increaseButton);
        row.addView(increaseButton);
        return row;
    }

    public static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 16);
        card.setPadding(padding, padding, padding, padding);
        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(R.color.surface));
        background.setCornerRadius(dp(context, 16));
        background.setStroke(dp(context, 1), context.getColor(R.color.border));
        card.setBackground(background);
        card.setElevation(dp(context, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(context, 12);
        card.setLayoutParams(params);
        return card;
    }

    public static ScrollView scroll(Context context, LinearLayout content) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(context.getColor(R.color.background));
        scroll.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));
        return scroll;
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static TextView textView(Context context, String text, float size, int color) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        return view;
    }

    private static Button button(Context context, String text, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(context, 6);
        params.bottomMargin = dp(context, 6);
        button.setLayoutParams(params);
        return button;
    }

    private static void styleButton(Button button, int color, int strokeColor) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(button.getContext(), 12));
        if (strokeColor != 0) {
            background.setStroke(dp(button.getContext(), 1), strokeColor);
        }
        button.setBackgroundTintList(null);
        button.setBackground(background);
        int horizontalPadding = dp(button.getContext(), 14);
        button.setPadding(
                horizontalPadding,
                dp(button.getContext(), 10),
                horizontalPadding,
                dp(button.getContext(), 10)
        );
    }

    private static void setCompactButtonParams(Button button) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
        params.width = LinearLayout.LayoutParams.WRAP_CONTENT;
        params.leftMargin = dp(button.getContext(), 6);
        button.setLayoutParams(params);
    }

    private static void setMargins(View view, int top, int bottom) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.topMargin = top;
        params.bottomMargin = bottom;
        view.setLayoutParams(params);
    }
}
