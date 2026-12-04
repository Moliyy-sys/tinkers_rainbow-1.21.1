package org.moliyy.tinkers_rainbow.crate.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class PinyinHelper {

    private static final String RESOURCE = "/assets/tinkers_rainbow/pinyin/pinyin.tsv.gz";
    private static Map<Integer, String> table;
    private static boolean loadFailed;

    private PinyinHelper() {
    }

    private static Map<Integer, String> table() {
        if (table != null || loadFailed) {
            return table;
        }
        Map<Integer, String> map = new HashMap<>(32768);
        try (InputStream raw = PinyinHelper.class.getResourceAsStream(RESOURCE)) {
            if (raw == null) {
                loadFailed = true;
                return null;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    int tab = line.indexOf('\t');
                    if (tab <= 0) {
                        continue;
                    }
                    int cp = Integer.parseInt(line.substring(0, tab), 16);
                    map.put(cp, line.substring(tab + 1).trim());
                }
            }
        } catch (Exception exception) {
            loadFailed = true;
            return null;
        }
        table = map;
        return table;
    }

    public static String toPinyin(String text) {
        Map<Integer, String> map = table();
        if (map == null || text == null) {
            return text == null ? "" : text.toLowerCase();
        }
        StringBuilder builder = new StringBuilder();
        text.codePoints().forEach(cp -> {
            String py = map.get(cp);
            if (py != null) {
                builder.append(py);
            } else {
                builder.appendCodePoint(Character.toLowerCase(cp));
            }
        });
        return builder.toString();
    }

    public static String toInitials(String text) {
        Map<Integer, String> map = table();
        if (map == null || text == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        text.codePoints().forEach(cp -> {
            String py = map.get(cp);
            if (py != null && !py.isEmpty()) {
                builder.append(py.charAt(0));
            } else if (Character.isLetterOrDigit(cp)) {
                builder.appendCodePoint(Character.toLowerCase(cp));
            }
        });
        return builder.toString();
    }
}
