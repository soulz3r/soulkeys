"""Animation rendering performance and allocation regression checks."""

from .common import *

# Animation frames reuse drawing resources and style snapshots instead of
# allocating Android graphics objects or parsing JSON for every key every frame.
for marker in (
    "mSoulKeyBackgroundPaint",
    "mSoulKeyBorderPaint",
    "mSoulKeyPulsePaint",
    "mSoulKeyShadowPaint",
    "mSoulKeyContentClip",
    "mSoulKeyContentBounds",
    "mSoulKeyPulseBounds",
    "mSoulKeyBorderBounds",
    "mSoulKeyShadowBounds",
    "mSoulRecolorIconFilter",
    "mSoulRecolorShadowFilter",
    "getSoulKeyTypeface(",
    "postInvalidateOnAnimation();",
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "final RectF soulShadowBounds = mSoulKeyShadowBounds;",
    "final SoulKeysKeyStyleOverrides.Snapshot soulKeyStyleSnapshot = SoulKeysKeyStyleOverrides.renderingSnapshot(soulPrefs);",
    "final int soulGlobalLabelScalePercent",
    "final boolean soulReduceMotion",
    "SoulKeysKeycapGeometry.labelScale(soulGlobalLabelScalePercent, soulKeyStyle.labelScale)",
    "getSoulKeyTypeface(",
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "final RectF soulShadowBounds = mSoulKeyShadowBounds;",
    "soulShadowBounds.set(keyContentBounds)",
):
    if marker not in renderer_source:
        sys.exit("Animation rendering is missing reusable frame state: " + marker)
for forbidden in (
    "final Paint soulKeyBackgroundPaint = new Paint",
    "final Paint soulKeyBorderPaint = new Paint",
    "final Paint soulKeyPulsePaint = new Paint",
    "final Paint soulKeyShadowPaint = new Paint",
    "final Path keyContentClip = new Path",
    "final RectF keyContentBounds = new RectF",
    "final RectF soulKeyPulseBounds = new RectF",
    "final RectF soulKeyBorderBounds = new RectF",
    "final RectF soulShadowBounds = new RectF",
    "RectF borderBounds = new RectF(keyContentBounds)",
    "RectF soulShadowBounds = new RectF(keyContentBounds)",
    "Typeface.create(soulLabelFamily",
    "Typeface.create(soulHintFamily",
):
    if forbidden in renderer_source:
        sys.exit("The keyboard renderer must not allocate per-frame resources: " + forbidden)
style_overrides_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyStyleOverrides.java"
)
style_overrides_source = style_overrides_path.read_text(encoding="utf-8")
for marker in (
    "public static Snapshot renderingSnapshot(final SharedPreferences preferences)",
    "RENDERING_SNAPSHOTS",
    "RENDERING_LISTENERS",
    "WeakHashMap<SharedPreferences, Snapshot>",
    "WeakHashMap<Keyboard.Key, CachedKeyStyle>",
    "resolvedKeyStyles",
    "private static final class CachedKeyStyle",
    "TextUtils.equals(label, key.label)",
    "TextUtils.equals(shiftLabel, key.shiftLabel)",
    "private static boolean isRenderingPreference(String key)",
    'key.startsWith("soulkeys_key_")',
    'key.startsWith("soulkeys_press_")',
):
    if marker not in style_overrides_source:
        sys.exit("Key appearance must be cached across animation frames: " + marker)
if "return resolvedStyle.set(" in style_overrides_source:
    sys.exit("Resolved key styles must not share one mutable Style instance across keys.")
if "private final SharedPreferences preferences;" in style_overrides_source:
    sys.exit("Cached style snapshots must not retain their SharedPreferences weak-map keys.")
invalidate_all_start = renderer_source.find("public void invalidateAllKeys()")
invalidate_all_end = renderer_source.find("public void invalidateKey(", invalidate_all_start)
if (invalidate_all_start < 0 or invalidate_all_end <= invalidate_all_start
        or "postInvalidateOnAnimation();" not in renderer_source[invalidate_all_start:invalidate_all_end]
        or "invalidate();" in renderer_source[invalidate_all_start:invalidate_all_end]):
    sys.exit("Whole-keyboard animation frames must be scheduled on the next display vsync.")
invalidate_key_start = renderer_source.find("public void invalidateKey(")
invalidate_key_end = renderer_source.find("private boolean openPopupIfRequired", invalidate_key_start)
if (invalidate_key_start < 0 or invalidate_key_end <= invalidate_key_start
        or "postInvalidateOnAnimation(" not in renderer_source[invalidate_key_start:invalidate_key_end]
        or "invalidate(" in renderer_source[invalidate_key_start:invalidate_key_end]):
    sys.exit("Single-key press animations must be scheduled on the next display vsync.")
for marker in (
    "final Paint soulKeyShadowPaint = mSoulKeyShadowPaint;",
    "if (soulKeyStyle.shadow > 0)",
    "soulShadowBounds.set(keyContentBounds)",
    "canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,",
    "soulKeyBackgroundPaint.setColor(SoulKeysTheme.withOpacity(",
):
    if marker not in renderer_source:
        sys.exit("Prepared key renderer is missing reusable keycap shadow drawing: " + marker)
shadow_start = renderer_source.find("if (soulKeyStyle.shadow > 0)")
shadow_draw = renderer_source.find("canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,")
key_fill = renderer_source.find("soulKeyBackgroundPaint.setColor(SoulKeysTheme.withOpacity(")
if not (0 <= shadow_start < shadow_draw < key_fill):
    sys.exit("Keycap shadow must be drawn before the key fill.")

