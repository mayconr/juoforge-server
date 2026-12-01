package com.github.mayconr.juoserver.game.ui.gump.layout;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import java.util.function.Function;

public interface UIElement {
    /** Resolves text before any dimensions or positions are computed. */
    default void resolveTexts(Function<MessageContent, String> resolver) {}

    /** Takes the space its parent assigns on both axes. Equivalent to {@code fillWidth().fillHeight()}. */
    default UIElement fill() {
        return new Fill(this, true, true);
    }

    /**
     * Takes the width its parent assigns. In a row, filling children share the width left by their
     * siblings; in other parents, they take the full width.
     */
    default UIElement fillWidth() {
        return new Fill(this, true, false);
    }

    /**
     * Takes the height its parent assigns. In a column, filling children share the height left by their
     * siblings; in other parents, they take the full height.
     */
    default UIElement fillHeight() {
        return new Fill(this, false, true);
    }

    void layout(LayoutContext ctx);

    void render(GumpBuilder g);
}
