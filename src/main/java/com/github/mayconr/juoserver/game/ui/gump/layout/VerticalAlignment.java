package com.github.mayconr.juoserver.game.ui.gump.layout;

/** Vertical placement of natural content within available space. */
public enum VerticalAlignment {
    TOP, CENTER, DOWN;

    public int offset(int available, int content) {
        int remaining = Math.max(0, available - content);
        return switch (this) {
            case TOP -> 0;
            case CENTER -> remaining / 2;
            case DOWN -> remaining;
        };
    }
}
