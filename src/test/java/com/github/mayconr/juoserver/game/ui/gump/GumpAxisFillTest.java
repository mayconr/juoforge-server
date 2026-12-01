package com.github.mayconr.juoserver.game.ui.gump;

import com.github.mayconr.juoserver.game.ui.gump.input.TextField;
import com.github.mayconr.juoserver.game.ui.gump.layout.Column;
import com.github.mayconr.juoserver.game.ui.gump.layout.LayoutContext;
import com.github.mayconr.juoserver.game.ui.gump.layout.Panel;
import com.github.mayconr.juoserver.game.ui.gump.layout.Row;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GumpAxisFillTest {
    @Test
    void rowChildFillingWidthSharesRemainingWidthAndKeepsPreferredHeight() {
        var field = new TextField(1, 40, 20);
        var row = new Row(10, List.of(new TextField(2, 50, 20), field.fillWidth()));

        new Panel(200, 100, row.fill()).layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(140, field.getWidth());
        assertEquals(20, field.getHeight());
    }

    @Test
    void rowChildFillingHeightKeepsPreferredWidthAndTakesRowHeight() {
        var field = new TextField(1, 40, 20);
        var row = new Row(10, List.of(new TextField(2, 50, 20).fillWidth(), field.fillHeight()));

        new Panel(200, 100, row.fill()).layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(40, field.getWidth());
        assertEquals(100, field.getHeight());
    }

    @Test
    void columnChildFillingHeightSharesRemainingHeightAndKeepsPreferredWidth() {
        var field = new TextField(1, 40, 20);
        var column = new Column(10).add(new TextField(2, 50, 30)).add(field.fillHeight());

        new Panel(200, 100, column.fill()).layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(40, field.getWidth());
        assertEquals(60, field.getHeight());
    }

    @Test
    void columnChildFillingWidthKeepsPreferredHeightAndTakesColumnWidth() {
        var field = new TextField(1, 40, 20);
        var column = new Column(10).add(field.fillWidth()).add(new TextField(2, 50, 30).fillHeight());

        new Panel(200, 100, column.fill()).layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(200, field.getWidth());
        assertEquals(20, field.getHeight());
    }

    @Test
    void panelContentFillingOneAxisIsAlignedOnTheOther() {
        var field = new TextField(1, 40, 20);
        var panel = new Panel(200, 100, field.fillWidth()).down();

        panel.layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(200, field.getWidth());
        assertEquals(20, field.getHeight());
    }

    @Test
    void combiningBothAxesMatchesFill() {
        var combined = new TextField(1, 40, 20);
        var filled = new TextField(2, 40, 20);

        new Panel(200, 100, combined.fillWidth().fillHeight()).layout(new LayoutContext(0, 0, 0, 0));
        new Panel(200, 100, filled.fill()).layout(new LayoutContext(0, 0, 0, 0));

        assertEquals(filled.getWidth(), combined.getWidth());
        assertEquals(filled.getHeight(), combined.getHeight());
    }
}
