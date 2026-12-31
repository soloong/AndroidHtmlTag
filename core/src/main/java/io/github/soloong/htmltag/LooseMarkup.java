package io.github.soloong.htmltag;

import java.util.ArrayDeque;
import java.util.regex.Pattern;

/** Repairs common fragment mistakes before SAX. Unrecoverable input stays literal. */
final class LooseMarkup {
    private static final Pattern AMP = Pattern.compile("&(?!(?:amp|lt|gt|apos|quot|#[0-9]+|#x[0-9a-fA-F]+);)");

    static String normalize(String input) {
        String text = AMP.matcher(input.replace("&nbsp;", "&#160;")).replaceAll("&amp;");
        StringBuilder out = new StringBuilder();
        ArrayDeque<String> stack = new ArrayDeque<>();
        for (int i = 0; i < text.length();) {
            int open = text.indexOf('<', i);
            if (open < 0) {
                out.append(text, i, text.length());
                break;
            }
            out.append(text, i, open);
            int end = open + 1;
            char quote = 0;
            for (; end < text.length(); end++) {
                char c = text.charAt(end);
                if (quote != 0) {
                    if (c == quote) quote = 0;
                } else if (c == '\'' || c == '"') quote = c;
                else if (c == '>') break;
            }
            if (end == text.length()) return input;
            String tag = text.substring(open + 1, end).trim();
            int n = 0;
            while (n < tag.length() && !Character.isWhitespace(tag.charAt(n))) n++;
            String name = tag.substring(0, n);
            out.append(text, open, end);
            if (tag.startsWith("/")) {
                if (stack.isEmpty() || !stack.pop().equals(tag.substring(1))) return input;
            } else if (!tag.endsWith("/") && !tag.startsWith("!") && !tag.startsWith("?")) {
                if ("br".equals(name) || "img".equals(name)) out.append('/');
                else stack.push(name);
            }
            out.append('>');
            i = end + 1;
        }
        while (!stack.isEmpty()) out.append("</").append(stack.pop()).append('>');
        return out.toString();
    }
}
