package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;
import java.util.List;
import java.util.Objects;

public class Row implements Alignable, Sized {
    private final List<UIElement> children;
    private final int gap;
    private HorizontalAlignment horizontalAlignment = HorizontalAlignment.LEFT;
    private VerticalAlignment verticalAlignment = VerticalAlignment.TOP;
    private boolean fillWidth;
    private boolean fillHeight;
    private int layoutWidth;
    private int layoutHeight;

    public Row(int gap, List<UIElement> children) {
        this.gap = gap;
        this.children = List.copyOf(children);
    }

    @Override
    public Row top() {
        verticalAlignment = VerticalAlignment.TOP;
        return this;
    }

    @Override
    public Row down() {
        verticalAlignment = VerticalAlignment.DOWN;
        return this;
    }

    @Override
    public Row left() {
        return horizontalAlignment(HorizontalAlignment.LEFT);
    }

    @Override
    public Row right() {
        return horizontalAlignment(HorizontalAlignment.RIGHT);
    }

    /** Aligns the group of children horizontally within the available width. */
    public Row horizontalAlignment(HorizontalAlignment alignment) {
        horizontalAlignment = Objects.requireNonNull(alignment, "alignment");
        return this;
    }

    /**
     * Centers the children horizontally as a group and each child vertically within the row height.
     */
    @Override
    public Row center() {
        horizontalAlignment = HorizontalAlignment.CENTER;
        verticalAlignment = VerticalAlignment.CENTER;
        return this;
    }

    @Override
    public void resolveTexts(Function<MessageContent, String> resolver) {
        for (UIElement child : children) child.resolveTexts(resolver);
    }

    @Override
    public void layout(LayoutContext ctx) {
        fillWidth = ctx.fillsWidth();
        fillHeight = ctx.fillsHeight();
        layoutWidth = Math.max(0, ctx.width());
        layoutHeight = Math.max(0, ctx.height());
        var space = new SequenceSpace(children, gap, layoutWidth, false);
        int x = ctx.x() + horizontalAlignment.offset(layoutWidth, space.occupied());
        int unsized = (int) children.stream().filter(child -> !(child instanceof Sized)).count();
        int unsizedWidth = space.remaining() / Math.max(1, unsized);
        if (unsized > 0 && !space.hasFill()) {
            x = ctx.x();
        }
        for (UIElement child : children) {
            int childWidth = space.sizeOf(child, unsizedWidth);
            int childHeight = childHeight(child);
            int childY = ctx.y() + verticalAlignment.offset(layoutHeight, childHeight);
            child.layout(new LayoutContext(x, childY, childWidth, childHeight));
            x += childWidth + gap;
        }
    }

    private int childHeight(UIElement child) {
        if (Fill.fillsHeight(child)) {
            return layoutHeight;
        }
        return child instanceof Sized sized ? sized.getPreferredHeight() : 48;
    }

    @Override
    public void render(GumpBuilder g) {
        for (UIElement child : children) child.render(g);
    }

    @Override
    public int getWidth() { return fillWidth ? layoutWidth : getPreferredWidth(); }

    @Override
    public int getHeight() { return fillHeight ? layoutHeight : getPreferredHeight(); }

    @Override
    public int getPreferredWidth() {
        return children.stream().mapToInt(e -> e instanceof Sized s ? s.getPreferredWidth() : 0).sum()
                + Math.max(0, children.size() - 1) * gap;
    }

    @Override
    public int getPreferredHeight() {
        return children.stream().mapToInt(e -> e instanceof Sized s ? s.getPreferredHeight() : 48).max().orElse(0);
    }
}
