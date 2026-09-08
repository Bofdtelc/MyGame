# MyGame 项目结构与 GameUI 源码讲解

> 分析日期：2026-09-08。依据当前工作区源码，包括尚未提交的 `GameUI`、`GameRunning`、`GameGrid` 等改动。本文用于项目介绍、代码走读和演示；描述的是现有实现，改进建议单独列出。本次仅整理文档，未执行构建或设备测试。

## 1. 开场：这个项目做了什么

MyGame 是一个 Java 编写的原生 Android 单地图塔防项目。用户可以在本机注册、登录、修改资料，进入游戏后放置炮塔，自动攻击沿道路前进的敌人，并在指定退出入口结算金币和经验。大厅还提供一个独立的女巫 Spine 动画预览页。

可以这样介绍：

> “项目分为账号资料、塔防对局和动画预览三部分。账号资料使用 Android 页面和 SQLite；塔防使用 SurfaceView 和 Canvas，由独立线程持续推进游戏；动画预览使用 libGDX 和 Spine。今天重点讲 GameUI 如何把地图、输入、移动、攻击和绘制串成一局游戏。”

当前只有一个 `app` 模块，没有后端服务，也没有独立的 Repository、ViewModel 或游戏引擎模块。下文的分层是按职责归纳，不代表仓库已经拆出了这些模块。

## 2. 项目目录与技术组成

```text
MyGame/
├── README.md                         使用说明与构建入口
├── settings.gradle                   声明项目和 :app 模块
├── build.gradle                      AGP 插件版本、依赖仓库
├── gradle.properties                 Gradle JVM、AndroidX、Jetifier 设置
├── gradle/wrapper/                    Gradle Wrapper 版本和启动依赖
├── gradlew / gradlew.bat              Linux / Windows 构建入口
├── docs/项目结构与GameUI讲解.md        本文
└── app/
    ├── build.gradle                  SDK、依赖、native 库打包配置
    ├── proguard-rules.pro            混淆规则文件
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml  Activity、启动页、屏幕方向
        │   ├── java/cn/gcc/mygame/
        │   │   ├── MainActivity.java       首页
        │   │   ├── Login.java              登录
        │   │   ├── Register.java           注册
        │   │   ├── StartGame.java          游戏大厅
        │   │   ├── PersionInfo.java        个人资料、用户列表
        │   │   ├── SQlite/MySQLiteHelper.java
        │   │   ├── fragment/LeftPersion.java
        │   │   ├── adapter/SpinnerAdapter.java
        │   │   └── games/
        │   │       ├── GameRunning.java    对局 Activity、生命周期、结算
        │   │       ├── GameUI.java         游戏状态、输入、循环和绘制
        │   │       ├── GameGrid.java       坐标边界与格子换算
        │   │       ├── Map.java            尚未接入的地图类
        │   │       ├── SpinePreviewActivity.java  动画预览容器
        │   │       ├── WitchPreview.java   Spine 加载和渲染
        │   │       └── domain/
        │   │           ├── Sprite.java    图片、中心坐标、绘制
        │   │           ├── Enemy.java     敌人血量、速度、方向
        │   │           ├── Tower.java     炮塔射程判定
        │   │           └── Bullet.java    子弹追踪与到达判定
        │   ├── res/
        │   │   ├── layout/          页面、Fragment、列表项布局
        │   │   ├── drawable/        背景、敌人、炮塔、子弹、图标
        │   │   ├── values/          字符串、颜色、主题
        │   │   ├── values-night/    夜间主题
        │   │   └── mipmap-*/        多密度应用图标
        │   └── assets/              nvwu.skel、nvwu.atlas、两张 PNG
        ├── test/                    JUnit：格子边界、Spine 资源、模板测试
        └── androidTest/             设备端包名模板测试
```

`.idea/` 是 IDE 配置；`.gradle/`、各级 `build/` 是缓存或生成产物；`local.properties` 用来记录本机 SDK 路径。这些不属于游戏业务结构。

