package snake.config;

import java.awt.Color;

/**
 * 全局配置：棋盘尺寸、窗口尺寸、颜色和字体。
 *
 * <p>把所有“魔法数字”集中在这里，界面和规则代码只引用常量。
 */
public final class GameConfig {

    private GameConfig() {
        // 工具类不需要实例
    }

    // 棋盘：24 x 20 格，每格 28 像素
    public static final int BOARD_COLS = 24;
    public static final int BOARD_ROWS = 20;
    public static final int CELL_SIZE = 28;
    public static final int BOARD_WIDTH = BOARD_COLS * CELL_SIZE;   // 672
    public static final int BOARD_HEIGHT = BOARD_ROWS * CELL_SIZE;  // 560

    // 窗口：1000 x 700，适配 1280 x 800 及以上的屏幕
    public static final int WINDOW_WIDTH = 1000;
    public static final int WINDOW_HEIGHT = 700;
    public static final int BOARD_X = 24;
    public static final int BOARD_Y = 96;
    public static final int SIDEBAR_X = 712;
    public static final int SIDEBAR_WIDTH = 264;

    // 特殊果实
    public static final int GOLDEN_EVERY = 5;
    public static final int GOLDEN_TTL_TICKS = 55;
    public static final int GOLDEN_SCORE = 30;

    // 字体：Windows 自带微软雅黑；如果系统没有，Java 会自动回退
    public static final String CN_FONT = "Microsoft YaHei UI";
    public static final String MONO_FONT = "Consolas";

    // 深色霓虹配色
    public static final Color BG = new Color(0x070D19);
    public static final Color BG_GRID = new Color(0x0C1526);
    public static final Color PANEL = new Color(0x0F1B2D);
    public static final Color PANEL_ALT = new Color(0x122238);
    public static final Color CARD = new Color(0x101E33);
    public static final Color CARD_HOVER = new Color(0x162944);
    public static final Color GRID = new Color(0x14263D);
    public static final Color BORDER = new Color(0x223A5A);
    public static final Color TEXT = new Color(0xEAF3FF);
    public static final Color MUTED = new Color(0x8CA3BF);
    public static final Color FAINT = new Color(0x5A718E);
    public static final Color ACCENT = new Color(0x55F6A7);
    public static final Color ACCENT_DARK = new Color(0x1C7A55);
    public static final Color CYAN = new Color(0x5EEAD4);
    public static final Color BLUE = new Color(0x3B82F6);
    public static final Color SNAKE_HEAD = new Color(0xB9FFD6);
    public static final Color SNAKE_BODY = new Color(0x3EE58B);
    public static final Color SNAKE_TAIL = new Color(0x0B6B57);
    public static final Color FOOD = new Color(0xFF5E6C);
    public static final Color FOOD_DARK = new Color(0xC92C44);
    public static final Color FOOD_LEAF = new Color(0x55F6A7);
    public static final Color GOLD = new Color(0xFFC857);
    public static final Color GOLD_DARK = new Color(0x8A6420);
    public static final Color OBSTACLE = new Color(0x1D2A42);
    public static final Color OBSTACLE_EDGE = new Color(0x6D5BD0);
    public static final Color OBSTACLE_LINE = new Color(0x33415C);
    public static final Color DANGER = new Color(0xFF6B81);
    public static final Color OVERLAY = new Color(3, 7, 13, 210);
}
