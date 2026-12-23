import com.bmsao.renova.Detect;
import com.bmsao.renova.Sub;

import java.util.List;

/** Testes da deteccao automatica (extrato + notificacao). */
public class DetectTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++;
        else { failed++; System.out.println("FALHOU: " + name); }
    }

    public static void main(String[] args) {
        long today = Sub.epochDay(2026, 12, 21);

        // ---- OFX
        String ofx = "OFXHEADER:100\n<OFX><BANKMSGSRSV1><STMTTRNRS><STMTRS>"
                + "<BANKTRANLIST>"
                + txn("20261008", "-14.90", "CRUNCHYROLL")
                + txn("20261108", "-14.90", "CRUNCHYROLL")
                + txn("20261208", "-14.90", "CRUNCHYROLL")
                + txn("20261201", "-39.90", "NETFLIX.COM")
                + txn("20261101", "-39.90", "NETFLIX.COM")
                + txn("20261205", "3000.00", "SALARIO")
                + txn("20261210", "-150.00", "MERCADO LIVRE")
                + "</BANKTRANLIST></STMTRS></STMTTRNRS></BANKMSGSRSV1></OFX>";
        List<Detect.Txn> txns = Detect.parseStatement(ofx);
        check("ofx ignora entrada", txns.size() == 6);
        List<Detect.Suggestion> sugg = Detect.findRecurring(txns, today);
        check("ofx detecta 2 recorrentes", sugg.size() == 2);
        check("crunchyroll mensal 1490",
                sugg.stream().anyMatch(s -> s.name.equals("Crunchyroll")
                        && s.priceCents == 1490 && s.cycle == Sub.MONTHLY
                        && s.occurrences == 3));
        check("netflix proxima em jan",
                sugg.stream().anyMatch(s -> s.name.equals("Netflix")
                        && s.nextChargeDay == Sub.epochDay(2027, 1, 1)));
        check("categoria streaming",
                sugg.stream().allMatch(s -> s.category.equals("Streaming")));

        // ---- CSV estilo Nubank
        String csv = "Data,Valor,Identificador,Descrição\n"
                + "01/10/2026,-21.90,abc,Spotify\n"
                + "01/11/2026,-21.90,def,Spotify\n"
                + "01/12/2026,-21.90,ghi,Spotify\n"
                + "05/12/2026,2500.00,jkl,Transferência recebida\n"
                + "10/12/2026,-80.00,mno,Padaria do Zé\n";
        List<Detect.Txn> csvTxns = Detect.parseStatement(csv);
        check("csv le 4 saidas", csvTxns.size() == 4);
        List<Detect.Suggestion> csvSugg = Detect.findRecurring(csvTxns, today);
        check("csv detecta spotify", csvSugg.size() == 1
                && csvSugg.get(0).name.equals("Spotify")
                && csvSugg.get(0).priceCents == 2190
                && csvSugg.get(0).category.equals("Música"));

        // ---- CSV com ponto e virgula e valor brasileiro
        String csvBr = "Data;Histórico;Valor\n"
                + "06/09/2026;DEBITO AUTOMATICO IFOOD;-24,90\n"
                + "06/10/2026;DEBITO AUTOMATICO IFOOD;-24,90\n"
                + "06/11/2026;DEBITO AUTOMATICO IFOOD;-24,90\n";
        List<Detect.Suggestion> brSugg =
                Detect.findRecurring(Detect.parseStatement(csvBr), today);
        check("csv br detecta ifood", brSugg.size() == 1
                && brSugg.get(0).name.equals("iFood")
                && brSugg.get(0).priceCents == 2490);

        // ---- nao recorrente nao sugere
        String irregular = "Data,Valor,Descrição\n"
                + "01/10/2026,-50.00,Loja X\n"
                + "20/10/2026,-120.00,Loja X\n"
                + "25/12/2026,-30.00,Loja X\n";
        check("irregular nao sugere",
                Detect.findRecurring(Detect.parseStatement(irregular), today)
                        .isEmpty());

        // ---- anual
        String anual = "Data,Valor,Descrição\n"
                + "10/01/2025,-119.90,AMAZON PRIME\n"
                + "10/01/2026,-119.90,AMAZON PRIME\n";
        List<Detect.Suggestion> anualSugg =
                Detect.findRecurring(Detect.parseStatement(anual), today);
        check("anual detecta", anualSugg.size() == 1
                && anualSugg.get(0).cycle == Sub.YEARLY);

        // ---- ja cadastrada
        Sub existing = new Sub();
        existing.name = "Netflix";
        existing.status = Sub.ACTIVE;
        Detect.Suggestion ns = new Detect.Suggestion();
        ns.name = "Netflix";
        check("ja cadastrada", Detect.alreadyTracked(ns, List.of(existing)));

        // ---- notificacao: compra aprovada
        Detect.Charge c1 = Detect.parseNotification("Compra aprovada",
                "Compra de R$ 39,90 em NETFLIX.COM aprovada no cartão final 1234");
        check("notif netflix", c1 != null && c1.cents == 3990
                && c1.merchant.equals("Netflix"));

        Detect.Charge c2 = Detect.parseNotification("Nubank",
                "Pagamento aprovado: R$ 14,90 para Crunchyroll");
        check("notif crunchyroll", c2 != null && c2.cents == 1490);

        check("otp ignorado", Detect.parseNotification("Código de verificação",
                "Seu código é 123456. Não compartilhe.") == null);
        check("saldo ignorado", Detect.parseNotification("Saldo atualizado",
                "Seu saldo é R$ 1.234,56") == null);
        check("recebido ignorado", Detect.parseNotification("Pix recebido",
                "Você recebeu R$ 100,00 de Maria") == null);
        check("propaganda ignorada", Detect.parseNotification("Oferta",
                "Aproveite R$ 50,00 de desconto hoje") == null);

        // Pix Automatico de servico de entrega
        Detect.Charge c3 = Detect.parseNotification("Pix Automático",
                "Seu Pix Automático de R$ 24,90 para iFood foi debitado");
        check("pix automatico ifood", c3 != null && c3.cents == 2490
                && c3.merchant.equals("iFood"));
        check("pix automatico agendado ignorado",
                Detect.parseNotification("Pix Automático agendado",
                        "Amanhã será debitado R$ 24,90 para iFood") == null);

        // renovacao avisada pela Google Play
        Detect.Charge c4 = Detect.parseNotification("Google Play",
                "Sua assinatura do Crunchyroll foi renovada por R$ 14,90");
        check("google play crunchyroll", c4 != null && c4.cents == 1490
                && c4.merchant.equals("Crunchyroll"));
        check("google play e lida",
                Detect.isBankPackage("com.android.vending"));

        // extrato com id de transacao mudando a cada mes
        List<Detect.Txn> comIds = Detect.parseCsv(
                "Data;Descricao;Valor\n"
                + "11/09/2026;PIX AUTOMATICO IFOOD 88273645;-24,90\n"
                + "11/10/2026;PIX AUTOMATICO IFOOD 99182736;-24,90\n"
                + "11/11/2026;PIX AUTOMATICO IFOOD 77364552;-24,90\n");
        List<Detect.Suggestion> suggIds =
                Detect.findRecurring(comIds, Sub.epochDay(2026, 12, 21));
        check("extrato com ids agrupa", suggIds.size() == 1
                && suggIds.get(0).name.equals("iFood")
                && suggIds.get(0).occurrences == 3);

        // ---- casamento com assinatura
        Sub netflix = new Sub();
        netflix.name = "Netflix";
        netflix.priceCents = 3990;
        netflix.status = Sub.ACTIVE;
        check("casa cobranca", Detect.matchCharge(c1, List.of(netflix)) == netflix);
        Detect.Charge other = new Detect.Charge();
        other.merchant = "Spotify";
        other.cents = 2190;
        check("nao casa desconhecida",
                Detect.matchCharge(other, List.of(netflix)) == null);

        // Pix para a Google Play casa com a unica assinatura desse valor
        Sub crunchy = new Sub();
        crunchy.name = "Crunchyroll";
        crunchy.priceCents = 1490;
        crunchy.status = Sub.ACTIVE;
        Detect.Charge viaGoogle = Detect.parseNotification("Pix enviado",
                "Você enviou um Pix de R$ 14,90 para Google Play");
        check("pix google play casa crunchyroll",
                Detect.matchCharge(viaGoogle, List.of(crunchy, netflix))
                        == crunchy);

        // ---- pacotes de banco
        check("nubank e banco", Detect.isBankPackage("com.nu.production"));
        check("whatsapp nao e banco", !Detect.isBankPackage("com.whatsapp"));

        // ---- valores
        check("parseAmount br", Detect.parseAmountCents("-1.234,56") == -123456);
        check("parseAmount us", Detect.parseAmountCents("-39.90") == -3990);
        check("parseAmount positivo", Detect.parseAmountCents("R$ 14,90") == 1490);

        System.out.println(passed + " testes de deteccao passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }

    static String txn(String date, String amount, String name) {
        return "<STMTTRN><TRNTYPE>DEBIT<DTPOSTED>" + date
                + "<TRNAMT>" + amount + "<NAME>" + name + "</STMTTRN>";
    }
}