| 项目 | 当前源码配置 | 作用 |
| --- | --- | --- |
| 应用 ID / 版本 | `cn.gcc.mygame` / `1.0`，versionCode 1 | 安装标识与版本 |
| Java | 源码和字节码级别 Java 8 | 业务代码语言配置 |
| AGP / Gradle | 7.2.2 / 7.3.3 | Android 构建工具链 |
| SDK | min 26、compile 31、target 34 | 安装下限、编译 API、目标行为配置 |
| Android UI | AppCompat、Material、ConstraintLayout | 页面和控件 |
| 本地存储 | SQLiteOpenHelper | 本机账号与累计成绩 |
| 塔防画面 | SurfaceView、Canvas、Bitmap | 绘制地图和游戏对象 |
| 动画预览 | spine-libgdx 3.6.53.1、libGDX 1.9.6 | 骨骼动画预览 |

`app/build.gradle` 的 `extractGdxNatives` 在 `preBuild` 前提取四种 ABI 的 libGDX `.so`，输出到 `app/build/generated/gdxJniLibs` 并打包。release 当前未开启混淆，也没有在此配置中声明 release 签名。

## 3. 页面流程与职责

```mermaid
flowchart LR
    Main[MainActivity 首页] --> Login[Login 登录]
    Login --> Register[Register 注册]
    Register -->|回填账号密码| Login
    Login -->|验证成功| Lobby[StartGame 大厅]
    Lobby --> Profile[PersionInfo 资料]
    Profile -->|页面返回按钮保存| Lobby
    Lobby --> Game[GameRunning 对局]
    Game -->|页面返回或结束弹窗退出并结算| Lobby
    Lobby --> Preview[SpinePreviewActivity 动画预览]
```

| 类 | 讲解重点 | 对应布局 |
| --- | --- | --- |
| `MainActivity` | Manifest 中的启动页，按钮进入登录 | `activity_main.xml` |
| `Login` | `LoginTask` 在后台查询账号、比较密码；成功进入大厅 | `activity_login.xml` |
| `Register` | 判空、查重、插入用户，通过 Activity result 回填登录页 | `activity_register.xml` |
| `StartGame` | 头像进入资料，开始按钮进入对局，预览按钮打开 Spine；`onResume()` 刷新昵称 | `activity_start_game.xml` |
| `PersionInfo` | 修改昵称和性别、展示金币和等级，内嵌 `HomeAdapter` 展示按点赞数降序的本地用户列表 | `activity_persion_info.xml` |
| `LeftPersion` | 加载共用头像和昵称区域，内容读写由宿主页面处理 | `left_personal.xml` |
| `SpinnerAdapter` | 性别选项适配，复用列表项 View | `adapter_spinner.xml` |
| `GameRunning` | 取得布局中的 SurfaceView，创建 GameUI，响应暂停、结束和退出 | `activity_game_running.xml` |
| `SpinePreviewActivity` | 代码创建按钮和 GL 视图，提供动作切换与返回 | 无独立 XML，动态布局 |

页面间 Intent 的 `username` 实际传递数据库的 **账号 `account`**，昵称是另一字段 `name`。登录、注册为竖屏，其余已声明页面为横屏。

## 4. 数据保存：什么会留下来

源码入口：[MySQLiteHelper.java](../app/src/main/java/cn/gcc/mygame/SQlite/MySQLiteHelper.java)。数据库名 `userinfo.db`，版本 1，表名 `user`；首次建表插入三条示例记录。

| 字段 | 含义 |
| --- | --- |
| `id` | 自增主键 |
| `account` / `password` | 账号 / 明文密码 |
| `name` / `sex` | 昵称 / 性别，默认“游客” / “保密” |
| `likes` | 点赞数，默认 0 |
| `money` | 累计金币，默认 0 |
| `grade` | 等级与经验合并存储的数值，默认 0.00 |

资料页将 `grade` 的整数部分显示为等级，小数部分乘 100 显示为经验进度；达到 1000 后显示等级 999、满进度。游戏内的塔、敌人、子弹、时间和当前选中格只保存在 `GameUI` 内存中，没有存档或进程重建恢复逻辑。

## 5. GameUI 在整个项目中的位置

源码入口：[GameUI.java](../app/src/main/java/cn/gcc/mygame/games/GameUI.java)，当前共 455 行。

