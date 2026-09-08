# MyGame

一个使用 Java 编写的原生 Android 塔防游戏项目，包含本地注册登录、个人资料、用户列表和单地图塔防玩法。游戏使用 `SurfaceView` + `Canvas` 绘制，账号与累计金币、等级数据保存在本机 SQLite 数据库中；当前代码没有接入后端服务。

## 快速开始

### 开发环境

| 项目 | 当前配置 |
| --- | --- |
| 应用包名 | `cn.gcc.mygame` |
| 版本 | `1.0`（versionCode `1`） |
| Android Gradle Plugin | `7.2.2` |
| Gradle Wrapper | `7.3.3` |
| Gradle 运行 JDK | JDK 11（本项目已验证的构建环境） |
| Java 源码 / 字节码版本 | Java 8 |
| compileSdk / targetSdk | `31` / `34` |
| 最低运行版本 | Android 8.0（API 26） |

`compileSdk` 和 `targetSdk` 是当前源码中的实际值。项目没有显式指定 Build Tools 版本，由 AGP 选择；本机验证使用已安装的 `30.0.3`。

1. 在 Android Studio 中打开仓库根目录。
2. 安装 JDK 11、Android SDK Platform 31 和 Android SDK Build-Tools 30.0.3。
3. 在 Gradle 设置中选择 JDK 11，再执行 **Sync Project with Gradle Files**。仓库中的 IDE 配置使用本机已注册的 JDK 名称 `11`，其他机器需选择自己的安装项。
4. 通过 Android Studio 配置 SDK 路径，或在根目录创建 `local.properties`：

   ```properties
   sdk.dir=/absolute/path/to/Android/Sdk
   ```

5. 选择 API 26 或更高版本的设备 / 模拟器，运行 `app` 模块。

### 命令行构建

以下命令在仓库根目录执行，将 JDK 路径替换为自己的安装位置：

```bash
export JAVA_HOME=/absolute/path/to/jdk-11
export PATH="$JAVA_HOME/bin:$PATH"
bash gradlew :app:assembleDebug
```

Windows 可在配置好 `JAVA_HOME` 后运行 `gradlew.bat :app:assembleDebug`。首次构建需要联网下载依赖，依赖仓库为 Google Maven 和 Maven Central。

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

安装到已连接的设备：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

当前没有配置 release 签名，发布前需另行配置签名。

## Spine 动画依赖

`app/build.gradle` 已引入 `spine-libgdx 3.6.53.1`、`gdx 1.9.6` 和 `gdx-backend-android 1.9.6`，用于接入 `assets/nvwu.skel`（Spine 3.6.38 导出）。版本采用固定值，升级时需同时验证资源格式与运行库兼容性。

`extractGdxNatives` 任务在 `preBuild` 前将 libGDX native 库提取到 `app/build/generated/gdxJniLibs`，由 Android 构建系统打包到 APK，覆盖 `armeabi-v7a`、`arm64-v8a`、`x86` 和 `x86_64`。生成文件不需要提交。

游戏大厅右上角提供“女巫动画预览”入口。`games/SpinePreviewActivity.java` 承载 libGDX 视图与返回、切换动作按钮，`games/WitchPreview.java` 加载图集和骨骼，循环播放并按初始姿态边界适配画面。动画名称直接读取资源。现有塔防游戏仍使用 Canvas，预览中的女巫尚未接入战斗。

可运行 `bash gradlew :app:testDebugUnitTest --tests cn.gcc.mygame.games.SpineAssetsTest` 检查骨骼解析、图集引用和所有动作的骨骼更新；该测试不创建 GL 上下文，不验证实际画面。

## 页面与使用流程

```mermaid
flowchart LR
    Main[MainActivity 首页] --> Login[Login 登录]
    Login --> Register[Register 注册]
    Register -->|回填账号和密码| Login
    Login -->|登录成功| Start[StartGame 游戏大厅]
    Start -->|点击头像| Profile[PersionInfo 个人资料]
    Profile -->|页面返回按钮保存资料| Start
    Start -->|开始游戏| Game[GameRunning 对局]
    Game -->|页面返回或结束弹窗退出，结算收益| Start
```

- **注册与登录**：在本机数据库创建账号并校验密码。首次启动会创建数据库并插入三条示例用户记录，也可自行注册新账号。
- **游戏大厅**：显示当前用户昵称，提供个人资料和游戏入口。
- **个人资料**：修改昵称、性别，查看累计金币、等级与经验进度；下方用户列表按本机数据库中的点赞数降序排列。修改通过页面左上角返回按钮保存。
- **游戏操作**：点击绿色草地，再点击选中位置上方的一个炮塔图标放置炮塔。炮塔自动向射程内的敌人发射子弹，敌人沿蓝色道路移动。
- **结束与结算**：任一敌人到达红色终点即结束对局。通过游戏页面返回按钮，或结束弹窗中的“退出”，将本局金币与换算后的经验累计到用户记录。

