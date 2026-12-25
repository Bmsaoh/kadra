import com.bmsao.renova.Cloud;
import com.bmsao.renova.Sub;

import java.util.List;

/** Testes da logica do backup na nuvem (envelope do arquivo). */
public class CloudTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++;
        else { failed++; System.out.println("FALHOU: " + name); }
    }

    public static void main(String[] args) {
        Sub s = new Sub();
        s.id = 7;
        s.name = "Serviço {com} \"aspas\"";
        s.priceCents = 1490;
        String subsJson = Sub.toJson(List.of(s));
        String envelope = Cloud.wrap(subsJson, 123456789L);
        check("envelope data", Cloud.updatedAt(envelope) == 123456789L);
        List<Sub> back = Sub.fromJson(Cloud.unwrap(envelope));
        check("envelope volta", back != null && back.size() == 1
                && back.get(0).name.equals(s.name)
                && back.get(0).priceCents == 1490);
        check("backup comum aceito",
                subsJson.equals(Cloud.unwrap(subsJson)));
        check("lixo rejeitado", Cloud.unwrap("{\"foo\":1}") == null);
        check("null rejeitado", Cloud.unwrap(null) == null);
        check("arquivo novo kadra-backup",
                "kadra-backup.json".equals(Cloud.FILE_NAME)
                        && envelope.contains("\"app\":\"kadra\""));
        String envelopeAntigo = "{\"app\":\"renova\","
                + "\"cloudVersion\":1,\"updatedAt\":42,\"data\":"
                + subsJson + "}";
        List<Sub> antigo = Sub.fromJson(Cloud.unwrap(envelopeAntigo));
        check("envelope antigo renova importa",
                antigo != null && antigo.size() == 1);

        System.out.println(passed + " testes da nuvem passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
