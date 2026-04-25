package dev.weng.dynamicisland.animation.impl;

import dev.weng.dynamicisland.animation.Animation;
import dev.weng.dynamicisland.animation.Direction;

public final class EaseOutExpo extends Animation {
    public EaseOutExpo(int ms, double endPoint) {
        super(ms, endPoint);
    }

    public EaseOutExpo(int ms, double endPoint, Direction direction) {
        super(ms, endPoint, direction);
    }

    @Override
    protected double getEquation(double x) {
        return x >= 1.0D ? 1.0D : 1.0D - Math.pow(2.0D, -10.0D * x);
    }
}
