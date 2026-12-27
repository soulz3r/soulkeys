"""Main activity source preparation."""

from .common import *


def prepare_main_activity(java_dir: Path) -> None:
    """Route the launcher to the single canonical SoulKeys Home screen."""
    path = java_dir / "org/pocketworkstation/pckeyboard/Main.java"
    source = r'''package org.pocketworkstation.pckeyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

/**
 * Single launcher entry point for SoulKeys.
 *
 * The launcher and Android IME settings both open the same settings Home.
 * Keeping this activity as a tiny router prevents a second dashboard from
 * drifting away from the canonical settings experience.
 */
public final class Main extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences keyboardPrefs =
                PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(keyboardPrefs);
        SoulKeysPreferences.getLegacyEditorMode(keyboardPrefs);

        Intent home = new Intent(this, SoulKeysSettingsActivity.class);
        home.putExtra("soulkeys.settings.page", "home");
        startActivity(home);
        finish();
    }
}
'''
    path.write_text(source, encoding="utf-8")
