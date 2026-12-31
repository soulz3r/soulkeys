package com.soulz3r.soulkeys.installdiagnostic;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public final class MainActivity extends Activity {
    private static final int REQUEST_APK = 4101;
    private static final int REQUEST_UNKNOWN_SOURCES = 4102;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        page.setPadding(pad, pad, pad, pad);

        TextView heading = new TextView(this);
        heading.setText("SoulKeys install diagnostic");
        heading.setTextSize(22);
        page.addView(heading);

        TextView explanation = new TextView(this);
        explanation.setText(
            "Choose the SoulKeys APK that Android refuses to install. " +
            "This tool asks Android's PackageInstaller to perform the install " +
            "and displays the detailed result returned by the system. " +
            "It does not uninstall SoulKeys or erase its data."
        );
        explanation.setTextSize(16);
        explanation.setPadding(0, dp(14), 0, dp(18));
        page.addView(explanation);

        Button choose = new Button(this);
        choose.setText("Choose SoulKeys APK");
        choose.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                chooseApk();
            }
        });
        page.addView(choose);

        statusView = new TextView(this);
        statusView.setTextSize(14);
        statusView.setTextIsSelectable(true);
        statusView.setPadding(0, dp(18), 0, 0);
        page.addView(statusView);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void chooseApk() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            Intent settings = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getPackageName())
            );
            startActivityForResult(settings, REQUEST_UNKNOWN_SOURCES);
            statusView.setText(
                "Allow installs from SoulKeys Install Diagnostic, return here, " +
                "then tap Choose SoulKeys APK again."
            );
            return;
        }

        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("*/*");
        picker.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
            "application/vnd.android.package-archive",
            "application/octet-stream"
        });
        startActivityForResult(picker, REQUEST_APK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_APK && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) installSelectedApk(uri);
        } else if (requestCode == REQUEST_UNKNOWN_SOURCES) {
            statusView.setText(
                "Install permission settings returned. Tap Choose SoulKeys APK to continue."
            );
        }
    }

    private void installSelectedApk(Uri uri) {
        statusView.setText("Reading selected APK…");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IllegalStateException("Android could not open the selected file.");
                byte[] buffer = new byte[32768];
                int count;
                while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
            }

            byte[] apk = bytes.toByteArray();
            if (apk.length < 1024 || apk[0] != 'P' || apk[1] != 'K') {
                throw new IllegalArgumentException("The selected file does not look like an APK/ZIP file.");
            }

            SharedPreferences prefs = getSharedPreferences("install_diagnostic", MODE_PRIVATE);
            prefs.edit().clear().putString("selected_uri", uri.toString()).apply();

            PackageInstaller installer = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName("com.soulz3r.soulkeys");
            params.setSize(apk.length);

            int sessionId = installer.createSession(params);
            try (PackageInstaller.Session session = installer.openSession(sessionId)) {
                try (OutputStream output = session.openWrite("soulkeys.apk", 0, apk.length)) {
                    output.write(apk);
                    session.fsync(output);
                }
                Intent callback = new Intent(this, InstallStatusReceiver.class);
                callback.setAction(InstallStatusReceiver.ACTION_INSTALL_STATUS);
                PendingIntent pending = PendingIntent.getBroadcast(
                    this,
                    sessionId,
                    callback,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
                );
                statusView.setText(
                    "Android PackageInstaller is checking the selected APK. " +
                    "Complete any system confirmation screen. Return here for the detailed result."
                );
                session.commit(pending.getIntentSender());
            }
        } catch (Exception error) {
            statusView.setText(
                "Diagnostic could not start the install session:\n" +
                error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage())
            );
        }
    }

    private void refreshStatus() {
        if (statusView == null) return;
        SharedPreferences prefs = getSharedPreferences("install_diagnostic", MODE_PRIVATE);
        String result = prefs.getString("result", "");
        if (result.length() == 0) return;
        statusView.setText(result);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