## 项目结构

```text
MyGame/
├── build.gradle                     # 根构建配置、AGP 版本、依赖仓库
├── settings.gradle                  # 项目名与 :app 模块声明
├── gradle.properties                # JVM、AndroidX、Jetifier 设置
├── gradle/wrapper/                   # Gradle Wrapper 及版本配置
├── gradlew / gradlew.bat             # 构建入口
└── app/
    ├── build.gradle                 # SDK、应用版本、依赖、构建类型
    ├── proguard-rules.pro           # 混淆规则（release 当前未启用混淆）
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml  # Activity 注册、启动页、屏幕方向
        │   ├── java/cn/gcc/mygame/
        │   │   ├── MainActivity.java
        │   │   ├── Login.java
        │   │   ├── Register.java
        │   │   ├── StartGame.java
        │   │   ├── PersionInfo.java
        │   │   ├── SQlite/MySQLiteHelper.java
        │   │   ├── fragment/LeftPersion.java
        │   │   ├── adapter/SpinnerAdapter.java
        │   │   └── games/
        │   │       ├── GameRunning.java
        │   │       ├── GameUI.java
        │   │       ├── Map.java
        │   │       └── domain/
        │   │           ├── Sprite.java
        │   │           ├── Enemy.java
        │   │           ├── Tower.java
        │   │           └── Bullet.java
        │   ├── res/                 # XML 布局、图片、字符串、主题
        │   └── assets/              # nvwu 骨骼、图集与图片资源
        ├── test/                    # 本地 JUnit 模板测试
        └── androidTest/             # 设备端模板测试
```

### 核心代码职责

| 文件 | 职责 |
| --- | --- |
| [MainActivity.java](app/src/main/java/cn/gcc/mygame/MainActivity.java) | 应用启动页，跳转登录 |
| [Login.java](app/src/main/java/cn/gcc/mygame/Login.java) / [Register.java](app/src/main/java/cn/gcc/mygame/Register.java) | 使用 `AsyncTask` 查询、写入本地账号，处理注册结果回填 |
| [StartGame.java](app/src/main/java/cn/gcc/mygame/StartGame.java) | 大厅导航，在 `onResume()` 刷新昵称 |
| [PersionInfo.java](app/src/main/java/cn/gcc/mygame/PersionInfo.java) | 资料编辑、金币等级展示、内嵌 RecyclerView 用户列表适配器 |
| [LeftPersion.java](app/src/main/java/cn/gcc/mygame/fragment/LeftPersion.java) | 大厅与资料页共用的头像、昵称 Fragment |
| [SpinnerAdapter.java](app/src/main/java/cn/gcc/mygame/adapter/SpinnerAdapter.java) | 性别下拉框适配器 |
| [MySQLiteHelper.java](app/src/main/java/cn/gcc/mygame/SQlite/MySQLiteHelper.java) | 创建数据库和示例用户，提供按账号查询的方法 |
| [GameRunning.java](app/src/main/java/cn/gcc/mygame/games/GameRunning.java) | 承载游戏 SurfaceView，控制绘制线程、处理结束弹窗与结算 |
| [GameUI.java](app/src/main/java/cn/gcc/mygame/games/GameUI.java) | 游戏主循环、地图、敌人移动、建塔、攻击判定、收益统计和绘制 |
| [Sprite.java](app/src/main/java/cn/gcc/mygame/games/domain/Sprite.java) | 精灵基类，保存位图和中心坐标，绘制自身 |
| [Enemy.java](app/src/main/java/cn/gcc/mygame/games/domain/Enemy.java) | 敌人血量、速度、移动方向 |
| [Tower.java](app/src/main/java/cn/gcc/mygame/games/domain/Tower.java) | 炮塔射程判断 |
| [Bullet.java](app/src/main/java/cn/gcc/mygame/games/domain/Bullet.java) | 子弹朝目标位置移动及到达判断 |

当前是单 `app` 模块，页面中直接执行数据操作，没有独立 Repository / ViewModel 层。游戏状态与绘制主要集中在 `GameUI`。`Map.java` 仅初始化地形数组，尚未接入游戏；实际地图定义在 `GameUI.mapData`。`assets/nvwu*` 资源由独立的女巫动画预览页加载。

