package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonGumpProviderTest {

    @Test
    void buildsPanelWithManagedAndFreelyPositionedChildren() throws IOException {
        var provider = JsonGumpProvider.fromJson("""
                {"version":1,"prompt":"Ignored","components":[
                  {"type":"PANEL","x":126,"y":99,"width":503,"height":317,"graphicId":2600,
                   "resizable":true,"children":[
                    {"type":"ROW","x":10,"y":10,"fillWidth":true,"spacing":8,
                     "horizontalAlignment":"CENTER","children":[
                      {"type":"LABEL","x":80,"y":40,"text":"{literal}","fontId":2,"children":[]}
                    ]},
                    {"type":"BUTTON","x":30,"y":80,"normalId":238,"pressedId":239,"buttonId":1,"children":[]},
                    {"type":"TEXT_FIELD","x":30,"y":120,"width":100,"height":24,
                     "entryId":4,"initialText":"Initial","maxCharacters":0,"children":[]}
                   ]}
                ]}
                """);
        var builder = new GumpBuilder();
        provider.render(builder, content -> { throw new AssertionError("Expected literal content"); });

        String layout = builder.buildLayout();
        assertTrue(layout.contains("{resizepic 126 99 2600 503 317}"));
        assertTrue(layout.contains("{text 346 109 "));
        assertTrue(layout.contains("{button 156 179 238 239 1 0 1}"));
        assertTrue(layout.contains("{textentry 160 223 92 16 0 4 1}"));
        assertEquals(List.of("{literal}", "Initial"), builder.buildTexts());
    }

    @Test
    void rejectsAnUnsupportedDesignVersion() {
        assertThrows(IOException.class, () -> JsonGumpProvider.fromJson("""
                {"version":2,"components":[]}
                """));
    }
}
