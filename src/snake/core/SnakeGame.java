package snake.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import snake.config.Difficulty;
import snake.config.GameConfig;

/**
 * 贪吃蛇核心规则，不依赖 Swing。
 *
 * <p>坐标约定：左上角为 (0,0)，x 向右，y 向下；snake[0] 是蛇头。
 * 把规则和界面分开，既方便阅读，也方便在没有窗口的情况下做单元测试。
 */
public final class SnakeGame {

    private final Difficulty difficulty;
    private final Random random;

    private final List<Cell> snake = new ArrayList<Cell>();
    private final Set<Cell> obstacles = new HashSet<Cell>();

    private Cell food;
    private Cell goldenFood;
    private int goldenTtl;

    private Direction direction;
    private Direction nextDirection;
    private boolean directionLocked;

    private GameState state;
    private int score;
    private int bestScore;
    private int foodsEaten;
    private int level;
    private int intervalMs;

    public SnakeGame(Difficulty difficulty) {
        this(difficulty, 0, new Random());
    }

    public SnakeGame(Difficulty difficulty, int bestScore) {
        this(difficulty, bestScore, new Random());
    }

    public SnakeGame(Difficulty difficulty, int bestScore, Random random) {
        this.difficulty = difficulty;
        this.bestScore = Math.max(0, bestScore);
        this.random = random == null ? new Random() : random;
        reset();
    }

    /** 重新开一局，保留最高分。 */
    public void reset() {
        snake.clear();
        obstacles.clear();
        food = null;
        goldenFood = null;
        goldenTtl = 0;

        int centerX = GameConfig.BOARD_COLS / 2;
        int centerY = GameConfig.BOARD_ROWS / 2;
        snake.add(new Cell(centerX, centerY));
        snake.add(new Cell(centerX - 1, centerY));
        snake.add(new Cell(centerX - 2, centerY));
        snake.add(new Cell(centerX - 3, centerY));

        direction = Direction.RIGHT;
        nextDirection = Direction.RIGHT;
        directionLocked = false;

        score = 0;
        foodsEaten = 0;
        level = 1;
        intervalMs = difficulty.getStartIntervalMs();
        state = GameState.READY;

        placeObstacles(difficulty.getInitialObstacles());
        spawnFood();
    }

    public void start() {
        if (state == GameState.READY) {
            state = GameState.RUNNING;
        }
    }

    public void pause() {
        if (state == GameState.RUNNING) {
            state = GameState.PAUSED;
        }
    }

    public void resume() {
        if (state == GameState.PAUSED) {
            state = GameState.RUNNING;
        }
    }

    /**
     * 请求转向。每个移动节拍最多接受一次转向，且不能直接掉头。
     *
     * @return 是否接受了这次输入
     */
    public boolean changeDirection(Direction newDirection) {
        if (newDirection == null) {
            return false;
        }
        if (state != GameState.READY && state != GameState.RUNNING) {
            return false;
        }
        if (directionLocked) {
            return false;
        }
        if (newDirection == direction) {
            return false;
        }
        if (newDirection == direction.opposite()) {
            return false;
        }
        nextDirection = newDirection;
        directionLocked = true;
        return true;
    }

    /** 让蛇前进一格，并返回本步发生的事件。 */
    public StepResult step() {
        if (state != GameState.RUNNING) {
            return StepResult.NONE;
        }

        direction = nextDirection;
        directionLocked = false;

        Cell head = snake.get(0);
        Cell newHead = head.translate(direction);

        // 1. 撞墙
        if (newHead.x < 0 || newHead.x >= GameConfig.BOARD_COLS
                || newHead.y < 0 || newHead.y >= GameConfig.BOARD_ROWS) {
            state = GameState.GAME_OVER;
            return new StepResult(false, false, true, false, false, false, false, 0);
        }

        // 2. 撞障碍物
        if (obstacles.contains(newHead)) {
            state = GameState.GAME_OVER;
            return new StepResult(false, false, true, false, false, false, false, 0);
        }

        boolean willEatFood = food != null && newHead.equals(food);
        boolean willEatGolden = goldenFood != null && newHead.equals(goldenFood);
        boolean willGrow = willEatFood || willEatGolden;

        // 3. 撞自己。不吃东西时蛇尾会在同一拍让开，所以排除最后一节。
        Set<Cell> body = new HashSet<Cell>(snake);
        if (!willGrow && !snake.isEmpty()) {
            body.remove(snake.get(snake.size() - 1));
        }
        if (body.contains(newHead)) {
            state = GameState.GAME_OVER;
            return new StepResult(false, false, true, false, false, false, false, 0);
        }

        snake.add(0, newHead);

        boolean ateFood = false;
        boolean ateGolden = false;
        boolean levelUp = false;
        boolean goldenSpawned = false;
        int points = 0;

        if (willEatFood) {
            ateFood = true;
            points = 10 + (level - 1) * 2;
            score += points;
            foodsEaten++;
            food = null;

            if (foodsEaten % difficulty.getFoodsPerLevel() == 0) {
                levelUp();
                levelUp = true;
            }
            spawnFood();

            if (foodsEaten % GameConfig.GOLDEN_EVERY == 0) {
                goldenSpawned = spawnGolden();
            }
        } else if (willEatGolden) {
            ateGolden = true;
            points = GameConfig.GOLDEN_SCORE + (level - 1) * 3;
            score += points;
            goldenFood = null;
            goldenTtl = 0;
            // 金色果实让蛇变长，但不计入升级进度
        } else {
            snake.remove(snake.size() - 1);
        }

        boolean expired = false;
        if (goldenFood != null) {
            goldenTtl--;
            if (goldenTtl <= 0) {
                goldenFood = null;
                goldenTtl = 0;
                expired = true;
            }
        }

        if (score > bestScore) {
            bestScore = score;
        }

        return new StepResult(ateFood, ateGolden, false, state == GameState.WON,
                levelUp, goldenSpawned, expired, points);
    }

