package cn.gcc.mygame.games.domain;

import android.graphics.Bitmap;
import android.graphics.Point;

public class Enemy extends Sprite {
    private int speed = 1;   //移动速度px  每个绘画时间点所移动的距离
    private int blood = 200;
    private String direction = "";

    public int getSpeed() {
        return speed;
    }

    public void setSpeed(int speed) {
        this.speed = speed;
    }

    public int getBlood() {
        return blood;
    }

    public void setBlood(int blood) {
        this.blood = blood;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Enemy(Bitmap bitmap, Point position) {
        super(bitmap, position);
    }
}
