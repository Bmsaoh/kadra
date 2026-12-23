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
        System.out.println(passed + " testes de atualizacao passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
