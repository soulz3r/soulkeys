from .common import *


def prepare_ime_navigation_bar(java_dir: Path) -> None:
    """Hide the system IME caption bar without drawing replacement navigation controls."""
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
    input_view_code = """    private void hideSoulKeysImeNavigationBar() {
        if (Build.VERSION.SDK_INT < 30) {
            return;
        }
        final android.app.Dialog imeDialog = getWindow();
        final Window imeWindow = imeDialog != null ? imeDialog.getWindow() : null;
        if (imeWindow == null) {
            return;
        }
        final View imeDecor = imeWindow.getDecorView();
        // Keep the legacy immersive request as an OEM compatibility fallback.
        final int navigationFlags = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        imeDecor.setSystemUiVisibility(navigationFlags);

        final WindowInsetsController controller = imeWindow.getInsetsController();
        if (controller != null) {
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsets.Type.navigationBars()
                    | WindowInsets.Type.captionBar());
        }
        // Apply again after attachment because the IME decor may receive its insets later.
        imeDecor.post(() -> {
            imeDecor.setSystemUiVisibility(navigationFlags);
            final WindowInsetsController retryController = imeWindow.getInsetsController();
            if (retryController != null) {
                retryController.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                retryController.hide(WindowInsets.Type.navigationBars()
                        | WindowInsets.Type.captionBar());
            }
        });
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        hideSoulKeysImeNavigationBar();
    }

    @Override
    public View onCreateInputView() {"""
    if text.count(input_view_anchor) != 1:
        fail("Could not locate LatinIME.onCreateInputView")
    text = text.replace(input_view_anchor, input_view_code)

    start_input_anchor = "    public void onStartInputView(EditorInfo attribute, boolean restarting) {\n"
    if text.count(start_input_anchor) != 1:
        fail("Could not locate LatinIME.onStartInputView")
    text = text.replace(
        start_input_anchor,
        start_input_anchor + "        hideSoulKeysImeNavigationBar();\n",
    )

    ime.write_text(text, encoding="utf-8")
