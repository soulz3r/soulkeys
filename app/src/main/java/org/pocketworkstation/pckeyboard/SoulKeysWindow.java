package org.pocketworkstation.pckeyboard;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** Shared fullscreen and system-bar inset handling for SoulKeys Activities. */
public final class SoulKeysWindow {
    private SoulKeysWindow() {}

    /**
     * Apply fullscreen after the Activity has installed its content view and inset listeners.
     * Android owns transient bar reveal/hide; callers must not re-hide bars from focus callbacks.
     */
    public static void applyFullscreen(Activity activity) {
        if (activity == null) return;

        Window window = activity.getWindow();
        if (window == null) return;

        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= 28) {
            Api28.allowDisplayCutout(window);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            Api29.disableSystemBarContrast(window);
        }

        View decor = window.getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            Api30.apply(window, decor);
        } else {
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    /**
     * Return [left, top, right, bottom] system-bar insets in pixels.
     * System gesture insets are intentionally excluded, matching Termux Launcher's
     * approach: gesture regions remain interactive and do not shrink the content.
     */
    public static int[] systemBarInsets(WindowInsets insets) {
        if (insets == null) return new int[] {0, 0, 0, 0};
        if (Build.VERSION.SDK_INT >= 30) {
            return Api30.systemBarInsets(insets);
        }
        return new int[] {
                insets.getSystemWindowInsetLeft(),
                insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),
                insets.getSystemWindowInsetBottom()
        };
    }

    private static final class Api28 {
        private static void allowDisplayCutout(Window window) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(attributes);
        }
    }

    private static final class Api29 {
        private static void disableSystemBarContrast(Window window) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
    }

    private static final class Api30 {
        private static void apply(Window window, View decor) {
            window.setDecorFitsSystemWindows(false);
            Runnable hideBars = () -> {
                WindowInsetsController controller = window.getInsetsController();
                if (controller == null) return;
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            };
            hideBars.run();
            // The decor may not have attached to its ViewRootImpl yet during Activity creation.
            // Posting gives the window a second, attached opportunity without a focus-change loop.
            decor.post(hideBars);
        }

        private static int[] systemBarInsets(WindowInsets insets) {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            return new int[] {bars.left, bars.top, bars.right, bars.bottom};
        }
    }
}
