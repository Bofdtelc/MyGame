package cn.gcc.mygame.games;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.view.MotionEvent;
import android.os.SystemClock;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;
import java.util.IdentityHashMap;
import java.util.concurrent.ArrayBlockingQueue;

import cn.gcc.mygame.R;
import cn.gcc.mygame.games.domain.Bullet;
import cn.gcc.mygame.games.domain.Enemy;
import cn.gcc.mygame.games.domain.Tower;

public class GameUI extends SurfaceView implements SurfaceHolder.Callback {
    private SurfaceHolder surfaceHolder;
    private SurfaceView surfaceView;
    private volatile boolean isRunning;
    private volatile boolean gameOver;
    private boolean resumed;
    private boolean surfaceReady;
    private RenderThread renderThread;
    private final ArrayBlockingQueue<Point> touches = new ArrayBlockingQueue<>(32);
    private final Paint terrainPaint = new Paint();
    private final Paint hudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bloodPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final IdentityHashMap<Bullet, Enemy> bulletTargets = new IdentityHashMap<>();
    private final int[] hudValues = {-1, -1, -1, -1};
    private final String[] hudLabels = new String[4];
    private static final int[] HUD_RESOURCES = {R.string.game_time_value,
            R.string.game_enemies_value, R.string.game_money_value, R.string.game_exp_value};
    private Bitmap enemyBitmap, leftBitmap, rightBitmap, middleBitmap, bulletBitmap;

    // 由 Activity 和 Surface 回调在 UI 线程上调用。
    public void setRunning(boolean running) {
        resumed = running;
        if (running) startRendering();
        else stopRendering();
    }

    private void startRendering() {
        if (!resumed || !surfaceReady || TILE_SIZE <= 0 || gameOver || renderThread != null) return;
        isRunning = true;
        renderThread = new RenderThread();
        renderThread.start();
    }