```mermaid
flowchart TD
    Activity[GameRunning] -->|创建、启停| UI[GameUI]
    Surface[布局中的 SurfaceView] -->|Surface 回调、触摸| UI
    UI -->|锁定并提交画布| Holder[SurfaceHolder / Canvas]
    UI --> Grid[GameGrid 坐标检查]
    UI --> Enemy[Enemy]
    UI --> Tower[Tower]
    UI --> Bullet[Bullet]
    Enemy --> Sprite[Sprite 基类]
    Tower --> Sprite
    Bullet --> Sprite
    UI -->|结束监听| Activity
    Activity -->|结算金币和经验| DB[MySQLiteHelper / SQLite]
```

最容易误读的一点：**GameUI 虽然继承 SurfaceView，但实际绘制的是构造参数传入的 SurfaceView。**

`GameRunning` 先通过 `findViewById(R.id.suv_game)` 取得布局控件，再调用 `new GameUI(this, surfaceView)`。`GameUI` 从传入控件取得 Holder，并把触摸监听也装到该控件上；新建的 GameUI 对象本身没有添加到页面布局中。因此，它在当前代码里主要承担游戏控制和渲染管理职责，不能把它理解成 XML 中直接声明的自定义 View。

### 5.1 按职责阅读字段

| 分组 | 关键字段 | 作用 |
| --- | --- | --- |
| 绘图入口 | `surfaceView`、`surfaceHolder` | 接收输入，取得与提交 Canvas |
| 生命周期 | `resumed`、`surfaceReady` | 页面是否恢复、Surface 是否存在 |
| 线程状态 | `isRunning`、`renderThread` | 是否继续循环、当前绘制线程 |
| 对局终态 | `gameOver` | 一旦结束，拒绝再次启动本局 |
| 输入队列 | `touches` | 容量 32，UI 线程投递、绘制线程消费 |
| 地图坐标 | `mapData`、`TILE_SIZE` | 地形与格子像素大小 |
| 特殊位置 | `start_point`、`end_point`、`onclicked_point` | 起点、终点、待建塔位置的中心坐标 |
| 游戏对象 | `enemies`、`towers`、`bullets` | 当前对象集合 |
| 命中关联 | `bulletTargets` | 按子弹对象身份关联目标 Enemy |
| 对局数值 | `game_time`、`money`、`exp` | 更新次数、金币、经验 |
| 绘制缓存 | 四个 Paint、五张 Bitmap、HUD 文本缓存 | 减少循环中重复创建和格式化 |

`isRunning`、`gameOver`、`money`、`exp` 使用 `volatile` 保证跨线程可见性。集合没有因此变成线程安全容器；它们主要依赖“游戏对象由绘制线程统一修改”的安排。

### 5.2 方法导航

行号对应本次分析快照，后续修改可能移动，查找时优先使用方法名。

| 行号 | 方法 / 代码段 | 适合讲什么 |
| --- | --- | --- |
| 49–78 | `setRunning`、`startRendering`、`stopRendering` | 启停条件、等待线程退出 |
| 91–116 | 构造方法 | 地图、画笔、输入监听初始化 |
| 119–141 | Surface 三个回调 | Surface 就绪、尺寸初始化、销毁 |
| 143–150 | `loadBitmaps` | 延迟加载与位图复用 |
| 152–181 | `RenderThread` | 游戏循环、画布提交、计时 |
| 183–238 | `updateAndDraw` | 一帧的完整游戏规则 |
| 240–255 | `drawPreview`、`findStartAndEndPoint` | 建塔预览、地图坐标转换 |
| 257–299 | `drawMap`、`drawHudValue` | 地形绘制与顶部状态文字 |
| 301–392 | `drawEnemy` | 判方向、移动、画血量和敌人 |
| 395–411 | `picture` | 图片等比缩放 |
| 413–421 | 结束监听接口与 setter | 通知宿主 Activity |
| 424–454 | `handleTouch`、`isRoad`、`processTouch` | 输入排队、道路检查、两步建塔 |

## 6. GameUI 运行过程详解

### 6.1 启动与暂停：两个条件汇合后才能运行

