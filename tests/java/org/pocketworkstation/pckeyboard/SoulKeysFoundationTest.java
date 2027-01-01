package org.pocketworkstation.pckeyboard;

public final class SoulKeysFoundationTest {
    private SoulKeysFoundationTest() { }

    public static void main(String[] args) {
        SoulKeysKeyboardHeightTest.run();
        SoulKeysModeAndReadlineTest.run();
        SoulKeysTerminalForwarderTest.run();
        SoulKeysModeLineTest.run();
        SoulKeysInteractionMotionTest.run();
        SoulKeysVisualPresetsTest.run();
        SoulKeysKeyIdentityTest.run();
        SoulKeysPopupGeometryTest.run();
        SoulKeysPopupTimingTest.run();
        SoulKeysKeycapGeometryTest.run();
        SoulKeysKeymapTest.run();
        SoulKeysProfileThemeSoundTest.run();
        SoulKeysGuidePracticeTest.run();
        SoulKeysGuideProgressTest.run();
        SoulKeysConfigurationTest.run();
        SoulKeysEditorOperationsTest.run();
        SoulKeysEmacsEngineFoundationTest.run();
        SoulKeysInputControllerTest.run();
        SoulKeysVimEngineTest.run();
        SoulKeysVimMotionTest.run();
        SoulKeysVimViewportTest.run();
        SoulKeysVimTextObjectTest.run();
        SoulKeysVimStateTest.run();
        SoulKeysVimCommandExecutorTest.run();
        SoulKeysVimVisualBlockTest.run();
        SoulKeysVimJumpListTest.run();
        System.out.println("SoulKeys foundation tests passed.");
    }
}
