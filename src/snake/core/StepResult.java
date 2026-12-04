package snake.core;

/** 走一步之后发生的事件，界面据此播放提示或进入结算。 */
public final class StepResult {

    public static final StepResult NONE = new StepResult(
            false, false, false, false, false, false, false, 0);

    private final boolean ateFood;
    private final boolean ateGolden;
    private final boolean died;
    private final boolean won;
    private final boolean levelUp;
    private final boolean goldenSpawned;
    private final boolean goldenExpired;
    private final int points;

    StepResult(boolean ateFood, boolean ateGolden, boolean died, boolean won,
               boolean levelUp, boolean goldenSpawned, boolean goldenExpired, int points) {
        this.ateFood = ateFood;
        this.ateGolden = ateGolden;
        this.died = died;
        this.won = won;
        this.levelUp = levelUp;
        this.goldenSpawned = goldenSpawned;
        this.goldenExpired = goldenExpired;
        this.points = points;
    }

    public boolean isAteFood() {
        return ateFood;
    }

    public boolean isAteGolden() {
        return ateGolden;
    }

    public boolean isDied() {
        return died;
    }

    public boolean isWon() {
        return won;
    }

    public boolean isLevelUp() {
        return levelUp;
    }

    public boolean isGoldenSpawned() {
        return goldenSpawned;
    }

    public boolean isGoldenExpired() {
        return goldenExpired;
    }

    public int getPoints() {
        return points;
    }
}
