package com.golem.modmenu;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;

/**
 * Entry point. Flow: login -> allow "display over other apps" -> menu starts and the app goes to
 * the background. The menu keeps running until it is closed (Close menu / notification Stop) or
 * this app's window is closed from the recent-apps screen.
 */
public final class MainActivity extends Activity {
    private enum Screen { LOGIN, SETUP, RUNNING }

    private static final int REQUEST_NOTIFICATIONS = 4103;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ui ui;
    private Screen screen = Screen.LOGIN;
    private boolean authenticated;
    private boolean awaitingPermission;
    private boolean checking;
    private LoginGuard guard;
    private Runnable lockTick;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        guard = new LoginGuard(this);
        showLogin();
    }

    // ---------------------------------------------------------------- screens

    private void showLogin() {
        screen = Screen.LOGIN;
        authenticated = false;
        // Block screenshots, screen recording and the recent-apps thumbnail while typing a password.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col = newColumn();
        col.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        col.addView(ui.avatar(104));
        addTitle(col, "GOL3M'S", "MOD MENU  ·  SANDBOX", 22);

        TextView userLabel = fieldLabel("USERNAME");
        col.addView(userLabel, leftAligned(topMargin(wrap(), 32)));
        EditText user = field("Username", false);
        col.addView(fieldBox(user, null), topMargin(match(), 8));

        col.addView(fieldLabel("PASSWORD"), leftAligned(topMargin(wrap(), 18)));
        EditText pass = field("Password", true);
        TextView toggle = ui.text("SHOW", 10, Ui.MUTED, ui.monoBold);
        toggle.setLetterSpacing(0.15f);
        toggle.setPadding(ui.dp(12), ui.dp(10), ui.dp(4), ui.dp(10));
        toggle.setClickable(true);
        toggle.setFilterTouchesWhenObscured(true);
        toggle.setOnClickListener(v -> {
            // Compare the whole "variation" field: VISIBLE_PASSWORD also contains the PASSWORD bit.
            boolean hidden = (pass.getInputType() & InputType.TYPE_MASK_VARIATION)
                    == InputType.TYPE_TEXT_VARIATION_PASSWORD;
            pass.setInputType(InputType.TYPE_CLASS_TEXT | (hidden
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            pass.setTypeface(ui.regular); // setInputType resets the font
            pass.setSelection(pass.getText().length());
            toggle.setText(hidden ? "HIDE" : "SHOW");
        });
        col.addView(fieldBox(pass, toggle), topMargin(match(), 8));

        TextView error = ui.text("", 12, Ui.ACCENT, ui.regular);
        error.setGravity(Gravity.CENTER);
        col.addView(error, topMargin(match(), 14));

        TextView login = primaryButton("Log in");
        login.setFilterTouchesWhenObscured(true); // ignore taps while another window covers us
        col.addView(login, topMargin(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)), 18));

        Runnable submit = () -> attemptLogin(user, pass, error, login);
        login.setOnClickListener(v -> submit.run());
        pass.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit.run(); return true; }
            return false;
        });
        setContentView(wrapScreen(col));
        if (guard.remainingLockMs() > 0) startLockCountdown(error, login);
    }

    private void showSetup() {
        screen = Screen.SETUP;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col = newColumn();
        col.addView(ui.avatar(88));
        addTitle(col, "One more step", "PERMISSION", 24);

        LinearLayout card = card();
        card.addView(infoRow("Allow “Display over other apps” so the menu can float on screen"));
        card.addView(infoRow("You can turn it off any time in Android settings"));
        col.addView(card, topMargin(match(), 28));

        TextView open = primaryButton("Open settings");
        open.setOnClickListener(v -> enableOverlay());
        col.addView(open, topMargin(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)), 22));
        setContentView(wrapScreen(col));
    }

    private void showRunning() {
        screen = Screen.RUNNING;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout col = newColumn();
        col.addView(ui.avatar(88));
        addTitle(col, "Menu is running", "FLOATING OVERLAY ACTIVE", 24);

        LinearLayout card = card();
        card.addView(infoRow("Tap the round icon on screen to open or minimize the menu"));
        card.addView(infoRow("Drag the icon or the header to move it"));
        card.addView(infoRow("Closing this app from recent apps also closes the menu"));
        col.addView(card, topMargin(match(), 28));

        TextView stop = primaryButton("Stop menu and exit");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingMenuService.class));
            finishAndRemoveTask();
        });
        col.addView(stop, topMargin(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)), 22));
        setContentView(wrapScreen(col));
    }

    // ---------------------------------------------------------------- login logic

    private void attemptLogin(EditText user, EditText pass, TextView error, TextView button) {
        if (checking) return;
        if (guard.remainingLockMs() > 0) { startLockCountdown(error, button); return; }

        String username = user.getText().toString();
        char[] password = new char[pass.length()];
        pass.getText().getChars(0, password.length, password, 0);
        pass.setText("");
        hideKeyboard(pass);

        // Counted and saved BEFORE checking, so killing the app mid-check cannot undo it.
        guard.beginAttempt();
        checking = true;
        button.setEnabled(false);
        button.setAlpha(0.6f);
        button.setText("Checking…");
        error.setText("");
        // The check is deliberately slow (password hashing), so keep it off the UI thread.
        new Thread(() -> {
            boolean ok = Auth.check(username, password);
            Arrays.fill(password, '\0');
            runOnUiThread(() -> onLoginResult(ok, error, button));
        }).start();
    }

    private void onLoginResult(boolean ok, TextView error, TextView button) {
        checking = false;
        if (isFinishing() || isDestroyed()) return;
        button.setText("Log in");
        if (ok) {
            guard.recordSuccess();
            authenticated = true;
            continueAfterLogin();
            return;
        }
        if (guard.remainingLockMs() > 0) {
            startLockCountdown(error, button);
            return;
        }
        button.setEnabled(true);
        button.setAlpha(1f);
        error.setText("Wrong username or password. " + guard.triesLeft()
                + " tries left before a lock.");
    }

    private void startLockCountdown(TextView error, TextView button) {
        button.setEnabled(false);
        button.setAlpha(0.45f);
        if (lockTick != null) handler.removeCallbacks(lockTick);
        lockTick = new Runnable() {
            @Override public void run() {
                long left = guard.remainingLockMs();
                if (left <= 0) {
                    error.setText("");
                    button.setEnabled(true);
                    button.setAlpha(1f);
                    return;
                }
                error.setText("Too many attempts. Try again in " + formatWait(left) + ".");
                handler.postDelayed(this, 500);
            }
        };
        lockTick.run();
    }

    private static String formatWait(long ms) {
        long seconds = (ms + 999) / 1000;
        return seconds >= 60 ? (seconds / 60) + " min " + (seconds % 60) + " s" : seconds + " s";
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    // ---------------------------------------------------------------- permission + start

    private void continueAfterLogin() {
        // If the permission is missing, show the explanation screen and open the system page.
        if (!Settings.canDrawOverlays(this)) showSetup();
        enableOverlay();
    }

    private void enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            awaitingPermission = true;
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        // Android 13+: ask once so the foreground notification (with its Stop button) is visible.
        // The menu works either way, so we continue even if the user says no.
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS);
            return;
        }
        startMenu();
    }

    private void startMenu() {
        if (!authenticated) { showLogin(); return; }
        startForegroundService(new Intent(this, FloatingMenuService.class));
        showRunning();
        moveTaskToBack(true); // keep the app window in recents; the menu floats over other apps
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                                     int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) startMenu();
    }

    /** Called when the user comes back from the system overlay-permission screen or recents. */
    @Override protected void onResume() {
        super.onResume();
        if (awaitingPermission) {
            awaitingPermission = false;
            if (Settings.canDrawOverlays(this)) {
                enableOverlay();
            } else {
                Toast.makeText(this, "Overlay permission is required to show the menu.",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        // The menu was closed elsewhere (overlay button or notification): back to the login.
        if (screen == Screen.RUNNING && !FloatingMenuService.isRunning()) showLogin();
    }

    @Override protected void onDestroy() {
        if (lockTick != null) handler.removeCallbacks(lockTick);
        super.onDestroy();
    }

    // ---------------------------------------------------------------- ui helpers

    private ScrollView wrapScreen(LinearLayout col) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0B0D11, 0xFF17101A}));
        scroll.addView(col, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return scroll;
    }

    private LinearLayout newColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(ui.dp(24), ui.dp(40), ui.dp(24), ui.dp(32));
        return col;
    }

    private void addTitle(LinearLayout col, String title, String subtitle, float sizeSp) {
        TextView t = ui.text(title, sizeSp + 6, Ui.TEXT, ui.bold);
        t.setLetterSpacing(0.03f);
        col.addView(t, topMargin(wrap(), 22));
        TextView s = ui.text(subtitle, 11, Ui.MUTED, ui.monoMedium);
        s.setLetterSpacing(0.22f);
        col.addView(s, topMargin(wrap(), 8));
    }

    private TextView fieldLabel(String label) {
        TextView t = ui.text(label, 10, Ui.MUTED, ui.monoBold);
        t.setLetterSpacing(0.2f);
        return t;
    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(0xFF5B6270);
        e.setTextColor(Ui.TEXT);
        e.setTypeface(ui.regular);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setBackground(null);
        e.setPadding(0, ui.dp(14), 0, ui.dp(14));
        e.setInputType(InputType.TYPE_CLASS_TEXT | (password
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        e.setTypeface(ui.regular);
        // No keyboard learning/suggestions, no autofill, and ignore taps while another window covers us.
        e.setImeOptions((password ? EditorInfo.IME_ACTION_DONE : EditorInfo.IME_ACTION_NEXT)
                | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setFilterTouchesWhenObscured(true);
        return e;
    }

    /** A rounded input box holding the field and an optional trailing action (e.g. SHOW). */
    private LinearLayout fieldBox(EditText field, View trailing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(ui.dp(16), 0, ui.dp(12), 0);
        box.setBackground(ui.roundedStroke(Ui.CARD, 14, Ui.STROKE, 1));
        box.addView(field, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (trailing != null) box.addView(trailing);
        return box;
    }

    private TextView primaryButton(String label) {
        TextView b = ui.text(label, 15, 0xFFFFFFFF, ui.semibold);
        b.setGravity(Gravity.CENTER);
        b.setClickable(true);
        b.setBackground(ui.ripple(ui.accentGradient(16), 16));
        return b;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(14));
        card.setBackground(ui.roundedStroke(Ui.CARD, 18, Ui.STROKE, 1));
        return card;
    }

    private View infoRow(String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, ui.dp(7), 0, ui.dp(7));
        View dot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Ui.ACCENT);
        dot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(ui.dp(6), ui.dp(6));
        dotLp.setMarginEnd(ui.dp(12));
        row.addView(dot, dotLp);
        row.addView(ui.text(text, 13, Ui.TEXT, ui.regular),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams leftAligned(LinearLayout.LayoutParams lp) {
        lp.gravity = Gravity.START;
        return lp;
    }

    private LinearLayout.LayoutParams topMargin(LinearLayout.LayoutParams lp, float dp) {
        lp.topMargin = ui.dp(dp);
        return lp;
    }
}
