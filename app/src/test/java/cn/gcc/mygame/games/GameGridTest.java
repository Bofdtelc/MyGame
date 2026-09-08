package cn.gcc.mygame.games;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class GameGridTest {
    @Test public void rejectsTouchesBeforeSurfaceInitialization() {
        assertEquals(-1, GameGrid.cellAt(0, 0, 0, 12, 7));
    }
    @Test public void rejectsOutsideEdges() {
        assertEquals(-1, GameGrid.cellAt(-1, 20, 48, 12, 7));
        assertEquals(-1, GameGrid.cellAt(20, -1, 48, 12, 7));
        assertEquals(-1, GameGrid.cellAt(576, 20, 48, 12, 7));
        assertEquals(-1, GameGrid.cellAt(20, 336, 48, 12, 7));
    }
    @Test public void acceptsFirstLastAndInternalBoundaryCells() {
        assertEquals(0, GameGrid.cellAt(0, 0, 48, 12, 7));
        assertEquals(83, GameGrid.cellAt(575, 335, 48, 12, 7));
        assertEquals(13, GameGrid.cellAt(48, 48, 48, 12, 7));
    }
}
