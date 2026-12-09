package com.golem.modmenu;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Brute-force protection that survives closing the app. Every 5th failed try in a row locks
 * the login, and each further round doubles the lock (30 s, 1 min, 2 min ... up to 1 hour).
 * An attempt is counted BEFORE it is checked, so killing the app mid-check cannot undo it.
 * A correct login resets everything. (Changing the phone's clock can shorten a lock; only a
 * server can fully prevent that.)
 */
final class LoginGuard {
    static final int TRIES_PER_ROUND = 5;
    private static final long BASE_LOCK_MS = 30_000L;
    private static final long MAX_LOCK_MS = 3_600_000L;

    private final SharedPreferences prefs;

    LoginGuard(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences("golem_login_guard", Context.MODE_PRIVATE);
    }

    /** Milliseconds left on the current lock, or 0 if logging in is allowed. */
    long remainingLockMs() {
        long left = prefs.getLong("locked_until", 0L) - System.currentTimeMillis();
        return Math.max(0L, Math.min(left, MAX_LOCK_MS)); // cap protects against clock tampering
    }

    /** Tries left before the next lock (only meaningful while not locked). */
    int triesLeft() {
        return TRIES_PER_ROUND - (prefs.getInt("fails", 0) % TRIES_PER_ROUND);
    }

    /** Call just before checking a login. Counts it as a failure until recordSuccess(). */
    void beginAttempt() {
        int fails = prefs.getInt("fails", 0) + 1;
        SharedPreferences.Editor edit = prefs.edit().putInt("fails", fails);
        if (fails % TRIES_PER_ROUND == 0) {
            int round = fails / TRIES_PER_ROUND;
            long lock = Math.min(MAX_LOCK_MS, BASE_LOCK_MS << Math.min(round - 1, 7));
            edit.putLong("locked_until", System.currentTimeMillis() + lock);
        }
        edit.commit(); // write now, not later
    }

    void recordSuccess() {
        prefs.edit().clear().commit();
    }
}
