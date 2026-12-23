package com.bmsao.renova;

/**
 * Logica pura do verificador de atualizacoes: compara a versao
 * instalada com a tag da release mais recente no GitHub.
 * Sem Android, para testar na JVM.
 */
public final class Update {

    public static final String LATEST_URL =
            "https://api.github.com/repos/Bmsaoh/renova/releases/latest";
    public static final String RELEASES_URL =
            "https://github.com/Bmsaoh/renova/releases/latest";

    private Update() {}

    /** "v1.9.1" ou "1.9.1" -> {1,9,1}; null se nao for versao. */
    public static int[] parse(String version) {
        if (version == null) return null;
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] parts = v.split("\\.");
        if (parts.length == 0 || parts.length > 4) return null;
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                return null;
            }
            if (out[i] < 0) return null;
        }
        return out;
    }

    /** true se latest e maior que current. */
    public static boolean isNewer(String current, String latest) {
        int[] a = parse(current), b = parse(latest);
        if (a == null || b == null) return false;
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (y != x) return y > x;
        }
        return false;
    }

    /** Extrai um campo texto simples de um JSON raso. */
    public static String jsonString(String json, String key) {
        if (json == null) return null;
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        i = json.indexOf(':', i + needle.length());
        if (i < 0) return null;
        i = json.indexOf('"', i);
        if (i < 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '\\' && j + 1 < json.length()) sb.append(json.charAt(++j));
            else if (c == '"') return sb.toString();
            else sb.append(c);
        }
        return null;
    }
}
