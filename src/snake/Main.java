package snake;

import javax.swing.SwingUtilities;

import snake.ui.SnakeFrame;

/**
 * 程序入口。
 *
 * <p>普通运行：java -cp out snake.Main
 * <p>截图演示：java -cp out snake.Main --demo=play
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        final String demo = args.length > 0 && args[0].startsWith("--demo=")
                ? args[0].substring("--demo=".length())
                : null;

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                SnakeFrame frame = new SnakeFrame();
                frame.setVisible(true);
                if (demo != null) {
                    frame.showDemo(demo);
                }
            }
        });
    }
}
