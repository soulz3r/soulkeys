"""Android notification platform integration."""

from .common import *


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
