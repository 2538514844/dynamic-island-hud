package dev.weng.dynamicisland.animation;

public final class AnimationUtil {
    private static long delta;

    private AnimationUtil() {
    }

    public static void setDelta(long delta) {
        AnimationUtil.delta = delta;
    }

    public static float smooth(float current, float target, float speed) {
        long deltaTime = Math.max(delta, 1L);
        float scaledSpeed = Math.abs(target - current) * speed;
        float difference = current - target;
        float smoothing = Math.max(scaledSpeed * (deltaTime / 16.0F), 0.15F);

        if (difference > scaledSpeed) {
            return Math.max(current - smoothing, target);
        }
        if (difference < -scaledSpeed) {
            return Math.min(current + smoothing, target);
        }
        return target;
    }

    public static double smooth(double current, double target, double speed) {
        long deltaTime = Math.max(delta, 1L);
        double scaledSpeed = Math.abs(target - current) * speed;
        double difference = current - target;
        double smoothing = Math.max(scaledSpeed * (deltaTime / 16.0D), 0.15D);

        if (difference > scaledSpeed) {
            return Math.max(current - smoothing, target);
        }
        if (difference < -scaledSpeed) {
            return Math.min(current + smoothing, target);
        }
        return target;
    }
}
