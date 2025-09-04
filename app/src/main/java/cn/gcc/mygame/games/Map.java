package cn.gcc.mygame.games;

import android.graphics.Canvas;

public class Map {
    private int[][] terrainTypes;// 假设地形类型用整数表示
    // 其他属性，如塔的位置、敌人路径等

    public Map(int width, int height) {
        terrainTypes = new int[width][height];
        // 初始化地形类型，这里只是一个示例
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                terrainTypes[x][y] = 0; // 0 表示草地或其他默认地形
            }
        }
    }
}
