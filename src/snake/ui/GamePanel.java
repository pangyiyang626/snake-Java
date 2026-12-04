package snake.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import snake.config.Difficulty;
import snake.config.GameConfig;
import snake.core.Cell;
import snake.core.DemoScenes;
import snake.core.Direction;
import snake.core.GameState;
import snake.core.SnakeGame;
import snake.core.StepResult;
import snake.storage.ScoreStore;

/**
 * 游戏主画布：负责绘制、键盘输入、鼠标按钮和定时循环。
 *
 * <p>所有规则都在 SnakeGame 中，这里只负责“画出来”和“把输入传进去”。
 */
public final class GamePanel extends JPanel
        implements KeyListener, MouseListener, MouseMotionListener {

    private static final long serialVersionUID = 1L;

    private enum Align {
        LEFT, CENTER, RIGHT
    }

    private static final class UiButton {
        private final String id;
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final Runnable action;

        private UiButton(String id, int x, int y, int width, int height, Runnable action) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.action = action;
        }

        private boolean contains(int px, int py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private static final int W = GameConfig.WINDOW_WIDTH;
    private static final int H = GameConfig.WINDOW_HEIGHT;

    private final List<UiButton> buttons = new ArrayList<UiButton>();
    private final Timer timer;

    private String screen = "menu";
    private Difficulty selectedDifficulty = Difficulty.MEDIUM;
    private SnakeGame game;
    private Map<String, Integer> scores = new LinkedHashMap<String, Integer>(ScoreStore.load());

    private boolean newRecord;
    private boolean scoreSaved;
    private String hoveredId;
    private String toastText = "";
    private Color toastColor = GameConfig.ACCENT;
    private long toastUntil;

    private int lastToggleKey;
    private long lastToggleAt;

    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(GameConfig.BG);
        setFocusable(true);
        setOpaque(true);

        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);

        timer = new Timer(120, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                onTick();
            }
        });
        timer.setCoalesce(true);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        requestFocusInWindow();
                    }
                });
            }
        });

        showMenu();
    }

    // ------------------------------------------------------------------
    // 页面切换与主循环
    // ------------------------------------------------------------------
    public void showMenu() {
        timer.stop();
        screen = "menu";
        game = null;
        hoveredId = null;
        newRecord = false;
        scoreSaved = false;
        toastText = "";
        toastUntil = 0;
        setCursor(Cursor.getDefaultCursor());
        buttons.clear();
        repaint();
        requestFocusInWindow();
    }

    public void startGame(Difficulty difficulty) {
        timer.stop();
        buttons.clear();
        selectedDifficulty = difficulty;
        game = new SnakeGame(difficulty, getScore(difficulty.getKey()));
        screen = "playing";
        newRecord = false;
        scoreSaved = false;
        hoveredId = null;
        toastText = "";
        toastUntil = 0;
        setCursor(Cursor.getDefaultCursor());
        repaint();
        requestFocusInWindow();
    }

    private void restartGame() {
        startGame(selectedDifficulty);
    }

    private void pauseGame() {
        if (game == null || game.getState() != GameState.RUNNING) {
            return;
        }
        game.pause();
        timer.stop();
        repaint();
    }

    private void resumeGame() {
        if (game == null || game.getState() != GameState.PAUSED) {
            return;
        }
        game.resume();
        repaint();
        startTimer();
        requestFocusInWindow();
    }

    private void startTimer() {
        if (game == null) {
            return;
        }
        timer.setDelay(game.getIntervalMs());
        timer.setInitialDelay(game.getIntervalMs());
        timer.restart();
    }

    private void onTick() {
        if (game == null || !"playing".equals(screen) || game.getState() != GameState.RUNNING) {
            timer.stop();
            return;
        }

        StepResult result = game.step();
        handleStepResult(result);

        if (game.getState() == GameState.GAME_OVER || game.getState() == GameState.WON) {
            finishGame();
            return;
        }

        timer.setDelay(game.getIntervalMs());
        repaint();
    }

    private void handleStepResult(StepResult result) {
        if (result.getPoints() > 0) {
            if (result.isLevelUp()) {
                toastText = "升级！  +" + result.getPoints();
            } else if (result.isAteGolden()) {
                toastText = "金色果实  +" + result.getPoints();
            } else {
                toastText = "+" + result.getPoints();
            }
            toastColor = result.isAteGolden() ? GameConfig.GOLD : GameConfig.ACCENT;
            toastUntil = System.currentTimeMillis() + 800;
        } else if (result.isLevelUp()) {
            toastText = "LEVEL UP";
            toastColor = GameConfig.CYAN;
            toastUntil = System.currentTimeMillis() + 800;
        }
    }

    private void finishGame() {
        timer.stop();
        if (game == null) {
            return;
        }
        if (!scoreSaved) {
            int previous = getScore(game.getDifficulty().getKey());
            scores = new LinkedHashMap<String, Integer>(
                    ScoreStore.saveScore(game.getDifficulty().getKey(), game.getScore()));
            newRecord = game.getScore() > previous && game.getScore() > 0;
            scoreSaved = true;
        }
        toastText = "";
        toastUntil = 0;
        repaint();
    }

    private int getScore(String key) {
        Integer value = scores.get(key);
        return value == null ? 0 : value;
    }

    private void showToastIfNeeded(Graphics2D g) {
        if (toastText.isEmpty() || System.currentTimeMillis() >= toastUntil) {
            return;
        }
        Font font = font(10, true);
        FontMetrics metrics = g.getFontMetrics(font);
        int width = Math.max(108, metrics.stringWidth(toastText) + 34);
        int centerX = GameConfig.BOARD_X + GameConfig.BOARD_WIDTH / 2;
        int top = GameConfig.BOARD_Y + 16;
        fillRound(g, centerX - width / 2, top, width, 32, 16, GameConfig.PANEL);
        strokeRound(g, centerX - width / 2, top, width, 32, 16, toastColor, 1.5f);
        g.setFont(font);
        g.setColor(toastColor);
        int textX = centerX - metrics.stringWidth(toastText) / 2;
        g.drawString(toastText, textX, top + (32 - metrics.getHeight()) / 2 + metrics.getAscent());
    }

    // ------------------------------------------------------------------
    // 绘制入口
    // ------------------------------------------------------------------
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        buttons.clear();

        if ("menu".equals(screen)) {
            drawMenu(g);
        } else {
            drawGame(g);
        }
        g.dispose();
    }

    private void drawMenu(Graphics2D g) {
        drawBackdrop(g);
        drawMenuLeft(g);
        drawMenuPanel(g);
        drawFooter(g);
    }

    private void drawBackdrop(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(8, 20, 25),
                W * 0.72f, H, GameConfig.BG));
        g.fillRect(0, 0, W, H);
        g.setColor(GameConfig.BG_GRID);
        for (int x = 0; x < W; x += 40) {
            g.drawLine(x, 0, x, H);
        }
        for (int y = 0; y < H; y += 40) {
            g.drawLine(0, y, W, y);
        }
        g.setColor(GameConfig.ACCENT_DARK);
        g.fillRect(0, 0, W, 2);
    }

    private void drawMenuLeft(Graphics2D g) {
        text(g, "NEON SNAKE  /  JAVA SWING", 60, 46, 9, true,
                GameConfig.ACCENT, Align.LEFT, true);
        text(g, "霓虹贪吃蛇", 58, 96, 34, true, GameConfig.TEXT, Align.LEFT);
        fillRound(g, 60, 158, 88, 4, 2, GameConfig.ACCENT);
        text(g, "Java 程序设计期末项目 · 中等难度", 60, 180, 12, false,
                GameConfig.CYAN, Align.LEFT);

        text(g, "控制一条不断变长的小蛇，吃掉果实、避开障碍。", 60, 222, 10, false,
                GameConfig.MUTED, Align.LEFT);
        text(g, "每吃 5 个普通果实就会升级，速度也会越来越快。", 60, 242, 10, false,
                GameConfig.MUTED, Align.LEFT);

        drawChip(g, 60, 306, "3 种难度");
        drawChip(g, 174, 306, "金色果实");
        drawChip(g, 288, 306, "本地最高分");

        // 装饰蛇
        Path2D path = new Path2D.Double();
        path.moveTo(74, 512);
        path.lineTo(150, 512);
        path.lineTo(214, 512);
        path.lineTo(214, 462);
        path.lineTo(286, 462);
        path.lineTo(348, 462);
        path.lineTo(348, 414);
        path.lineTo(424, 414);

        g.setStroke(new BasicStroke(32, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(10, 43, 37));
        g.draw(path);
        g.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(GameConfig.SNAKE_BODY);
        g.draw(path);
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(123, 240, 183));
        g.draw(path);

        int hx = 424;
        int hy = 414;
        g.setColor(GameConfig.SNAKE_HEAD);
        g.fillOval(hx - 15, hy - 15, 30, 30);
        g.setColor(new Color(11, 18, 32));
        g.fillOval(hx + 4, hy - 9, 5, 5);
        g.setColor(Color.WHITE);
        g.fillOval(hx + 9, hy - 9, 3, 3);

        // 苹果
        int ax = 470;
        int ay = 414;
        g.setColor(GameConfig.FOOD_DARK);
        g.fillOval(ax - 11, ay - 8, 22, 22);
        g.setColor(GameConfig.FOOD);
        g.fillOval(ax - 13, ay - 11, 22, 22);
        g.setColor(new Color(0xFF9AA4));
        g.fillOval(ax - 8, ay - 7, 5, 5);
        g.setColor(new Color(0x7C4A2C));
        g.setStroke(new BasicStroke(2));
        g.drawLine(ax, ay - 12, ax + 1, ay - 17);
        Path2D leaf = new Path2D.Double();
        leaf.moveTo(ax + 1, ay - 17);
        leaf.lineTo(ax + 14, ay - 20);
        leaf.lineTo(ax + 10, ay - 10);
        leaf.closePath();
        g.setColor(GameConfig.FOOD_LEAF);
        g.fill(leaf);

        text(g, "用最朴素的规则，做出最耐玩的游戏。", 60, 596, 9, false,
                GameConfig.FAINT, Align.LEFT);
    }

    private void drawChip(Graphics2D g, int x, int y, String label) {
        fillRound(g, x, y, 104, 30, 15, GameConfig.PANEL_ALT);
        strokeRound(g, x, y, 104, 30, 15, GameConfig.BORDER, 1f);
        g.setColor(GameConfig.ACCENT);
        g.fillOval(x + 14, y + 12, 6, 6);
        text(g, label, x + 28, y + 7, 8, false, GameConfig.MUTED, Align.LEFT);
    }

    private void drawMenuPanel(Graphics2D g) {
        fillRound(g, 540, 64, 432, 588, 22, GameConfig.PANEL);
        strokeRound(g, 540, 64, 432, 588, 22, GameConfig.BORDER, 1f);
        text(g, "选择难度", 568, 92, 18, true, GameConfig.TEXT, Align.LEFT);
        text(g, "第一次玩建议选择「中等」", 568, 126, 8, false,
                GameConfig.MUTED, Align.LEFT);

        Difficulty[] difficulties = Difficulty.values();
        for (int index = 0; index < difficulties.length; index++) {
            final Difficulty difficulty = difficulties[index];
            int top = 154 + index * 90;
            boolean selected = difficulty == selectedDifficulty;
            String id = "diff_" + difficulty.getKey();
            boolean hover = id.equals(hoveredId);

            Color fill = selected ? GameConfig.CARD_HOVER
                    : (hover ? GameConfig.CARD_HOVER : GameConfig.CARD);
            fillRound(g, 568, top, 376, 72, 14, fill);
            strokeRound(g, 568, top, 376, 72, 14,
                    selected ? difficulty.getAccent() : GameConfig.BORDER,
                    selected ? 2f : 1f);

            if (selected) {
                g.setColor(difficulty.getAccent());
                g.fillOval(589, top + 21, 10, 10);
                g.setColor(GameConfig.PANEL);
                g.fillOval(592, top + 24, 4, 4);
            } else {
                g.setColor(GameConfig.PANEL);
                g.fillOval(589, top + 21, 10, 10);
                g.setColor(GameConfig.FAINT);
                g.drawOval(589, top + 21, 10, 10);
            }

            text(g, difficulty.getLabel(), 610, top + 14, 13, true,
                    GameConfig.TEXT, Align.LEFT);
            text(g, difficulty.getSubtitle(), 610, top + 43, 8, false,
                    GameConfig.MUTED, Align.LEFT);
            text(g, "最高 " + getScore(difficulty.getKey()), 926, top + 16, 8, false,
                    GameConfig.FAINT, Align.RIGHT);
            if (selected) {
                text(g, "已选择", 926, top + 43, 8, false,
                        difficulty.getAccent(), Align.RIGHT);
            }

            buttons.add(new UiButton(id, 568, top, 376, 72, new Runnable() {
                @Override
                public void run() {
                    selectedDifficulty = difficulty;
                    repaint();
                }
            }));
        }

        button(g, "btn_start", 568, 440, 376, 60, "开始游戏  →",
                GameConfig.ACCENT, new Color(0x06281C), 14, null, new Runnable() {
                    @Override
                    public void run() {
                        startGame(selectedDifficulty);
                    }
                });
        text(g, "按 1 / 2 / 3 选择难度 · Enter 开始", 756, 518, 8, false,
                GameConfig.MUTED, Align.CENTER);

        g.setColor(GameConfig.BORDER);
        g.drawLine(568, 550, 944, 550);
        text(g, "棋盘 24 × 20", 568, 568, 8, false, GameConfig.FAINT, Align.LEFT);
        text(g, "每 5 个果实升级", 756, 568, 8, false, GameConfig.FAINT, Align.CENTER);
        text(g, "最高分保存在本地", 944, 568, 8, false, GameConfig.FAINT, Align.RIGHT);

        text(g, "小提示", 568, 600, 9, true, GameConfig.ACCENT, Align.LEFT);
        text(g, "先按方向键出发，空格暂停；", 568, 620, 8, false,
                GameConfig.MUTED, Align.LEFT);
        text(g, "金色果实分数更高，但只会停留一小段时间。", 568, 638, 8, false,
                GameConfig.MUTED, Align.LEFT);
    }

    private void drawGame(Graphics2D g) {
        g.setColor(GameConfig.BG);
        g.fillRect(0, 0, W, H);
        g.setColor(GameConfig.ACCENT_DARK);
        g.fillRect(0, 0, W, 2);

        drawHeader(g);
        drawBoard(g);
        drawSidebar(g);
        drawFooter(g);
        showToastIfNeeded(g);

        if (game == null) {
            return;
        }
        if (game.getState() == GameState.READY) {
            drawReadyOverlay(g);
        } else if (game.getState() == GameState.PAUSED) {
            drawPauseOverlay(g);
        } else if (game.getState() == GameState.GAME_OVER
                || game.getState() == GameState.WON) {
            drawGameOverOverlay(g);
        }
    }

    private void drawHeader(Graphics2D g) {
        text(g, "NEON SNAKE  /  JAVA SWING", 26, 20, 7, true,
                GameConfig.ACCENT, Align.LEFT, true);
        text(g, "霓虹贪吃蛇", 24, 34, 18, true, GameConfig.TEXT, Align.LEFT);
        if (game == null) {
            return;
        }

        int best = Math.max(game.getBestScore(), getScore(game.getDifficulty().getKey()));
        text(g, "最高分  " + best, 804, 42, 8, false, GameConfig.MUTED, Align.RIGHT);
        fillRound(g, 824, 28, 152, 34, 17, GameConfig.PANEL_ALT);
        strokeRound(g, 824, 28, 152, 34, 17, game.getDifficulty().getAccent(), 1f);
        g.setColor(game.getDifficulty().getAccent());
        g.fillOval(840, 41, 8, 8);
        text(g, game.getDifficulty().getLabel() + "难度", 858, 36, 9, true,
                GameConfig.TEXT, Align.LEFT);
    }

    private void drawBoard(Graphics2D g) {
        fillRound(g, 18, 91, 689, 578, 14, new Color(0x050B14));
        fillRound(g, 14, 86, 690, 578, 14, new Color(0x0A1424));
        strokeRound(g, 14, 86, 690, 578, 14, GameConfig.BORDER, 1f);
        g.setColor(new Color(0x08111F));
        g.fillRect(GameConfig.BOARD_X, GameConfig.BOARD_Y,
                GameConfig.BOARD_WIDTH, GameConfig.BOARD_HEIGHT);

        g.setColor(GameConfig.GRID);
        for (int col = 1; col < GameConfig.BOARD_COLS; col++) {
            int x = GameConfig.BOARD_X + col * GameConfig.CELL_SIZE;
            g.drawLine(x, GameConfig.BOARD_Y, x,
                    GameConfig.BOARD_Y + GameConfig.BOARD_HEIGHT);
        }
        for (int row = 1; row < GameConfig.BOARD_ROWS; row++) {
            int y = GameConfig.BOARD_Y + row * GameConfig.CELL_SIZE;
            g.drawLine(GameConfig.BOARD_X, y,
                    GameConfig.BOARD_X + GameConfig.BOARD_WIDTH, y);
        }

        int corner = 18;
        g.setColor(GameConfig.ACCENT);
        g.setStroke(new BasicStroke(3));
        // 左上
        g.drawLine(GameConfig.BOARD_X, GameConfig.BOARD_Y,
                GameConfig.BOARD_X + corner, GameConfig.BOARD_Y);
        g.drawLine(GameConfig.BOARD_X, GameConfig.BOARD_Y,
                GameConfig.BOARD_X, GameConfig.BOARD_Y + corner);
        // 右上
        int right = GameConfig.BOARD_X + GameConfig.BOARD_WIDTH;
        g.drawLine(right, GameConfig.BOARD_Y, right - corner, GameConfig.BOARD_Y);
        g.drawLine(right, GameConfig.BOARD_Y, right, GameConfig.BOARD_Y + corner);
        // 左下
        int bottom = GameConfig.BOARD_Y + GameConfig.BOARD_HEIGHT;
        g.drawLine(GameConfig.BOARD_X, bottom,
                GameConfig.BOARD_X + corner, bottom);
        g.drawLine(GameConfig.BOARD_X, bottom,
                GameConfig.BOARD_X, bottom - corner);
        // 右下
        g.drawLine(right, bottom, right - corner, bottom);
        g.drawLine(right, bottom, right, bottom - corner);

        if (game == null) {
            return;
        }
        drawObstacles(g);
        drawGoldenFood(g);
        drawFood(g);
        drawSnake(g);
    }

    private void drawObstacles(Graphics2D g) {
        for (Cell cell : game.getObstacles()) {
            int x = GameConfig.BOARD_X + cell.x * GameConfig.CELL_SIZE + 2;
            int y = GameConfig.BOARD_Y + cell.y * GameConfig.CELL_SIZE + 2;
            int size = GameConfig.CELL_SIZE - 4;
            g.setColor(new Color(0x040810));
            g.fillRoundRect(x + 2, y + 3, size, size, 5, 5);
            g.setColor(GameConfig.OBSTACLE);
            g.fillRoundRect(x, y, size, size, 5, 5);
            g.setColor(GameConfig.OBSTACLE_EDGE);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(x, y, size, size, 5, 5);
            g.setColor(GameConfig.OBSTACLE_LINE);
            g.drawLine(x + 7, y + 7, x + size - 7, y + size - 7);
            g.drawLine(x + 7, y + size - 7, x + size - 7, y + 7);
        }
    }

    private void drawFood(Graphics2D g) {
        if (game.getFood() == null) {
            return;
        }
        int cx = cellCenterX(game.getFood());
        int cy = cellCenterY(game.getFood());
        double pulse = 1.1 * Math.sin(System.currentTimeMillis() / 180.0);
        double radius = 7.8 + pulse;

        g.setColor(new Color(0x03070D));
        g.fillOval((int) (cx - radius + 2), (int) (cy - radius + 3),
                (int) (radius * 2), (int) (radius * 2));
        g.setColor(GameConfig.FOOD);
        g.fillOval((int) (cx - radius), (int) (cy - radius),
                (int) (radius * 2), (int) (radius * 2));
        g.setColor(new Color(0xFF9AA4));
        g.fillOval(cx - 5, cy - 5, 4, 4);
        g.setColor(new Color(0x7C4A2C));
        g.setStroke(new BasicStroke(2));
        g.drawLine(cx, (int) (cy - radius), cx + 1, (int) (cy - radius - 4));

        Path2D leaf = new Path2D.Double();
        leaf.moveTo(cx + 1, cy - radius - 4);
        leaf.lineTo(cx + 9, cy - radius - 6);
        leaf.lineTo(cx + 6, cy - radius);
        leaf.closePath();
        g.setColor(GameConfig.FOOD_LEAF);
        g.fill(leaf);
    }

    private void drawGoldenFood(Graphics2D g) {
        if (game.getGoldenFood() == null) {
            return;
        }
        int cx = cellCenterX(game.getGoldenFood());
        int cy = cellCenterY(game.getGoldenFood());

        g.setColor(new Color(255, 200, 87, 35));
        g.fillOval(cx - 15, cy - 15, 30, 30);
        g.setColor(GameConfig.GOLD_DARK);
        g.fillOval(cx - 13, cy - 13, 26, 26);

        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            double radius = (i % 2 == 0) ? 10 : 4.6;
            double px = cx + Math.cos(angle) * radius;
            double py = cy + Math.sin(angle) * radius;
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g.setColor(GameConfig.GOLD);
        g.fill(star);
        g.setColor(new Color(0xFFE2A0));
        g.setStroke(new BasicStroke(1));
        g.draw(star);

        double ratio = Math.max(0.0, Math.min(1.0,
                game.getGoldenTtl() / (double) GameConfig.GOLDEN_TTL_TICKS));
        if (ratio > 0) {
            g.setColor(GameConfig.GOLD);
            g.setStroke(new BasicStroke(2));
            g.drawArc(cx - 12, cy - 12, 24, 24, 90, -(int) (359.9 * ratio));
        }
    }

    private void drawSnake(Graphics2D g) {
        List<Cell> snake = game.getSnake();
        int count = snake.size();
        if (count == 0) {
            return;
        }

        for (int index = count - 1; index >= 0; index--) {
            Cell cell = snake.get(index);
            int x = GameConfig.BOARD_X + cell.x * GameConfig.CELL_SIZE;
            int y = GameConfig.BOARD_Y + cell.y * GameConfig.CELL_SIZE;
            int inset = (index == 0) ? 2 : 3;
            int size = GameConfig.CELL_SIZE - inset * 2;

            if (index == 0) {
                g.setColor(GameConfig.SNAKE_HEAD);
                g.fillRoundRect(x + inset, y + inset, size, size, 7, 7);
            } else {
                float ratio = count == 1 ? 0f : index / (float) (count - 1);
                g.setColor(blend(GameConfig.SNAKE_BODY, GameConfig.SNAKE_TAIL, ratio));
                g.fillRoundRect(x + inset, y + inset, size, size, 7, 7);
                g.setColor(new Color(143, 245, 194));
                g.drawLine(x + inset + 4, y + inset + 1,
                        x + GameConfig.CELL_SIZE - inset - 4, y + inset + 1);
            }
        }

        Cell head = snake.get(0);
        int cx = cellCenterX(head);
        int cy = cellCenterY(head);
        Direction direction = game.getDirection();
        int dx = direction.getDx();
        int dy = direction.getDy();
        int px = -dy;
        int py = dx;
        for (int sign = -1; sign <= 1; sign += 2) {
            int ex = cx + dx * 4 + px * 5 * sign;
            int ey = cy + dy * 4 + py * 5 * sign;
            g.setColor(new Color(0xF7FFFB));
            g.fillOval(ex - 3, ey - 3, 6, 6);
            g.setColor(new Color(0x06281C));
            g.fillOval(ex - 1 + dx, ey - 1 + dy, 3, 3);
        }
    }

    private void drawSidebar(Graphics2D g) {
        if (game == null) {
            return;
        }
        int x = GameConfig.SIDEBAR_X;
        int width = GameConfig.SIDEBAR_WIDTH;
        int best = Math.max(game.getBestScore(), getScore(game.getDifficulty().getKey()));

        drawCard(g, x, 88, width, 116, "得分", "SCORE");
        text(g, String.format("%03d", game.getScore()), x + 18, 128, 30, true,
                GameConfig.ACCENT, Align.LEFT, true);
        text(g, "最高分  " + best, x + 18, 178, 9, false,
                GameConfig.MUTED, Align.LEFT);

        drawCard(g, x, 216, width, 102, "等级与速度", "LEVEL");
        text(g, "Lv." + game.getLevel(), x + 18, 244, 20, true,
                GameConfig.TEXT, Align.LEFT, true);
        text(g, String.format("%.1fx", game.getSpeedMultiplier()), x + width - 18, 246,
                17, true, GameConfig.CYAN, Align.RIGHT, true);
        int barX = x + 18;
        int barWidth = width - 36;
        fillRound(g, barX, 284, barWidth, 6, 3, new Color(0x07101E));
        float ratio = game.getLevelProgress() / (float) game.getDifficulty().getFoodsPerLevel();
        if (ratio > 0) {
            fillRound(g, barX, 284, Math.max(6, (int) (barWidth * ratio)), 6, 3,
                    GameConfig.ACCENT);
        }
        text(g, "再吃 " + (game.getDifficulty().getFoodsPerLevel()
                        - game.getLevelProgress()) + " 个果实升级",
                x + 18, 296, 7, false, GameConfig.FAINT, Align.LEFT);

        drawCard(g, x, 330, width, 108, "金色果实", "BONUS");
        if (game.getGoldenFood() != null) {
            text(g, "已出现 · 限时 +30", x + 18, 358, 9, true,
                    GameConfig.GOLD, Align.LEFT);
            fillRound(g, x + 18, 380, barWidth, 6, 3, new Color(0x07101E));
            double goldenRatio = Math.max(0.0, Math.min(1.0,
                    game.getGoldenTtl() / (double) GameConfig.GOLDEN_TTL_TICKS));
            if (goldenRatio > 0) {
                fillRound(g, x + 18, 380, (int) (barWidth * goldenRatio), 6, 3,
                        GameConfig.GOLD);
            }
            text(g, "剩余约 " + game.getGoldenTtl() + " 拍", x + 18, 394, 7, false,
                    GameConfig.FAINT, Align.LEFT);
        } else {
            text(g, "每吃 5 个普通果实出现", x + 18, 358, 8, false,
                    GameConfig.MUTED, Align.LEFT);
            text(g, "吃到可 +30 分并变长", x + 18, 380, 8, false,
                    GameConfig.MUTED, Align.LEFT);
            text(g, "错过就要再等 5 个", x + 18, 402, 7, false,
                    GameConfig.FAINT, Align.LEFT);
        }

        drawCard(g, x, 450, width, 108, "图例", "LEGEND");
        drawLegendRow(g, x, 480, GameConfig.FOOD, "普通果实", "+10 分");
        drawLegendRow(g, x, 504, GameConfig.GOLD, "金色果实", "+30 分");
        drawLegendRow(g, x, 528, GameConfig.OBSTACLE_EDGE, "障碍物", "撞击结束");

        drawCard(g, x, 570, width, 94, "操作", "KEYS");
        text(g, "方向键 / WASD", x + 18, 598, 8, false, GameConfig.TEXT, Align.LEFT);
        text(g, "移动", x + width - 18, 598, 8, false, GameConfig.MUTED, Align.RIGHT);
        text(g, "SPACE / P", x + 18, 620, 8, false, GameConfig.TEXT, Align.LEFT);
        text(g, "暂停", x + width - 18, 620, 8, false, GameConfig.MUTED, Align.RIGHT);
        text(g, "R / ESC", x + 18, 642, 8, false, GameConfig.TEXT, Align.LEFT);
        text(g, "重开 / 菜单", x + width - 18, 642, 8, false,
                GameConfig.MUTED, Align.RIGHT);
    }

    private void drawCard(Graphics2D g, int x, int y, int width, int height,
                          String title, String english) {
        fillRound(g, x + 2, y + 3, width, height, 13, new Color(0x040912));
        fillRound(g, x, y, width, height, 13, GameConfig.CARD);
        strokeRound(g, x, y, width, height, 13, GameConfig.BORDER, 1f);
        text(g, title, x + 18, y + 14, 8, true, GameConfig.MUTED, Align.LEFT);
        text(g, english, x + width - 18, y + 14, 7, false,
                GameConfig.FAINT, Align.RIGHT, true);
    }

    private void drawLegendRow(Graphics2D g, int x, int y, Color color,
                               String name, String effect) {
        g.setColor(color);
        g.fillOval(x + 20, y - 5, 10, 10);
        text(g, name, x + 40, y - 8, 8, false, GameConfig.TEXT, Align.LEFT);
        text(g, effect, x + GameConfig.SIDEBAR_WIDTH - 18, y - 8, 8, false,
                GameConfig.MUTED, Align.RIGHT);
    }

    private void drawFooter(Graphics2D g) {
        text(g, "方向键 / WASD 移动    SPACE 暂停    R 重开    ESC 菜单",
                24, 680, 8, false, GameConfig.FAINT, Align.LEFT);
        text(g, "Java Swing 实现 · 课程项目", W - 24, 680, 8, false,
                GameConfig.FAINT, Align.RIGHT);
    }

    private void drawReadyOverlay(Graphics2D g) {
        fillRound(g, 156, 312, 408, 96, 18, GameConfig.PANEL);
        strokeRound(g, 156, 312, 408, 96, 18, GameConfig.ACCENT, 2f);
        text(g, "准备出发", 360, 330, 18, true, GameConfig.TEXT, Align.CENTER);
        text(g, "按方向键 / WASD 开始", 360, 367, 9, false,
                GameConfig.ACCENT, Align.CENTER);
        text(g, "空格暂停 · R 重开", 360, 388, 7, false,
                GameConfig.FAINT, Align.CENTER);
    }

    private void drawPauseOverlay(Graphics2D g) {
        g.setColor(GameConfig.OVERLAY);
        g.fillRect(0, 0, W, H);
        fillRound(g, 280, 218, 440, 264, 20, GameConfig.PANEL);
        strokeRound(g, 280, 218, 440, 264, 20, GameConfig.BORDER, 1f);
        text(g, "游戏已暂停", 500, 244, 20, true, GameConfig.TEXT, Align.CENTER);
        text(g, "休息一下，回来继续破纪录。", 500, 286, 9, false,
                GameConfig.MUTED, Align.CENTER);
        button(g, "btn_resume", 320, 324, 360, 50, "继续游戏  (SPACE)",
                GameConfig.ACCENT, new Color(0x06281C), 11, null, new Runnable() {
                    @Override
                    public void run() {
                        resumeGame();
                    }
                });
        button(g, "btn_menu_pause", 320, 386, 360, 44, "返回菜单  (ESC)",
                GameConfig.PANEL_ALT, GameConfig.TEXT, 10, GameConfig.BORDER,
                new Runnable() {
                    @Override
                    public void run() {
                        showMenu();
                    }
                });
        text(g, "按 P 也可以继续", 500, 446, 7, false,
                GameConfig.FAINT, Align.CENTER);
    }

    private void drawGameOverOverlay(Graphics2D g) {
        boolean won = game.getState() == GameState.WON;
        g.setColor(GameConfig.OVERLAY);
        g.fillRect(0, 0, W, H);
        fillRound(g, 250, 150, 500, 400, 22, GameConfig.PANEL);
        strokeRound(g, 250, 150, 500, 400, 22, GameConfig.BORDER, 1f);

        text(g, won ? "完美通关！" : "游戏结束", 500, 178, 24, true,
                won ? GameConfig.ACCENT : GameConfig.DANGER, Align.CENTER);
        text(g, "本局得分", 500, 226, 8, false, GameConfig.MUTED, Align.CENTER);
        text(g, String.valueOf(game.getScore()), 500, 246, 38, true,
                GameConfig.TEXT, Align.CENTER, true);

        int best = Math.max(game.getBestScore(), getScore(game.getDifficulty().getKey()));
        text(g, "最高分  " + best, 500, 316, 9, false,
                GameConfig.MUTED, Align.CENTER);

        if (newRecord) {
            fillRound(g, 414, 346, 172, 28, 14, new Color(0x1C3528));
            strokeRound(g, 414, 346, 172, 28, 14, GameConfig.ACCENT, 1f);
            text(g, "NEW RECORD · 新纪录", 500, 351, 7, true,
                    GameConfig.ACCENT, Align.CENTER);
        } else {
            text(g, "再来一局，试试超过它。", 500, 352, 8, false,
                    GameConfig.FAINT, Align.CENTER);
        }

        button(g, "btn_restart", 284, 398, 202, 56, "再来一局  (R)",
                GameConfig.ACCENT, new Color(0x06281C), 10, null,
                new Runnable() {
                    @Override
                    public void run() {
                        restartGame();
                    }
                });
        button(g, "btn_menu_over", 514, 398, 202, 56, "返回菜单  (ESC)",
                GameConfig.PANEL_ALT, GameConfig.TEXT, 10, GameConfig.BORDER,
                new Runnable() {
                    @Override
                    public void run() {
                        showMenu();
                    }
                });
        text(g, "按 Enter 也可以立即重开", 500, 478, 7, false,
                GameConfig.FAINT, Align.CENTER);
    }

    // ------------------------------------------------------------------
    // 小工具：字体、文字、圆角矩形、颜色
    // ------------------------------------------------------------------
    private static Font font(int size, boolean bold) {
        return new Font(GameConfig.CN_FONT, bold ? Font.BOLD : Font.PLAIN, size);
    }

    private static Font monoFont(int size, boolean bold) {
        return new Font(GameConfig.MONO_FONT, bold ? Font.BOLD : Font.PLAIN, size);
    }

    private static void text(Graphics2D g, String value, int x, int topY,
                             int size, boolean bold, Color color, Align align) {
        text(g, value, x, topY, size, bold, color, align, false);
    }

    private static void text(Graphics2D g, String value, int x, int topY,
                             int size, boolean bold, Color color, Align align,
                             boolean mono) {
        Font font = mono ? monoFont(size, bold) : font(size, bold);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int drawX = x;
        if (align == Align.CENTER) {
            drawX = x - metrics.stringWidth(value) / 2;
        } else if (align == Align.RIGHT) {
            drawX = x - metrics.stringWidth(value);
        }
        g.setColor(color);
        g.drawString(value, drawX, topY + metrics.getAscent());
    }

    private void button(Graphics2D g, String id, int x, int y, int width, int height,
                        String label, Color fill, Color textColor, int fontSize,
                        Color outline, Runnable action) {
        boolean hover = id.equals(hoveredId);
        Color drawFill = hover ? lighten(fill, 0.09f) : fill;
        fillRound(g, x, y, width, height, 12, drawFill);
        if (outline != null) {
            strokeRound(g, x, y, width, height, 12, outline, 1f);
        }

        Font font = font(fontSize, true);
        FontMetrics metrics = g.getFontMetrics(font);
        g.setFont(font);
        g.setColor(textColor);
        int textX = x + (width - metrics.stringWidth(label)) / 2;
        int textY = y + (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(label, textX, textY);
        buttons.add(new UiButton(id, x, y, width, height, action));
    }

    private static void fillRound(Graphics2D g, int x, int y, int width, int height,
                                  int radius, Color color) {
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(x, y, width, height, radius, radius));
    }

    private static void strokeRound(Graphics2D g, int x, int y, int width, int height,
                                    int radius, Color color, float widthPx) {
        g.setColor(color);
        g.setStroke(new BasicStroke(widthPx));
        g.draw(new RoundRectangle2D.Double(x, y, width, height, radius, radius));
    }

    private static Color lighten(Color color, float amount) {
        int r = Math.min(255, Math.round(color.getRed() + 255 * amount));
        int g = Math.min(255, Math.round(color.getGreen() + 255 * amount));
        int b = Math.min(255, Math.round(color.getBlue() + 255 * amount));
        return new Color(r, g, b, color.getAlpha());
    }

    private static Color blend(Color from, Color to, float ratio) {
        float t = Math.max(0f, Math.min(1f, ratio));
        int r = Math.round(from.getRed() + (to.getRed() - from.getRed()) * t);
        int g = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t);
        int b = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t);
        return new Color(r, g, b);
    }

    private static int cellCenterX(Cell cell) {
        return GameConfig.BOARD_X + cell.x * GameConfig.CELL_SIZE
                + GameConfig.CELL_SIZE / 2;
    }

    private static int cellCenterY(Cell cell) {
        return GameConfig.BOARD_Y + cell.y * GameConfig.CELL_SIZE
                + GameConfig.CELL_SIZE / 2;
    }

    // ------------------------------------------------------------------
    // 键盘
    // ------------------------------------------------------------------
    @Override
    public void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        if (isToggleKey(code) && isRepeatedToggle(code)) {
            return;
        }

        if ("menu".equals(screen)) {
            handleMenuKey(code);
        } else {
            handleGameKey(code);
        }
    }

    private void handleMenuKey(int code) {
        Difficulty[] values = Difficulty.values();
        if (code == KeyEvent.VK_1) {
            selectedDifficulty = Difficulty.EASY;
            repaint();
        } else if (code == KeyEvent.VK_2) {
            selectedDifficulty = Difficulty.MEDIUM;
            repaint();
        } else if (code == KeyEvent.VK_3) {
            selectedDifficulty = Difficulty.HARD;
            repaint();
        } else if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W
                || code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            int index = selectedDifficulty.ordinal();
            selectedDifficulty = values[(index + values.length - 1) % values.length];
            repaint();
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S
                || code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            int index = selectedDifficulty.ordinal();
            selectedDifficulty = values[(index + 1) % values.length];
            repaint();
        } else if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
            startGame(selectedDifficulty);
        }
    }

    private void handleGameKey(int code) {
        if (game == null) {
            return;
        }
        Direction direction = directionForKey(code);

        if (game.getState() == GameState.READY) {
            if (direction != null) {
                game.changeDirection(direction);
                game.start();
                startTimer();
                repaint();
            } else if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER) {
                game.start();
                startTimer();
                repaint();
            } else if (code == KeyEvent.VK_ESCAPE) {
                showMenu();
            }
            return;
        }

        if (game.getState() == GameState.RUNNING) {
            if (direction != null) {
                game.changeDirection(direction);
            } else if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_P) {
                pauseGame();
            } else if (code == KeyEvent.VK_R) {
                restartGame();
            } else if (code == KeyEvent.VK_ESCAPE) {
                showMenu();
            }
            return;
        }

        if (game.getState() == GameState.PAUSED) {
            if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_P) {
                resumeGame();
            } else if (code == KeyEvent.VK_R) {
                restartGame();
            } else if (code == KeyEvent.VK_ESCAPE) {
                showMenu();
            }
            return;
        }

        if (game.getState() == GameState.GAME_OVER || game.getState() == GameState.WON) {
            if (code == KeyEvent.VK_R || code == KeyEvent.VK_ENTER
                    || code == KeyEvent.VK_SPACE) {
                restartGame();
            } else if (code == KeyEvent.VK_ESCAPE) {
                showMenu();
            }
        }
    }

    private static Direction directionForKey(int code) {
        switch (code) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                return Direction.UP;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                return Direction.DOWN;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                return Direction.LEFT;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                return Direction.RIGHT;
            default:
                return null;
        }
    }

    private static boolean isToggleKey(int code) {
        return code == KeyEvent.VK_SPACE || code == KeyEvent.VK_P
                || code == KeyEvent.VK_R || code == KeyEvent.VK_ESCAPE
                || code == KeyEvent.VK_ENTER;
    }

    private boolean isRepeatedToggle(int code) {
        long now = System.nanoTime();
        if (code == lastToggleKey && now - lastToggleAt < 250000000L) {
            return true;
        }
        lastToggleKey = code;
        lastToggleAt = now;
        return false;
    }

    // ------------------------------------------------------------------
    // 鼠标
    // ------------------------------------------------------------------
    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }
        requestFocusInWindow();
        for (UiButton button : buttons) {
            if (button.contains(event.getX(), event.getY())) {
                button.action.run();
                return;
            }
        }
    }

    @Override
    public void mouseMoved(MouseEvent event) {
        UiButton target = null;
        for (UiButton button : buttons) {
            if (button.contains(event.getX(), event.getY())) {
                target = button;
                break;
            }
        }
        String newHover = target == null ? null : target.id;
        boolean changed = (newHover == null && hoveredId != null)
                || (newHover != null && !newHover.equals(hoveredId));
        if (changed) {
            hoveredId = newHover;
            setCursor(newHover == null
                    ? Cursor.getDefaultCursor()
                    : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            repaint();
        }
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        // 拖拽不参与交互，保留空实现以满足 MouseMotionListener。
    }

    @Override
    public void mouseExited(MouseEvent event) {
        if (hoveredId != null) {
            hoveredId = null;
            setCursor(Cursor.getDefaultCursor());
            repaint();
        }
    }

    @Override
    public void mousePressed(MouseEvent event) {
    }

    @Override
    public void mouseReleased(MouseEvent event) {
    }

    @Override
    public void mouseEntered(MouseEvent event) {
    }

    @Override
    public void keyTyped(KeyEvent event) {
    }

    @Override
    public void keyReleased(KeyEvent event) {
    }

    // ------------------------------------------------------------------
    // 截图演示（仅开发用）
    // ------------------------------------------------------------------
    public void showDemo(String mode) {
        if ("play".equals(mode)) {
            startGame(Difficulty.MEDIUM);
            DemoScenes.play(game);
            scores.put("medium", 120);
            screen = "playing";
            timer.stop();
            repaint();
        } else if ("over".equals(mode)) {
            startGame(Difficulty.MEDIUM);
            DemoScenes.over(game);
            scores.put("medium", 100);
            newRecord = true;
            scoreSaved = true;
            screen = "playing";
            timer.stop();
            repaint();
        } else {
            showMenu();
        }
    }
}
