package server;

import java.io.*;
import java.util.List;
import java.util.stream.Collectors;

public class JsonUtil {

    /** Build a JSON object from alternating key/value pairs. */
    public static String obj(Object... kv) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0)
                sb.append(",");
            sb.append("\"").append(kv[i]).append("\":");
            appendValue(sb, kv[i + 1]);
        }
        return sb.append("}").toString();
    }

    /** Build a JSON array from a list of already-serialised JSON strings. */
    public static String arr(List<String> items) {
        return "[" + String.join(",", items) + "]";
    }

    private static void appendValue(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof Boolean || v instanceof Number) {
            sb.append(v);
        } else {
            String s = v.toString();
            if (s.startsWith("{") || s.startsWith("[")) {
                sb.append(s); // already JSON
            } else {
                sb.append("\"").append(escape(s)).append("\"");
            }
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    /** Extract a string value for a key from a simple (non-nested) JSON body. */
    public static String get(String json, String key) {
        if (json == null)
            return null;
        String k = "\"" + key + "\":";
        int i = json.indexOf(k);
        if (i < 0)
            return null;
        i += k.length();
        while (i < json.length() && json.charAt(i) == ' ')
            i++;
        if (i >= json.length())
            return null;
        char c = json.charAt(i);
        if (c == '"') {
            int end = json.indexOf('"', i + 1);
            return end >= 0 ? json.substring(i + 1, end) : null;
        } else {
            int end = i;
            while (end < json.length() && ",}".indexOf(json.charAt(end)) < 0)
                end++;
            return json.substring(i, end).trim();
        }
    }

    /** Read the full HTTP request body as a String. */
    public static String readBody(InputStream is) throws IOException {
        return new BufferedReader(new InputStreamReader(is))
                .lines()
                .collect(Collectors.joining());
    }
}
