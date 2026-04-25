package dev.weng.dynamicisland.animation;

public abstract class Animation {
    private final AnimTimeUtil timerUtil = new AnimTimeUtil();
    private final int duration;
    private final double endPoint;
    private Direction direction;

    protected Animation(int ms, double endPoint) {
        this(ms, endPoint, Direction.FORWARDS);
    }

    protected Animation(int ms, double endPoint, Direction direction) {
        this.duration = ms;
        this.endPoint = endPoint;
        this.direction = direction;
    }

    public boolean finished(Direction direction) {
        return isDone() && this.direction == direction;
    }

    public void reset() {
        timerUtil.reset();
    }

    public boolean isDone() {
        return timerUtil.hasTimeElapsed(duration);
    }

    public Direction getDirection() {
        return direction;
    }

    public Animation setDirection(Direction direction) {
        if (this.direction != direction) {
            this.direction = direction;
            timerUtil.setTime(System.currentTimeMillis() - ((long) duration - Math.min(duration, timerUtil.getTime())));
        }
        return this;
    }

    public double getOutput() {
        if (direction.forwards()) {
            if (isDone()) {
                return endPoint;
            }
            return getEquation((double) timerUtil.getTime() / (double) duration) * endPoint;
        }

        if (isDone()) {
            return 0.0D;
        }

        return (1.0D - getEquation((double) timerUtil.getTime() / (double) duration)) * endPoint;
    }

    protected abstract double getEquation(double x);
}
