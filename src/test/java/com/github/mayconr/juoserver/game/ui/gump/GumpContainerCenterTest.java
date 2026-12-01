package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.ui.gump.layout.Column;
import com.github.mayconr.juoserver.game.ui.gump.layout.LayoutContext;
import com.github.mayconr.juoserver.game.ui.gump.layout.Panel;
import com.github.mayconr.juoserver.game.ui.gump.layout.Row;
import com.github.mayconr.juoserver.game.ui.gump.layout.UIElement;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.ui.gump.text.Label;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GumpContainerCenterTest {
    private String render(UIElement element, int width, int height) {
        element.layout(new LayoutContext(10, 20, width, height));
        var builder = new GumpBuilder().page(0);
        element.render(builder);
        return builder.buildLayout();
    }

    @Test
    void centersRowOnBothAxesIncludingGaps() {
        var row = new Row(10, List.of(new Label("test"), new Label("test"))).center();
        var layout = render(row, 100, 100);
        assertTrue(layout.contains("{text 27 63 1152 0}"));
        assertTrue(layout.contains("{text 65 63 1152 1}"));
    }

    @Test
    void centersColumnVerticallyIncludingSpacing() {
        var column = new Column(10).add(new Label("test")).add(new Label("test")).center();
        var layout = render(column, 100, 100);
        assertTrue(layout.contains("{text 10 51 1152 0}"));
        assertTrue(layout.contains("{text 10 75 1152 1}"));
    }

    @Test
    void preservesDefaultAndDoesNotOffsetOversizedChildren() {
        assertTrue(render(new Row(0, List.of(new Label("test"))), 100, 100)
                .contains("{text 10 20 1152 0}"));
        assertTrue(render(new Column(0).add(new Label("test")), 100, 100)
                .contains("{text 10 20 1152 0}"));
        assertTrue(render(new Row(0, List.of(new Label("test"))).center(), 10, 10)
                .contains("{text 10 20 1152 0}"));
        assertTrue(render(new Column(0).add(new Label("test")).center(), 10, 10)
                .contains("{text 10 20 1152 0}"));
    }

    @Test
    void filledChildrenUseTheWholeAreaOfCenteredSequences() {
        var row = new Row(0, List.of(new Label("test").fill())).center();
        var column = new Column(0).add(new Label("test").fill()).center();
        assertTrue(render(new Panel(100, 100, row.fill()), 0, 0).contains("{text 10 20 1152 0}"));
        assertTrue(render(new Panel(100, 100, column.fill()), 0, 0).contains("{text 10 20 1152 0}"));
    }

    @Test
    void combinesWithParentFitAndNestedCentering() {
        var column = new Column(0).add(new Label("test")).center();
        var row = new Row(0, List.of(column)).center();
        var parent = new Panel(100, 100, row.fill());
        assertTrue(render(parent, 0, 0).contains("{text 46 63 1152 0}"));
        var fullColumn = new Column(0).add(new Label("test")).center();
        assertTrue(render(new Panel(100, 100, fullColumn.fill()), 0, 0)
                .contains("{text 10 63 1152 0}"));
    }
}
