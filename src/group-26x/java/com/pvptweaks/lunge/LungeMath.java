package com.pvptweaks.lunge;

/**
 * Vanilla 1.21.11 rules:
 * Lunge costs 4 exhaustion per enchantment level, every 4 exhaustion takes 1 point
 * (saturation first, then hunger), and Lunge only fires while hunger is above 6.
 *
 * The server never sends the exhaustion value, so we assume the worst case
 * (the bar is already full). Then every lunge costs exactly "level" points,
 * and the counter never promises a lunge you don't have.
 */
public final class LungeMath {
    private static final int MIN_FOOD = 7;

    private LungeMath() {}

    public record Food(int level, float saturation) {
        public boolean canLunge() {
            return level >= MIN_FOOD;
        }

        public Food afterLunge(int lungeLevel) {
            int food = level;
            float sat = saturation;
            for (int i = 0; i < lungeLevel; i++) {
                if (sat > 0) sat = Math.max(sat - 1, 0);
                else food = Math.max(food - 1, 0);
            }
            return new Food(food, sat);
        }
    }

    public static int lungesLeft(Food food, int lungeLevel) {
        if (lungeLevel <= 0) return 0;
        int count = 0;
        while (food.canLunge()) {
            food = food.afterLunge(lungeLevel);
            count++;
        }
        return count;
    }
}
