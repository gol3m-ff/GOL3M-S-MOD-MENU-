package com.golem.modmenu;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Entry point. Requests the user-controlled overlay permission before starting the demo menu. */
public final class MainActivity extends Activity {
    private static final int REQUEST_OVERLAY = 4102;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 32);
        root.setBackgroundColor(0xFF080808);

        TextView title = new TextView(this);
        title.setText("GOL3M'S MOD MENU\nAuthorized Unity sandbox controller");
        title.setTextColor(0xFFFF3030);
        title.setTextSize(22);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("The floating panel controls only the included practice-demo integration. It does not attach to or modify third-party games.");
        note.setTextColor(0xFFE0E0E0);
        note.setPadding(0, 24, 0, 24);
        root.addView(note);

        Button launch = new Button(this);
        launch.setText("ENABLE FLOATING MENU");
        launch.setOnClickListener(v -> enableOverlay());
        root.addView(launch);
        setContentView(root);
    }

    private void enableOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, REQUEST_OVERLAY);
            return;
        }
        startService(new Intent(this, FloatingMenuService.class));
        finish();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && Settings.canDrawOverlays(this)) enableOverlay();
    }
}
