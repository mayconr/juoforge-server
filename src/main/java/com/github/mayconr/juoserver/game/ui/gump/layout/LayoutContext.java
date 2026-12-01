package com.github.mayconr.juoserver.game.ui.gump.layout;

/** Area a parent assigns to an element during layout, and the axes along which the element fills it. */
public final class LayoutContext {
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final boolean fillsWidth;
    private final boolean fillsHeight;
    private final boolean pageRoot;

    public LayoutContext(int x, int y, int width, int height) {
        this(x, y, width, height, false, false, false);
    }

    private LayoutContext(int x, int y, int width, int height,
                          boolean fillsWidth, boolean fillsHeight, boolean pageRoot) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.fillsWidth = fillsWidth;
        this.fillsHeight = fillsHeight;
        this.pageRoot = pageRoot;
    }

    /** Creates the area of a page laid out directly by a gump, which has no viewport size. */
    public static LayoutContext pageRoot() {
        return new LayoutContext(0, 0, 0, 0, false, false, true);
    }

    public LayoutContext child(int x, int y, int width, int height) {
        return new LayoutContext(x, y, width, height);
    }

    /** Creates a child area at an offset from this area's origin. */
    public LayoutContext offset(int x, int y, int width, int height) {
        return child(this.x + x, this.y + y, width, height);
    }

    /** Creates the same area with the given filled axes. */
    LayoutContext filling(boolean width, boolean height) {
        return new LayoutContext(x, y, Math.max(0, this.width), Math.max(0, this.height), width, height, pageRoot);
    }

    public int x() { return x; }

    public int y() { return y; }

    public int width() { return width; }

    public int height() { return height; }

    /** Whether the element must take the assigned width instead of its preferred width. */
    public boolean fillsWidth() { return fillsWidth; }

    /** Whether the element must take the assigned height instead of its preferred height. */
    public boolean fillsHeight() { return fillsHeight; }

    boolean isPageRoot() { return pageRoot; }
}
