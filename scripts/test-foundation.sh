#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
TEST_DIR="$ROOT/build/foundation-tests"

rm -rf "$TEST_DIR"
mkdir -p "$TEST_DIR"

javac --release 8 -Xlint:-options -encoding UTF-8 \
  -d "$TEST_DIR" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInteractionMotion.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVisualPresets.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTheme.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentity.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPopupGeometry.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPopupTiming.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometry.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardHeight.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysCharacterPanel.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysBackupIntegerValidator.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSections.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineGeometry.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineProfileMigration.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineActions.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePresets.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLine.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionSlots.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionPresses.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionContext.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionHistory.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineLayout.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineNavigation.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineEditing.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineSearch.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineGuide.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimMotionRegistry.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimKeymap.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimEngine.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimEditor.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimViewport.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimCommandExecutor.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimMotion.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimTextObject.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimVisualBlock.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimRegisters.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimMarks.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimSearch.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysVimJumpList.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeySequence.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsEngine.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInputState.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInputController.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsGuide.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePreview.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideCurriculum.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePractice.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideProgress.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideScenarioCatalog.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysCommandResult.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsIncrementalSearch.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsKillRing.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsLineNavigation.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsTextOperations.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsCommandDispatch.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsCommandExecutor.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEditorCommands.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalForwarder.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysEditorCapabilities.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalAppPolicy.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfile.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysToneGenerator.java" \
  "$ROOT/app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysShiftState.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardHeightTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysTestSupport.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePracticeTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysGuideProgressTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysConfigurationTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEditorOperationsTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsEngineFoundationTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysInputControllerTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeAndReadlineTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysTerminalAppPolicyTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysInteractionMotionTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVisualPresetsTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeyIdentityTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysPopupGeometryTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysPopupTimingTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeycapGeometryTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysProfileThemeSoundTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimEngineTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimMotionTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimMotionReferenceCli.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimViewportTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimTextObjectTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimStateTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimFakeEditor.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimCommandExecutorTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimVisualBlockTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysVimJumpListTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsCommandExecutorTestSupport.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsNavigationTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsRegionTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsEditingTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsSearchTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysEmacsCommandExecutorTest.java" \
  "$ROOT/tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"

java -cp "$TEST_DIR" org.pocketworkstation.pckeyboard.SoulKeysFoundationTest
java -cp "$TEST_DIR" org.pocketworkstation.pckeyboard.SoulKeysEmacsCommandExecutorTest
