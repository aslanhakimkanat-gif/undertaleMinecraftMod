package com.example.undertalefight;

/** Формулы точности и урона. Здесь удобно менять баланс. */
public final class FightMath {
    /** Множитель урона на самом краю полоски. */
    public static final float MIN_MULTIPLIER = 0.25f;
    /** Множитель урона точно в центре. */
    public static final float MAX_MULTIPLIER = 2.0f;

    private FightMath() {}

    /** position: 0 = левый край, 0.5 = центр, 1 = правый край. Результат от 0 до 1. */
    public static float accuracy(float position) {
        return clamp(1f - Math.abs(position - 0.5f) * 2f);
    }

    public static float multiplier(float accuracy) {
        return MIN_MULTIPLIER + (MAX_MULTIPLIER - MIN_MULTIPLIER) * clamp(accuracy);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
