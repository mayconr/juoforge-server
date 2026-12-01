package com.github.mayconr.juoserver.game.ui.gump.text;

import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.model.event.message.PlainTextMessageContent;
import com.github.mayconr.juoserver.game.model.event.message.LocalizedMessageContent;
import java.util.Objects;
import java.util.function.Function;

/** Keeps the original message so the same definition can be rendered in another language. */
public final class GumpText {
    private final MessageContent source;
    private String value;

    public GumpText(String text) {
        source = null;
        value = Objects.requireNonNull(text, "Gump text is required");
    }

    public GumpText(MessageContent source) {
        this.source = Objects.requireNonNull(source, "Gump text is required");
        value = fallback(source);
    }

    public static String fallback(MessageContent source) {
        return switch (source) {
            case PlainTextMessageContent plain -> plain.text();
            case LocalizedMessageContent localized -> localized.fallback();
        };
    }

    public void resolve(Function<MessageContent, String> resolver) {
        if (source != null) value = Objects.requireNonNull(resolver.apply(source), "Resolved gump text is required");
    }

    public String value() { return value; }
}
