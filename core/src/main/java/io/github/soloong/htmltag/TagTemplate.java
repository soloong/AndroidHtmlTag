package io.github.soloong.htmltag;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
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
        public boolean strike;
        public float sizeSp;
        public float scale = 1f;
        public float radiusDp;
        public float paddingDp;

        private Style() {}

        private Style(Style parent) {
            color = parent.color;
            background = parent.background;
            bold = parent.bold;
            italic = parent.italic;
            underline = parent.underline;
            action = parent.action;
            strike = parent.strike;
            sizeSp = parent.sizeSp;
            scale = parent.scale;
            radiusDp = parent.radiusDp;
            paddingDp = parent.paddingDp;
        }
    }

    public static final class Run {
        public final int start, end;
        public final Integer color, background;
        public final boolean bold, italic, underline;
        public final String action;
        public final String image;
        public final boolean strike, centered;
        public final float sizeSp, scale, radiusDp, paddingDp;
        public final String component;
        public final Map<String, String> attributes;

        private Run(int start, int end, Style style, String image,
                    String component, Map<String, String> attributes) {
            this.start = start;
            this.end = end;
            color = style.color;
            background = style.background;
            bold = style.bold;
            italic = style.italic;
            underline = style.underline;
            action = style.action;
            this.image = image;
            this.component = component;
            this.attributes = attributes;
            centered = "center".equalsIgnoreCase(attributes.get("align"));
            strike = style.strike;
            sizeSp = style.sizeSp;
            scale = style.scale;
            radiusDp = style.radiusDp;
            paddingDp = style.paddingDp;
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

    public enum Mode { STRICT, LENIENT }

    private static final int MAX_LENGTH = 65536;
    private static final int MAX_DEPTH = 64;
    private final Set<String> components = new HashSet<>();
    private static final class Cached {
        final Mode mode;
        final Document document;

        Cached(Mode mode, Document document) {
            this.mode = mode;
            this.document = document;
        }
    }

    private final LinkedHashMap<String, Cached> cache = new LinkedHashMap<>(16, 0.75f, true);
    private int capacity;
    private final Map<String, Rule> rules = new HashMap<>();

    public TagTemplate() {
        register("b", (style, attrs) -> style.bold = true);
        register("strong", rules.get("b"));
        register("i", (style, attrs) -> style.italic = true);
        register("em", rules.get("i"));
        register("u", (style, attrs) -> style.underline = true);
        register("s", (style, attrs) -> style.strike = true);
        register("del", rules.get("s"));
        register("span", TagTemplate::applyStyle);
        register("badge", (style, attrs) -> {
            style.background = 0xFFE0E7FF;
            style.radiusDp = 6;
            style.paddingDp = 5;
            applyStyle(style, attrs);
        });
        register("action", (style, attrs) -> {
            style.action = attrs.get("id");
            style.underline = style.action != null;
        });
    }

    private static void applyStyle(Style style, Map<String, String> attrs) {
        style.color = color(attrs.get("color"), style.color);
        style.background = color(attrs.get("background"), style.background);
        style.radiusDp = number(attrs.get("radius"), style.radiusDp, 0, 128);
        style.paddingDp = number(attrs.get("padding"), style.paddingDp, 0, 64);
        String size = attrs.get("size");
        if (size != null && size.endsWith("sp")) {
            float sp = number(size.substring(0, size.length() - 2), 0, 1, 256);
            if (sp > 0) {
                style.sizeSp = sp;
                style.scale = 1;
            }
        } else if (size != null && size.endsWith("em")) {
            float factor = number(size.substring(0, size.length() - 2), 1, 0.1f, 8);
            style.scale = Math.max(0.1f, Math.min(8, style.scale * factor));
        }
    }

    private static Integer color(String value, Integer fallback) {
        if (value == null || !value.startsWith("#")) return fallback;
        if (value.length() != 7 && value.length() != 9) return fallback;
        for (int i = 1; i < value.length(); i++) {
            if (Character.digit(value.charAt(i), 16) < 0) return fallback;
        }
        int argb = (int) Long.parseLong(value.substring(1), 16);
        return value.length() == 7 ? argb | 0xFF000000 : argb;
    }

    private static float number(String raw, float fallback, float min, float max) {
        if (raw == null || raw.length() > 16) return fallback;
        try {
            float n = Float.parseFloat(raw);
            return n >= min && n <= max ? n : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    /** Registers an empty element such as {@code <vip level="5" alt="VIP"/>}. */
    public synchronized TagTemplate registerInline(String name) {
        if ("img".equals(name) || "br".equals(name)) throw new IllegalArgumentException("Reserved tag");
        components.add(name);
        clearCache();
        return this;
    }

    /** Opt in only for deterministic rules. A zero capacity disables caching. */
    public synchronized TagTemplate cacheSize(int entries) {
        if (entries < 0 || entries > 256) throw new IllegalArgumentException("Expected 0..256 entries");
        capacity = entries;
        clearCache();
        return this;
    }

    public synchronized void clearCache() { cache.clear(); }

    public synchronized TagTemplate register(String name, Rule rule) {
        clearCache();
        rules.put(name, rule);
        return this;
    }

    /** Unknown tags preserve their contents. Invalid markup fails before any document is returned. */
    public Document parse(String fragment) {
        return parse(fragment, Mode.STRICT);
    }

    public synchronized Document parse(String fragment, Mode mode) {
        if (fragment == null || mode == null) throw new IllegalArgumentException("Missing input or mode");
        if (fragment.length() > MAX_LENGTH) throw new IllegalArgumentException("Template exceeds 65536 characters");
        String key = capacity == 0 || fragment.length() > 8192 ? null : fragment;
        if (key != null) {
            Cached hit = cache.get(key);
            if (hit != null && hit.mode == mode) return hit.document;
        }
        Document result;
        try {
            result = parseXml(mode == Mode.LENIENT ? LooseMarkup.normalize(fragment) : fragment);
        } catch (SAXException | IOException malformed) {
            if (mode == Mode.STRICT) throw new IllegalArgumentException("Invalid tag template", malformed);
            Handler plain = new Handler();
            plain.stack.push(new Style());
            plain.text.append(fragment);
            plain.flush(null);
            result = new Document(plain);
        }
        if (key != null) {
            cache.put(key, new Cached(mode, result));
            if (cache.size() > capacity) cache.remove(cache.keySet().iterator().next());
        }
        return result;
    }

    private Document parseXml(String fragment) throws SAXException, IOException {
        Handler handler = new Handler();
        // A synthetic root also makes declarations and DTDs invalid inside the fragment.
        InputSource input = new InputSource(new StringReader("<root>" + fragment + "</root>"));
        try {
            SAXParserFactory.newInstance().newSAXParser().parse(input, handler);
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
            if (stack.size() > MAX_DEPTH) throw new IllegalArgumentException("Tag depth exceeds 64");
            flush(null);
            Style style = new Style(stack.peek());
            Rule rule = rules.get(name);
            boolean image = "img".equals(name);
            boolean component = components.contains(name);
            Map<String, String> values = Collections.emptyMap();
            if (rule != null || image || component) {
                values = new HashMap<>();
                for (int i = 0; i < attributes.getLength(); i++) {
                    values.put(attributes.getQName(i), attributes.getValue(i));
                }
                if (rule != null) rule.apply(style, values);
            }
            stack.push(style);
            if ("br".equals(name)) text.append('\n');
            if (image || component) {
                if (attributes.getValue("action") != null) style.action = attributes.getValue("action");
                String alt = attributes.getValue("alt");
                text.append(alt == null || alt.isEmpty() ? "\uFFFC" : alt);
                flush(image ? attributes.getValue("src") : null, component ? name : null,
                        Collections.unmodifiableMap(new HashMap<>(values)));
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
            flush(image, null, Collections.emptyMap());
        }

        private void flush(String image, String component, Map<String, String> attrs) {
            if (start == text.length()) return;
            if (runs.size() >= 4096) throw new IllegalArgumentException("Too many text ranges");
            runs.add(new Run(start, text.length(), stack.peek(), image, component, attrs));
            start = text.length();
        }
    }
}
