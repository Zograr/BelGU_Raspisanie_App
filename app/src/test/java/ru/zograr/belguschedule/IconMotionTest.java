package ru.zograr.belguschedule;

import org.junit.Test;
import static org.junit.Assert.*;

public class IconMotionTest {
    @Test public void refreshFinishesForwardOnAnUprightPairOfArrows() {
        assertEquals(1f, IconMotion.stopAt(0f), 0f);
        for (int i = 0; i <= 100; i++) {
            float turn = i / 100f;
            float target = IconMotion.stopAt(turn);
            assertTrue(target > turn);
            assertTrue(target - turn <= 1f);
            assertEquals(Math.round(target * 2f), target * 2f, 0f);
            assertTrue(IconMotion.stopDuration(turn) <= 460);
            assertTrue(IconMotion.stopDuration(turn) >= 160);
        }
    }

    @Test public void menuDotsRiseInOrderAndAlwaysSettle() {
        for (int i = 0; i < 3; i++) {
            assertEquals(0f, IconMotion.dot(0f, i), 0f);
            assertEquals(0f, IconMotion.dot(1f, i), 0f);
        }
        assertTrue(IconMotion.dot(.2f, 0) > IconMotion.dot(.2f, 1));
        assertEquals(0f, IconMotion.dot(.2f, 2), 0f);
        assertTrue(IconMotion.dot(.8f, 2) > IconMotion.dot(.8f, 1));
    }

    @Test public void directionalNudgeStaysInsideItsBoundsAndReturnsToCenter() {
        assertEquals(0f, IconMotion.nudge(0f), 0f);
        assertEquals(0f, IconMotion.nudge(1f), 0f);
        assertEquals(1f, IconMotion.nudge(.5f), .001f);
        for (int i = 0; i <= 100; i++) {
            float amount = IconMotion.nudge(i / 100f);
            assertTrue(amount >= 0f && amount <= 1f);
        }
    }
}