开始绘制需要同时满足：Activity 已恢复、Surface 已创建、格子尺寸有效、游戏尚未结束、没有现存绘制线程。

```text
GameRunning.onCreate()
  └─ 创建 GameUI，注册结束监听
GameRunning.onResume()
  └─ setRunning(true) → resumed = true → 尝试启动
surfaceCreated()
  └─ surfaceReady = true
surfaceChanged(width, height)
  ├─ 先停止旧线程
  ├─ 首次初始化 TILE_SIZE、起终点、选中圆描边宽度
  └─ 尝试启动 RenderThread
```

回调先后可能不同，`startRendering()` 的条件检查负责汇合。`surfaceCreated()` 自身只设置标志，并不直接启动线程。

`onPause()` 或 `surfaceDestroyed()` 触发停止：先令 `isRunning=false`，再 `interrupt()` 唤醒可能正在休眠的线程，用 `join()` 等待线程退出，最后清空触摸队列。这样恢复时不会保留上一条绘制线程继续操作游戏集合。

暂停不会清空已有塔、敌人和收益；同一 GameUI 对象恢复时继续原局。Surface 重建也保留首次确定的格子尺寸，避免对象坐标突然错位；但 Surface 真实尺寸改变后不会重新缩放整局。Activity 或进程重建则不具备这种内存保留能力。

### 6.2 地图：数组下标和屏幕坐标如何对应

实际地图在构造方法的 `mapData` 中，固定 **7 行 × 12 列**，通过 `mapData[row][column]` 访问；`Map.java` 没有参与这条链路，其注释与地形约定也不能用来解释当前地图。

| 数字 | 地形 | 绘制颜色 | 用途 |
| --- | --- | --- | --- |
| 0 | 起点 | 白色 | 生成敌人 |
| 1 | 草地 | 绿色 | 选择建塔位置 |
| 2 | 道路 | 蓝色 | 敌人前进 |
| 3 | 终点 | 红色 | 敌人到达即失败 |

下图列从左到右、行从上到下，均从 0 开始。`.` 是草地，`=` 是道路，`S` / `E` 是起终点。

```text
       0 1 2 3 4 5 6 7 8 9 A B   （A=10，B=11）
row 0  . . . . . . . . . . . .
row 1  . S = = = = = = = = . .
row 2  . . . . . . . . . = . .
row 3  . . = = = = = = . = = .
row 4  . . = . . . . = . . = .
row 5  . E = . . . . = = = = .
row 6  . . . . . . . . . . . .
```

以 `(列, 行)` 表示，路线转折点是：

```text
(1,1) → (9,1) → (9,3) → (10,3) → (10,5)
      → (7,5) → (7,3) → (2,3) → (2,5) → (1,5)
```

首次尺寸计算与换算公式：

```java
TILE_SIZE = Math.min(width / 12, height / 7);
centerX = column * TILE_SIZE + TILE_SIZE / 2;
centerY = row * TILE_SIZE + TILE_SIZE / 2;
column = x / TILE_SIZE;
row = y / TILE_SIZE;
```

这里使用整数除法。假设 Surface 实际为 **576×336 像素**，格子就是 48 像素，起点中心是 `(72,72)`，终点中心是 `(72,264)`。XML 写的是 `576dp × 336dp`，在不同密度设备上并不等于这个像素示例。

地图从画布左上角绘制，未使用的右侧或底部区域保留黑色背景。`GameGrid.cellAt()` 在换算前检查无效尺寸、负坐标，并拒绝超出行列的坐标，返回 `row * columns + column` 或 `-1`。

### 6.3 游戏循环：每一轮实际发生什么

`RenderThread.run()` 在进入循环前加载位图；循环条件是 `isRunning && !gameOver`。每轮先记录时间，再 `lockCanvas()`。只有拿到非空 Canvas，才消费触摸并更新游戏；`finally` 中调用 `unlockCanvasAndPost()` 提交画面。

