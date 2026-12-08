package com.golem.modmenu;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Builds the compact crimson UI and supports dragging the overlay by its header. */
public final class MenuRenderer {
    private final Context context;
    private final FeatureController controller;
    private LinearLayout panel;
    private boolean expanded = true;
    private WindowManager.LayoutParams windowParams;

    MenuRenderer(Context context, FeatureController controller) {
        this.context = context;
        this.controller = controller;
    }

    View create() {
        panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(16, 12, 16, 16);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(8, 8, 8));
        bg.setCornerRadius(22);
        bg.setStroke(3, Color.rgb(255, 32, 32));
        panel.setBackground(bg);

        TextView header = text("GOL3M'S MOD MENU  •  ≡", 17, 0xFFFF3030, true);
        panel.addView(header);
        header.setOnClickListener(v -> toggleExpanded());
        header.setOnTouchListener(new DragTouchListener());

        addToggle("🎯  HEAD TARGETING SIMULATOR", controller::setHeadTargeting);
        addToggle("✈  FLIGHT MODE", controller::setFlightMode);
        addToggle("⌖  TELEPORT TARGET SIMULATOR", controller::setTeleportMode);
        addSeek("Target sensitivity", 50, value -> controller.setSensitivity(value / 100f));
        addSeek("Flight speed", 30, value -> controller.setFlightSpeed(value / 10f));
        addSeek("Shot delay (ms)", 500, controller::setShotDelay);
        Button close = new Button(context);
        close.setText("CLOSE MENU");
        close.setOnClickListener(v -> {
            context.stopService(new android.content.Intent(context, FloatingMenuService.class));
        });
        panel.addView(close);
        return panel;
    }

    private void addToggle(String label, ToggleAction action) {
        Button button = new Button(context);
        button.setText(label + "  OFF");
        button.setTextColor(0xFFFFFFFF);
        button.setOnClickListener(v -> {
            boolean enabled = Boolean.TRUE.equals(v.getTag()) ? false : true;
            v.setTag(enabled);
            button.setText(label + (enabled ? "  ON" : "  OFF"));
            button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    enabled ? 0xFFB71C1C : 0xFF292020));
            action.apply(enabled);
        });
        panel.addView(button);
    }

    private void addSeek(String label, int initial, ValueAction action) {
        TextView caption = text(label, 12, 0xFFFF7777, false);
        panel.addView(caption);
        SeekBar seek = new SeekBar(context);
        seek.setMax(1000);
        seek.setProgress(initial);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                if (user) action.apply(p);
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        panel.addView(seek);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(8, 10, 8, 10);
        return t;
    }

    private void toggleExpanded() {
        expanded = !expanded;
        for (int i = 1; i < panel.getChildCount(); i++)
            panel.getChildAt(i).setVisibility(expanded ? View.VISIBLE : View.GONE);
    }

    void dispose() { controller.dispose(); }

    private interface ToggleAction { void apply(boolean enabled); }
    private interface ValueAction { void apply(int value); }

    private final class DragTouchListener implements View.OnTouchListener {
        private float downX, downY;
        private int startX, startY;
        public boolean onTouch(View view, MotionEvent event) {
            if (!(context instanceof android.app.Service)) return false;
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX(); downY = event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    // Window position is updated by the owning service's WindowManager.
                    // Dragging is intentionally delegated through the view's layout params.
                    android.view.ViewGroup.LayoutParams lp = panel.getLayoutParams();
                    if (lp instanceof WindowManager.LayoutParams) {
                        WindowManager.LayoutParams p = (WindowManager.LayoutParams) lp;
                        p.x += (int)(event.getRawX() - downX);
                        p.y += (int)(event.getRawY() - downY);
                        downX = event.getRawX(); downY = event.getRawY();
                        ((WindowManager) context.getSystemService(Context.WINDOW_SERVICE))
                                .updateViewLayout(panel, p);
                    }
                    return true;
                default: return event.getAction() == MotionEvent.ACTION_UP;
            }
        }
    }
}
