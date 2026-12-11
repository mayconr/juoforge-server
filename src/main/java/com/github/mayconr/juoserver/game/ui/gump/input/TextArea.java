package com.github.mayconr.juoserver.game.ui.gump.input;

import com.github.mayconr.juoserver.game.ui.gump.layout.LayoutContext;
import com.github.mayconr.juoserver.game.ui.gump.layout.Sized;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.ui.gump.tooltip.TooltipElement;

public class TextArea extends TooltipElement implements Sized {
    private boolean fillWidth;
    private boolean fillHeight;
    private int layoutWidth, layoutHeight;

    private final int entryId;
    private final int width;
    private final int height;
    private final int backgroundId;
    private int x, y;

    public TextArea(int entryId, int width, int height) {
        this(entryId, width, height, 3000);
    }

    public TextArea(int entryId, int width, int height, int backgroundId) {
        this.entryId = entryId;
        this.width = width;
        this.height = height;
        this.backgroundId = backgroundId;
    }

    @Override
    public void layout(LayoutContext ctx) {
        fillWidth = ctx.fillsWidth();
        fillHeight = ctx.fillsHeight();
        layoutWidth = Math.max(0, ctx.width());
        layoutHeight = Math.max(0, ctx.height());
        x = ctx.x();
        y = ctx.y();
    }

    @Override
    public void render(GumpBuilder g) {
        g.resizePic(x, y, backgroundId, getWidth(), getHeight());
        renderTooltip(g);
        g.textEntry(x + 4, y + 4, getWidth() - 8, getHeight() - 8, 0, entryId, -1);
        renderTooltip(g);
    }

    @Override
    public int getWidth() {
        return fillWidth ? layoutWidth : width;
    }

    @Override
    public int getHeight() {
        return fillHeight ? layoutHeight : height;
    }

    @Override
    public int getPreferredWidth() { return width; }

    @Override
    public int getPreferredHeight() { return height; }
}