```mermaid
flowchart TD
    A[记录本轮开始时间] --> B[lockCanvas]
    B --> C{Canvas 非空?}
    C -->|是| D[处理队列中的触摸]
    D --> E[updateAndDraw]
    E --> F[finally 提交画布]
    C -->|否| G[检查结束通知]
    F --> G
    G --> H[扣除本轮耗时后休眠，至少 1 ms]
    H --> I{仍运行且未结束?}
    I -->|是| A
    I -->|否| J[退出线程]
```

`updateAndDraw()` 的顺序非常重要：

1. 黑色清屏，画地图和 HUD。
2. 在 `game_time % 400 == 0` 时生成敌人。
3. 画选中圆与三种炮塔预览。
4. 遍历敌人：移除已经死亡的敌人并奖励；其余移动、绘制，检查是否到终点。
5. 遍历已有子弹：清理失效目标，推进子弹，命中扣血或绘制。
6. 绘制炮塔，在 `game_time % 100 == 0` 时向射程内活着的敌人发射子弹。
7. `game_time++`。

这一顺序意味着：HUD 显示的是本轮更新前的数值；新子弹从下一轮开始移动；本轮被子弹击杀的敌人通常在下一轮才移除并发放奖励。敌人到终点后，本轮剩余子弹和炮塔逻辑仍会执行，但不会进入下一轮。

休眠公式是 `max(1, 10 - 本轮耗时)` 毫秒。**`game_time` 是成功取得画布后执行的更新次数，并非真实毫秒或秒。** 100 次约一秒只在每轮约 10 ms 时成立；绘图较慢或获取不到画布时，模拟速度也会下降。HUD 的时间是 `game_time / 100`，不要介绍为精确计时器。

### 6.4 敌人生成和移动

首次更新时 `game_time=0`，立即生成敌人，此后每 400 次更新生成一个。血量公式为：

```text
出生血量 = 200 × (game_time / 400 + 1)   // 整数除法
生成时点：0、400、800、1200……
对应血量：200、400、600、800……
```

`drawEnemy()` 同时承担移动和绘制。它先从敌人的中心坐标算出所在格子以及格内偏移，再根据当前方向选择是否转弯。

| 当前方向 | 保持前进的判断 | 需要转弯时的检查顺序 |
| --- | --- | --- |
| 向右 | 右侧是道路，或尚未到当前格中心 | 下、上 |
| 向左 | 左侧是道路，或尚未到当前格中心 | 下、上 |
| 向上 | 上侧是道路，或尚未到当前格中心 | 右、左 |
| 向下 | 下侧是道路，或尚未到当前格中心 | 右、左 |
| 初始空方向 | 检查相邻道路 | 右、左、下、上 |

`isRoad()` 先校验数组边界，再判断地形值是否 `>=2`，所以终点可走、起点不被视为可回走道路。选定方向后，每轮默认移动 1 px，并对到格子中心的距离作限幅；修改的是敌人原有 `Point`。随后画血量数字，再调用 `Enemy.drawSelf()` 画图片。

这是针对当前连续路线的局部转向规则，没有 BFS、A* 或预计算路径。添加岔路、死路或新地图时，需要重新检查转向优先级和路径有效性，不能仅凭数组合法就保证敌人能到终点。

### 6.5 触摸到建塔：一个两步交互

`handleTouch()` 仅接收运行中、未结束时的 `ACTION_DOWN`。坐标来自实际 SurfaceView 的本地坐标系，转换为整数 Point 后投递到容量 32 的队列。`offer()` 不会等待空位，队列满时该次点击被丢弃。

绘制线程在帧开始取出输入，调用 `processTouch()`：

```text
无选中位置
  ├─ 点击地图外：忽略
  ├─ 点击道路或起终点：不选中
  └─ 点击草地：记住该格中心，显示上方三种炮塔

已有选中位置
  ├─ 点击上方左 / 中 / 右格：在原草地格创建对应图片的 Tower
  ├─ 点击其他地图内格子：取消选中
  └─ 点击地图外：直接返回，保留当前选中
```

三个图标中心分别位于 `(选中x-T, 选中y-T)`、`(选中x, 选中y-T)`、`(选中x+T, 选中y-T)`，`T` 为格子大小。左、中、右对应 `tower1`、`tower3`、`tower2`。

