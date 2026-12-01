package com.github.mayconr.juoserver.game.ui.gump.layout;

import java.util.List;
import java.util.Objects;

public class Column extends Container implements Sized, Alignable {
    private final int spacing;
    private VerticalAlignment verticalAlignment = VerticalAlignment.TOP;
    private HorizontalAlignment horizontalAlignment = HorizontalAlignment.LEFT;
    private boolean fillWidth;
    private boolean fillHeight;

    public Column(int spacing) {
        this(spacing, List.of());
    }

    public Column(int spacing, List<UIElement> children) {
        super(0, 0, 0, 0);
        this.spacing = spacing;
        this.children.addAll(List.copyOf(children));
    }

    @Override
    public Column top() {
        verticalAlignment = VerticalAlignment.TOP;
        return this;
    }

    @Override
    public Column down() {
        verticalAlignment = VerticalAlignment.DOWN;
        return this;
    }

    @Override
    public Column left() {
        return horizontalAlignment(HorizontalAlignment.LEFT);
    }

    @Override
    public Column right() {
        return horizontalAlignment(HorizontalAlignment.RIGHT);
    }

    /** Aligns each child horizontally within the available width. */
    public Column horizontalAlignment(HorizontalAlignment alignment) {
        horizontalAlignment = Objects.requireNonNull(alignment, "alignment");
        return this;
    }

    /** Centers the children vertically as a group. */
    @Override
    public Column center() {
        verticalAlignment = VerticalAlignment.CENTER;
        return this;
    }

    @Override
    public Column add(UIElement element) {
        super.add(element);
        return this;
    }

    @Override
    public void layout(LayoutContext ctx) {
        fillWidth = ctx.fillsWidth();
        fillHeight = ctx.fillsHeight();
        x = ctx.x();
        y = ctx.y();
        width = Math.max(0, ctx.width());
        height = Math.max(0, ctx.height());
        var space = new SequenceSpace(children, spacing, height, true);
        int cy = ctx.y() + verticalAlignment.offset(height, space.occupied());
        for (UIElement child : children) {
            int childHeight = space.sizeOf(child, 48);
            int childWidth = child instanceof Sized sized ? sized.getPreferredWidth() : width;
            if (Fill.fillsWidth(child) || horizontalAlignment == HorizontalAlignment.LEFT) {
                childWidth = width;
            }
            int childX = ctx.x() + horizontalAlignment.offset(width, childWidth);
            child.layout(new LayoutContext(childX, cy, childWidth, childHeight));
            cy += childHeight + spacing;
        }
    }

    @Override
    public int getWidth() { return fillWidth ? width : getPreferredWidth(); }

    @Override
    public int getHeight() { return fillHeight ? height : getPreferredHeight(); }

    @Override
    public int getPreferredWidth() {
        return children.stream().mapToInt(e -> e instanceof Sized s ? s.getPreferredWidth() : 0).max().orElse(0);
    }

    @Override
    public int getPreferredHeight() {
        return children.stream().mapToInt(e -> e instanceof Sized s ? s.getPreferredHeight() : 48).sum()
                + Math.max(0, children.size() - 1) * spacing;
    }
}
