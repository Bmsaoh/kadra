package com.bmsao.renova;

/**
 * Envelope do arquivo de backup na nuvem: dados + quando foram
 * salvos. Logica pura, sem Android, para testar na JVM. O arquivo
 * mora na nuvem da pessoa (Drive/OneDrive/Dropbox) e e acessado
 * pelo seletor do Android; o app nao faz login nem usa internet.
 */
public final class Cloud {

    public static final String FILE_NAME = "renova-backup.json";

    private Cloud() {}

    /** Arquivo salvo na nuvem: dados + quando foram salvos. */
    public static String wrap(String subsJson, long updatedAtMillis) {
        return "{\"app\":\"renova\",\"cloudVersion\":1,\"updatedAt\":"
                + updatedAtMillis + ",\"data\":" + subsJson + "}";
    }

    public static long updatedAt(String envelope) {
        if (envelope == null) return 0;
        String needle = "\"updatedAt\"";
        int i = envelope.indexOf(needle);
        if (i < 0) return 0;
        i = envelope.indexOf(':', i + needle.length());
        if (i < 0) return 0;
        i++;
        while (i < envelope.length()
                && Character.isWhitespace(envelope.charAt(i))) i++;
        int start = i;
        if (i < envelope.length() && envelope.charAt(i) == '-') i++;
        while (i < envelope.length()
                && Character.isDigit(envelope.charAt(i))) i++;
        if (i == start) return 0;
        try {
            return Long.parseLong(envelope.substring(start, i));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Extrai o JSON das assinaturas do envelope. Aceita tambem um
     * backup comum (sem envelope), para restaurar arquivo exportado.
     */
    public static String unwrap(String envelope) {
        if (envelope == null) return null;
        int i = envelope.indexOf("\"data\"");
        if (i < 0) return envelope.contains("\"subs\"") ? envelope : null;
        i = envelope.indexOf('{', i);
        if (i < 0) return null;
        int depth = 0;
        boolean inString = false;
        for (int j = i; j < envelope.length(); j++) {
            char c = envelope.charAt(j);
            if (inString) {
                if (c == '\\') j++;
                else if (c == '"') inString = false;
            } else if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) return envelope.substring(i, j + 1);
            }
        }
        return null;
    }
}
