package com.golem.modmenu;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the modern dark overlay: a header (drag to move, tap to collapse), feature switches,
 * tuning sliders with live values, a reset action and a close button.
 */
public final class MenuRenderer {
    private static final int SEEK_STEPS = 1000;

    private final Context context;
    private final FeatureController controller;
    private final Ui ui;
    private final List<Slider> sliders = new ArrayList<>();
    private FrameLayout root;
    private LinearLayout panel;
    private View bubble;
    private int panelWidth;
    private boolean expanded = true;
    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;

    MenuRenderer(Context context, FeatureController controller) {
        this.context = context;
        this.controller = controller;
        this.ui = new Ui(context);
    }

    /** Gives the renderer the window it lives in so the header can drag it. */
    void bindWindow(WindowManager manager, WindowManager.LayoutParams params) {
        windowManager = manager;
        windowParams = params;
    }

    View create() {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        panelWidth = Math.min(ui.dp(300), dm.widthPixels - ui.dp(32));

        panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(14));
        panel.setMinimumWidth(panelWidth);
        panel.setBackground(ui.roundedStroke(Ui.BG, 22, Ui.STROKE, 1));
        panel.addView(buildHeader());

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, ui.dp(12), 0, 0);

        content.addView(sectionLabel("FEATURES", null));
        addToggle(content, "Head tracking", "Aims the camera at the nearest dummy",
                controller::setHeadTargeting);
        addToggle(content, "Flight mode", "Rises steadily while enabled",
                controller::setFlightMode);
        addToggle(content, "Teleport", "Jumps behind the nearest dummy",
                controller::setTeleportMode);
        addToggle(content, "ESP lines", "Lines to every practice dummy head",
                controller::setEspLines);

        content.addView(sectionLabel("TUNING", this::resetSliders));
        ConfigManager cfg = controller.getConfig();
        addSlider(content, "Target sensitivity", ConfigManager.SENSITIVITY_MIN,
                ConfigManager.SENSITIVITY_MAX, cfg.sensitivity, ConfigManager.SENSITIVITY_DEFAULT,
                "%.2f", controller::setSensitivity);
        addSlider(content, "Flight speed", ConfigManager.FLIGHT_SPEED_MIN,
                ConfigManager.FLIGHT_SPEED_MAX, cfg.flightSpeed, ConfigManager.FLIGHT_SPEED_DEFAULT,
                "%.1f", controller::setFlightSpeed);
        addSlider(content, "Shot delay (ms)", ConfigManager.SHOT_DELAY_MIN_MS,
                ConfigManager.SHOT_DELAY_MAX_MS, cfg.shotDelayMs,
                ConfigManager.SHOT_DELAY_DEFAULT_MS, "%.0f",
                v -> controller.setShotDelay(Math.round(v)));

        content.addView(buildCloseButton());

        ScrollView scroll = new MaxHeightScrollView(context, (int) (dm.heightPixels * 0.7f));
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(content);
        panel.addView(scroll);

        // The window shows either the full panel or just the round floating icon.
        root = new FrameLayout(context);
        root.addView(panel);
        bubble = buildBubble();
        bubble.setVisibility(View.GONE);
        root.addView(bubble);
        return root;
    }

    /** Collapsed state: a draggable round icon. Tap it to open the menu again. */
    private View buildBubble() {
        FrameLayout icon = ui.avatar(58);
        icon.setClickable(true);
        icon.setContentDescription("Open menu");
        icon.setOnClickListener(v -> toggleExpanded());
        icon.setOnTouchListener(new HeaderTouchListener());
        return icon;
    }

    // ---------------------------------------------------------------- header

    private View buildHeader() {
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));

        FrameLayout avatar = ui.avatar(32);
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(ui.dp(32), ui.dp(32));
        avatarLp.setMarginEnd(ui.dp(10));
        header.addView(avatar, avatarLp);

        LinearLayout titles = new LinearLayout(context);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(ui.text("GOL3M'S", 18, Ui.TEXT, ui.bold));
        TextView sub = ui.text("MOD MENU", 9, Ui.MUTED, ui.monoMedium);
        sub.setLetterSpacing(0.22f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = ui.dp(3);
        titles.addView(sub, subLp);
        header.addView(titles, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        View spacer = new View(context);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView chip = ui.text("SANDBOX", 9, Ui.ACCENT, ui.monoBold);
        chip.setLetterSpacing(0.14f);
        chip.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
        chip.setBackground(ui.roundedStroke(Ui.ACCENT_TINT, 8, Ui.ACCENT_DIM, 1));
        LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chipLp.setMarginStart(ui.dp(14));
        header.addView(chip, chipLp);

        TextView chevron = ui.text("–", 18, Ui.MUTED, ui.bold); // minimize
        LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chevLp.setMarginStart(ui.dp(10));
        header.addView(chevron, chevLp);

        header.setOnClickListener(v -> toggleExpanded());
        header.setOnTouchListener(new HeaderTouchListener());
        return header;
    }

    private View sectionLabel(String label, Runnable onReset) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(2), ui.dp(6), ui.dp(2), ui.dp(8));

        TextView name = ui.text(label, 10, Ui.MUTED, ui.monoBold);
        name.setLetterSpacing(0.2f);
        row.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (onReset != null) {
            TextView reset = ui.text("RESET", 10, Ui.ACCENT, ui.monoBold);
            reset.setLetterSpacing(0.2f);
            reset.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
            reset.setBackground(ui.ripple(ui.rounded(0x00000000, 8), 8));
            reset.setClickable(true);
            reset.setOnClickListener(v -> onReset.run());
            row.addView(reset);
        }
        return row;
    }

    // ---------------------------------------------------------------- toggles

    private void addToggle(LinearLayout parent, String title, String subtitle,
                           ToggleAction action) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(ui.text(title, 14, Ui.TEXT, ui.semibold));
        TextView sub = ui.text(subtitle, 11, Ui.MUTED, ui.regular);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = ui.dp(3);
        texts.addView(sub, subLp);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = buildSwitch();
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        swLp.setMarginStart(ui.dp(12));
        row.addView(sw, swLp);

        setRowState(row, false);
        row.setClickable(true);
        row.setOnClickListener(v -> {
            boolean enabled = !sw.isChecked();
            sw.setChecked(enabled);
            setRowState(row, enabled);
            action.apply(enabled);
        });
        parent.addView(row, rowLp(8));
    }

    private void setRowState(View row, boolean on) {
        GradientDrawable bg = on
                ? ui.roundedStroke(Ui.CARD_ACTIVE, 14, Ui.ACCENT_DIM, 1)
                : ui.roundedStroke(Ui.CARD, 14, Ui.STROKE, 1);
        row.setBackground(ui.ripple(bg, 14));
    }

    /** A pill switch with an accent-gradient track when on. The row handles the click. */
    private Switch buildSwitch() {
        Switch sw = new Switch(context);
        sw.setShowText(false);
        sw.setClickable(false);
        sw.setFocusable(false);
        // Remove any theme tint so our own colors are shown as drawn.
        sw.setThumbTintList(null);
        sw.setTrackTintList(null);

        GradientDrawable on = ui.accentGradient(13);
        on.setSize(ui.dp(46), ui.dp(26));
        GradientDrawable off = ui.rounded(Ui.TRACK_OFF, 13);
        off.setSize(ui.dp(46), ui.dp(26));
        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, on);
        track.addState(new int[]{}, off);

        GradientDrawable knob = new GradientDrawable();
        knob.setShape(GradientDrawable.OVAL);
        knob.setColor(0xFFFFFFFF);
        knob.setSize(ui.dp(20), ui.dp(20));
        Drawable thumb = new InsetDrawable(knob, ui.dp(3));

        sw.setTrackDrawable(track);
        sw.setThumbDrawable(thumb);
        return sw;
    }

    // ---------------------------------------------------------------- sliders

    private void addSlider(LinearLayout parent, String label, float min, float max, float initial,
                           float def, String format, ValueAction action) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(8));
        card.setBackground(ui.roundedStroke(Ui.CARD, 14, Ui.STROKE, 1));

        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(ui.text(label, 13, Ui.TEXT, ui.semibold),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView value = ui.text(format(format, initial), 12, Ui.ACCENT, ui.monoBold);
        value.setPadding(ui.dp(8), ui.dp(3), ui.dp(8), ui.dp(3));
        value.setBackground(ui.rounded(Ui.ACCENT_TINT, 8));
        top.addView(value);
        card.addView(top);

        SeekBar seek = new SeekBar(context);
        styleSeekBar(seek);
        seek.setMax(SEEK_STEPS);
        seek.setProgress(toProgress(min, max, initial));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int progress, boolean fromUser) {
                float v = min + (max - min) * progress / SEEK_STEPS;
                value.setText(format(format, v));
                if (fromUser) action.apply(v);
            }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(30));
        seekLp.topMargin = ui.dp(6);
        card.addView(seek, seekLp);

        sliders.add(new Slider(seek, min, max, def, action));
        parent.addView(card, rowLp(8));
    }

    /** Thin rounded track with an accent-gradient fill and a white thumb ringed in accent. */
    private void styleSeekBar(SeekBar seek) {
        GradientDrawable track = ui.rounded(Ui.TRACK_OFF, 3);
        track.setSize(-1, ui.dp(6));
        GradientDrawable fill = ui.accentGradient(3);
        fill.setSize(-1, ui.dp(6));
        LayerDrawable layers = new LayerDrawable(new Drawable[]{
                track, new ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        seek.setProgressDrawable(layers);

        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(0xFFFFFFFF);
        thumb.setStroke(ui.dp(3), Ui.ACCENT);
        thumb.setSize(ui.dp(20), ui.dp(20));
        seek.setThumb(thumb);
        seek.setPadding(ui.dp(10), 0, ui.dp(10), 0);
    }

    private void resetSliders() {
        for (Slider s : sliders) s.reset();
    }

    private static int toProgress(float min, float max, float value) {
        return Math.round((value - min) / (max - min) * SEEK_STEPS);
    }

    private static String format(String format, float value) {
        return String.format(Locale.US, format, value);
    }

    // ---------------------------------------------------------------- close + layout helpers

    private View buildCloseButton() {
        TextView close = ui.text("Close menu", 14, Ui.ACCENT, ui.semibold);
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, ui.dp(13), 0, ui.dp(13));
        close.setBackground(ui.ripple(ui.roundedStroke(0x00000000, 14, Ui.ACCENT_DIM, 1), 14));
        close.setClickable(true);
        close.setOnClickListener(v ->
                context.stopService(new Intent(context, FloatingMenuService.class)));
        LinearLayout.LayoutParams lp = rowLp(0);
        lp.topMargin = ui.dp(6);
        close.setLayoutParams(lp);
        return close;
    }

    private LinearLayout.LayoutParams rowLp(int bottomMarginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = ui.dp(bottomMarginDp);
        return lp;
    }

    private void toggleExpanded() {
        expanded = !expanded;
        panel.setVisibility(expanded ? View.VISIBLE : View.GONE);
        bubble.setVisibility(expanded ? View.GONE : View.VISIBLE);
        View shown = expanded ? panel : bubble;
        shown.setAlpha(0f);
        shown.animate().alpha(1f).setDuration(140).start();
        if (expanded) keepPanelOnScreen();
    }

    /** After opening from the small icon, make sure the wider panel is not cut off. */
    private void keepPanelOnScreen() {
        if (windowManager == null || windowParams == null || root == null) return;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        windowParams.x = Math.max(0, Math.min(windowParams.x, dm.widthPixels - panelWidth));
        try {
            windowManager.updateViewLayout(root, windowParams);
        } catch (IllegalArgumentException ignored) {
            // The view was already removed (service stopping).
        }
    }

    void dispose() { controller.dispose(); }

    private interface ToggleAction { void apply(boolean enabled); }
    private interface ValueAction { void apply(float value); }

    /** One tuning slider plus what it needs to reset itself to its default. */
    private static final class Slider {
        private final SeekBar seek;
        private final float min, max, def;
        private final ValueAction action;

        Slider(SeekBar seek, float min, float max, float def, ValueAction action) {
            this.seek = seek; this.min = min; this.max = max; this.def = def; this.action = action;
        }

        void reset() {
            seek.setProgress(toProgress(min, max, def)); // also refreshes the value chip
            action.apply(def);
        }
    }

    /** A ScrollView that never grows taller than a fixed limit (keeps small screens usable). */
    private static final class MaxHeightScrollView extends ScrollView {
        private final int maxHeight;

        MaxHeightScrollView(Context context, int maxHeight) {
            super(context);
            this.maxHeight = maxHeight;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
        }
    }

    /** Drag past the touch slop moves the window; a plain tap collapses/expands the menu. */
    private final class HeaderTouchListener implements View.OnTouchListener {
        private final int slop = ViewConfiguration.get(context).getScaledTouchSlop();
        private float downX, downY, lastX, lastY;
        private boolean dragging;

        @Override public boolean onTouch(View view, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = lastX = event.getRawX();
                    downY = lastY = event.getRawY();
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) > slop)
                        dragging = true;
                    if (dragging) moveWindowBy(event.getRawX() - lastX, event.getRawY() - lastY);
                    lastX = event.getRawX();
                    lastY = event.getRawY();
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) view.performClick();
                    return true;
                default:
                    return true;
            }
        }
    }

    private void moveWindowBy(float dx, float dy) {
        if (windowManager == null || windowParams == null || root == null) return;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int margin = ui.dp(48); // always keep part of the header on screen so it can be grabbed
        windowParams.x = Math.max(0, Math.min(dm.widthPixels - margin, windowParams.x + Math.round(dx)));
        windowParams.y = Math.max(0, Math.min(dm.heightPixels - margin, windowParams.y + Math.round(dy)));
        try {
            windowManager.updateViewLayout(root, windowParams);
        } catch (IllegalArgumentException ignored) {
            // The view was already removed (service stopping).
        }
    }
}
