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
    /** Teto do APK baixado pelo app: bem acima do tamanho real. */
    public static final long MAX_APK_BYTES = 20L * 1024 * 1024;
    /** Teto do texto de novidades mostrado na tela de atualizacao. */
    public static final int MAX_NOTES_CHARS = 4000;

    /** Asset APK oficial de uma release: URL validada e tamanho. */
    public static final class Asset {
        public final String url;
        public final long size;
        Asset(String url, long size) { this.url = url; this.size = size; }
    }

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

    /** "v1.16.1" -> "1.16.1"; null se nao for versao valida. */
    public static String normalize(String tag) {
        if (parse(tag) == null) return null;
        String v = tag.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        return v;
    }

    /** URL exata do APK oficial da release da versao, ou null. */
    public static String officialApkUrl(String tag) {
        String v = normalize(tag);
        if (v == null) return null;
        return "https://github.com/Bmsaoh/renova/releases/download/v"
                + v + "/Renova-v" + v + ".apk";
    }

    /**
     * So aceita a URL oficial exata (https, github.com, repo e nome
     * do asset daquela versao). Qualquer desvio: sem download direto.
     */
    public static boolean isOfficialApkUrl(String url, String tag) {
        String expected = officialApkUrl(tag);
        return expected != null && expected.equals(url);
    }

    public static boolean isDownloadableSize(long size) {
        return size > 0 && size <= MAX_APK_BYTES;
    }

    /** Percentual 0..100 do download; -1 se o total e desconhecido. */
    public static int progressPercent(long done, long total) {
        if (total <= 0) return -1;
        if (done <= 0) return 0;
        if (done >= total) return 100;
        return (int) (done * 100 / total);
    }

    /**
     * Extrai o asset Renova-v<versao>.apk da resposta da API do
     * GitHub. Retorna null se o asset nao existir, a URL nao for a
     * oficial exata ou o tamanho for invalido/grande demais.
     */
    public static Asset assetFor(String json, String tag) {
        String v = normalize(tag);
        if (json == null || v == null) return null;
        String name = "\"Renova-v" + v + ".apk\"";
        // O nome pode aparecer antes no texto da release; tenta cada
        // ocorrencia ate achar o objeto do asset de verdade.
        for (int at = json.indexOf(name); at >= 0;
                at = json.indexOf(name, at + 1)) {
            String tail = json.substring(at,
                    Math.min(json.length(), at + 8192));
            String url = jsonString(tail, "browser_download_url");
            if (!isOfficialApkUrl(url, tag)) continue;
            long size = jsonLong(tail, "size");
            if (isDownloadableSize(size)) return new Asset(url, size);
        }
        return null;
    }

    /** Extrai um campo numerico simples de um JSON raso; -1 se ausente. */
    public static long jsonLong(String json, String key) {
        if (json == null) return -1;
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return -1;
        i = json.indexOf(':', i + needle.length());
        if (i < 0) return -1;
        i++;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        int start = i;
        if (i < json.length() && json.charAt(i) == '-') i++;
        while (i < json.length() && Character.isDigit(json.charAt(i))) i++;
        if (i == start) return -1;
        try {
            return Long.parseLong(json.substring(start, i));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Extrai um campo texto simples de um JSON raso. */
    public static String jsonString(String json, String key) {
        if (json == null) return null;
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        i = json.indexOf(':', i + needle.length());
        if (i < 0) return null;
        i++;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        // Valor que nao e texto (null, numero...): sem campo texto.
        if (i >= json.length() || json.charAt(i) != '"') return null;
        StringBuilder sb = new StringBuilder();
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '"') return sb.toString();
            if (c != '\\' || j + 1 >= json.length()) {
                sb.append(c);
                continue;
            }
            char e = json.charAt(++j);
            switch (e) {
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'u':
                    if (j + 4 < json.length()) {
                        try {
                            sb.append((char) Integer.parseInt(
                                    json.substring(j + 1, j + 5), 16));
                            j += 4;
                        } catch (NumberFormatException ex) {
                            sb.append('u');
                        }
                    } else sb.append('u');
                    break;
                default: sb.append(e); break;
            }
        }
        return null;
    }

    /**
     * Novidades da release a partir da resposta da API: le o campo
     * "body" e devolve so a secao Novidades, em texto puro limpo.
     * Sem body ou sem a secao: texto vazio.
     */
    public static String releaseNotes(String json) {
        return notesFromBody(jsonString(json, "body"));
    }

    /**
     * Transforma o corpo markdown da release em texto puro com as
     * novidades: mantem subsecoes (Adicionado/Alterado/Corrigido) e
     * bullets como topicos, para na secao seguinte (Instalacao) e
     * remove os marcadores markdown. Nunca devolve HTML.
     */
    public static String notesFromBody(String body) {
        if (body == null) return "";
        String[] lines = body.replace("\r\n", "\n")
                .replace('\r', '\n').split("\n", -1);
        StringBuilder out = new StringBuilder();
        boolean inNotes = false;
        boolean lastWasBullet = false;
        boolean lastWasText = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (!inNotes) {
                if (isHeading(line, 2)
                        && cleanInline(headingText(line))
                                .equalsIgnoreCase("Novidades"))
                    inNotes = true;
                continue;
            }
            if (isHeading(line, 2)) break; // Instalacao ou outra secao
            if (line.isEmpty()) { lastWasBullet = false; lastWasText = false; continue; }
            if (isHeading(line, 3) || isHeading(line, 4)) {
                String title = cleanInline(headingText(line));
                if (title.isEmpty()) continue;
                if (out.length() > 0) out.append("\n\n");
                out.append(title);
                lastWasBullet = false;
                lastWasText = false;
                continue;
            }
            String bullet = bulletText(line);
            if (bullet != null) {
                String item = cleanInline(bullet);
                if (item.isEmpty()) continue;
                if (out.length() > 0) out.append('\n');
                out.append("• ").append(item);
                lastWasBullet = true;
                lastWasText = false;
                continue;
            }
            // Continuacao do bullet anterior ou paragrafo solto.
            String text = cleanInline(line);
            if (text.isEmpty()) continue;
            if ((lastWasBullet || lastWasText) && out.length() > 0) {
                out.append(' ').append(text);
            } else {
                if (out.length() > 0) out.append("\n\n");
                out.append(text);
            }
            lastWasText = !lastWasBullet;
        }
        String notes = out.toString().trim();
        if (notes.length() > MAX_NOTES_CHARS) {
            int cut = notes.lastIndexOf(' ', MAX_NOTES_CHARS - 1);
            if (cut < MAX_NOTES_CHARS / 2) cut = MAX_NOTES_CHARS - 1;
            notes = notes.substring(0, cut).trim() + "…";
        }
        return notes;
    }

    /** Linha e titulo markdown do nivel dado ("## " = 2, "### " = 3)? */
    private static boolean isHeading(String line, int level) {
        int hashes = 0;
        while (hashes < line.length() && line.charAt(hashes) == '#')
            hashes++;
        return hashes == level && hashes < line.length()
                && Character.isWhitespace(line.charAt(hashes));
    }

    private static String headingText(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == '#') i++;
        return line.substring(i).trim();
    }

    /** Texto do bullet ("- item", "* item", "1. item") ou null. */
    private static String bulletText(String line) {
        if (line.length() > 2
                && (line.charAt(0) == '-' || line.charAt(0) == '*'
                        || line.charAt(0) == '+')
                && Character.isWhitespace(line.charAt(1)))
            return line.substring(2).trim();
        int i = 0;
        while (i < line.length() && Character.isDigit(line.charAt(i))) i++;
        if (i > 0 && i + 2 < line.length()
                && (line.charAt(i) == '.' || line.charAt(i) == ')')
                && Character.isWhitespace(line.charAt(i + 1)))
            return line.substring(i + 2).trim();
        return null;
    }

    /** Remove marcadores markdown/HTML de uma linha, texto puro. */
    private static String cleanInline(String s) {
        String t = s.trim();
        if (t.startsWith(">")) t = t.substring(1).trim();
        // Imagens e links: fica so o texto/alt.
        t = t.replaceAll("!\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        t = t.replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
        t = t.replaceAll("<[^>]*>", "");
        t = t.replace("**", "").replace("__", "")
                .replace("`", "").replace("*", "");
        return t.replaceAll("\\s+", " ").trim();
    }
}
