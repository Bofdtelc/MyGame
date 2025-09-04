package cn.gcc.mygame.games.domain;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.telecom.StatusHints;

public class Bullet extends Sprite {
    private Point enemy_position;
    private float speed = 4; // 子弹的速度，可根据需要调整   0.01秒
    /**
     * 构造函数，初始化子弹的位置和目标敌人位置。
     * @param bitmap 子弹的位图图像
     * @param startPosition 子弹的初始位置
     * @param enemyPosition 敌人的位置，用于计算移动方向
     */
    public Bullet(Bitmap bitmap, Point startPosition, Point enemyPosition) {
        super(bitmap, startPosition);
        this.enemy_position = enemyPosition;
    }

    public Point getEnemy_position() {
        return enemy_position;
    }
    public void setEnemy_position(Point enemy_position) {
        this.enemy_position = enemy_position;
    }

    /**
     * 更新子弹位置的方法，使子弹沿直线向敌人方向移动。
     */
    public boolean update() {
        // 计算移动向量
        int dx = enemy_position.x - getPosition().x;
        int dy = enemy_position.y - getPosition().y;
        float distance = (float) Math.sqrt(Math.pow(dx, 2) + Math.pow(dy, 2)); // 计算距离

        // 防止除以零错误，如果敌人就在当前位置，则无需移动
        if (distance == 0) return true;

        // 计算单位向量（即方向向量）
        float moveX = speed / distance * dx;
        float moveY = dy / distance * speed;

        if (Math.abs(moveX)>= Math.abs(dx)  && Math.abs(moveY) >= Math.abs(dy)){
            setPosition(enemy_position);
        }else {
            Point newPosition = new Point((int) (getPosition().x + moveX), (int) (getPosition().y + moveY));
            // 根据速度和方向更新位置
            setPosition(newPosition);
        }
        return false;
    }
}


