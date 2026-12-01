package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.ui.gump.image.Image;
import com.github.mayconr.juoserver.game.ui.gump.input.TextField;
import com.github.mayconr.juoserver.game.ui.gump.layout.Column;
import com.github.mayconr.juoserver.game.ui.gump.layout.FormField;
import com.github.mayconr.juoserver.game.ui.gump.layout.LayoutContext;
import com.github.mayconr.juoserver.game.ui.gump.layout.Page;
import com.github.mayconr.juoserver.game.ui.gump.layout.Panel;
import com.github.mayconr.juoserver.game.ui.gump.layout.Row;
import com.github.mayconr.juoserver.game.ui.gump.layout.Sized;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.ui.gump.text.Label;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GumpFitLayoutTest {
    @Test
    void fillingPanelUsesTheRemainingRowSpaceAndMovesFollowingPanels() {
        var first = new Panel(3000, 240, 160, new Label("first"));
        var second = new Panel(3000, 240, 160, new Label("second"));
        var third = new Panel(3000, 240, 160, new Label("third"));
        var fourth = new Panel(3000, 240, 160, new Label("fourth"));
        var row = new Row(5, List.of(first, second.fill(), third, fourth));
        var root = new Panel(980, 160, row.fill());
        var builder = new GumpBuilder();

        new DeclarativeGumpUI(new Page(0).add(root)).render(builder);

        assertEquals(245, second.getWidth());
        assertEquals(160, second.getHeight());
        String layout = builder.buildLayout();
        assertTrue(layout.contains("{resizepic 0 0 3000 240 160}"));
        assertTrue(layout.contains("{resizepic 245 0 3000 245 160}"));
        assertTrue(layout.contains("{resizepic 495 0 3000 240 160}"));
        assertTrue(layout.contains("{resizepic 740 0 3000 240 160}"));
    }

    @Test
    void fixedArtReservesTheRemainingAreaAndKeepsItsNativeCommand() {
        var image = new Image(123, 20, 20).fill();
        var row = new Row(5, List.of(image, new Label("A")));
        var builder = new GumpBuilder();

        new DeclarativeGumpUI(new Page(0).add(new Panel(100, 60, row.fill()))).render(builder);

        assertEquals(88, ((Sized) image).getWidth());
        assertEquals(60, ((Sized) image).getHeight());
        assertTrue(builder.buildLayout().contains("{gumppic 0 0 123}"));
        assertTrue(builder.buildLayout().contains("{text 93 0 "));
    }

    @Test
    void inlineFieldSubtractsTheLabelSlotAndGap() {
        var field = new TextField(1, 40, 20);
        var form = FormField.inline(new Label("Name"), field.fill());
        var root = new Panel(200, 60, form.fill());

        root.layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(112, field.getWidth());
        assertEquals(60, field.getHeight());
    }

    @Test
    void singleChildFillsBothAxes() {
        var rowLabel = new Label("test");
        var columnLabel = new Label("test");
        var row = new Row(10, List.of(rowLabel.fill()));
        var column = new Column(10).add(columnLabel.fill());
        new Panel(3000, 200, 200, row.fill()).layout(new LayoutContext(0, 0, 0, 0));
        new Panel(3000, 200, 200, column.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(180, rowLabel.getWidth());
        assertEquals(180, rowLabel.getHeight());
        assertEquals(180, columnLabel.getWidth());
        assertEquals(180, columnLabel.getHeight());
    }

    @Test
    void rowDistributesAllChildrenRegardlessOfPreferredSize() {
        var first = new Panel(40, 20, new Label("first"));
        var second = new Panel(100, 50, new Label("second"));
        var third = new Panel(10, 10, new Label("third"));
        var row = new Row(10, List.of(first.fill(), second.fill(), third.fill()));
        new Panel(3000, 200, 200, row.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(53, first.getWidth());
        assertEquals(53, second.getWidth());
        assertEquals(54, third.getWidth());
        assertEquals(180, first.getHeight());
        assertEquals(180, second.getHeight());
        assertEquals(180, third.getHeight());
    }

    @Test
    void columnDistributesAllChildrenAndRecomputesAfterResize() {
        var first = new Label("first");
        var second = new Panel(50, 80, new Label("second"));
        var column = new Column(10).add(first.fill()).add(second.fill());
        new Panel(200, 111, column.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(50, first.getHeight());
        assertEquals(51, second.getHeight());
        assertEquals(200, first.getWidth());
        assertEquals(200, second.getWidth());
        new Panel(100, 30, column.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(10, first.getHeight());
        assertEquals(10, second.getHeight());
        assertEquals(100, first.getWidth());
        new Panel(100, 5, column.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(0, first.getHeight());
        assertEquals(0, second.getHeight());
    }

    @Test
    void nestedLayoutsDistributeTheirOwnChildren() {
        var topLeft = new Label("a");
        var bottomLeft = new Label("b");
        var topRight = new Label("c");
        var bottomRight = new Label("d");
        var left = new Column(10).add(topLeft.fill()).add(bottomLeft.fill());
        var right = new Column(10).add(topRight.fill()).add(bottomRight.fill());
        var row = new Row(10, List.of(left.fill(), right.fill()));
        new Panel(210, 110, row.fill()).layout(new LayoutContext(0, 0, 0, 0));
        for (var label : List.of(topLeft, bottomLeft, topRight, bottomRight)) {
            assertEquals(100, label.getWidth());
            assertEquals(50, label.getHeight());
        }
    }

    @Test
    void handlesEmptyContainers() {
        var row = new Row(10, List.of());
        var column = new Column(10);
        new Panel(100, 100, row.fill()).layout(new LayoutContext(0, 0, 0, 0));
        new Panel(100, 100, column.fill()).layout(new LayoutContext(0, 0, 0, 0));
        assertEquals(100, row.getWidth());
        assertEquals(100, column.getHeight());
    }

    @Test
    void preservesNaturalSizesWithoutFitAndRestoresChildrenOnRelayout() {
        var first = new Label("test");
        var second = new Label("test");
        var row = new Row(5, List.of(first, second));
        var column = new Column(5).add(row).add(new Label("test"));
        column.layout(new LayoutContext(0, 0, 200, 200));
        assertEquals(61, row.getWidth());
        assertEquals(14, row.getHeight());
        assertEquals(61, column.getWidth());
        assertEquals(33, column.getHeight());
        new Panel(200, 200, first.fill()).layout(new LayoutContext(0, 0, 0, 0));
        row.layout(new LayoutContext(0, 0, 200, 200));
        assertEquals(28, first.getWidth());
        assertEquals(14, first.getHeight());
    }
}
