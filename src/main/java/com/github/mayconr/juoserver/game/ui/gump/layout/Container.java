package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;

import java.util.ArrayList;
import java.util.List;

abstract class Container implements UIElement {
    protected final List<UIElement> children = new ArrayList<>();
    protected int x, y, width, height;

    Container(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public Container add(UIElement e) {
        children.add(e);
        return this;
    }

    @Override
    public void resolveTexts(Function<MessageContent, String> resolver) {
        for (UIElement child : children) child.resolveTexts(resolver);
    }

    @Override
    public void render(GumpBuilder g) {
        for (UIElement e : children) e.render(g);
    }
}
