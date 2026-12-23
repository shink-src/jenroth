package org.jenroth.engine.graphics;

import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;

/**
 * Describes the layout of a texture atlas as a grid of equally-sized cells.
 *
 * <p>This class is purely metadata - it doesn't hold any image data. Use it together with a texture to get source
 * rectangles for individual cells.
 */
public final class AtlasLayout {
    private final Sizei gridSize;
    private final Sizei cellSize;

    public AtlasLayout() {
        gridSize = new Sizei(0, 0);
        cellSize = new Sizei(0, 0);
    }

    /**
     * @param gridSize                      Number of columns and rows in the grid.
     * @param cellSize                      Size of each cell in pixels.
     */
    public AtlasLayout(Sizei gridSize, Sizei cellSize) {
        assert gridSize.w() > 0 && gridSize.h() > 0;
        assert cellSize.w() > 0 && cellSize.h() > 0;
        this.gridSize = gridSize;
        this.cellSize = cellSize;
    }

    /**
     * @param index                         Cell index in row-major order.
     * @return                              Source rectangle for the cell.
     */
    public Recti get(int index) {
        assert index >= 0 && index < size();
        int column = index % gridSize.w();
        int row = index / gridSize.w();
        return new Recti(column * cellSize.w(), row * cellSize.h(), cellSize.w(), cellSize.h());
    }

    /**
     * @return                              Total number of cells in the atlas.
     */
    public int size() {
        return gridSize.w() * gridSize.h();
    }

    /**
     * @return                              Total atlas geometry (bounding rectangle starting at origin).
     */
    public Recti geometry() {
        return new Recti(0, 0, gridSize.w() * cellSize.w(), gridSize.h() * cellSize.h());
    }
}
