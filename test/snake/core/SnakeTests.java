package snake.core;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;

import snake.config.Difficulty;
import snake.config.GameConfig;
import snake.storage.ScoreStore;

/**
 * 不依赖第三方测试框架的单元测试。
 *
 * <p>运行方式见 run_tests.bat，或：
 * java -cp out-test snake.core.SnakeTests
 */
public final class SnakeTests {

    private static int passed;
    private static int failed;

    private interface TestCase {
        void run() throws Exception;
    }

    private SnakeTests() {
    }

    public static void main(String[] args) {
        run("初始状态合法", new TestCase() {
            @Override
            public void run() {
                testInitialState();
            }
        });
        run("前进一步", new TestCase() {
            @Override
            public void run() {
                testMoveForward();
            }
        });
        run("吃普通果实增长并计分", new TestCase() {
            @Override
            public void run() {
                testEatFood();
            }
        });
        run("撞墙结束", new TestCase() {
            @Override
            public void run() {
                testWallCollision();
            }
        });
        run("撞障碍物结束", new TestCase() {
            @Override
            public void run() {
                testObstacleCollision();
            }
        });
        run("禁止掉头与一节拍一次转向", new TestCase() {
            @Override
            public void run() {
                testDirectionRules();
            }
        });
        run("金色果实奖励", new TestCase() {
            @Override
            public void run() {
                testGoldenReward();
            }
        });
        run("金色果实过期", new TestCase() {
            @Override
            public void run() {
                testGoldenExpiry();
            }
        });
        run("升级提速并增加障碍", new TestCase() {
            @Override
            public void run() {
                testLevelUp();
            }
        });
        run("暂停冻结", new TestCase() {
            @Override
            public void run() {
                testPause();
            }
        });
        run("本局最高分同步", new TestCase() {
            @Override
            public void run() {
                testBestScore();
            }
        });
        run("存档缺失返回 0", new TestCase() {
            @Override
            public void run() throws Exception {
                testMissingScores();
            }
        });
        run("存档只保留更高分", new TestCase() {
            @Override
            public void run() throws Exception {
                testScorePersistence();
            }
        });
        run("损坏存档容错", new TestCase() {
            @Override
            public void run() throws Exception {
                testCorruptScores();
            }
        });
        run("非法存档值被忽略", new TestCase() {
            @Override
            public void run() throws Exception {
                testInvalidScoreValues();
            }
        });

        System.out.println();
        System.out.println("通过: " + passed + "，失败: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
        System.out.println("ALL_JAVA_TESTS_OK");
    }

    private static void run(String name, TestCase testCase) {
        try {
            testCase.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + error);
            error.printStackTrace(System.out);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static SnakeGame newGame() {
        return new SnakeGame(Difficulty.MEDIUM, 0, new Random(2026));
    }

    private static Cell ahead(SnakeGame game) {
        Cell head = game.getSnake().get(0);
        return new Cell(head.x + 1, head.y);
    }

    private static void testInitialState() {
        SnakeGame game = newGame();
        check(game.getState() == GameState.READY, "初始状态应为 READY");
        check(game.getSnake().size() == 4, "初始蛇长应为 4");
        check(game.getObstacles().size() == 6, "中等难度应有 6 个障碍");
        check(game.getScore() == 0, "初始分数应为 0");
        check(game.getLevel() == 1, "初始等级应为 1");
        check(game.getFood() != null, "应生成普通果实");
        check(!game.getSnake().contains(game.getFood()), "果实不能生成在蛇身上");
        check(!game.getObstacles().contains(game.getFood()), "果实不能生成在障碍上");
        for (Cell cell : game.getSnake()) {
            check(!game.getObstacles().contains(cell), "障碍不能生成在蛇身上");
        }
    }

    private static void testMoveForward() {
        SnakeGame game = newGame();
        game.setFoodForTest(null);
        game.start();
        Cell oldHead = game.getSnake().get(0);
        StepResult result = game.step();
        check(!result.isDied(), "前进一步不应死亡");
        check(game.getSnake().get(0).equals(new Cell(oldHead.x + 1, oldHead.y)),
                "蛇头应向右移动一格");
        check(game.getSnake().size() == 4, "未吃食物时蛇长不变");
    }

    private static void testEatFood() {
        SnakeGame game = newGame();
        game.clearObstaclesForTest();
        game.setFoodForTest(ahead(game));
        game.setGoldenFoodForTest(null, 0);
        game.start();
        StepResult result = game.step();
        check(result.isAteFood(), "应吃到普通果实");
        check(result.getPoints() == 10, "普通果实应 +10");
        check(game.getScore() == 10, "分数应为 10");
        check(game.getFoodsEaten() == 1, "普通果实计数应为 1");
        check(game.getSnake().size() == 5, "吃果实后蛇长 +1");
    }

    private static void testWallCollision() {
        SnakeGame game = newGame();
        game.clearObstaclesForTest();
        game.setFoodForTest(null);
        game.setSnakeForTest(Arrays.asList(
                new Cell(23, 5), new Cell(22, 5), new Cell(21, 5), new Cell(20, 5)));
        game.setDirectionForTest(Direction.RIGHT);
        game.setStateForTest(GameState.RUNNING);
        StepResult result = game.step();
        check(result.isDied(), "撞墙应死亡");
        check(game.getState() == GameState.GAME_OVER, "状态应为 GAME_OVER");
    }

    private static void testObstacleCollision() {
        SnakeGame game = newGame();
        game.setFoodForTest(null);
        game.setSnakeForTest(Arrays.asList(
                new Cell(5, 5), new Cell(4, 5), new Cell(3, 5), new Cell(2, 5)));
        game.setObstaclesForTest(new HashSet<Cell>(Arrays.asList(new Cell(6, 5))));
        game.setDirectionForTest(Direction.RIGHT);
        game.setStateForTest(GameState.RUNNING);
        StepResult result = game.step();
        check(result.isDied(), "撞障碍物应死亡");
        check(game.getState() == GameState.GAME_OVER, "状态应为 GAME_OVER");
    }

    private static void testDirectionRules() {
        SnakeGame game = newGame();
        game.start();
        check(!game.changeDirection(Direction.LEFT), "向右走时不能直接向左");
        check(game.changeDirection(Direction.UP), "应接受向上");
        check(!game.changeDirection(Direction.DOWN), "同一节拍不能再次转向");
        game.step();
        check(!game.changeDirection(Direction.DOWN), "向上走时不能直接向下");
        check(game.changeDirection(Direction.LEFT), "向上走时可以向左");
    }

    private static void testGoldenReward() {
        SnakeGame game = newGame();
        game.clearObstaclesForTest();
        game.setFoodForTest(null);
        game.setGoldenFoodForTest(ahead(game), GameConfig.GOLDEN_TTL_TICKS);
        game.start();
        StepResult result = game.step();
        check(result.isAteGolden(), "应吃到金色果实");
        check(result.getPoints() == 30, "金色果实应 +30");
        check(game.getScore() == 30, "分数应为 30");
        check(game.getGoldenFood() == null, "吃到后金色果实应消失");
        check(game.getSnake().size() == 5, "金色果实同样让蛇变长");
        check(game.getFoodsEaten() == 0, "金色果实不计入升级进度");
    }

    private static void testGoldenExpiry() {
        SnakeGame game = newGame();
        game.setFoodForTest(null);
        game.setGoldenFoodForTest(new Cell(0, 0), 1);
        game.start();
        StepResult result = game.step();
        check(result.isGoldenExpired(), "金色果实应过期");
        check(game.getGoldenFood() == null, "过期后金色果实应消失");
        check(game.getGoldenTtl() == 0, "剩余时间应为 0");
    }

    private static void testLevelUp() {
        SnakeGame game = newGame();
        game.clearObstaclesForTest();
        game.setFoodForTest(ahead(game));
        game.setGoldenFoodForTest(null, 0);
        game.setFoodsEatenForTest(4);
        game.start();
        StepResult result = game.step();
        check(result.isLevelUp(), "第 5 个果实应升级");
        check(game.getLevel() == 2, "等级应为 2");
        check(game.getIntervalMs() == 112, "中等难度 2 级间隔应为 112ms");
        check(game.getObstacles().size() == 1, "升级应增加 1 个障碍");
        check(game.getFoodsEaten() == 5, "普通果实计数应为 5");
    }

    private static void testPause() {
        SnakeGame game = newGame();
        game.setFoodForTest(null);
        game.start();
        game.pause();
        Cell before = game.getSnake().get(0);
        game.step();
        check(game.getSnake().get(0).equals(before), "暂停时蛇不应移动");
        check(game.getState() == GameState.PAUSED, "状态应为 PAUSED");
        game.resume();
        game.step();
        check(!game.getSnake().get(0).equals(before), "继续后蛇应移动");
    }

    private static void testBestScore() {
        SnakeGame game = newGame();
        game.clearObstaclesForTest();
        game.setFoodForTest(ahead(game));
        game.setGoldenFoodForTest(null, 0);
        game.start();
        game.step();
        check(game.getBestScore() == 10, "本局最高分应同步为 10");
    }

    private static void testMissingScores() throws Exception {
        Path dir = Files.createTempDirectory("neon-snake-scores");
        try {
            Map<String, Integer> scores = ScoreStore.load(dir.resolve("missing.properties"));
            check(scores.get(ScoreStore.EASY) == 0, "缺失文件 easy 应为 0");
            check(scores.get(ScoreStore.MEDIUM) == 0, "缺失文件 medium 应为 0");
            check(scores.get(ScoreStore.HARD) == 0, "缺失文件 hard 应为 0");
        } finally {
            deleteTree(dir.toFile());
        }
    }

    private static void testScorePersistence() throws Exception {
        Path dir = Files.createTempDirectory("neon-snake-scores");
        Path file = dir.resolve("scores.properties");
        try {
            ScoreStore.saveScore(ScoreStore.MEDIUM, 60, file);
            check(ScoreStore.load(file).get(ScoreStore.MEDIUM) == 60, "应保存 60");
            ScoreStore.saveScore(ScoreStore.MEDIUM, 20, file);
            check(ScoreStore.load(file).get(ScoreStore.MEDIUM) == 60, "低分不应覆盖");
            ScoreStore.saveScore(ScoreStore.MEDIUM, 90, file);
            check(ScoreStore.load(file).get(ScoreStore.MEDIUM) == 90, "高分应更新");
        } finally {
            deleteTree(dir.toFile());
        }
    }

    private static void testCorruptScores() throws Exception {
        Path dir = Files.createTempDirectory("neon-snake-scores");
        Path file = dir.resolve("scores.properties");
        try {
            Files.write(file, "这不是合法的 properties\nmedium=abc\n".getBytes(StandardCharsets.UTF_8));
            Map<String, Integer> scores = ScoreStore.load(file);
            check(scores.get(ScoreStore.EASY) == 0, "损坏文件 easy 应为 0");
            check(scores.get(ScoreStore.MEDIUM) == 0, "损坏文件 medium 应为 0");
            check(scores.get(ScoreStore.HARD) == 0, "损坏文件 hard 应为 0");
        } finally {
            deleteTree(dir.toFile());
        }
    }

    private static void testInvalidScoreValues() throws Exception {
        Path dir = Files.createTempDirectory("neon-snake-scores");
        Path file = dir.resolve("scores.properties");
        try {
            Files.write(file, ("easy=-5\nmedium=abc\nhard=50\n").getBytes(StandardCharsets.UTF_8));
            Map<String, Integer> scores = ScoreStore.load(file);
            check(scores.get(ScoreStore.EASY) == 0, "负数应被忽略");
            check(scores.get(ScoreStore.MEDIUM) == 0, "非数字应被忽略");
            check(scores.get(ScoreStore.HARD) == 50, "合法值应保留");
        } finally {
            deleteTree(dir.toFile());
        }
    }

    private static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }
}