    private void stopRendering() {
        isRunning = false;
        if (renderThread != null) {
            renderThread.interrupt();
            boolean interrupted = false;
            while (renderThread.isAlive()) {
                try {
                    renderThread.join();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
            renderThread = null;
            if (interrupted) Thread.currentThread().interrupt();
        }
        touches.clear();
    }

    public volatile int money = 0;
    public volatile double exp = 0.00;
    //敌人移动是否改方向
    private int TILE_SIZE = 0;//每块地的大小
    private int game_time = 0;
    private Point start_point = null, end_point = null, onclicked_point = null;
    private List<Enemy> enemies = new ArrayList<>();
    private List<Tower> towers = new ArrayList<>();
    private List<Bullet> bullets = new ArrayList<>();
    private int[][] mapData; // 地图数据，0表示起点，1表示草地，2表示路，3是终点等

    public GameUI(Context context, SurfaceView surfaceView) {
        super(context);
        this.surfaceView = surfaceView;
        surfaceHolder = surfaceView.getHolder();
        surfaceHolder.addCallback(this);
        // 初始化地图数据（示例数据）
        mapData = new int[][]{
                {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
                {1, 0, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1},
                {1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1},
                {1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 1},
                {1, 1, 2, 1, 1, 1, 1, 2, 1, 1, 2, 1},
                {1, 3, 2, 1, 1, 1, 1, 2, 2, 2, 2, 1},
                {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
        };
        hudPaint.setColor(Color.BLACK);
        hudPaint.setTextSize(50);
        bloodPaint.setColor(Color.BLACK);
        bloodPaint.setTextSize(40);
        selectionPaint.setColor(Color.GRAY);
        selectionPaint.setStyle(Paint.Style.STROKE);
        surfaceView.setOnTouchListener((view, event) -> {
            handleTouch(event);
            return true;
        });
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        surfaceReady = true;
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        stopRendering();
        int newSize = Math.min(width / mapData[0].length, height / mapData.length);
        if (newSize <= 0) return;
        // Retain the simulation coordinate system when the Surface is recreated.
        if (TILE_SIZE == 0) {
            TILE_SIZE = newSize;
            findStartAndEndPoint();
            selectionPaint.setStrokeWidth((float) TILE_SIZE / 10);
        }
        startRendering();
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        surfaceReady = false;
        stopRendering();
    }

    private void loadBitmaps() {
        if (enemyBitmap != null) return;
        enemyBitmap = picture(BitmapFactory.decodeResource(getResources(), R.drawable.king_ghost));
        leftBitmap = picture(BitmapFactory.decodeResource(getResources(), R.drawable.tower1));
        rightBitmap = picture(BitmapFactory.decodeResource(getResources(), R.drawable.tower2));
        middleBitmap = picture(BitmapFactory.decodeResource(getResources(), R.drawable.tower3));
        bulletBitmap = picture(BitmapFactory.decodeResource(getResources(), R.drawable.shatang));
    }

    private class RenderThread extends Thread {
        RenderThread() { super("TowerDefenseRenderer"); }

        @Override
        public void run() {
            if (TILE_SIZE <= 0 || start_point == null || end_point == null) return;
            loadBitmaps();
            while (isRunning && !gameOver) {
                long started = SystemClock.uptimeMillis();
                Canvas canvas = surfaceHolder.lockCanvas();
                if (canvas != null) {
                    try {
                        Point touch;
                        while ((touch = touches.poll()) != null) processTouch(touch.x, touch.y);
                        updateAndDraw(canvas);
                    } finally {
                        surfaceHolder.unlockCanvasAndPost(canvas);
                    }
                }
                // 释放 Surface 后发出通知；永久停止此游戏。
                if (gameOver && gameOverListener != null) gameOverListener.onGameOver();
                try {
                    Thread.sleep(Math.max(1, 10 - (SystemClock.uptimeMillis() - started)));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void updateAndDraw(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        drawMap(canvas);
        if (game_time % 400 == 0) {
            Enemy enemy = new Enemy(enemyBitmap, new Point(start_point));
            enemy.setBlood(enemy.getBlood() * (game_time / 400 + 1));
            enemies.add(enemy);
        }
        if (onclicked_point != null) {
            canvas.drawCircle(onclicked_point.x, onclicked_point.y, TILE_SIZE / 2f, selectionPaint);
            drawPreview(canvas, leftBitmap, -1);
            drawPreview(canvas, middleBitmap, 0);
            drawPreview(canvas, rightBitmap, 1);
        }
        Iterator<Enemy> enemyIterator = enemies.iterator();
        while (enemyIterator.hasNext()) {
            Enemy enemy = enemyIterator.next();
            if (enemy.getBlood() <= 0) {
                enemyIterator.remove();
                money += 10;
                exp += 1.2 * (game_time / 400 + 1);
                continue;
            }
            // 子弹会保留目标点，该点会随敌人移动。
            drawEnemy(canvas, enemy.getPosition(), enemy);
            if (enemy.getPosition().equals(end_point)) gameOver = true;
        }
        Iterator<Bullet> bulletIterator = bullets.iterator();
        while (bulletIterator.hasNext()) {
            Bullet bullet = bulletIterator.next();
            Enemy target = bulletTargets.get(bullet);
            if (target == null || target.getBlood() <= 0) {
                bulletIterator.remove();
                bulletTargets.remove(bullet);
            } else if (bullet.update()) {
                target.setBlood(target.getBlood() - 25);
                bulletIterator.remove();
                bulletTargets.remove(bullet);
            } else {
                bullet.drawSelf(canvas);
            }
        }
        for (Tower tower : towers) {
            tower.drawSelf(canvas);
            // 仅在发射帧执行射程检查。
            if (game_time % 100 != 0) continue;
            for (Enemy enemy : enemies) {
                if (enemy.getBlood() > 0 && tower.IsCreateBullet(enemy.getPosition(), tower.getPosition())) {
                    Bullet bullet = new Bullet(bulletBitmap, new Point(tower.getPosition()), enemy.getPosition());
                    bullets.add(bullet);
                    bulletTargets.put(bullet, enemy);
                }
            }
        }
        game_time++;
    }

    private void drawPreview(Canvas canvas, Bitmap bitmap, int columnOffset) {
        canvas.drawBitmap(bitmap, onclicked_point.x + columnOffset * TILE_SIZE - bitmap.getWidth() / 2f,
                onclicked_point.y - TILE_SIZE - bitmap.getHeight() / 2f, null);
    }

    private void findStartAndEndPoint() {
        for (int y = 0; y < mapData.length; y++) {
            for (int x = 0; x < mapData[y].length; x++) {
                if (mapData[y][x] == 0) {
                    start_point = new Point(x * TILE_SIZE + TILE_SIZE / 2, y * TILE_SIZE + TILE_SIZE / 2);
                } else if (mapData[y][x] == 3) {
                    end_point = new Point(x * TILE_SIZE + TILE_SIZE / 2, y * TILE_SIZE + TILE_SIZE / 2);
                }
            }
        }
    }

    private void drawMap(Canvas canvas) {    //绘画地图
        if (canvas != null) {
            // 清除画布
//                canvas.drawColor(Color.WHITE);
            // 绘制地图
            Paint paint = terrainPaint;
            for (int y = 0; y < mapData.length; y++) {
                for (int x = 0; x < mapData[y].length; x++) {
                    switch (mapData[y][x]) {
                        case 0: // 起点
                            paint.setColor(Color.WHITE);
                            break;
                        case 1: // 草地
                            paint.setColor(Color.GREEN);
                            break;
                        case 2: // 路
                            paint.setColor(Color.BLUE);
                            break;
                        case 3: // 终点
                            paint.setColor(Color.RED);
                            break;
                        default:
                            continue;
                    }
                    canvas.drawRect(x * TILE_SIZE, y * TILE_SIZE,
                            (x + 1) * TILE_SIZE, (y + 1) * TILE_SIZE, paint);
                }
            }
            drawHudValue(canvas, 0, game_time / 100);
            drawHudValue(canvas, 1, enemies.size());
            drawHudValue(canvas, 2, money);
            drawHudValue(canvas, 3, (int) exp);
        }
    }

    private void drawHudValue(Canvas canvas, int index, int value) {
        if (hudLabels[index] == null || hudValues[index] != value) {
            hudValues[index] = value;
            hudLabels[index] = getResources().getString(HUD_RESOURCES[index], value);
        }
        canvas.drawText(hudLabels[index], TILE_SIZE / 2f + index * 3 * TILE_SIZE,
                TILE_SIZE / 2f, hudPaint);
    }

    private Point drawEnemy(Canvas canvas, Point cpoint, Enemy enemy) {
        if (canvas != null) {
            int x = cpoint.x % TILE_SIZE;//x为该点在地块中左边距
            int y = cpoint.y % TILE_SIZE;//y为该点在地块中上边距
            int pox = cpoint.x / TILE_SIZE;//(pox,poy)即为当前点在第几块地块
            int poy = cpoint.y / TILE_SIZE;
            int speed = enemy.getSpeed();
            String direction = enemy.getDirection();
            switch (direction) {//根据方向判断是否可以移动
                case "right":
                    if (isRoad(pox + 1, poy) || x < TILE_SIZE / 2) break;
                    else {
                        if (isRoad(pox, poy + 1)) direction = "down";
                        else if (isRoad(pox, poy - 1)) direction = "up";
                    }
                    break;
                case "left":
                    if (isRoad(pox - 1, poy) || x > TILE_SIZE / 2) break;
                    else {
                        if (isRoad(pox, poy + 1)) direction = "down";
                        else if (isRoad(pox, poy - 1)) direction = "up";
                    }
                    break;
                case "up":
                    if (isRoad(pox, poy - 1) || y > TILE_SIZE / 2) break;
                    else {
                        if (isRoad(pox + 1, poy)) direction = "right";
                        else if (isRoad(pox - 1, poy)) direction = "left";
                    }
                    break;
                case "down":
                    if (isRoad(pox, poy + 1) || y < TILE_SIZE / 2) break;
                    else {
                        if (isRoad(pox + 1, poy)) direction = "right";
                        else if (isRoad(pox - 1, poy)) direction = "left";
                    }
                    break;
                default:
                    if (isRoad(pox + 1, poy)) direction = "right";
                    else if (isRoad(pox - 1, poy)) direction = "left";
                    else if (isRoad(pox, poy + 1)) direction = "down";
                    else if (isRoad(pox, poy - 1)) direction = "up";
                    break;
            }
            enemy.setDirection(direction);
            switch (direction) {//移动距离,最大限度：3TILE_SIZE/2
                case "right":
                    if (x < TILE_SIZE / 2) {
                        if (TILE_SIZE / 2 - x >= speed) cpoint.x += speed;
                        else if (TILE_SIZE / 2 - x < speed) cpoint.x += (TILE_SIZE / 2 - x);
                    } else {
                        if ((TILE_SIZE + TILE_SIZE / 2) - x >= speed) cpoint.x += speed;
                        else if ((TILE_SIZE + TILE_SIZE / 2) - x < speed) cpoint.x += ((TILE_SIZE + TILE_SIZE / 2) - x);
                    }
                    break;
                case "left":
                    if (x > TILE_SIZE / 2) {
                        if (x - TILE_SIZE / 2 >= speed) cpoint.x -= speed;
                        else if (x - TILE_SIZE / 2 < speed) cpoint.x -= (x - TILE_SIZE / 2);
                    } else {
                        if (x + TILE_SIZE / 2 >= speed) cpoint.x -= speed;
                        else if (x + TILE_SIZE / 2 < speed) cpoint.x -= (x + TILE_SIZE / 2);
                    }
                    break;
                case "down":
                    if (y < TILE_SIZE / 2) {
                        if (TILE_SIZE / 2 - y >= speed) cpoint.y += speed;
                        else if (TILE_SIZE / 2 - y < speed) cpoint.y += (TILE_SIZE / 2 - y);
                    } else {
                        if ((TILE_SIZE + TILE_SIZE / 2) - y >= speed) cpoint.y += speed;
                        else if ((TILE_SIZE + TILE_SIZE / 2) - y < speed) cpoint.y += ((TILE_SIZE + TILE_SIZE / 2) - y);
                    }
                    break;
                case "up":
                    if (y > TILE_SIZE / 2) {
                        if (y - TILE_SIZE / 2 >= speed) cpoint.y -= speed;
                        else if (y - TILE_SIZE / 2 < speed) cpoint.y -= (y - TILE_SIZE / 2);
                    } else {
                        if (y + TILE_SIZE / 2 >= speed) cpoint.y -= speed;
                        else if (y + TILE_SIZE / 2 < speed) cpoint.y -= (y + TILE_SIZE / 2);
                    }
                    break;
            }
            enemy.setPosition(cpoint);
            //绘制血量
            Paint paint_text = bloodPaint;
            canvas.drawText(enemy.getBlood() + "", enemy.getPosition().x - TILE_SIZE / 2,
                    enemy.getPosition().y - TILE_SIZE / 2, paint_text);
            enemy.drawSelf(canvas);
        }
        return cpoint;
    }

    //    缩放图片 传入图片，输出缩放图片
    private Bitmap picture(Bitmap bitmap) {
        // 缩放图片
        // 获取原始Bitmap的宽度和高度
        int originalWidth = bitmap.getWidth();
        int originalHeight = bitmap.getHeight();
        float scale;
        if (originalWidth >= originalHeight) {  // 计算宽高比以保持原图比例
            scale = (float) TILE_SIZE / originalWidth;
            int targetHeight = Math.max(1, Math.round(originalHeight * scale));
            bitmap = Bitmap.createScaledBitmap(bitmap, TILE_SIZE, targetHeight, true);
        } else {
            scale = (float) TILE_SIZE / originalHeight;
            int targetWidth = Math.max(1, Math.round(originalWidth * scale));
            bitmap = Bitmap.createScaledBitmap(bitmap, targetWidth, TILE_SIZE, true);
        }
        return bitmap;
    }

    public interface OnGameOverListener {
        void onGameOver();
    }

    private OnGameOverListener gameOverListener;

    public void setOnGameOverListener(OnGameOverListener listener) {
        this.gameOverListener = listener;
    }

    /** Coordinates are local to the actual SurfaceView, not the Activity window. */
    public void handleTouch(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && isRunning && !gameOver) {
            touches.offer(new Point((int) event.getX(), (int) event.getY()));
        }
    }

    private boolean isRoad(int column, int row) {
        return row >= 0 && row < mapData.length && column >= 0
                && column < mapData[row].length && mapData[row][column] >= 2;
    }

    private void processTouch(int x, int y) {
        int cell = GameGrid.cellAt(x, y, TILE_SIZE, mapData[0].length, mapData.length);
        if (cell < 0) return;
        int column = cell % mapData[0].length;
        int row = cell / mapData[0].length;
        int centerX = column * TILE_SIZE + TILE_SIZE / 2;
        int centerY = row * TILE_SIZE + TILE_SIZE / 2;
        if (onclicked_point == null) {
            if (mapData[row][column] == 1) onclicked_point = new Point(centerX, centerY);
            return;
        }
        if (centerY == onclicked_point.y - TILE_SIZE) {
            Bitmap bitmap = null;
            if (centerX == onclicked_point.x - TILE_SIZE) bitmap = leftBitmap;
            else if (centerX == onclicked_point.x) bitmap = middleBitmap;
            else if (centerX == onclicked_point.x + TILE_SIZE) bitmap = rightBitmap;
            if (bitmap != null) towers.add(new Tower(bitmap, new Point(onclicked_point)));
        }
        onclicked_point = null;
    }
}
