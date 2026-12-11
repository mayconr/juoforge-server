package com.github.mayconr.juoserver.game.ui.gump;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.game.ui.gump.image.Image;
import com.github.mayconr.juoserver.game.ui.gump.image.ItemIcon;
import com.github.mayconr.juoserver.game.ui.gump.input.Button;
import com.github.mayconr.juoserver.game.ui.gump.input.Checkbox;
import com.github.mayconr.juoserver.game.ui.gump.input.Radio;
import com.github.mayconr.juoserver.game.ui.gump.input.RadioGroup;
import com.github.mayconr.juoserver.game.ui.gump.input.TextArea;
import com.github.mayconr.juoserver.game.ui.gump.input.TextField;
import com.github.mayconr.juoserver.game.ui.gump.layout.Column;
import com.github.mayconr.juoserver.game.ui.gump.layout.FormField;
import com.github.mayconr.juoserver.game.ui.gump.layout.HorizontalAlignment;
import com.github.mayconr.juoserver.game.ui.gump.layout.LayoutContext;
import com.github.mayconr.juoserver.game.ui.gump.layout.Page;
import com.github.mayconr.juoserver.game.ui.gump.layout.Panel;
import com.github.mayconr.juoserver.game.ui.gump.layout.Row;
import com.github.mayconr.juoserver.game.ui.gump.layout.Sized;
import com.github.mayconr.juoserver.game.ui.gump.layout.UIElement;
import com.github.mayconr.juoserver.game.ui.gump.layout.VerticalAlignment;
import com.github.mayconr.juoserver.game.ui.gump.render.GumpBuilder;
import com.github.mayconr.juoserver.game.ui.gump.text.HtmlGump;
import com.github.mayconr.juoserver.game.ui.gump.text.Label;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Compiles a JuoStudio gump design into a reusable declarative gump. */
public final class JsonGumpProvider implements GumpProvider {

    private static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private final DeclarativeGumpUI gump;

    private JsonGumpProvider(DeclarativeGumpUI gump) {
        this.gump = gump;
    }

    /** Reads a version 1 JuoStudio design. */
    public static JsonGumpProvider fromJson(String json) throws IOException {
        var document = JSON.readTree(json);
        try {
            if (integer(document, "version") != 1) {
                throw new IllegalArgumentException("Unsupported gump design version");
            }
            var page = new Page(0);
            var compiler = new Compiler();
            for (var component : array(document, "components")) {
                page.add(compiler.positioned(component, 0, true));
            }
            return new JsonGumpProvider(new DeclarativeGumpUI(page));
        } catch (IllegalArgumentException failure) {
            throw new IOException("Invalid gump design: " + failure.getMessage(), failure);
        }
    }

    @Override
    public void render(GumpBuilder builder, Function<MessageContent, String> textResolver) {
        gump.render(builder, textResolver);
    }

    private static final class Compiler {
        private int nextSwitchId = 1;

        private UIElement positioned(JsonNode node, int inset, boolean root) {
            var element = compile(node);
            boolean fill = flag(node, "fill", false);
            boolean fillWidth = fill || flag(node, "fillWidth", false);
            boolean fillHeight = fill || flag(node, "fillHeight", false);
            int x = integer(node, "x");
            int y = integer(node, "y");
            return new Positioned(element, root ? x : fillWidth ? 0 : x - inset,
                    root ? y : fillHeight ? 0 : y - inset, !root && fillWidth, !root && fillHeight);
        }

        private UIElement compile(JsonNode node) {
            var children = array(node, "children");
            var kind = requiredText(node, "type");
            try {
                var element = switch (kind) {
                    case "PANEL" -> panel(node, children);
                    case "ROW" -> new Row(integer(node, "spacing"), compileChildren(children))
                            .horizontalAlignment(alignment(node, "horizontalAlignment"));
                    case "COLUMN" -> new Column(integer(node, "spacing"), compileChildren(children))
                            .horizontalAlignment(alignment(node, "horizontalAlignment"));
                    case "FORM_FIELD" -> form(node, children);
                    case "RADIO_GROUP" -> new RadioGroup(integer(node, "groupId"),
                            new Column(4, compileChildren(children)));
                    default -> leaf(kind, node, children);
                };
                boolean both = flag(node, "fill", false);
                boolean width = flag(node, "fillWidth", false);
                boolean height = flag(node, "fillHeight", false);
                if (both || (width && height)) {
                    return element.fill();
                }
                if (width) {
                    return element.fillWidth();
                }
                return height ? element.fillHeight() : element;
            } catch (IllegalArgumentException failure) {
                throw new IllegalArgumentException(kind + ": " + failure.getMessage(), failure);
            }
        }

        private List<UIElement> compileChildren(JsonNode children) {
            var elements = new ArrayList<UIElement>(children.size());
            for (var child : children) {
                elements.add(compile(child));
            }
            return elements;
        }

        private Panel panel(JsonNode node, JsonNode children) {
            Integer graphic = node.has("graphicId") ? integer(node, "graphicId") : null;
            int inset = Panel.contentPadding(graphic);
            var elements = new ArrayList<UIElement>(children.size());
            for (var child : children) {
                elements.add(positioned(child, inset, false));
            }
            return new Panel(graphic, integer(node, "width"), integer(node, "height"),
                    flag(node, "resizable", false), new Overlay(elements));
        }

