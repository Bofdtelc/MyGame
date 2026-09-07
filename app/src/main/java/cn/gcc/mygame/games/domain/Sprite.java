package cn.gcc.mygame.games.domain;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;

/*
 * 精灵类基类
 * */
public class Sprite {
    private Bitmap bitmap;//默认图片
    private Point position;//中心点位置

    public Bitmap getBitmap() {
        return bitmap;
    }

    public void setBitmap(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public Point getPosition() {
        return position;
    }

    public void setPosition(Point position) {
        this.position = position;
    }

    public Sprite(Bitmap bitmap, Point position) {
        this.bitmap = bitmap;
        this.position = position;
    }

    //绘制自身
    public void drawSelf(Canvas canvas) {
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, position.x - bitmap.getWidth() / 2,
                    position.y - bitmap.getHeight() / 2, null);
        }
    }
}
