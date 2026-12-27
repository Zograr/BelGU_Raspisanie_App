package ru.zograr.belguschedule;

/** Time is normalized to [0, 1]. The refresh artwork repeats every half-turn. */
final class IconMotion {
    private IconMotion() {}

    static float stopAt(float turn) {
        // A fast reply still gets one full turn. Avoid a jump just before a boundary.
        return turn < .85f ? 1f : 1.5f;
    }

    static int stopDuration(float turn) {
        return 160 + Math.round(300 * (stopAt(turn) - turn));
    }

    static float nudge(float time) {
        return time <= 0f || time >= 1f ? 0f : 4f * time * (1f - time);
    }

    static float dot(float time, int index) {
        return nudge((time - index * .18f) / .64f);
    }
}
