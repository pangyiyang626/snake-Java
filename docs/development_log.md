# 开发记录（Java 版）

## 1. 实际开发过程

| 日期 | 阶段 | 完成内容 |
| --- | --- | --- |
| 2026-12-04 | 环境确认 | 确认本机没有独立 JDK / IntelliJ，但 PyCharm 自带 JBR 17.0.6，含 `javac` |
| 2026-12-04 | 需求与设计 | 确定中等难度玩法、三档难度、金色果实、存档、分层架构 |
| 2026-12-04 | 核心逻辑 | 完成 `config`、`core` 包，实现移动、碰撞、食物、升级、状态机 |
| 2026-12-04 | 界面 | 完成 `snake.ui`，实现菜单、HUD、暂停、结算、键盘鼠标交互 |
| 2026-12-04 | 存档 | 完成 `ScoreStore`，使用 Properties 和临时文件替换 |
| 2026-12-04 | 测试 | 编写 15 个单元测试，全部通过 |
| 2026-12-04 | 文档与截图 | 完成 README、项目报告、要求对照表、运行截图 |

## 2. 实际验证记录

### 2.1 编译

```bat
javac -encoding UTF-8 -sourcepath src -d out src\snake\Main.java
```

结果：无语法错误。

### 2.2 Java 8 兼容性

```bat
javac --release 8 -encoding UTF-8 -sourcepath src -d out8 src\snake\Main.java
```

结果：通过，说明源码没有使用 Java 9+ 专有语法。

### 2.3 单元测试

```bat
run_tests.bat
```

结果：

```text
通过: 15，失败: 0
ALL_JAVA_TESTS_OK
```

### 2.4 界面冒烟测试

实际操作：

1. 启动主菜单；
2. 选择中等难度；
3. 按方向键开始；
4. 移动约 7 格；
5. 按空格暂停，再继续；
6. 撞墙，出现结算页；
7. 点击“再来一局”，回到准备状态。

结果：全部正常。

## 3. 尚未执行的事项

以下事项按使用者的要求没有执行，不是代码缺陷：

- 没有制作演示视频；
- 没有上传 GitHub；
- 没有创建远程仓库；
- 本机未安装 Git，因此没有本地 commit。

## 4. 如果以后要上传 GitHub：建议的 commit 拆分

为了让老师看到“项目全过程”，不建议把所有文件一次性提交。可以按下面的顺序拆成 8 次提交。每次提交前先确认程序能运行。

### commit 1：初始化

```bat
git init
git add .gitignore README.md
git commit -m "chore: 初始化 Java 项目结构与说明"
```

### commit 2：配置与核心移动

```bat
git add src/snake/Main.java src/snake/config src/snake/core/Cell.java src/snake/core/Direction.java src/snake/core/GameState.java src/snake/core/StepResult.java src/snake/core/SnakeGame.java
git commit -m "feat: 实现贪吃蛇核心移动与碰撞"
```

### commit 3：食物、障碍与升级

如果第 2 次提交时这些功能还没写完，可以在完成后再提交：

```bat
git add src/snake/core/SnakeGame.java
git commit -m "feat: 加入食物、障碍物与升级机制"
```

### commit 4：界面

```bat
git add src/snake/ui
git commit -m "feat: 完成 Swing 菜单与游戏界面"
```

### commit 5：存档

```bat
git add src/snake/storage data/.gitkeep
git commit -m "feat: 加入最高分本地存档"
```

### commit 6：测试

```bat
git add test
git commit -m "test: 补充 15 个单元测试"
```

### commit 7：文档与截图

```bat
git add docs README.md
git commit -m "docs: 完成项目报告、截图与要求对照"
```

### commit 8：边界修复

```bat
git add .
git commit -m "fix: 处理快速转向与暂停定时器等边界问题"
```

### 上传

```bat
git branch -M main
git remote add origin https://github.com/你的用户名/neon-snake-java.git
git push -u origin main
```

## 5. Git 未安装时怎么办

这台电脑当前没有 `git` 命令。若老师要求 commit 记录，需要先安装 Git for Windows：

1. 打开 https://git-scm.com/download/win
2. 下载 64-bit Git for Windows Setup；
3. 安装时保持默认选项；
4. 关闭并重新打开终端 / IDE；
5. 在项目根目录按上面的命令提交。

> 注意：不要为了“补记录”而伪造提交日期。老师更看重真实的开发过程和最终可运行的结果。

## 6. JDK 说明

本机 PATH 中没有 `javac`。项目使用：

```text
E:\pythonstu\pycharm\PyCharm 2022.3.3\jbr\bin\javac.exe
E:\pythonstu\pycharm\PyCharm 2022.3.3\jbr\bin\java.exe
```

`run_game.bat` 和 `run_tests.bat` 会优先使用 PATH 中的 JDK；如果找不到，再使用上面的 JBR 路径。换电脑后如果安装的是标准 JDK 17，脚本会自动使用 PATH 中的 `javac`，不需要改代码。
