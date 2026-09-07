package cn.gcc.mygame.games;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import cn.gcc.mygame.R;
import cn.gcc.mygame.games.domain.Bullet;
import cn.gcc.mygame.games.domain.Enemy;
import cn.gcc.mygame.games.domain.Tower;

public class GameUI extends SurfaceView implements SurfaceHolder.Callback {
    private SurfaceHolder surfaceHolder;
    private SurfaceView surfaceView;
    private boolean isRunning = true;

    public void setRunning(boolean running) {
        isRunning = running;
    }

    public int money = 0;
    public double exp = 0.00;
    //敌人移动是否改方向
    private int TILE_SIZE = 0;//每块地的大小
    private int game_time = 0;
    private String paota;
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
        // 设置默认的绘图参数
        setWillNotDraw(false);
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder surfaceHolder) {
        RenderThread renderThread = new RenderThread();
        renderThread.start();

    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder surfaceHolder, int format, int width, int height) {
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder surfaceHolder) {
        isRunning = false;
    }

    private class RenderThread extends Thread {
        @Override
        public void run() {
            TILE_SIZE = surfaceView.getWidth() / 12;//获取地块px大小
//            遍历寻找起点与终点
            findStartAndEndPoint();
//            地图的起点与终点不为空
            if (start_point == null || end_point == null) {
                return;
            }
            //获取图片压缩
            Bitmap e_bitmap = BitmapFactory.decodeResource(getResources(),//获取enemy图片
                    R.drawable.king_ghost);
            Bitmap tl_bitmap = BitmapFactory.decodeResource(getResources(),//获取tower图片
                    R.drawable.tower1);
            Bitmap tr_bitmap = BitmapFactory.decodeResource(getResources(),//获取tower图片
                    R.drawable.tower2);
            Bitmap tm_bitmap = BitmapFactory.decodeResource(getResources(),//获取tower图片
                    R.drawable.tower3);
            Bitmap bullet_bitmap = BitmapFactory.decodeResource(getResources(),//获取tower图片
                    R.drawable.shatang);
            e_bitmap = picture(e_bitmap);//图片压缩
            tl_bitmap = picture(tl_bitmap);
            tr_bitmap = picture(tr_bitmap);
            tm_bitmap = picture(tm_bitmap);
            bullet_bitmap = picture(bullet_bitmap);
            /*游戏开始运行,3秒后开始*/
//            Canvas canvas1 = surfaceHolder.lockCanvas();
//            try {
//                drawMap(canvas1);
//                surfaceHolder.unlockCanvasAndPost(canvas1);
//                Thread.sleep(3000);
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt(); // 重新设置中断状态
//                Log.i("gameui", "run:3秒等待时间运行中断 ");// Log记录或处理异常
//            } finally {
//                if (canvas1 != null) {
//                    canvas1.save();
//                    canvas1.restore();
//                }
//            }
            Canvas canvas = null;
            while (isRunning) {
                try {
                    canvas = surfaceHolder.lockCanvas();
                    drawMap(canvas);
                    if (game_time % 400 == 0) { //从起点开始新增加一个enemy
                        Point point = new Point(start_point);
                        Enemy enemy = new Enemy(e_bitmap, point);
                        enemy.setBlood(enemy.getBlood() * (game_time / 400 + 1));
                        enemies.add(enemy);
                    }
                    if (onclicked_point != null) {
                        Paint paint = new Paint();
                        paint.setColor(Color.GRAY);
                        paint.setStyle(Paint.Style.STROKE);//描边
                        paint.setStrokeWidth(TILE_SIZE / 10);// 如果是描边，可以设置描边的宽度
                        paint.setAntiAlias(true); // 设置抗锯齿，让圆形边缘更平滑
                        canvas.drawCircle(onclicked_point.x, onclicked_point.y, TILE_SIZE / 2, paint);

                        Point midpoint = new Point(onclicked_point.x, onclicked_point.y - TILE_SIZE);
                        Point leftpoint = new Point(onclicked_point.x - TILE_SIZE, onclicked_point.y - TILE_SIZE);
                        Point rightpoint = new Point(onclicked_point.x + TILE_SIZE, onclicked_point.y - TILE_SIZE);

                        Tower tower3 = new Tower(tm_bitmap, midpoint);
                        tower3.drawSelf(canvas);
                        Tower tower2 = new Tower(tl_bitmap, leftpoint);
                        tower2.drawSelf(canvas);
                        Tower tower1 = new Tower(tr_bitmap, rightpoint);
                        tower1.drawSelf(canvas);
                    }
                    if (paota != null) {
                        if (paota.equals("left")) {
                            towers.add(new Tower(tl_bitmap, onclicked_point));
                        }
                        if (paota.equals("right")) {
                            towers.add(new Tower(tr_bitmap, onclicked_point));
                        }
                        if (paota.equals("middle")) {
                            towers.add(new Tower(tm_bitmap, onclicked_point));
                        }
                        paota = null;
                        onclicked_point = null;
                    }
                    for (Enemy enemy : enemies) { // 遍历敌人列表
                        if (enemy.getBlood() <= 0) {
                            enemies.remove(enemy);
                            money += 10;
                            exp += 1.2 * (game_time / 400 + 1);
                            break;
                        }
                        Point enemy_position = enemy.getPosition();             //获取移动前的位置
                        enemy.setPosition(drawEnemy(canvas, enemy.getPosition(), enemy));     //敌人移动
                        if (bullets.size() != 0) {
                            for (Bullet bullet : bullets) {                        //遍历子弹列表
                                if (bullet.getEnemy_position().equals(enemy_position)) {
                                    bullet.setEnemy_position(enemy.getPosition());  //更新子弹索敌位置
                                }
                            }
                        }
                        if (enemy.getPosition().equals(end_point)) {          //达到终点
                            isRunning = false;
                            if (gameOverListener != null) {
                                gameOverListener.onGameOver();
                            }
                        }
                    }
                    if (bullets.size() != 0) {
                        for (Bullet bullet : bullets) {
                            if (bullet.update()) {
                                bullets.remove(bullet);
                                for (Enemy enemy : enemies) {
                                    if (bullet.getEnemy_position().equals(enemy.getPosition())) {
                                        enemy.setBlood(enemy.getBlood() - 25);
                                        break;
                                    }
                                }
                                break;
                            }
                            bullet.drawSelf(canvas);
                        }
                    }
                    if (towers.size() != 0) {
                        for (Tower tower : towers) {
                            tower.drawSelf(canvas);
                            for (Enemy enemy : enemies) {
                                if (tower.IsCreateBullet(enemy.getPosition(), tower.getPosition())) { //炮塔测试与敌人的距离
                                    if (game_time % 100 == 0) {           // 炮塔1秒创建子弹
                                        bullets.add(new Bullet(bullet_bitmap, tower.getPosition(), enemy.getPosition()));
                                    }
                                }
                            }
                        }
                    }

                    game_time += 1;
                    surfaceHolder.unlockCanvasAndPost(canvas);
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // 重新设置中断状态
                } finally {
                    if (canvas != null) {
                        canvas.save();
                        canvas.restore();
                    }
                }

            }
        }
    }

    private void findStartAndEndPoint() {
        for (int y = 0; y < mapData.length; y++) {
            for (int x = 0; x < mapData[y].length; x++) {
                if (mapData[y][x] == 0) {
                    start_point = new Point((2 * x + 1) * (TILE_SIZE / 2), (2 * y + 1) * TILE_SIZE / 2);
                } else if (mapData[y][x] == 3) {
                    end_point = new Point((2 * x + 1) * (TILE_SIZE / 2), (2 * y + 1) * TILE_SIZE / 2);
                }
            }
        }
    }

    private void drawMap(Canvas canvas) {    //绘画地图
        if (canvas != null) {
            // 清除画布
//                canvas.drawColor(Color.WHITE);
            // 绘制地图
            Paint paint = new Paint();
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
            Paint paint_text = new Paint();
            paint_text.setColor(Color.BLACK);
            paint_text.setTextSize(50);
            canvas.drawText("游戏时间：" + (int) game_time / 100, TILE_SIZE / 2, TILE_SIZE / 2, paint_text);
            canvas.drawText("剩余敌人：" + enemies.size(), TILE_SIZE / 2 + 3 * TILE_SIZE, TILE_SIZE / 2, paint_text);
            canvas.drawText("获得金币：" + money, TILE_SIZE / 2 + 6 * TILE_SIZE, TILE_SIZE / 2, paint_text);
            canvas.drawText("获得经验：" + (int) exp, TILE_SIZE / 2 + 9 * TILE_SIZE, TILE_SIZE / 2, paint_text);
        }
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
                    if (mapData[poy][pox + 1] >= 2 || x < TILE_SIZE / 2) break;
                    else {
                        if (mapData[poy + 1][pox] >= 2) direction = "down";
                        else if (mapData[poy - 1][pox] >= 2) direction = "up";
                    }
                    break;
                case "left":
                    if (mapData[poy][pox - 1] >= 2 || x > TILE_SIZE / 2) break;
                    else {
                        if (mapData[poy + 1][pox] >= 2) direction = "down";
                        else if (mapData[poy - 1][pox] >= 2) direction = "up";
                    }
                    break;
                case "up":
                    if (mapData[poy - 1][pox] >= 2 || y > TILE_SIZE / 2) break;
                    else {
                        if (mapData[poy][pox + 1] >= 2) direction = "right";
                        else if (mapData[poy][pox - 1] >= 2) direction = "left";
                    }
                    break;
                case "down":
                    if (mapData[poy + 1][pox] >= 2 || y < TILE_SIZE / 2) break;
                    else {
                        if (mapData[poy][pox + 1] >= 2) direction = "right";
                        else if (mapData[poy][pox - 1] >= 2) direction = "left";
                    }
                    break;
                default:
                    if (mapData[poy][pox + 1] >= 2) direction = "right";
                    else if (mapData[poy][pox - 1] >= 2) direction = "left";
                    else if (mapData[poy + 1][pox] >= 2) direction = "down";
                    else if (mapData[poy - 1][pox] >= 2) direction = "up";
                    break;
            }
            enemy.setDirection(direction);
            switch (direction) {//移动距离,最大限度：3TILE_SIZE/2
                case "right":
                    if (x < TILE_SIZE / 2) {
                        if (TILE_SIZE / 2 - x >= speed) cpoint.x += speed;
                        else if (TILE_SIZE / 2 - x < speed) cpoint.x += (TILE_SIZE / 2 - x);
                    } else {
                        if (TILE_SIZE * 3 / 2 - x >= speed) cpoint.x += speed;
                        else if (TILE_SIZE * 3 / 2 - x < speed) cpoint.x += (TILE_SIZE * 3 / 2 - x);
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
                        if (TILE_SIZE * 3 / 2 - y >= speed) cpoint.y += speed;
                        else if (TILE_SIZE * 3 / 2 - y < speed) cpoint.y += (TILE_SIZE * 3 / 2 - y);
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
            Paint paint_text = new Paint();
            paint_text.setColor(Color.BLACK);
            paint_text.setTextSize(40);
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
            int targetHeight = Math.round(originalHeight * scale);
            bitmap = Bitmap.createScaledBitmap(bitmap, TILE_SIZE, targetHeight, true);
        } else {
            scale = (float) TILE_SIZE / originalHeight;
            int targetWidth = Math.round(originalWidth * scale);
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

    public void handleTouch(MotionEvent event) {
        // 假设surfaceViewSurfaceView实例
        int x = (int) event.getX() - surfaceView.getLeft();
        int y = (int) event.getY() - surfaceView.getTop() - TILE_SIZE / 2;
        if (x < 0 || y < 0) {

            return;
        }

        int pox = x / TILE_SIZE;             //(pox,poy)即点击地块坐标
        int poy = y / TILE_SIZE;
        Point on_point = new Point(x, y);       //具体点击位置
        Point ce_point = new Point(pox * TILE_SIZE + TILE_SIZE / 2, poy * TILE_SIZE + TILE_SIZE / 2);
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (onclicked_point == null) {          //判断是否已经点过一次,未被点击
                    if (mapData[poy][pox] == 1) {
                        onclicked_point = ce_point;
                    }
                } else if (on_point.x < onclicked_point.x - 3 * TILE_SIZE / 2 ||
                        on_point.x > onclicked_point.x + 3 * TILE_SIZE / 2 ||
                        on_point.y < onclicked_point.y - 3 * TILE_SIZE / 2 ||
                        on_point.y > onclicked_point.y - TILE_SIZE / 2) {    //无效点击
                    onclicked_point = null;
                } else {
                    if (ce_point.x == onclicked_point.x - TILE_SIZE && ce_point.y == onclicked_point.y - TILE_SIZE) {   //left炮塔
                        paota = "left";
                    }
                    if (ce_point.x == onclicked_point.x + TILE_SIZE && ce_point.y == onclicked_point.y - TILE_SIZE) {   //right炮塔
                        paota = "right";
                    }
                    if (ce_point.x == onclicked_point.x && ce_point.y == onclicked_point.y - TILE_SIZE) {   //middle炮塔
                        paota = "middle";
                    }
                }
                break;
            default:
                break;
        }
    }
}

