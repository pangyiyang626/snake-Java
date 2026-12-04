package snake.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import snake.config.GameConfig;

/** 主窗口。 */
public final class SnakeFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final GamePanel gamePanel;

    public SnakeFrame() {
        setTitle("霓虹贪吃蛇 | Java 课程项目");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);
        setBackground(GameConfig.BG);

        gamePanel = new GamePanel();
        setContentPane(gamePanel);
        setIconImage(createIcon());

        pack();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int x = Math.max(0, (screen.width - getWidth()) / 2);
        int y = Math.max(0, (screen.height - getHeight()) / 2 - 20);
        setLocation(x, y);

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                gamePanel.requestFocusInWindow();
            }
        });
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public void showDemo(String mode) {
        gamePanel.showDemo(mode);
    }

    private static Image createIcon() {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(GameConfig.BG);
        g.fillRoundRect(0, 0, 32, 32, 8, 8);
        g.setColor(GameConfig.SNAKE_BODY);
        g.fillRoundRect(6, 12, 20, 12, 6, 6);
        g.setColor(GameConfig.SNAKE_HEAD);
        g.fillOval(17, 8, 14, 14);
        g.setColor(new Color(0x06281C));
        g.fillOval(23, 12, 3, 3);
        g.fillOval(27, 12, 3, 3);
        g.dispose();
        return image;
    }
}