例如选择 `(列5, 行4)` 的草地后，再点击 `(列5, 行3)` 就会把中间图标对应的炮塔放到 `(5,4)`。第二次点击按“选项格子”识别，不要求选项所在格本身是草地。

建塔没有扣费，没有格子占用记录，也没有修改 `mapData`，因此同一草地可以叠放多座塔。第一行的选项会画到画布上方且无法通过地图边界校验点击；左右边缘也可能缺少一个选项。这是当前交互限制。

### 6.6 炮塔攻击与子弹追踪

`Tower.IsCreateBullet()` 计算塔和敌人中心之间的欧氏距离，转为整数后与 `300` 比较。三种塔只区分图片，共用同一射程和伤害规则。

每当 `game_time % 100 == 0`，**每座塔会对射程内的每个存活敌人各发一颗子弹**。没有“只攻击最近敌人”的目标筛选，也没有每座塔独立冷却计时，发射节奏统一由全局计数决定。

```java
Bullet bullet = new Bullet(
    bulletBitmap,
    new Point(tower.getPosition()), // 复制塔坐标：子弹移动不应拖动塔
    enemy.getPosition()             // 共享敌人坐标：目标随敌人移动
);
bullets.add(bullet);
bulletTargets.put(bullet, enemy);
```

讲解这里要区分两种关联：

- `Bullet.enemy_position` 持有敌人位置 Point，负责追踪位置。敌人移动时修改同一个 Point，子弹下一轮看到的就是新坐标。
- `IdentityHashMap<Bullet, Enemy>` 记录这颗子弹攻击哪个敌人，负责检查目标存活和扣血，无须逐个敌人做碰撞匹配。

`Bullet.update()` 使用目标差向量计算单位方向，名义上每轮移动 4 px，最终坐标转为整数。距离为 0 时返回 `true`，调用方将目标血量减 25 并删除子弹及其关联。能够一步到达时，方法先把子弹位置设置为目标 Point，但本次仍返回 `false`；下一次调用再返回命中。因此它是“追踪指定目标并判定到达”，没有子弹矩形与敌人矩形的碰撞检测。

若目标已死亡，剩余追踪该目标的子弹会被移除。200 血量的首个敌人需要 8 次有效命中；多个塔可以共同贡献这些命中。

### 6.7 死亡、失败和数据库结算

敌人在敌人遍历阶段被发现血量 `<=0` 后移除，金币增加 10，经验增加：

```text
1.2 × (game_time / 400 + 1)
```

这里使用的是 **处理死亡时的计数**，不是敌人出生时的计数。同一只敌人在不同时间被击杀，可能得到不同经验。

任一存活敌人移动后，其位置与 `end_point` 完全相等，就令 `gameOver=true`。当前没有基地多条生命、胜利条件、关卡上限或重新开始按钮。

结束通知在 Canvas 提交之后发出，回调仍位于绘制线程。`GameRunning` 中实际注册的匿名监听调用 `showGameOverDialog()`，再由主线程 Handler 弹窗。类声明虽然也实现了监听接口，但其直接实现的空 `onGameOver()` 并不是当前注册的回调。

两处显式结算入口是页面返回按钮和结束弹窗“退出”。`GameUI` 只提供本局 `money`、`exp`；`GameRunning.updateMoneyAndExp()` 查询旧值并更新用户记录。系统返回和普通暂停没有接入该结算函数。

需要准确说明现有经验换算：

```java
exp = exp / 100 + Double.parseDouble(df.format(exp % 100));
// 随后 grade = old_exp + exp
```

例如本局经验 12，在使用小数点格式的环境下会换算为 `0.12 + 12.00 = 12.12`。这与“100 经验升一级、余量显示为小数”的常见意图不一致；不能把当前实现讲成已经正确实现了该升级规则。

### 6.8 绘制与资源复用

`Sprite` 保存位图和中心坐标，绘制时减去图片宽高的一半，得到 Canvas 所需的左上角坐标。敌人、塔、子弹共享这一绘制方式。

`loadBitmaps()` 在格子尺寸确定后加载敌人、三种塔和子弹图片，并通过 `picture()` 等比缩放，使最长边等于 `TILE_SIZE`，短边至少 1 px。位图缓存在 GameUI 字段中供多个对象复用。

