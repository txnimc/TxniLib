package toni.lib.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of TOML that config files use: tables, booleans, numbers, strings and one-level arrays, with comments.
 * Reads what the Forge / NeoForge config system wrote for the same settings, so old files carry over.
 */
final class TomlLite {
    private TomlLite() {
    }

    /** Parses the text into a flat map: the key is the path (table names, then the key), the value a Boolean, Long, Double, String or List of those. */
    static Map<List<String>, Object> parse(String text) {
        Map<List<String>, Object> out = new LinkedHashMap<>();
        List<String> table = List.of();
        String[] lines = text.split("\r?\n", -1);
        for (int n = 0; n < lines.length; n++) {
            String line = stripComment(lines[n]).trim();
            if (line.isEmpty()) continue;
            try {
                if (line.startsWith("[")) {
                    int end = line.lastIndexOf(']');
                    if (end < 0 || line.startsWith("[[")) continue;
                    table = splitKey(line.substring(1, end));
                    continue;
                }
                int eq = indexOutsideQuotes(line, '=');
                if (eq < 0) continue;
                List<String> path = new ArrayList<>(table);
                path.addAll(splitKey(line.substring(0, eq)));
                String value = line.substring(eq + 1).trim();
                // an array may go on over several lines
                while (value.startsWith("[") && !balanced(value) && n + 1 < lines.length)
                    value += " " + stripComment(lines[++n]).trim();
                out.put(List.copyOf(path), value(value));
            } catch (RuntimeException ignored) {
                // a line that is not understood is left out: that setting gets its default
            }
        }
        return out;
    }

    private static Object value(String text) {
        text = text.trim();
        if (text.startsWith("[")) {
            List<Object> list = new ArrayList<>();
            String inner = text.substring(1, text.lastIndexOf(']'));
            int start = 0;
            char quote = 0;
            for (int i = 0; i <= inner.length(); i++) {
                char c = i < inner.length() ? inner.charAt(i) : ',';
                if (quote != 0) {
                    if (c == '\\' && quote == '"') i++;
                    else if (c == quote) quote = 0;
                } else if (c == '"' || c == '\'') {
                    quote = c;
                } else if (c == ',') {
                    String item = inner.substring(start, Math.min(i, inner.length())).trim();
                    if (!item.isEmpty()) list.add(value(item));
                    start = i + 1;
                }
            }
            return list;
        }
        if (text.startsWith("\"")) return unescape(text.substring(1, text.lastIndexOf('"')));
        if (text.startsWith("'")) return text.substring(1, text.lastIndexOf('\''));
        if (text.equals("true")) return Boolean.TRUE;
        if (text.equals("false")) return Boolean.FALSE;
        String number = text.replace("_", "");
        try {
            return Long.parseLong(number);
        } catch (NumberFormatException e) {
            return Double.parseDouble(number);
        }
    }

    private static boolean balanced(String text) {
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == '\\' && quote == '"') i++;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '[') depth++;
            else if (c == ']') depth--;
        }
        return depth <= 0;
    }

    private static String stripComment(String line) {
        int at = indexOutsideQuotes(line, '#');
        return at < 0 ? line : line.substring(0, at);
    }

    private static int indexOutsideQuotes(String line, char wanted) {
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (c == '\\' && quote == '"') i++;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == wanted) return i;
        }
        return -1;
    }

    /** {@code a."b c".d} into its parts. */
    static List<String> splitKey(String key) {
        List<String> parts = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        char quote = 0;
        boolean quoted = false;
        for (int i = 0; i <= key.length(); i++) {
            char c = i < key.length() ? key.charAt(i) : '.';
            if (quote != 0) {
                if (c == '\\' && quote == '"' && i + 1 < key.length()) part.append(key.charAt(++i));
                else if (c == quote) quote = 0;
                else part.append(c);
            } else if (c == '"' || c == '\'') {
                quote = c;
                quoted = true;
            } else if (c == '.') {
                String text = quoted ? part.toString() : part.toString().trim();
                if (quoted || !text.isEmpty()) parts.add(text);
                part.setLength(0);
                quoted = false;
            } else if (quoted && Character.isWhitespace(c)) {
                // spaces around a quoted key
            } else {
                part.append(c);
            }
        }
        return parts;
    }

    static String key(String key) {
        return key.matches("[A-Za-z0-9_-]+") ? key : quote(key);
    }

    static String write(Object value) {
        if (value instanceof String s) return quote(s);
        if (value instanceof List<?> list) {
            StringBuilder out = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) out.append(i == 0 ? "" : ", ").append(write(list.get(i)));
            return out.append(']').toString();
        }
        if (value instanceof Enum<?> e) return quote(e.name());
        return String.valueOf(value);
    }

    private static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                out.append(c);
                continue;
            }
            char next = s.charAt(++i);
            switch (next) {
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'u' -> {
                    out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                    i += 4;
                }
                default -> out.append(next);
            }
        }
        return out.toString();
    }
}