        private FormField form(JsonNode node, JsonNode children) {
            if (children.size() > 2) {
                throw new IllegalArgumentException("A form field has at most two children");
            }
            var elements = compileChildren(children);
            while (elements.size() < 2) {
                elements.add(new Column(0));
            }
            return flag(node, "inline", false)
                    ? FormField.inline(elements.getFirst(), elements.getLast())
                    : FormField.stacked(elements.getFirst(), elements.getLast());
        }

        private UIElement leaf(String kind, JsonNode node, JsonNode children) {
            if (!children.isEmpty()) {
                throw new IllegalArgumentException("Unexpected children");
            }
            return switch (kind) {
                case "LABEL" -> label(node);
                case "IMAGE" -> new Image(integer(node, "graphicId"),
                        optionalInteger(node, "width", 0), optionalInteger(node, "height", 0));
                case "ITEM_ICON" -> itemIcon(node);
                case "HTML_GUMP" -> new HtmlGump(requiredText(node, "html"), integer(node, "width"),
                        integer(node, "height"), flag(node, "background", false), flag(node, "scrollbar", false));
                case "TEXT_FIELD" -> textField(node);
                case "TEXT_AREA" -> new TextArea(integer(node, "entryId"), integer(node, "width"),
                        integer(node, "height"), integer(node, "graphicId"));
                case "BUTTON" -> new Button(integer(node, "normalId"), integer(node, "pressedId"),
                        integer(node, "buttonId"));
                case "CHECKBOX" -> new Checkbox(integer(node, "uncheckedId"), integer(node, "checkedId"),
                        nextSwitchId++, false);
                case "RADIO" -> new Radio(integer(node, "uncheckedId"), integer(node, "checkedId"),
                        nextSwitchId++, flag(node, "checked", false));
                default -> throw new IllegalArgumentException("Unsupported component type");
            };
        }

        private TextField textField(JsonNode node) {
            var field = new TextField(integer(node, "entryId"), integer(node, "width"),
                    integer(node, "height"), 0, requiredText(node, "initialText"), true);
            int limit = integer(node, "maxCharacters");
            return limit == 0 ? field : field.maxCharacters(limit);
        }

        private ItemIcon itemIcon(JsonNode node) {
            int id = integer(node, "tileId");
            return node.has("width") || node.has("height")
                    ? new ItemIcon(id, integer(node, "width"), integer(node, "height"))
                    : new ItemIcon(id);
        }

        private Label label(JsonNode node) {
            String vertical = node.has("textAlignVertical") ? requiredText(node, "textAlignVertical") : "TOP";
            return new Label(requiredText(node, "text")).font(integer(node, "fontId"))
                    .textAlignHorizontal(alignment(node, "textAlignHorizontal"))
                    .textAlignVertical("BOTTOM".equals(vertical) ? VerticalAlignment.DOWN
                            : VerticalAlignment.valueOf(vertical));
        }
    }

    private record Positioned(UIElement element, int x, int y, boolean useAvailableWidth, boolean useAvailableHeight)
            implements UIElement {
        @Override
        public void layout(LayoutContext area) {
            int width = !useAvailableWidth && element instanceof Sized sized ? sized.getPreferredWidth() : area.width();
            int height = !useAvailableHeight && element instanceof Sized sized ? sized.getPreferredHeight() : area.height();
            element.layout(area.offset(x, y, Math.max(0, width), Math.max(0, height)));
        }

        @Override
        public void resolveTexts(Function<MessageContent, String> resolver) {
            element.resolveTexts(resolver);
        }

        @Override
        public void render(GumpBuilder builder) {
            element.render(builder);
        }
    }

    private record Overlay(List<UIElement> children) implements UIElement {
        @Override
        public void layout(LayoutContext area) {
            children.forEach(child -> child.layout(area));
        }

        @Override
        public void resolveTexts(Function<MessageContent, String> resolver) {
            children.forEach(child -> child.resolveTexts(resolver));
        }

        @Override
        public void render(GumpBuilder builder) {
            children.forEach(child -> child.render(builder));
        }
    }

    private static HorizontalAlignment alignment(JsonNode node, String field) {
        return node.has(field) ? HorizontalAlignment.valueOf(requiredText(node, field)) : HorizontalAlignment.LEFT;
    }

    private static JsonNode array(JsonNode node, String field) {
        var value = node.path(field);
        if (!value.isArray()) {
            throw new IllegalArgumentException(field + " must be an array");
        }
        return value;
    }

    private static String requiredText(JsonNode node, String field) {
        var value = node.path(field);
        if (!value.isTextual()) {
            throw new IllegalArgumentException(field + " must be a string");
        }
        return value.textValue();
    }

    private static int integer(JsonNode node, String field) {
        var value = node.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new IllegalArgumentException(field + " must be an integer");
        }
        return value.intValue();
    }

    private static int optionalInteger(JsonNode node, String field, int fallback) {
        return node.has(field) ? integer(node, field) : fallback;
    }

    private static boolean flag(JsonNode node, String field, boolean fallback) {
        var value = node.path(field);
        if (value.isMissingNode()) {
            return fallback;
        }
        if (!value.isBoolean()) {
            throw new IllegalArgumentException(field + " must be a boolean");
        }
        return value.booleanValue();
    }
}
