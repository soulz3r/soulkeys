package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.HorizontalScrollView;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Productivity settings page construction and interactions. */
final class SoulKeysSettingsProductivityPages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsProductivityPages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void copyText(String label, String value) {
        ClipboardManager clipboard = (ClipboardManager) host.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(host, "Clipboard is unavailable.", Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value));
        Toast.makeText(host, "Copied to clipboard.", Toast.LENGTH_SHORT).show();
    }

    void showTextEntryDialog(String kind, String title) {
        showTextEntryDialog(kind, title, null);
    }

    void showTextEntryDialog(String kind, String title,
            SoulKeysTextLibrary.Entry existing) {
        LinearLayout form = host.column();
        form.setPadding(host.dp(4), host.dp(6), host.dp(4), host.dp(2));
        EditText name = new EditText(host);
        name.setSingleLine(true);
        name.setHint("Name");
        name.setTextColor(host.textColor());
        name.setHintTextColor(host.mutedColor());
        if (existing != null) name.setText(existing.name);
        form.addView(name);
        EditText body = new EditText(host);
        body.setHint("Text or reusable command");
        body.setTextColor(host.textColor());
        body.setHintTextColor(host.mutedColor());
        body.setMinLines(4);
        body.setGravity(Gravity.TOP | Gravity.START);
        if (existing != null) body.setText(existing.text);
        form.addView(body);
        new AlertDialog.Builder(host)
                .setTitle(title)
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String value = body.getText().toString();
                    String entryName = name.getText().toString().trim();
                    if (entryName.isEmpty() || value.trim().isEmpty()) {
                        Toast.makeText(host, "A name and some text are required.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = existing == null
                            ? kind + "-" + System.currentTimeMillis() : existing.id;
                    SoulKeysTextLibrary.save(host.prefs, kind, id, entryName, value);
                    host.renderPage(SoulKeysSettingsActivity.PAGE_PRODUCTIVITY);
                }).show();
    }

    void addTextLibraryEntries(LinearLayout parent, String kind, String emptyMessage) {
        List<SoulKeysTextLibrary.Entry> entries = SoulKeysTextLibrary.list(host.prefs, kind);
        if (entries.isEmpty()) {
            parent.addView(host.text(emptyMessage, 12, host.mutedColor()));
            return;
        }
        for (SoulKeysTextLibrary.Entry entry : entries) {
            LinearLayout row = new LinearLayout(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout info = host.column();
            TextView title = host.text(entry.name, 14, host.textColor());
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            info.addView(title);
            String preview = entry.text.replace('\n', ' ');
            if (preview.length() > 74) preview = preview.substring(0, 71) + "…";
            TextView detail = host.text(preview, 11, host.mutedColor());
            detail.setMaxLines(2);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            row.addView(info, infoParams);
            info.addView(detail);
            Button edit = host.action("Edit", false, view ->
                    showTextEntryDialog(kind, "Edit " + entry.name, entry));
            row.addView(edit, new LinearLayout.LayoutParams(host.dp(62), host.dp(42)));
            LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(host.dp(68), host.dp(42));
            copyParams.leftMargin = host.dp(5);
            Button copy = host.action("Copy", false, view -> copyText(entry.name, entry.text));
            row.addView(copy, copyParams);
            Button delete = host.action("×", false, view -> {
                SoulKeysTextLibrary.delete(host.prefs, kind, entry.id);
                host.renderPage(SoulKeysSettingsActivity.PAGE_PRODUCTIVITY);
            });
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(host.dp(42), host.dp(42));
            deleteParams.leftMargin = host.dp(5);
            row.addView(delete, deleteParams);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = host.dp(8);
            parent.addView(row, rowParams);
        }
    }

    void saveClipboardEntry() {
        ClipboardManager clipboard = (ClipboardManager) host.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()
                || clipboard.getPrimaryClip() == null
                || clipboard.getPrimaryClip().getItemCount() == 0) {
            Toast.makeText(host, "There is no clipboard text to save.", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence value = clipboard.getPrimaryClip().getItemAt(0).coerceToText(host);
        if (value == null || value.toString().trim().isEmpty()) {
            Toast.makeText(host, "The clipboard does not contain text.", Toast.LENGTH_SHORT).show();
            return;
        }
        String id = "clip-" + System.currentTimeMillis();
        String name = "Saved " + java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(new java.util.Date());
        SoulKeysTextLibrary.save(host.prefs, SoulKeysTextLibrary.CLIPS, id, name, value.toString());
        host.renderPage(SoulKeysSettingsActivity.PAGE_PRODUCTIVITY);
    }

    void buildProductivity(LinearLayout root) {
        host.addPageHeader(root, "Productivity",
                "Keep reusable text tools separate. Clipboard capture is manual and always under your control.");
        host.addPageCard(root, "▤", "Snippets",
                "Short pieces of reusable text that can be copied into an editor.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS,
                SoulKeysTextLibrary.list(host.prefs, SoulKeysTextLibrary.SNIPPETS).size() + " saved");
        host.addPageCard(root, "⌘", "Text macros",
                "Longer templates, command fragments and frequently reused text.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS,
                SoulKeysTextLibrary.list(host.prefs, SoulKeysTextLibrary.MACROS).size() + " saved");
        host.addPageCard(root, "▣", "Clipboard shelf",
                "Save clipboard text explicitly. Nothing is captured in the background.",
                SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_CLIPBOARD,
                SoulKeysTextLibrary.list(host.prefs, SoulKeysTextLibrary.CLIPS).size() + " saved");
    }

    void buildProductivityDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_SNIPPETS.equals(page)) {
            host.addPageHeader(root, "Snippets",
                    "Keep short reusable text and copy it into the current editor.");
            LinearLayout snippets = host.section(root, "SAVED SNIPPETS",
                    "Entries stay on this device until you remove them.");
            snippets.addView(host.action("＋  New snippet", true, view ->
                    showTextEntryDialog(SoulKeysTextLibrary.SNIPPETS, "New snippet")),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
            addTextLibraryEntries(snippets, SoulKeysTextLibrary.SNIPPETS, "No snippets saved yet.");
        } else if (SoulKeysSettingsActivity.PAGE_PRODUCTIVITY_MACROS.equals(page)) {
            host.addPageHeader(root, "Text macros",
                    "Store longer text templates or command fragments and copy them when needed.");
            LinearLayout macros = host.section(root, "SAVED TEXT MACROS",
                    "Macros are local text entries. They do not execute commands.");
            macros.addView(host.action("＋  New text macro", true, view ->
                    showTextEntryDialog(SoulKeysTextLibrary.MACROS, "New text macro")),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
            addTextLibraryEntries(macros, SoulKeysTextLibrary.MACROS, "No text macros saved yet.");
        } else {
            host.addPageHeader(root, "Clipboard shelf",
                    "Nothing is collected automatically. Save an item only when you explicitly request it.");
            LinearLayout clips = host.section(root, "SAVED CLIPBOARD TEXT",
                    "Entries remain local and can be removed individually.");
            clips.addView(host.action("＋  Save current clipboard text", false,
                    view -> saveClipboardEntry()),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46)));
            addTextLibraryEntries(clips, SoulKeysTextLibrary.CLIPS, "No clipboard entries saved.");
        }
    }

    void launchSettingsExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "soulkeys-settings-" + host.installedVersion() + ".json");
        host.startActivityForResult(intent, SoulKeysSettingsActivity.REQUEST_EXPORT_SETTINGS);
    }

    void launchSettingsImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        host.startActivityForResult(intent, SoulKeysSettingsActivity.REQUEST_IMPORT_SETTINGS);
    }
}