画笔分为地形、HUD、血量和选中圆四类。HUD 仅在显示值改变时重新格式化字符串，显示时间、剩余敌人、金币、经验，其中经验强转为整数显示，内部仍累积小数。

当前绘制顺序是地图与 HUD → 预览 → 敌人 → 子弹 → 塔，后画的对象可能遮挡先画的内容。每轮仍会产生部分字符串和对象，例如敌人血量文本和子弹移动的新 Point，不能描述为完全无临时分配。

## 7. Spine 动画预览如何接入

源码入口：[SpinePreviewActivity.java](../app/src/main/java/cn/gcc/mygame/games/SpinePreviewActivity.java)、[WitchPreview.java](../app/src/main/java/cn/gcc/mygame/games/WitchPreview.java)。

这条渲染链路独立于 GameUI：

```text
大厅按钮 → SpinePreviewActivity → libGDX GL 视图
  → WitchPreview.create() 读取 nvwu.atlas 和 nvwu.skel
  → 创建 Skeleton、AnimationState、SkeletonRenderer
  → render() 按 delta 更新骨骼动画并绘制
  → nextAnimation() 循环切换资源中的动作
  → dispose() 释放 batch 和 atlas
```

动作切换通过 `Gdx.app.postRunnable()` 交给 GL 线程，动作名称和错误提示通过 UI 线程更新页面。相机按所选动作初始姿态的边界适配视图，并留出余量；每帧使用的 delta 上限为 0.1 秒。女巫目前没有接入塔防的 Enemy 或 Tower。

## 8. 当前实现的优点与改进位置

已具备的基础包括：输入排队后统一处理、停线程后再恢复、Canvas 在 `finally` 中提交、位图与画笔复用、触摸边界独立成可测试函数，以及明确的子弹目标关联。

以下为源码层面的限制或风险，未在本次设备复现；建议用于讲解最后的“下一步”，不要当作已经完成的功能。

| 主题 | 当前事实或风险 | 可落地的改进方向 |
| --- | --- | --- |
| 职责集中 | GameUI 同时做线程、状态、规则与绘制，`drawEnemy()` 内会改变位置 | 提取游戏状态与 `update()`，绘制方法仅读取状态 |
| View 结构 | 继承 SurfaceView，却操作另一个 SurfaceView | 改成布局实际使用的自定义 View，或独立控制器 |
| 时间与单位 | 按更新次数计时；移动、射程和字体使用像素 | 明确逻辑时间步，统一世界坐标和显示缩放 |
| 地图与路径 | 内嵌二维数组、局部转向 | 独立地图定义和路径点，增加路线有效性校验 |
| 建塔规则 | 免费、可叠放，顶部和边缘预览不完整 | 增加占用和费用判断，按可见区域布局菜单 |
| 战斗规则 | 所有塔同规则且同步向全部目标开火 | 用配置表示塔属性，加入目标选择与独立冷却 |
| 经验结算 | 当前换算与资料页显示约定不一致 | 统一以总经验保存，再计算等级和进度 |
| 退出与状态 | 系统返回不结算；结束弹窗可取消，取消后本局仍已停止 | 统一退出结算入口，明确结束态操作和只结算一次的保证 |
| 生命周期 | 主线程 `join()` 无超时；若绘制长期阻塞，页面也可能等待 | 检查线程退出路径，并测试快速切后台、销毁和恢复 |
| 结束弹窗 | Handler 中未校验 Activity 是否已结束或销毁 | 弹窗前检查宿主状态并清理过期通知 |
| 登录资源管理 | 后台关闭 Cursor，失败分支又访问 Cursor；异常时可能为空 | 后台转为独立结果，前台只消费结果 |
| 注册持久化 | 插入返回值未用于判定注册成功，账号也无唯一约束 | 检查插入结果并添加数据库唯一约束 |
| 本地账号 | 明文密码、示例账号、空的 `onUpgrade()` | 完善账号存储与数据库迁移设计 |

不要把这张表作为一次必须同时实施的大改造。优先处理结算一致性、失败分支和生命周期，再拆分 GameUI，能让后续规则测试更容易落地。

