package snake.config;

import java.awt.Color;

/** 三档游戏难度。 */
public enum Difficulty {

    EASY("easy", "简单", "节奏舒缓 · 没有障碍", 155, 100, 0, 5, 0, new Color(0x5EEAD4)),
    MEDIUM("medium", "中等", "经典挑战 · 6 个障碍", 120, 65, 6, 5, 1, new Color(0x55F6A7)),
    HARD("hard", "困难", "高速反应 · 12 个障碍", 92, 48, 12, 4, 2, new Color(0xFFC857));

    private final String key;
    private final String label;
    private final String subtitle;
    private final int startIntervalMs;
    private final int minIntervalMs;
    private final int initialObstacles;
    private final int foodsPerLevel;
    private final int obstacleGrowth;
    private final Color accent;

    Difficulty(String key, String label, String subtitle,
               int startIntervalMs, int minIntervalMs, int initialObstacles,
               int foodsPerLevel, int obstacleGrowth, Color accent) {
        this.key = key;
        this.label = label;
        this.subtitle = subtitle;
        this.startIntervalMs = startIntervalMs;
        this.minIntervalMs = minIntervalMs;
        this.initialObstacles = initialObstacles;
        this.foodsPerLevel = foodsPerLevel;
        this.obstacleGrowth = obstacleGrowth;
        this.accent = accent;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public int getStartIntervalMs() {
        return startIntervalMs;
    }

    public int getMinIntervalMs() {
        return minIntervalMs;
    }

    public int getInitialObstacles() {
        return initialObstacles;
    }

    public int getFoodsPerLevel() {
        return foodsPerLevel;
    }

    public int getObstacleGrowth() {
        return obstacleGrowth;
    }

    public Color getAccent() {
        return accent;
    }

    public static Difficulty fromKey(String key) {
        for (Difficulty difficulty : values()) {
            if (difficulty.key.equals(key)) {
                return difficulty;
            }
        }
        return MEDIUM;
    }
}
