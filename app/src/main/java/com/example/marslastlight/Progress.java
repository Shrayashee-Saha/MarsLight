package com.example.marslastlight;

import android.content.Context;
import android.content.SharedPreferences;

/** Saves which levels are unlocked and whether the new-player story has been seen. */
public final class Progress {

    private static final String PREFS = "mars_last_light";
    private static final String KEY_UNLOCKED = "unlocked_level";
    private static final String KEY_INTRO = "intro_seen";

    private Progress() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int unlockedLevel(Context c) {
        return prefs(c).getInt(KEY_UNLOCKED, 1);
    }

    public static void unlock(Context c, int level) {
        if (level > unlockedLevel(c)) {
            prefs(c).edit().putInt(KEY_UNLOCKED, Math.min(level, LevelConfig.COUNT)).apply();
        }
    }

    public static boolean introSeen(Context c) {
        return prefs(c).getBoolean(KEY_INTRO, false);
    }

    public static void setIntroSeen(Context c) {
        prefs(c).edit().putBoolean(KEY_INTRO, true).apply();
    }
}
