package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;

import java.util.function.Function;

/** Supplies the layout and text for a gump being sent to a player. */
@FunctionalInterface
public interface GumpProvider {

    /** Writes the gump into the builder, using the supplied resolver for message content. */
    void render(GumpBuilder builder, Function<MessageContent, String> textResolver);

    /** Adapts a declarative gump to the provider contract. */
    static GumpProvider of(DeclarativeGumpUI gump) {
        return new DeclarativeGumpProvider(gump);
    }
}
