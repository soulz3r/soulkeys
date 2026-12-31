package com.soulz3r.soulkeys.installdiagnostic;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.os.Build;

public final class InstallStatusReceiver extends BroadcastReceiver {
    public static final String ACTION_INSTALL_STATUS =
        "com.soulz3r.soulkeys.installdiagnostic.INSTALL_STATUS";

    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        );

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirmation;
            if (Build.VERSION.SDK_INT >= 33) {
                confirmation = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
            } else {
                //noinspection deprecation
                confirmation = (Intent) intent.getParcelableExtra(Intent.EXTRA_INTENT);
            }
            if (confirmation != null) {
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(confirmation);
            }
            return;
        }

        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String otherPackage = intent.getStringExtra(PackageInstaller.EXTRA_OTHER_PACKAGE_NAME);
        int legacyStatus = intent.getIntExtra("android.content.pm.extra.LEGACY_STATUS", Integer.MIN_VALUE);

        StringBuilder output = new StringBuilder();
        output.append("PackageInstaller result: ")
            .append(statusName(status)).append(" (").append(status).append(")\n");
        output.append("Detailed system message: ")
            .append(message == null || message.length() == 0 ? "(not supplied)" : message)
            .append("\n");
        output.append("Legacy install status: ")
            .append(legacyStatus == Integer.MIN_VALUE ? "(not supplied)" : String.valueOf(legacyStatus))
            .append("\n");
        if (otherPackage != null && otherPackage.length() > 0) {
            output.append("Conflicting package: ").append(otherPackage).append("\n");
        }
        if (status == PackageInstaller.STATUS_SUCCESS) {
            output.append("\nSoulKeys was installed successfully.");
        } else {
            output.append("\nCopy or photograph this result and send it back. Do not uninstall SoulKeys.");
        }

        SharedPreferences prefs = context.getSharedPreferences("install_diagnostic", Context.MODE_PRIVATE);
        prefs.edit().putString("result", output.toString()).apply();
    }

    private String statusName(int status) {
        switch (status) {
            case PackageInstaller.STATUS_SUCCESS: return "STATUS_SUCCESS";
            case PackageInstaller.STATUS_FAILURE: return "STATUS_FAILURE";
            case PackageInstaller.STATUS_FAILURE_BLOCKED: return "STATUS_FAILURE_BLOCKED";
            case PackageInstaller.STATUS_FAILURE_ABORTED: return "STATUS_FAILURE_ABORTED";
            case PackageInstaller.STATUS_FAILURE_INVALID: return "STATUS_FAILURE_INVALID";
            case PackageInstaller.STATUS_FAILURE_CONFLICT: return "STATUS_FAILURE_CONFLICT";
            case PackageInstaller.STATUS_FAILURE_STORAGE: return "STATUS_FAILURE_STORAGE";
            case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE: return "STATUS_FAILURE_INCOMPATIBLE";
            default: return "STATUS_" + status;
        }
    }
}