## 游戏逻辑

`GameUI` 虽继承 `SurfaceView`，实际持有并绘制的是 `activity_game_running.xml` 中传入的 SurfaceView。Surface 创建时启动 `RenderThread`，每轮处理输入、绘制、生成敌人、移动、命中与发射子弹，扣除本轮耗时后按 10 ms 目标间隔休眠（至少 1 ms）。暂停与 Surface 销毁时等待绘制线程退出，恢复时重新启动，保留本局状态。

计时使用循环次数 `game_time`，并非真实时间差；下面的间隔都以循环次数为准，实际速度受设备绘制耗时影响。

| 规则 | 当前实现 |
| --- | --- |
| 地图 | 固定 7 行 × 12 列；`0` 起点、`1` 草地、`2` 道路、`3` 终点 |
| 格子尺寸 | SurfaceView 宽度除以 12；布局中的 SurfaceView 为 `576dp × 336dp` |
| 刷怪 | 第 0 轮生成首个敌人，之后每 400 轮生成一个 |
| 敌人 | 基础血量 200，生成时乘以 `game_time / 400 + 1`；每轮移动最多 1 px |
| 炮塔 | 三种图片共用同一套规则，射程 300 px；每 100 轮向范围内的敌人发射子弹 |
| 子弹 | 名义移动速度每轮 4 px，坐标按整数更新；命中扣除 25 血量 |
| 击杀收益 | 每个敌人 10 金币；经验增加 `1.2 × (game_time / 400 + 1)`，按击杀时的计数计算 |
| 失败条件 | 任一敌人抵达终点；当前没有通关条件或关卡切换 |

新增地图时主要修改 `GameUI.mapData`，同时检查路径转向和数组边界；调整敌人属性可从 `Enemy` 入手，攻击范围在 `Tower`，命中伤害与发射间隔在 `GameUI`。

## 本地数据

数据库为 `userinfo.db`，版本 `1`，用户表为 `user`。

| 字段 | 含义 / 默认值 |
| --- | --- |
| `id` | 自增主键 |
| `account` | 登录账号 |
| `password` | 当前以明文保存的密码 |
| `sex` | 性别，默认“保密” |
| `name` | 昵称，默认“游客” |
| `likes` | 点赞数，默认 `0` |
| `grade` | 等级与经验合并存储的数值，默认 `0.00`；资料页用整数部分显示等级、小数部分显示经验进度 |
| `money` | 累计金币，默认 `0` |

页面通过 Intent 的 `username` 字段传递的是账号 `account`，不是昵称 `name`。游戏结算逻辑位于 `GameRunning.updateMoneyAndExp()`。清除应用数据会清除本地账号和成绩，再次创建数据库时重新写入示例记录。

## 测试与验证

```bash
# 本地单元测试
bash gradlew :app:testDebugUnitTest

# 设备端测试，需要已连接的设备或模拟器
bash gradlew :app:connectedDebugAndroidTest
```

当前自动化测试包含两个模板用例（`2 + 2 = 4`、应用包名检查）、Spine 资源解析测试和游戏坐标边界测试，尚未覆盖登录注册、数据库操作、游戏规则或生命周期。

2026-09-07 已在 JDK 11 下完成 `:app:assembleDebug` 构建验证。构建成功仅代表编译与打包通过，不代表已完成设备上的功能回归。

建议手动验证：注册并登录 → 修改资料并返回大厅 → 开始游戏并建塔 → 击杀敌人 → 退出后检查金币与等级；另外检查游戏切到后台再恢复、地图边缘点击、错误账号登录等路径。

## 当前限制与待完善项

以下事项来自源码检查，尚未逐项通过设备复现：

- 点赞图标的点击回调为空；三种炮塔尚未区分伤害、价格等属性，也没有建塔扣费与格子占用校验。
- 登录任务在后台关闭 Cursor 后，失败分支仍访问 Cursor，异常路径还可能访问空 Cursor，需要调整结果传递和资源管理。
- 经验结算公式与资料页的等级显示约定需统一；系统返回键没有接入页面返回按钮的结算逻辑。
- 账号密码使用明文存储，存在硬编码示例账号；`account` 没有数据库唯一约束，`onUpgrade()` 尚未实现迁移逻辑。
- 固定游戏画布尺寸和像素射程需要进一步适配不同屏幕。

游戏触摸坐标通过 `GameGrid.cellAt()` 校验，`GameGridTest` 覆盖未初始化、四侧越界、首尾格子与格子分界。输入进入有界队列，由绘制线程统一处理。