## 9. 测试现状与演示步骤

| 测试 | 已有覆盖 | 尚不能证明 |
| --- | --- | --- |
| `GameGridTest`，3 个测试方法 | 未初始化、四侧越界、首尾格子和内部分界 | 菜单位置、真实触摸派发、实际建塔 |
| `SpineAssetsTest`，1 个测试方法 | 骨骼解析、图集引用与图片存在、全部动作的骨骼更新 | GL 画面正确、设备兼容、视觉效果 |
| `ExampleUnitTest` | 加法模板断言 | 业务逻辑正确 |
| `ExampleInstrumentedTest` | 设备端包名断言 | 端到端游戏流程 |

构建和测试命令在仓库根目录执行，环境配置可参考 [README](../README.md)：

```bash
bash gradlew :app:assembleDebug
bash gradlew :app:testDebugUnitTest
bash gradlew :app:connectedDebugAndroidTest
```

最后一项需要设备或模拟器。本次文档整理没有运行这些命令，也没有把 README 中的历史构建记录当作本次验证结果。

建议讲解时按此顺序演示：

1. 注册并登录，说明数据只保存在本机。
2. 从大厅打开资料，修改昵称并使用页面返回按钮保存。
3. 开始游戏，指出白色起点、蓝色道路、红色终点。
4. 选择非边缘草地，再点上方炮塔选项，说明两步建塔。
5. 观察自动射击、敌人血量、击杀收益，结合一帧顺序解释。
6. 切后台后恢复，观察同一 Activity 下的对局继续。
7. 使用页面返回按钮结算，再到资料页检查数值；说明经验公式的现有限制。
8. 从大厅打开女巫预览，说明它是独立渲染流程。

## 10. 可直接采用的 15 分钟讲解提纲

| 时间 | 内容 | 展示位置 |
| --- | --- | --- |
| 0–2 分钟 | 项目用途、三个功能区域、页面流程 | 第 1–3 节与目录树 |
| 2–4 分钟 | SQLite 数据和 GameRunning / GameUI 的分工 | 第 4–5 节 |
| 4–6 分钟 | Surface 生命周期、线程与单轮执行顺序 | 第 6.1、6.3 节 |
| 6–8 分钟 | 地图数组、坐标换算、敌人转弯 | 第 6.2、6.4 节 |
| 8–10 分钟 | 点击草地、菜单选塔、输入队列 | 第 6.5 节 |
| 10–12 分钟 | 全局发射节奏、共享目标点、命中扣血 | 第 6.6 节 |
| 12–13 分钟 | 击杀奖励、失败通知、结算公式 | 第 6.7 节 |
| 13–15 分钟 | Spine、已有测试、后续改进 | 第 7–9 节 |

### 常见提问与回答

**GameUI 是游戏引擎吗？** 它实现了这个小型塔防所需的循环和规则，但状态与 Android 绘图绑定较紧，还不是独立通用引擎。

**为什么塔的坐标要复制，而敌人的坐标不复制？** 子弹需要自己的起始位置，同时需要持续看到目标移动后的位置；当前追踪机制依赖敌人原地修改共享 Point。

**敌人会自动找最短路吗？** 不会，它根据前进方向和相邻道路进行局部转弯。

**三种塔有什么区别？** 目前只有图片不同，射程、发射规则、子弹伤害共用一套实现。

**为什么时间可能比现实走得慢？** 当前用更新次数换算时间，绘制变慢就会减少单位真实时间内的游戏更新次数。

**为什么一次扣到零血后金币还没立刻变化？** 子弹扣血发生在敌人清理之后，通常下一轮处理死亡奖励；HUD 又在该轮奖励前绘制，显示还可能再晚一轮。

**Spine 女巫为什么没出现在战斗里？** 它运行于独立的 libGDX 预览页，GameUI 的敌人仍使用 Bitmap。

**如果只优先读几个文件？** 先读 `GameRunning` 理解入口，再读 `GameUI.updateAndDraw()` 理解全局顺序，随后看 `drawEnemy()`、`processTouch()`、`Bullet.update()`，最后回到生命周期和结算。
