package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;

public class FormField implements UIElement, Sized {

    private final UIElement label;
    private final UIElement field;
    private final boolean inline;
    private final int gap;

    public FormField(UIElement label, UIElement field, boolean inline, int gap) {
        this.label = label;
        this.field = field;
        this.inline = inline;
        this.gap = gap;
    }

    public static FormField stacked(UIElement label, UIElement field) {
        return new FormField(label, field, false, 4);
    }

    public static FormField inline(UIElement label, UIElement field) {
        return new FormField(label, field, true, 8);
    }

    @Override
    public void resolveTexts(Function<MessageContent, String> resolver) {
        label.resolveTexts(resolver);
        field.resolveTexts(resolver);
    }

    @Override
    public void layout(LayoutContext ctx) {
        if (inline) {
            layoutInline(ctx);
        } else {
            layoutStacked(ctx);
        }
    }

    /** Elements filling the width share the row; elements filling the height take the full height. */
    private void layoutInline(LayoutContext ctx) {
        boolean labelFills = Fill.fillsWidth(label);
        boolean fieldFills = Fill.fillsWidth(field);
        int available = Math.max(0, ctx.width() - gap);
        int fieldWidth = field instanceof Sized sized ? sized.getPreferredWidth() : available;
        int labelWidth = 80;
        if (labelFills) {
            labelWidth = fieldFills ? available / 2 : Math.max(0, available - fieldWidth);
        }
        int fieldArea = !labelFills || fieldFills ? Math.max(0, available - labelWidth) : fieldWidth;
        int labelHeight = Fill.fillsHeight(label) ? ctx.height() : labelHeight();
        int fieldHeight = Fill.fillsHeight(field) ? ctx.height() : fieldHeight();
        label.layout(ctx.child(ctx.x(), ctx.y(), labelWidth, labelHeight));
        field.layout(ctx.child(ctx.x() + labelWidth + gap, ctx.y(), fieldArea, fieldHeight));
    }

    /** Elements filling the height share the column; both elements receive the full width. */
    private void layoutStacked(LayoutContext ctx) {
        boolean labelFills = Fill.fillsHeight(label);
        boolean fieldFills = Fill.fillsHeight(field);
        int available = Math.max(0, ctx.height() - gap);
        int labelHeight = labelHeight();
        int fieldHeight = fieldHeight();
        if (labelFills) {
            labelHeight = fieldFills ? available / 2 : Math.max(0, available - fieldHeight);
        }
        if (fieldFills) {
            fieldHeight = Math.max(0, available - labelHeight);
        }
        label.layout(ctx.child(ctx.x(), ctx.y(), ctx.width(), labelHeight));
        field.layout(ctx.child(ctx.x(), ctx.y() + labelHeight + gap, ctx.width(), fieldHeight));
    }

    @Override
    public void render(GumpBuilder g) {
        label.render(g);
        field.render(g);
    }
    private int labelHeight() { return label instanceof Sized s ? s.getPreferredHeight() : 20; }
    private int fieldHeight() { return field instanceof Sized s ? s.getPreferredHeight() : 24; }

    @Override
    public int getWidth() {
        int labelWidth = label instanceof Sized s ? s.getPreferredWidth() : 80;
        int fieldWidth = field instanceof Sized s ? s.getPreferredWidth() : 0;
        return inline ? 80 + gap + fieldWidth : Math.max(labelWidth, fieldWidth);
    }

    @Override
    public int getHeight() {
        return inline ? Math.max(labelHeight(), fieldHeight()) : labelHeight() + gap + fieldHeight();
    }
}
