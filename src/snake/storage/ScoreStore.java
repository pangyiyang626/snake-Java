package snake.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 最高分存档。
 *
 * <p>使用 Java 标准库的 Properties 格式，文件很小，读取失败时会安全地返回全 0。
 * 先写临时文件再替换，避免程序在写入时被关闭导致存档损坏。
 */
public final class ScoreStore {

    public static final String EASY = "easy";
    public static final String MEDIUM = "medium";
    public static final String HARD = "hard";

    private static final String[] KEYS = {EASY, MEDIUM, HARD};

    private ScoreStore() {
    }

    public static Path defaultFile() {
        // 双击 bat 时工作目录就是项目根目录；IntelliJ 运行通常也是项目根目录。
        Path workingDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
        if (Files.isDirectory(workingDir.resolve("src"))) {
            return workingDir.resolve("data").resolve("high_scores.properties");
        }

        // 退而求其次：从编译输出目录（out / out-test）的上一级定位项目根目录。
        try {
            Path location = Paths.get(
                    ScoreStore.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path root = Files.isDirectory(location) ? location.getParent() : location.getParent();
            return root.resolve("data").resolve("high_scores.properties");
        } catch (URISyntaxException | RuntimeException exception) {
            return Paths.get("data", "high_scores.properties");
        }
    }

    public static Map<String, Integer> load() {
        return load(defaultFile());
    }

    public static Map<String, Integer> load(Path file) {
        Map<String, Integer> result = emptyScores();
        if (file == null || !Files.isRegularFile(file)) {
            return result;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        } catch (IOException | IllegalArgumentException exception) {
            return result;
        }

        for (String key : KEYS) {
            String raw = properties.getProperty(key);
            if (raw == null) {
                continue;
            }
            try {
                int value = Integer.parseInt(raw.trim());
                if (value >= 0) {
                    result.put(key, value);
                }
            } catch (NumberFormatException ignored) {
                // 损坏的单个字段按 0 处理，不影响其他难度
            }
        }
        return result;
    }

    public static Map<String, Integer> saveScore(String difficultyKey, int score) {
        return saveScore(difficultyKey, score, defaultFile());
    }

    /** 只在分数更高时写入，并返回更新后的全部最高分。 */
    public static Map<String, Integer> saveScore(String difficultyKey, int score, Path file) {
        Map<String, Integer> scores = load(file);
        if (!scores.containsKey(difficultyKey) || score <= scores.get(difficultyKey)) {
            return scores;
        }

        scores.put(difficultyKey, score);
        Properties properties = new Properties();
        for (String key : KEYS) {
            properties.setProperty(key, String.valueOf(scores.get(key)));
        }

        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temp)) {
                properties.store(output, "Neon Snake high scores");
            }
            try {
                Files.move(temp, file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            // 存档失败不应该影响游戏本身
        }

        return scores;
    }

    private static Map<String, Integer> emptyScores() {
        Map<String, Integer> result = new LinkedHashMap<String, Integer>();
        for (String key : KEYS) {
            result.put(key, 0);
        }
        return result;
    }
}
