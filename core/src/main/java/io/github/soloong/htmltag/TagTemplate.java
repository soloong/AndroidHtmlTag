package io.github.soloong.htmltag;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Parses XML fragments into immutable, non-overlapping UTF-16 ranges. */
public final class TagTemplate {
    public interface Rule {
        void apply(Style style, Map<String, String> attributes);
    }

    /** Each rule receives a copy of its parent's style. Colors are packed ARGB. */
    public static final class Style {
        public Integer color;
        public Integer background;
        public boolean bold;
        public boolean italic;
        public boolean underline;
        public String action;

        private Style() {}

        private Style(Style parent) {
            color = parent.color;
            background = parent.background;
            bold = parent.bold;
            italic = parent.italic;
            underline = parent.underline;
            action = parent.action;
        }
    }

    public static final class Run {
        public final int start, end;
        public final Integer color, background;
        public final boolean bold, italic, underline;
        public final String action;
        public final String image;

        private Run(int start, int end, Style style, String image) {
            this.start = start;
            this.end = end;
            color = style.color;
            background = style.background;
            bold = style.bold;
            italic = style.italic;
            underline = style.underline;
            action = style.action;
            this.image = image;
        }
    }

    public static final class Document {
        public final String text;
        public final List<Run> runs;

        private Document(Handler handler) {
            text = handler.text.toString();
            runs = Collections.unmodifiableList(handler.runs);
        }
    }

    private final Map<String, Rule> rules = new HashMap<>();

    public TagTemplate() {
        register("b", (style, attrs) -> style.bold = true);
        register("strong", rules.get("b"));
        register("i", (style, attrs) -> style.italic = true);
        register("em", rules.get("i"));
        register("u", (style, attrs) -> style.underline = true);
        register("action", (style, attrs) -> {
            style.action = attrs.get("id");
            style.underline = style.action != null;
        });
    }

    public TagTemplate register(String name, Rule rule) {
        rules.put(name, rule);
        return this;
    }

    /** Unknown tags preserve their contents. Invalid markup fails before any document is returned. */
    public Document parse(String fragment) {
        Handler handler = new Handler();
        // A synthetic root also makes declarations and DTDs invalid inside the fragment.
        InputSource input = new InputSource(new StringReader("<root>" + fragment + "</root>"));
        try {
            SAXParserFactory.newInstance().newSAXParser().parse(input, handler);
        } catch (SAXException | IOException e) {
            throw new IllegalArgumentException("Invalid tag template", e);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("SAX parser unavailable", e);
        }
        return new Document(handler);
    }

    private final class Handler extends DefaultHandler {
        final StringBuilder text = new StringBuilder();
        final List<Run> runs = new ArrayList<>();
        final ArrayDeque<Style> stack = new ArrayDeque<>();
        int start;

        @Override public InputSource resolveEntity(String publicId, String systemId) throws SAXException {
            throw new SAXException("External entities are disabled");
        }

        @Override public void startElement(String uri, String local, String name, Attributes attributes) {
            if (stack.isEmpty()) {
                stack.push(new Style());
                return;
            }
            flush(null);
            Style style = new Style(stack.peek());
            Rule rule = rules.get(name);
            if (rule != null) {
                Map<String, String> values = new HashMap<>();
                for (int i = 0; i < attributes.getLength(); i++) {
                    values.put(attributes.getQName(i), attributes.getValue(i));
                }
                rule.apply(style, values);
            }
            stack.push(style);
            if ("br".equals(name)) text.append('\n');
            if ("img".equals(name)) {
                String alt = attributes.getValue("alt");
                text.append(alt == null || alt.isEmpty() ? "\uFFFC" : alt);
                flush(attributes.getValue("src"));
            }
        }

        @Override public void characters(char[] chars, int offset, int length) {
            text.append(chars, offset, length);
        }

        @Override public void endElement(String uri, String local, String name) {
            flush(null);
            stack.pop();
        }

        private void flush(String image) {
            if (start == text.length()) return;
            runs.add(new Run(start, text.length(), stack.peek(), image));
            start = text.length();
        }
    }
}
