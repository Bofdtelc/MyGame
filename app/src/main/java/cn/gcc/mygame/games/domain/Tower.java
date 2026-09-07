package cn.gcc.mygame.games.domain;

import android.graphics.Bitmap;
import android.graphics.Point;

import java.util.List;

public class Tower extends Sprite {
    private int attackRange = 300;   //炮塔攻击范围

    public Tower(Bitmap bitmap, Point position) {
        super(bitmap, position);
    }

    public void create(Bitmap bitmap, Point position) {

    }

    public boolean IsCreateBullet(Point en_position, Point to_position) {
        // 计算炮塔位置（to_position）与敌人位置（en_position）之间的距离
        int distance = (int) Math.sqrt(Math.pow(to_position.x - en_position.x, 2) + Math.pow(to_position.y - en_position.y, 2));
        // 检查敌人是否在攻击范围内
        if (distance <= attackRange) {
            // 敌人在攻击范围内，创建并发射子弹
            return true;
        } else {
            return false;// 敌人不在攻击范围内，不采取行动
        }
    }

}
