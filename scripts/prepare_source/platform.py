"""platform source transformations."""

from .common import *


def prepare_haptics(java_dir: Path) -> None:
    """Apply configurable duration and amplitude to initial keypress haptics."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    source = ime.read_text(encoding="utf-8")
    vibrator_import = "import android.os.Vibrator;\n"
    if source.count(vibrator_import) != 1:
        fail("Could not locate the LatinIME Vibrator import")
    source = source.replace(
        vibrator_import,
        vibrator_import + "import android.os.VibrationEffect;\n",
    )
    old = """    private void vibrate() {
        if (!mVibrateOn) {
            return;
        }
        vibrate(mVibrateLen);
    }"""
    new = """    private void vibrate() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (!prefs.getBoolean("vibrate_on", mVibrateOn)) return;
        int duration = Math.max(8, Math.min(50,
                prefs.getInt("soulkeys_haptic_duration", 18)));
        int strength = Math.max(10, Math.min(100,
                prefs.getInt("soulkeys_haptic_strength", 65)));
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            int amplitude = Math.max(1, Math.min(255, Math.round(strength * 2.55f)));
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude));
            } else {
                vibrator.vibrate(duration);
            }
            return;
        }
        vibrate(duration);
    }"""
    if source.count(old) != 1:
        fail("Could not locate the LatinIME haptic feedback method")
    source = source.replace(old, new)
    ime.write_text(source, encoding="utf-8")

def prepare_notification_receiver(java_dir: Path) -> None:
    """Keep notification actions inside the SoulKeys application."""
    path = java_dir / "org/pocketworkstation/pckeyboard/NotificationReceiver.java"
    text = path.read_text(encoding="utf-8")

    old = "            context.startActivity(new Intent(mIME, LatinIMESettings.class));"
    new = (
        '            Intent settingsIntent = new Intent(mIME, Main.class);\n'
        '            settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);\n'
        '            context.startActivity(settingsIntent);'
    )
    if text.count(old) != 1:
        fail("Could not redirect the notification settings action to SoulKeys Main")
    path.write_text(text.replace(old, new), encoding="utf-8")

def prepare_platform_notifications(java_dir: Path) -> None:
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")
    text = text.replace("import android.support.v4.app.NotificationCompat;\n", "")
    text = text.replace("import android.support.v4.app.NotificationManagerCompat;\n", "")
    if "import android.app.Notification;\n" not in text:
        anchor = "import android.app.NotificationChannel;\n"
        if text.count(anchor) != 1:
            fail("Could not locate NotificationChannel import")
        text = text.replace(anchor, anchor + "import android.app.Notification;\n")

    old_intents = '''            Intent notificationIntent = new Intent(NotificationReceiver.ACTION_SHOW);
            PendingIntent contentIntent = PendingIntent.getBroadcast(getApplicationContext(), 1, notificationIntent, 0);
            //PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, 0);

            Intent configIntent = new Intent(NotificationReceiver.ACTION_SETTINGS);
            PendingIntent configPendingIntent =
                    PendingIntent.getBroadcast(getApplicationContext(), 2, configIntent, 0);

            String title = "Show Hacker's Keyboard";
            String body = "Select this to open the keyboard. Disable in settings.";
'''
    new_intents = '''            Intent notificationIntent = new Intent(NotificationReceiver.ACTION_SHOW);
            notificationIntent.setPackage(getPackageName());
            Intent configIntent = new Intent(NotificationReceiver.ACTION_SETTINGS);
            configIntent.setPackage(getPackageName());

            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pendingIntentFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent contentIntent = PendingIntent.getBroadcast(
                    getApplicationContext(), 1, notificationIntent, pendingIntentFlags);
            PendingIntent configPendingIntent = PendingIntent.getBroadcast(
                    getApplicationContext(), 2, configIntent, pendingIntentFlags);

            String title = "Show SoulKeys";
            String body = "Tap to switch back to SoulKeys.";
'''
    if text.count(old_intents) != 1:
        fail("Could not update the legacy keyboard notification intents")
    text = text.replace(old_intents, new_intents)

    old_builder = '''            NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false) //Make this notification automatically dismissed when the user touches it -> false.
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification, getString(R.string.notification_action_settings),
                            configPendingIntent)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
'''
    new_builder = '''            Notification.Builder mBuilder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mBuilder = new Notification.Builder(this, NOTIFICATION_CHANNEL_ID);
            } else {
                mBuilder = new Notification.Builder(this);
            }
            mBuilder.setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false)
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification,
                            getString(R.string.notification_action_settings), configPendingIntent)
                    .setPriority(Notification.PRIORITY_DEFAULT);
'''
    if text.count(old_builder) != 1:
        fail("LatinIME notification builder anchor changed upstream")
    text = text.replace(old_builder, new_builder)

    old_manager = '''            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);

            // notificationId is a unique int for each notification that you must define
            notificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    new_manager = '''            // Use the Android framework notification manager; no support-library runtime is needed.
            mNotificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    if text.count(old_manager) != 1:
        fail("LatinIME notification manager anchor changed upstream")
    text = text.replace(old_manager, new_manager)
    ime.write_text(text, encoding="utf-8")

def validate_java_braces(path: Path) -> None:
    """Reject generated Java with unbalanced braces before invoking javac."""
    source = path.read_text(encoding="utf-8")
    stack: list[int] = []
    state = "code"
    escaped = False
    line = 1
    last_closed_opening = None
    last_close_line = None
    i = 0

    while i < len(source):
        ch = source[i]
        nxt = source[i + 1] if i + 1 < len(source) else ""

        if state == "line_comment":
            if ch == "\n":
                state = "code"
                line += 1
        elif state == "block_comment":
            if ch == "*" and nxt == "/":
                state = "code"
                i += 1
            elif ch == "\n":
                line += 1
        elif state in ("string", "char"):
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif state == "string" and ch == '"':
                state = "code"
            elif state == "char" and ch == "'":
                state = "code"
            elif ch == "\n":
                line += 1
        else:
            if ch == "/" and nxt == "/":
                state = "line_comment"
                i += 1
            elif ch == "/" and nxt == "*":
                state = "block_comment"
                i += 1
            elif ch == '"':
                state = "string"
            elif ch == "'":
                state = "char"
            elif ch == "{":
                stack.append(line)
            elif ch == "}":
                if not stack:
                    fail(f"Generated Java has an unexpected closing brace at {path}:{line}")
                last_closed_opening = stack.pop()
                last_close_line = line
            elif ch == "\n":
                line += 1
        i += 1

    if state in ("string", "char", "block_comment"):
        fail(
            f"Generated Java has an unterminated {state} in {path}; "
            f"started before end of file near line {line}"
        )
    if stack:
        locations = ", ".join(str(value) for value in stack[-8:])
        lines = source.splitlines()
        context = []
        for opening_line in stack[-8:]:
            first = max(1, opening_line - 2)
            last = min(len(lines), opening_line + 3)
            context.extend(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        detail = "\n".join(context)
        closing_context = ""
        if last_closed_opening is not None:
            first = max(1, last_closed_opening - 2)
            last = min(len(lines), last_closed_opening + 3)
            closing_context = "\n".join(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        fail(
            f"Generated Java has unclosed block(s) in {path}; "
            f"opening line(s): {locations}. "
            f"The final closing brace at line {last_close_line} "
            f"matched the opening at line {last_closed_opening}.\n"
            f"Unclosed context:\n{detail}\n"
            f"Last-matched context:\n{closing_context}"
        )
