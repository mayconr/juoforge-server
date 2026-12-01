package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;

/** Marks an element that takes the space its parent assigns along one or both axes. */
final class Fill implements UIElement, Sized {
    private final UIElement content;
    private final boolean width;
    private final boolean height;
    private LayoutContext area;

    Fill(UIElement content, boolean width, boolean height) {
        this.content = content;
        this.width = width;
        this.height = height;
    }

    static boolean fillsWidth(UIElement element) {
        return element instanceof Fill fill && fill.width;
    }

    static boolean fillsHeight(UIElement element) {
        return element instanceof Fill fill && fill.height;
    }

    @Override
    public UIElement fill() {
        return new Fill(content, true, true);
    }

    @Override
    public UIElement fillWidth() {
        return width ? this : new Fill(content, true, height);
    }

    @Override
    public UIElement fillHeight() {
        return height ? this : new Fill(content, width, true);
    }

    @Override
    public void resolveTexts(Function<MessageContent, String> resolver) {
        content.resolveTexts(resolver);
    }

    @Override
    public void layout(LayoutContext ctx) {
        area = ctx.filling(width, height);
        content.layout(area);
    }

    @Override
    public void render(GumpBuilder builder) {
        content.render(builder);
    }

    @Override
    public int getWidth() {
        if (area != null && width) {
            return area.width();
        }
        return content instanceof Sized sized ? sized.getWidth() : getPreferredWidth();
    }

    @Override
    public int getHeight() {
        if (area != null && height) {
            return area.height();
        }
        return content instanceof Sized sized ? sized.getHeight() : getPreferredHeight();
    }

    @Override
    public int getPreferredWidth() {
        return content instanceof Sized sized ? sized.getPreferredWidth() : 0;
    }

    @Override
    public int getPreferredHeight() {
        return content instanceof Sized sized ? sized.getPreferredHeight() : 48;
    }
}