    private void levelUp() {
        level++;
        intervalMs = Math.max(difficulty.getMinIntervalMs(),
                difficulty.getStartIntervalMs() - (level - 1) * 8);
        if (difficulty.getObstacleGrowth() > 0) {
            placeObstacles(difficulty.getObstacleGrowth());
        }
    }

    private Set<Cell> occupiedCells() {
        Set<Cell> cells = new HashSet<Cell>(snake);
        cells.addAll(obstacles);
        if (food != null) {
            cells.add(food);
        }
        if (goldenFood != null) {
            cells.add(goldenFood);
        }
        return cells;
    }

    private List<Cell> freeCells() {
        Set<Cell> occupied = occupiedCells();
        List<Cell> free = new ArrayList<Cell>();
        for (int y = 0; y < GameConfig.BOARD_ROWS; y++) {
            for (int x = 0; x < GameConfig.BOARD_COLS; x++) {
                Cell cell = new Cell(x, y);
                if (!occupied.contains(cell)) {
                    free.add(cell);
                }
            }
        }
        return free;
    }

    private void placeObstacles(int count) {
        if (count <= 0 || snake.isEmpty()) {
            return;
        }
        Cell head = snake.get(0);
        Set<Cell> blocked = new HashSet<Cell>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                blocked.add(new Cell(head.x + dx, head.y + dy));
            }
        }

        for (int i = 0; i < count; i++) {
            List<Cell> candidates = new ArrayList<Cell>();
            for (Cell cell : freeCells()) {
                if (!blocked.contains(cell)) {
                    candidates.add(cell);
                }
            }
            if (candidates.isEmpty()) {
                return;
            }
            Cell chosen = candidates.get(random.nextInt(candidates.size()));
            obstacles.add(chosen);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    blocked.add(new Cell(chosen.x + dx, chosen.y + dy));
                }
            }
        }
    }

    private void spawnFood() {
        List<Cell> candidates = freeCells();
        if (candidates.isEmpty()) {
            food = null;
            state = GameState.WON;
            return;
        }
        food = candidates.get(random.nextInt(candidates.size()));
    }

    private boolean spawnGolden() {
        if (goldenFood != null) {
            return false;
        }
        List<Cell> candidates = freeCells();
        if (candidates.isEmpty()) {
            return false;
        }
        goldenFood = candidates.get(random.nextInt(candidates.size()));
        goldenTtl = GameConfig.GOLDEN_TTL_TICKS;
        return true;
    }

    // ------------------------------------------------------------------
    // 只读访问器
    // ------------------------------------------------------------------
    public Difficulty getDifficulty() {
        return difficulty;
    }

    public List<Cell> getSnake() {
        return Collections.unmodifiableList(snake);
    }

    public Set<Cell> getObstacles() {
        return Collections.unmodifiableSet(obstacles);
    }

    public Cell getFood() {
        return food;
    }

    public Cell getGoldenFood() {
        return goldenFood;
    }

    public int getGoldenTtl() {
        return goldenTtl;
    }

    public Direction getDirection() {
        return direction;
    }

    public GameState getState() {
        return state;
    }

    public int getScore() {
        return score;
    }

    public int getBestScore() {
        return bestScore;
    }

    public int getFoodsEaten() {
        return foodsEaten;
    }

    public int getLevel() {
        return level;
    }

    public int getIntervalMs() {
        return intervalMs;
    }

    public double getSpeedMultiplier() {
        return difficulty.getStartIntervalMs() / (double) intervalMs;
    }

    public int getLevelProgress() {
        return foodsEaten % difficulty.getFoodsPerLevel();
    }

    // ------------------------------------------------------------------
    // 同包测试使用的状态注入方法
    // 普通游戏流程不会调用它们。
    // ------------------------------------------------------------------
    void clearObstaclesForTest() {
        obstacles.clear();
    }

    void setSnakeForTest(List<Cell> cells) {
        snake.clear();
        snake.addAll(cells);
    }

    void setDirectionForTest(Direction newDirection) {
        direction = newDirection;
        nextDirection = newDirection;
        directionLocked = false;
    }

    void setFoodForTest(Cell newFood) {
        food = newFood;
    }

    void setGoldenFoodForTest(Cell newGolden, int ttl) {
        goldenFood = newGolden;
        goldenTtl = ttl;
    }

    void setObstaclesForTest(Set<Cell> cells) {
        obstacles.clear();
        obstacles.addAll(cells);
    }

    void setFoodsEatenForTest(int value) {
        foodsEaten = value;
    }

    void setStateForTest(GameState newState) {
        state = newState;
    }

    void setScoreForTest(int value) {
        score = value;
    }

    void setBestScoreForTest(int value) {
        bestScore = value;
    }

    void setLevelForTest(int newLevel, int newIntervalMs) {
        level = newLevel;
        intervalMs = newIntervalMs;
    }
}
