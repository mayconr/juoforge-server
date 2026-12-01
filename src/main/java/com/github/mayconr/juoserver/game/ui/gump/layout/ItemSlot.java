package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.ui.gump.tooltip.TooltipElement;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;

public class ItemSlot extends TooltipElement implements Sized {
    private boolean fillWidth;
    private boolean fillHeight;
    private int layoutWidth, layoutHeight;

    private final UIElement content;
    private final int width;
    private final int height;
    private final int backgroundId;
    private int x, y;

    public ItemSlot(int size, UIElement content) {
        this(size, size, content);
    }

    public ItemSlot(int width, int height, UIElement content) {
        this(3000, width, height, content);
    }

    public ItemSlot(int backgroundId, int width, int height, UIElement content) {
        if (backgroundId < 0 || backgroundId > 0xFFFF)
            throw new IllegalArgumentException("Background ID must fit an unsigned short");
        if (width < 8 || height < 8) throw new IllegalArgumentException("Item slot must accommodate its padding");
        this.backgroundId = backgroundId;
        this.width = width;
        this.height = height;
        this.content = content;
    }

    @Override
    public void resolveTexts(Function<MessageContent, String> resolver) {
        content.resolveTexts(resolver);
    }

    @Override
    public void layout(LayoutContext ctx) {
        fillWidth = ctx.fillsWidth();
        fillHeight = ctx.fillsHeight();
        layoutWidth = Math.max(0, ctx.width());
        layoutHeight = Math.max(0, ctx.height());
        x = ctx.x();
        y = ctx.y();

        content.layout(contentArea());
    }

    /**
     * Filled axes take the padded area. Other axes center the actual content bounds, including art larger
     * than the frame; clamping the offset to zero would leave all overflow on the right/bottom.
     */
    private LayoutContext contentArea() {
        int paddedWidth = Math.max(0, getWidth() - 8);
        int paddedHeight = Math.max(0, getHeight() - 8);
        if (!(content instanceof Sized sized)) {
            return new LayoutContext(x + 4, y + 4, paddedWidth, paddedHeight);
        }
        boolean fillsWidth = Fill.fillsWidth(content);
        boolean fillsHeight = Fill.fillsHeight(content);
        int contentWidth = fillsWidth ? paddedWidth : sized.getPreferredWidth();
        int contentHeight = fillsHeight ? paddedHeight : sized.getPreferredHeight();
        int contentX = fillsWidth ? x + 4 : x + Math.floorDiv(getWidth() - contentWidth, 2);
        int contentY = fillsHeight ? y + 4 : y + Math.floorDiv(getHeight() - contentHeight, 2);
        return new LayoutContext(contentX, contentY, contentWidth, contentHeight);
    }

    @Override
    public void render(GumpBuilder g) {
        g.resizePic(x, y, backgroundId, getWidth(), getHeight());
        renderTooltip(g);
        content.render(g);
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
