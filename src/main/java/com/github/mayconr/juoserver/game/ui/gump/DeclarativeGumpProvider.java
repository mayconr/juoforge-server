package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;

import java.util.Objects;
import java.util.function.Function;

record DeclarativeGumpProvider(DeclarativeGumpUI gump) implements GumpProvider {

    DeclarativeGumpProvider {
        Objects.requireNonNull(gump, "Gump UI is required");
    }

    @Override
    public void render(GumpBuilder builder, Function<MessageContent, String> textResolver) {
        gump.render(builder, textResolver);
    }
}
