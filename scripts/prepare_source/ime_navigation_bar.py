"""IME edge-to-edge navigation and gesture-area background preparation."""

from .common import *


def prepare_ime_navigation_bar(java_dir: Path) -> None:
    """Extend the IME background beneath gesture navigation without moving key hitboxes."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")

    window_import = "import android.view.Window;\n"
    if text.count(window_import) != 1:
        fail("Could not locate the LatinIME Window import")
    text = text.replace(
        window_import,
        window_import
        + "import android.view.WindowInsets;\n"
        + "import android.view.WindowInsetsController;\n",
    )

    input_view_anchor = """    @Override
    public View onCreateInputView() {"""
    input_view_code = """    private int mSoulKeysGestureBottomInset;
    private boolean mSoulKeysGestureNavigation;
    private boolean mSoulKeysImeNavigationModeInitialized;
    private View mSoulKeysImeInsetsDecor;

    private void applySoulKeysImeGesturePadding() {
        if (mKeyboardSwitcher == null) return;
        View inputView = mKeyboardSwitcher.getInputView();
        if (inputView == null) return;

        int bottom = Math.max(0, mSoulKeysGestureBottomInset);
        if (inputView.getPaddingBottom() != bottom) {
            inputView.setPadding(inputView.getPaddingLeft(), inputView.getPaddingTop(),
                    inputView.getPaddingRight(), bottom);
        }
    }

    private void applySoulKeysImePreferredRefreshRate(Window imeWindow) {
        if (imeWindow == null) return;
        try {
            android.view.Display display =
                    imeWindow.getWindowManager().getDefaultDisplay();
            if (display == null) return;
            float maximumRate = display.getRefreshRate();
            float[] supportedRates = display.getSupportedRefreshRates();
            if (supportedRates != null) {
                for (float supportedRate : supportedRates) {
                    if (supportedRate > maximumRate) maximumRate = supportedRate;
                }
            }
            if (maximumRate <= 0.0f) return;
            android.view.WindowManager.LayoutParams params = imeWindow.getAttributes();
            if (Math.abs(params.preferredRefreshRate - maximumRate) > 0.01f) {
                // Request the fastest rate supported by this display for keyboard motion.
                // Android may still override the preference for power or system policy.
                params.preferredRefreshRate = maximumRate;
                imeWindow.setAttributes(params);
            }
        } catch (RuntimeException ignored) {
            // A transient display/window change must never prevent the IME from opening.
        }
    }

    private void configureSoulKeysImeNavigationBar() {
        final android.app.Dialog imeDialog = getWindow();
        final Window imeWindow = imeDialog != null ? imeDialog.getWindow() : null;
        if (imeWindow == null) return;
        applySoulKeysImePreferredRefreshRate(imeWindow);
        if (Build.VERSION.SDK_INT < 29) return;

        imeWindow.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        imeWindow.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        imeWindow.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        imeWindow.setNavigationBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT >= 30) {
            imeWindow.setDecorFitsSystemWindows(false);
        }

        final View imeDecor = imeWindow.getDecorView();
        final int layoutFlags = View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        imeDecor.setSystemUiVisibility(layoutFlags);
        if (imeDecor != mSoulKeysImeInsetsDecor) {
            mSoulKeysImeInsetsDecor = imeDecor;
            mSoulKeysImeNavigationModeInitialized = false;
            imeDecor.setOnApplyWindowInsetsListener((view, insets) -> {
                int gestureBottom = 0;
                boolean gestureNavigation = false;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets gestures =
                            insets.getInsets(WindowInsets.Type.systemGestures());
                    android.graphics.Insets mandatory =
                            insets.getInsets(WindowInsets.Type.mandatorySystemGestures());
                    gestureBottom = Math.max(gestures.bottom, mandatory.bottom);
                    gestureNavigation = gestureBottom > 0;
                } else {
                    android.graphics.Insets gestures = insets.getSystemGestureInsets();
                    android.graphics.Insets mandatory = insets.getMandatorySystemGestureInsets();
                    gestureBottom = Math.max(gestures.bottom, mandatory.bottom);
                    gestureNavigation = gestureBottom > 0;
                }

                mSoulKeysGestureBottomInset = gestureNavigation
                        ? Math.max(0, gestureBottom) : 0;
                applySoulKeysImeGesturePadding();

                if (!mSoulKeysImeNavigationModeInitialized
                        || gestureNavigation != mSoulKeysGestureNavigation) {
                    mSoulKeysGestureNavigation = gestureNavigation;
                    mSoulKeysImeNavigationModeInitialized = true;
                    if (Build.VERSION.SDK_INT >= 30) {
                        WindowInsetsController controller = imeWindow.getInsetsController();
                        if (controller != null) {
                            controller.setSystemBarsBehavior(
                                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                            if (gestureNavigation) {
                                controller.show(WindowInsets.Type.navigationBars());
                                controller.hide(WindowInsets.Type.captionBar());
                            } else {
                                controller.hide(WindowInsets.Type.navigationBars()
                                        | WindowInsets.Type.captionBar());
                            }
                        }
                    } else if (gestureNavigation) {
                        imeDecor.setSystemUiVisibility(layoutFlags);
                    } else {
                        imeDecor.setSystemUiVisibility(layoutFlags
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
                    }
                }
                return insets;
            });
        }

        imeDecor.requestApplyInsets();
        imeDecor.post(imeDecor::requestApplyInsets);
        applySoulKeysImeGesturePadding();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        configureSoulKeysImeNavigationBar();
    }

    @Override
    public View onCreateInputView() {"""
    if text.count(input_view_anchor) != 1:
        fail("Could not locate LatinIME.onCreateInputView")
    text = text.replace(input_view_anchor, input_view_code)

    input_view_return = "        return mKeyboardSwitcher.getInputView();"
    if text.count(input_view_return) != 1:
        fail("Could not locate the input-view return point for gesture padding")
    text = text.replace(
        input_view_return,
        "        View soulKeysInputView = mKeyboardSwitcher.getInputView();\n"
        "        applySoulKeysImeGesturePadding();\n"
        "        return soulKeysInputView;",
    )

    start_input_anchor = "    public void onStartInputView(EditorInfo attribute, boolean restarting) {\n"
    if text.count(start_input_anchor) != 1:
        fail("Could not locate LatinIME.onStartInputView")
    text = text.replace(
        start_input_anchor,
        start_input_anchor + "        configureSoulKeysImeNavigationBar();\n"
        "        applySoulKeysImeGesturePadding();\n",
    )

    ime.write_text(text, encoding="utf-8")
