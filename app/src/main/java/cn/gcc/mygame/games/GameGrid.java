package cn.gcc.mygame.games;

/** Converts local Surface coordinates to a bounded, row-major cell index. */
final class GameGrid {
    private GameGrid() {}

    static int cellAt(int x, int y, int tileSize, int columns, int rows) {
        if (tileSize <= 0 || x < 0 || y < 0 || columns <= 0 || rows <= 0) return -1;
        int column = x / tileSize;
        int row = y / tileSize;
        return column < columns && row < rows ? row * columns + column : -1;
    }
}
