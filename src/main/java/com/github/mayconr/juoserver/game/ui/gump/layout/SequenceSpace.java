package com.github.mayconr.juoserver.game.ui.gump.layout;

import java.util.List;

final class SequenceSpace {
    private final boolean vertical;
    private final int fixedSize;
    private int remaining;
    private int fillingChildren;

    SequenceSpace(List<UIElement> children, int gap, int available, boolean vertical) {
        this.vertical = vertical;
        int occupied = Math.max(0, children.size() - 1) * gap;
        for (UIElement child : children) {
            if (fills(child)) {
                fillingChildren++;
            } else {
                occupied += preferredSize(child, vertical ? 48 : 0);
            }
        }
        fixedSize = occupied;
        remaining = Math.max(0, available - fixedSize);
    }

    boolean hasFill() {
        return fillingChildren > 0;
    }

    int occupied() {
        return fixedSize + (hasFill() ? remaining : 0);
    }

    int remaining() {
        return hasFill() ? 0 : remaining;
    }

    int sizeOf(UIElement child, int fallback) {
        if (!fills(child)) {
            return preferredSize(child, fallback);
        }
        int size = remaining / fillingChildren;
        remaining -= size;
        fillingChildren--;
        return size;
    }

    private boolean fills(UIElement child) {
        return vertical ? Fill.fillsHeight(child) : Fill.fillsWidth(child);
    }

    private int preferredSize(UIElement child, int fallback) {
        if (!(child instanceof Sized sized)) {
            return fallback;
        }
        return vertical ? sized.getPreferredHeight() : sized.getPreferredWidth();
    }
}
