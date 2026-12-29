package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysPopupTimingTest {
    private SoulKeysPopupTimingTest() { }

    static void run() {
        check(SoulKeysPopupTiming.dismissStartDelay(900L, 130L) == 770L,
                "exit animation must fit before the maximum popup deadline");
        check(SoulKeysPopupTiming.dismissStartDelay(900L, 1600L) == 0L,
                "slow-motion exits must reserve the entire remaining popup deadline");
        check(SoulKeysPopupTiming.remainingExitDuration(900L, 0L, 1600L) == 900L,
                "a scaled exit may use the full remaining deadline without exceeding it");
        check(SoulKeysPopupTiming.dismissStartDelay(200L, 400L) == 0L,
                "an exit longer than the visibility budget must begin immediately");
        check(SoulKeysPopupTiming.dismissStartDelay(900L, 0L) == 900L,
                "disabled or zero-duration exits must use the complete visibility budget");
        check(SoulKeysPopupTiming.dismissStartDelay(-20L, 100L) == 0L,
                "negative visibility values must not create negative timer delays");
        check(SoulKeysPopupTiming.remainingExitDuration(900L, 800L, 400L) == 100L,
                "exit animations must be shortened to the remaining visibility budget");
        check(SoulKeysPopupTiming.remainingExitDuration(900L, 900L, 130L) == 0L
                        && SoulKeysPopupTiming.remainingExitDuration(900L, 1200L, 130L) == 0L,
                "expired popup deadlines must dismiss without an extra exit delay");
        check(SoulKeysPopupTiming.remainingExitDuration(200L, 0L, 400L) == 200L,
                "short maximum durations must bound even the longest exit animation");
        check(SoulKeysPopupTiming.remainingExitDuration(900L, -1L, -1L) == 0L,
                "invalid elapsed and exit durations must be normalized safely");
    }
}
