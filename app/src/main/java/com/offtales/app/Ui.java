package com.offtales.app;

import android.content.Context;
import android.content.res.ColorStateList;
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
        input.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        return input;
    }

    public static Button primaryButton(Context context, String text, View.OnClickListener listener) {
        Button button = button(context, text, listener);
        button.setTextColor(context.getColor(R.color.on_primary));
        button.setBackgroundTintList(ColorStateList.valueOf(context.getColor(R.color.accent)));
        return button;
    }

    public static Button secondaryButton(Context context, String text, View.OnClickListener listener) {
        Button button = button(context, text, listener);
        button.setTextColor(context.getColor(R.color.primary));
        return button;
    }

    public static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 16);
        card.setPadding(padding, padding, padding, padding);
        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(R.color.surface));
        background.setCornerRadius(dp(context, 16));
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

    private static void setMargins(View view, int top, int bottom) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.topMargin = top;
        params.bottomMargin = bottom;
        view.setLayoutParams(params);
    }
}
