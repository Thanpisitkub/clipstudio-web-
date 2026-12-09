package com.fantasyclasses.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thai / English text. Independent of the Minecraft language: Thai is the default and the player can switch
 * to English in the mod's settings. Texts live in assets/fantasyclasses/mylang/{th,en}.json.
 * Arguments that start with "@" are translation keys and are translated recursively.
 */
public final class Lang {
    public static final String TH = "th";
    public static final String EN = "en";
    public static final String[] LANGS = {TH, EN};

    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();
    private static volatile String current = TH;

    private Lang() {}

    public static String current() { return current; }

    public static void setCurrent(String lang) { current = normalize(lang); }

    public static String normalize(String lang) { return EN.equalsIgnoreCase(lang) ? EN : TH; }

    /** translate with the current (client) language */
    public static String t(String key, Object... args) { return tr(current, key, args); }

    public static String tr(String lang, String key, Object... args) {
        String l = normalize(lang);
        String raw = lookup(l, key);
        if (raw == null) raw = lookup(TH, key);
        if (raw == null) raw = lookup(EN, key);
        if (raw == null) return key;
        return format(l, raw, args);
    }

    public static boolean has(String lang, String key) { return lookup(normalize(lang), key) != null; }

    public static Set<String> keys(String lang) { return Collections.unmodifiableSet(table(normalize(lang)).keySet()); }

    private static String lookup(String lang, String key) { return table(lang).get(key); }

    static String format(String lang, String raw, Object[] args) {
        if (args == null || args.length == 0 || raw.indexOf('{') < 0) return raw;
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        int n = raw.length();
        for (int i = 0; i < n; i++) {
            char c = raw.charAt(i);
            if (c == '{') {
                int close = raw.indexOf('}', i + 1);
                if (close > i + 1) {
                    String idx = raw.substring(i + 1, close);
                    boolean digits = true;
                    for (int k = 0; k < idx.length(); k++) if (!Character.isDigit(idx.charAt(k))) { digits = false; break; }
                    if (digits) {
                        int a = Integer.parseInt(idx);
                        if (a >= 0 && a < args.length) {
                            sb.append(arg(lang, args[a]));
                            i = close;
                            continue;
                        }
                    }
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String arg(String lang, Object o) {
        if (o == null) return "";
        String s = String.valueOf(o);
        if (s.length() > 1 && s.charAt(0) == '@') {
            String body = s.substring(1);
            if (body.indexOf('|') > 0) {
                // several keys: "@a|@b|c" -> "A, B, C"
                StringBuilder sb = new StringBuilder();
                for (String part : body.split("\\|")) {
                    if (part.isEmpty()) continue;
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(tr(lang, part.charAt(0) == '@' ? part.substring(1) : part));
                }
                return sb.toString();
            }
            return tr(lang, body);
        }
        return s;
    }

    private static Map<String, String> table(String lang) {
        return CACHE.computeIfAbsent(lang, Lang::load);
    }

    private static Map<String, String> load(String lang) {
        String path = "/assets/fantasyclasses/mylang/" + lang + ".json";
        try (InputStream in = Lang.class.getResourceAsStream(path)) {
            if (in == null) return new HashMap<>();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            return parseFlat(new String(bo.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new HashMap<>();
        }
    }

    /** Parses a flat JSON object whose values are all strings. */
    public static Map<String, String> parseFlat(String s) {
        Map<String, String> out = new HashMap<>();
        int i = 0, n = s.length();
        i = skipWs(s, i);
        if (i >= n || s.charAt(i) != '{') throw new IllegalArgumentException("expected {");
        i++;
        while (true) {
            i = skipWs(s, i);
            if (i >= n) throw new IllegalArgumentException("unexpected end");
            if (s.charAt(i) == '}') break;
            if (s.charAt(i) == ',') { i++; continue; }
            int[] pos = {i};
            String key = readString(s, pos);
            i = skipWs(s, pos[0]);
            if (i >= n || s.charAt(i) != ':') throw new IllegalArgumentException("expected : after " + key);
            i = skipWs(s, i + 1);
            pos[0] = i;
            String val = readString(s, pos);
            i = pos[0];
            out.put(key, val);
        }
        return out;
    }

    private static int skipWs(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }

    private static String readString(String s, int[] pos) {
        int i = pos[0];
        if (i >= s.length() || s.charAt(i) != '"') throw new IllegalArgumentException("expected string at " + i);
        i++;
        StringBuilder sb = new StringBuilder();
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') { pos[0] = i; return sb.toString(); }
            if (c == '\\') {
                if (i >= s.length()) break;
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case '/': sb.append('/'); break;
                    case '\\': sb.append('\\'); break;
                    case '"': sb.append('"'); break;
                    case 'u':
                        if (i + 4 > s.length()) throw new IllegalArgumentException("bad unicode escape");
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default: throw new IllegalArgumentException("bad escape \\" + e);
                }
            } else {
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("unterminated string");
    }
}
