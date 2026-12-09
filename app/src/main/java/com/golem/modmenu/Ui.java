package com.golem.modmenu;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Shared design tokens (colors, fonts) and small drawable/text helpers for the whole app. */
final class Ui {
    static final int BG = 0xF2111318;
    static final int CARD = 0xFF1A1D24;
    static final int CARD_ACTIVE = 0xFF241B22;
    static final int STROKE = 0x1FFFFFFF;
    static final int ACCENT = 0xFFFF3B4E;
    static final int ACCENT_2 = 0xFFFF7A59;
    static final int ACCENT_DIM = 0x66FF3B4E;
    static final int ACCENT_TINT = 0x22FF3B4E;
    static final int TEXT = 0xFFF2F4F8;
    static final int MUTED = 0xFF8B93A1;
    static final int TRACK_OFF = 0xFF2B303B;

    final Typeface regular, semibold, bold, monoMedium, monoBold;
    private final Context context;
    private final float density;

    Ui(Context context) {
        this.context = context;
        this.density = context.getResources().getDisplayMetrics().density;
        regular = font(R.font.inter_regular, Typeface.DEFAULT);
        semibold = font(R.font.inter_semibold, Typeface.DEFAULT_BOLD);
        bold = font(R.font.inter_bold, Typeface.DEFAULT_BOLD);
        monoMedium = font(R.font.jetbrains_mono_medium, Typeface.MONOSPACE);
        monoBold = font(R.font.jetbrains_mono_bold, Typeface.MONOSPACE);
    }

    /** Loads a bundled font, falling back to a system font if it cannot be loaded. */
    private Typeface font(int resId, Typeface fallback) {
        try {
            Typeface t = context.getResources().getFont(resId);
            return t != null ? t : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    int dp(float value) { return Math.round(value * density); }

    GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    GradientDrawable roundedStroke(int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable d = rounded(fill, radiusDp);
        d.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return d;
    }

    GradientDrawable accentGradient(float radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{ACCENT, ACCENT_2});
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    /** Wraps a background so it shows a soft press ripple clipped to the same rounded shape. */
    Drawable ripple(Drawable content, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content,
                rounded(0xFFFFFFFF, radiusDp));
    }

    TextView text(String value, float sp, int color, Typeface face) {
        TextView t = new TextView(context);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(face);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** The round profile picture with a thin accent-gradient ring. Sized sizeDp x sizeDp. */
    FrameLayout avatar(float sizeDp) {
        int size = dp(sizeDp);
        int border = Math.max(dp(2), Math.round(size * 0.05f));

        FrameLayout ring = new FrameLayout(context);
        GradientDrawable ringBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{ACCENT, ACCENT_2});
        ringBg.setShape(GradientDrawable.OVAL);
        ring.setBackground(ringBg);
        ring.setLayoutParams(new ViewGroup.LayoutParams(size, size));

        ImageView image = new ImageView(context);
        image.setImageResource(R.drawable.avatar);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription("Profile picture");
        image.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        image.setClipToOutline(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                size - 2 * border, size - 2 * border, Gravity.CENTER);
        ring.addView(image, lp);
        return ring;
    }
}
