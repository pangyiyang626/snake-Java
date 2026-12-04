package snake.core;

import java.util.Arrays;
import java.util.HashSet;

/**
 * 仅用于截图演示的固定局面。
 *
 * <p>它让 README 和报告中的截图可重复、好看，不参与正常游戏流程。
 */
public final class DemoScenes {

    private DemoScenes() {
    }

    public static void play(SnakeGame game) {
        game.setSnakeForTest(Arrays.asList(
                new Cell(12, 10), new Cell(11, 10), new Cell(10, 10),
                new Cell(10, 11), new Cell(9, 11), new Cell(8, 11)));
        game.setDirectionForTest(Direction.RIGHT);
        game.setObstaclesForTest(new HashSet<Cell>(Arrays.asList(
                new Cell(4, 4), new Cell(5, 4), new Cell(17, 4), new Cell(18, 4),
                new Cell(15, 15), new Cell(16, 15), new Cell(6, 14), new Cell(7, 14))));
        game.setFoodForTest(new Cell(16, 6));
        game.setGoldenFoodForTest(new Cell(19, 13), 38);
        game.setScoreForTest(80);
        game.setBestScoreForTest(120);
        game.setFoodsEatenForTest(6);
        game.setLevelForTest(2, 112);
        game.setStateForTest(GameState.RUNNING);
    }

    public static void over(SnakeGame game) {
        game.setSnakeForTest(Arrays.asList(
                new Cell(23, 9), new Cell(22, 9), new Cell(21, 9),
                new Cell(20, 9), new Cell(19, 9)));
        game.setDirectionForTest(Direction.RIGHT);
        game.setScoreForTest(140);
        game.setBestScoreForTest(140);
        game.setStateForTest(GameState.GAME_OVER);
    }
}
