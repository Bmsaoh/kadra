import com.bmsao.renova.Update;

public class UpdateTest {
    static int passed = 0, failed = 0;
    static void check(String name, boolean ok) {
        if (ok) passed++;
        else { failed++; System.out.println("FALHOU: " + name); }
    }
    public static void main(String[] args) {
        check("patch maior", Update.isNewer("1.9.1", "v1.9.2"));
        check("minor maior", Update.isNewer("1.9.9", "v1.10.0"));
        check("major maior", Update.isNewer("1.9.9", "v2.0.0"));
        check("igual nao", !Update.isNewer("1.9.1", "v1.9.1"));
        check("menor nao", !Update.isNewer("1.9.1", "v1.8.1"));
        check("sem v", Update.isNewer("1.9.1", "1.9.2"));
        check("lixo nao", !Update.isNewer("1.9.1", "abc"));
        check("null nao", !Update.isNewer(null, "v9.9.9"));
        String json = "{\"tag_name\":\"v1.10.0\","
                + "\"html_url\":\"https://github.com/x/y/releases/v1.10.0\"}";
        check("tag", "v1.10.0".equals(Update.jsonString(json, "tag_name")));
        check("url", Update.jsonString(json, "html_url").endsWith("v1.10.0"));
        check("ausente", Update.jsonString(json, "nada") == null);

        // Asset oficial da release (dados ficticios de versao).
        String official = "https://github.com/Bmsaoh/kadra/releases/"
                + "download/v2.3.4/Kadra-v2.3.4.apk";
        check("url oficial montada",
                official.equals(Update.officialApkUrl("v2.3.4")));
        check("url oficial aceita",
                Update.isOfficialApkUrl(official, "v2.3.4"));
        check("host estranho recusado", !Update.isOfficialApkUrl(
                "https://exemplo.com/Bmsaoh/kadra/releases/download/"
                        + "v2.3.4/Kadra-v2.3.4.apk", "v2.3.4"));
        check("http recusado", !Update.isOfficialApkUrl(
                official.replace("https://", "http://"), "v2.3.4"));
        check("repo estranho recusado", !Update.isOfficialApkUrl(
                official.replace("Bmsaoh/kadra", "outro/kadra"),
                "v2.3.4"));
        check("versao trocada recusada",
                !Update.isOfficialApkUrl(official, "v2.3.5"));
        check("nome trocado recusado", !Update.isOfficialApkUrl(
                official.replace("Kadra-v2.3.4.apk", "outro.apk"),
                "v2.3.4"));
        check("query recusada",
                !Update.isOfficialApkUrl(official + "?x=1", "v2.3.4"));
        check("null recusado", !Update.isOfficialApkUrl(null, "v2.3.4"));
        check("tag lixo sem url", Update.officialApkUrl("abc") == null);
        check("urls do repo kadra",
                Update.LATEST_URL.equals("https://api.github.com/"
                        + "repos/Bmsaoh/kadra/releases/latest")
                        && Update.RELEASES_URL.equals(
                                "https://github.com/Bmsaoh/kadra/"
                                        + "releases/latest"));
        check("repo antigo recusado", !Update.isOfficialApkUrl(
                official.replace("Bmsaoh/kadra", "Bmsaoh/renova"),
                "v2.3.4"));
        check("asset antigo recusado", !Update.isOfficialApkUrl(
                official.replace("Kadra-v2.3.4.apk",
                        "Renova-v2.3.4.apk"), "v2.3.4"));

        String release = "{\"tag_name\":\"v2.3.4\",\"assets\":[{"
                + "\"name\":\"Kadra-v2.3.4.apk\",\"size\":131072,"
                + "\"browser_download_url\":\"" + official + "\"}]}";
        Update.Asset asset = Update.assetFor(release, "v2.3.4");
        check("asset extraido", asset != null
                && official.equals(asset.url));
        check("tamanho extraido", asset != null && asset.size == 131072);
        check("asset de outra versao nao",
                Update.assetFor(release, "v2.3.5") == null);
        check("sem asset nao", Update.assetFor(json, "v1.10.0") == null);
        String evil = release.replace("github.com", "exemplo.com");
        check("asset com host estranho nao",
                Update.assetFor(evil, "v2.3.4") == null);
        String huge = release.replace("131072", "999999999");
        check("asset gigante nao", Update.assetFor(huge, "v2.3.4") == null);
        String zero = release.replace("131072", "0");
        check("asset tamanho zero nao",
                Update.assetFor(zero, "v2.3.4") == null);
        check("tamanho limite ok",
                Update.isDownloadableSize(Update.MAX_APK_BYTES));
        check("acima do limite nao",
                !Update.isDownloadableSize(Update.MAX_APK_BYTES + 1));
        check("jsonLong", Update.jsonLong("{\"size\": 42}", "size") == 42);
        check("jsonLong ausente",
                Update.jsonLong("{\"size\": 42}", "nada") == -1);
        check("progresso metade", Update.progressPercent(50, 100) == 50);
        check("progresso fim", Update.progressPercent(100, 100) == 100);
        check("progresso sem total", Update.progressPercent(5, 0) == -1);

        // Novidades da release (texto ficticio de exemplo).
        String body = "## Novidades\n\n### Adicionado\n\n"
                + "- **Tema novo** em Ajustes, com [detalhes]"
                + "(https://exemplo.com/x) e `codigo`.\n"
                + "- Item com continuacao\n  na linha seguinte.\n\n"
                + "### Corrigido\n\n- Correcao de exemplo.\n\n"
                + "## Instalação\n\nBaixe o APK abaixo.";
        String notes = Update.notesFromBody(body);
        check("novidades com subsecoes",
                notes.contains("Adicionado")
                        && notes.contains("Corrigido"));
        check("novidades bullets",
                notes.contains("• Tema novo em Ajustes, com detalhes"
                        + " e codigo."));
        check("continuacao junta no bullet",
                notes.contains("• Item com continuacao na linha"
                        + " seguinte."));
        check("corta na instalacao",
                !notes.contains("Instalação")
                        && !notes.contains("Baixe o APK"));
        check("sem markdown", !notes.contains("**")
                && !notes.contains("`") && !notes.contains("](")
                && !notes.contains("#"));
        check("body vazio", Update.notesFromBody("").isEmpty());
        check("body null", Update.notesFromBody(null).isEmpty());
        check("sem secao novidades",
                Update.notesFromBody("## Instalação\n\nBaixe.")
                        .isEmpty());
        String apiJson = "{\"tag_name\":\"v2.3.4\",\"body\":"
                + "\"## Novidades\\n\\n### Adicionado\\n\\n"
                + "- Item via API com acento: atualiza\\u00e7\\u00e3o.\\n\\n"
                + "## Instala\\u00e7\\u00e3o\\n\\nBaixe.\"}";
        check("notas da API com escapes",
                Update.releaseNotes(apiJson).equals(
                        "Adicionado\n• Item via API com acento:"
                                + " atualização."));
        check("body null na API",
                Update.releaseNotes("{\"body\":null}").isEmpty());
        check("sem body na API",
                Update.releaseNotes(json).isEmpty());
        StringBuilder big = new StringBuilder(
                "## Novidades\n\n### Adicionado\n\n- ");
        for (int i = 0; i < 600; i++) big.append("palavra ");
        String capped = Update.notesFromBody(big.toString());
        check("teto de tamanho",
                capped.length() <= Update.MAX_NOTES_CHARS
                        && capped.endsWith("…"));
        System.out.println(passed + " testes de atualizacao passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
