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

        // ---- dicionario ampliado: descritor -> nome + categoria
        // (valores e textos ficticios; servicos sao nomes publicos)
        String[][] knownCases = {
                {"PAG*NETFLIX.COM", "Netflix", "Streaming"},
                {"PAYPAL *DISNEYPLUS", "Disney+", "Streaming"},
                {"Disney +", "Disney+", "Streaming"},
                {"Paramount+", "Paramount+", "Streaming"},
                {"GLOBOPLAY", "Globoplay", "Streaming"},
                {"CLARO TV+", "Claro TV+", "Streaming"},
                {"VIVO PLAY", "Vivo Play", "Streaming"},
                {"SKY PLUS", "Sky+", "Streaming"},
                {"STAR PLUS", "Star+", "Streaming"},
                {"TWITCH", "Twitch", "Streaming"},
                {"DAZN", "DAZN", "Streaming"},
                {"TELECINE", "Telecine", "Streaming"},
                {"APPLE TV+", "Apple TV+", "Streaming"},
                {"YOUTUBE", "YouTube Premium", "Streaming"},
                {"GOOGLE *YOUTUBE", "YouTube Premium", "Streaming"},
                {"HBO MAX", "Max", "Streaming"},
                {"MAX.COM", "Max", "Streaming"},
                {"AMZN PRIME", "Amazon Prime", "Streaming"},
                {"EBANX*SPOTIFY", "Spotify", "Música"},
                {"  spotify   premium ", "Spotify", "Música"},
                {"APPLE MUSIC", "Apple Music", "Música"},
                {"YOUTUBE MUSIC", "YouTube Music", "Música"},
                {"AMAZON MUSIC", "Amazon Music", "Música"},
                {"Claro Música", "Claro Música", "Música"},
                {"TIDAL", "Tidal", "Música"},
                {"SOUNDCLOUD", "SoundCloud", "Música"},
                {"MSFT *XBOX", "Game Pass", "Jogos"},
                {"PLAYSTATION PLUS", "PlayStation Plus", "Jogos"},
                {"NINTENDO SWITCH ONLINE", "Nintendo Switch Online", "Jogos"},
                {"EA PLAY", "EA Play", "Jogos"},
                {"GEFORCE NOW", "GeForce NOW", "Jogos"},
                {"STEAM", "Steam", "Jogos"},
                {"EPIC GAMES", "Epic Games", "Jogos"},
                {"CHESS.COM", "Chess.com", "Jogos"},
                {"GOOGLE ONE", "Google One", "Nuvem e apps"},
                {"GOOGLE PLAY", "Google Play", "Nuvem e apps"},
                {"GOOGLE", "Google", "Nuvem e apps"},
                {"APPLE.COM/BILL", "Apple", "Nuvem e apps"},
                {"ICLOUD+", "iCloud+", "Nuvem e apps"},
                {"DROPBOX", "Dropbox", "Nuvem e apps"},
                {"NORDVPN", "NordVPN", "Nuvem e apps"},
                {"CHATGPT", "ChatGPT", "Nuvem e apps"},
                {"ANTHROPIC", "Claude", "Nuvem e apps"},
                {"1PASSWORD", "1Password", "Nuvem e apps"},
                {"MEGA", "MEGA", "Nuvem e apps"},
                {"MICROSOFT 365", "Microsoft 365", "Produtividade"},
                {"MICROSOFT", "Microsoft", "Nuvem e apps"},
                {"ADOBE CREATIVE CLOUD", "Adobe Creative Cloud",
                        "Produtividade"},
                {"CANVA PRO", "Canva", "Produtividade"},
                {"NOTION", "Notion", "Produtividade"},
                {"GITHUB", "GitHub", "Produtividade"},
                {"ZOOM.US", "Zoom", "Produtividade"},
                {"MONDAY.COM", "Monday.com", "Produtividade"},
                {"WELLHUB", "Wellhub", "Saúde"},
                {"SMARTFIT", "Smart Fit", "Saúde"},
                {"STRAVA", "Strava", "Saúde"},
                {"HEADSPACE", "Headspace", "Saúde"},
                {"CALM", "Calm", "Saúde"},
                {"DUOLINGO", "Duolingo", "Educação"},
                {"ALURA", "Alura", "Educação"},
                {"AUDIBLE", "Audible", "Educação"},
                {"KINDLE UNLIMITED", "Kindle Unlimited", "Educação"},
                {"HOTMART", "Hotmart", "Educação"},
                {"RAPPI", "Rappi", "Outros"},
                {"UBER EATS", "Uber Eats", "Outros"},
                {"MERCADO LIVRE", "Mercado Livre", "Outros"},
                {"AMAZON", "Amazon", "Outros"},
                {"99 TECNOLOGIA", "99", "Outros"},
                // ambiguo/incerto continua generico, sem chutar servico
                {"MAXIMA MODA", "Maxima Moda", "Outros"},
                {"MEGA PROMOCAO", "Mega Promocao", "Outros"},
                {"EPICENTRO", "Epicentro", "Outros"},
                {"LOJA TESTE", "Loja Teste", "Outros"},
                {"PAYPAL", "Assinatura", "Outros"},
                {"EBANX", "Assinatura", "Outros"}};
        for (String[] kc : knownCases)
            check("conhecido " + kc[0],
                    Detect.prettyName(kc[0]).equals(kc[1])
                            && Detect.guessCategory(kc[0]).equals(kc[2]));

        // categoria por palavra-chave generica PT/EN
        check("categoria academia", Detect.guessCategory("Academia Central")
                .equals("Saúde"));
        check("categoria curso", Detect.guessCategory("Curso de Inglês")
                .equals("Educação"));
        check("categoria music app", Detect.guessCategory("Music App")
                .equals("Música"));
        check("categoria cinema", Detect.guessCategory("Cinema Casa")
                .equals("Streaming"));
        check("categoria game club", Detect.guessCategory("Game Club")
                .equals("Jogos"));
        check("categoria cloud backup",
                Detect.guessCategory("Cloud Backup").equals("Nuvem e apps"));
        check("categoria escritorio",
                Detect.guessCategory("Escritório Virtual")
                        .equals("Produtividade"));
        check("categoria desconhecida",
                Detect.guessCategory("Loja Teste").equals("Outros"));

        // ---- extrato: variantes de descritor agrupam no mesmo servico
        String variantes = "Data;Descricao;Valor\n"
                + "07/10/2026;PAG*SPOTIFY;-22,90\n"
                + "07/11/2026;SPOTIFYAB;-22,90\n"
                + "07/12/2026;EBANX*SPOTIFY;-22,90\n"
                + "09/10/2026;HBO MAX;-27,90\n"
                + "09/11/2026;MAX.COM;-27,90\n"
                + "09/12/2026;HBOMAX;-27,90\n"
                + "12/11/2026;99;-15,00\n"
                + "12/12/2026;99;-15,00\n";
        List<Detect.Suggestion> varSugg =
                Detect.findRecurring(Detect.parseStatement(variantes), today);
        check("variantes agrupam 3 servicos", varSugg.size() == 3);
        check("variantes spotify", varSugg.stream().anyMatch(
                s -> s.name.equals("Spotify") && s.occurrences == 3
                        && s.category.equals("Música")));
        check("variantes max streaming", varSugg.stream().anyMatch(
                s -> s.name.equals("Max") && s.occurrences == 3
                        && s.category.equals("Streaming")));
        check("variantes 99", varSugg.stream().anyMatch(
                s -> s.name.equals("99") && s.occurrences == 2
                        && s.category.equals("Outros")));

        // ---- extrato: varios servicos com categoria, um generico
        String varios = "Data;Descricao;Valor\n"
                + "05/11/2026;PAG*DISNEYPLUS;-33,90\n"
                + "05/12/2026;PAG*DISNEYPLUS;-33,90\n"
                + "06/11/2026;DUOLINGO;-27,50\n"
                + "06/12/2026;DUOLINGO;-27,50\n"
                + "08/11/2026;WELLHUB;-89,90\n"
                + "08/12/2026;WELLHUB;-89,90\n"
                + "10/11/2026;NOTION;-44,00\n"
                + "10/12/2026;NOTION;-44,00\n"
                + "11/11/2026;DROPBOX;-39,00\n"
                + "11/12/2026;DROPBOX;-39,00\n"
                + "13/11/2026;LOJA TESTE;-18,00\n"
                + "13/12/2026;LOJA TESTE;-18,00\n";
        List<Detect.Suggestion> variosSugg =
                Detect.findRecurring(Detect.parseStatement(varios), today);
        check("varios servicos detectados", variosSugg.size() == 6);
        check("varios disney streaming", variosSugg.stream().anyMatch(
                s -> s.name.equals("Disney+")
                        && s.category.equals("Streaming")));
        check("varios duolingo educacao", variosSugg.stream().anyMatch(
                s -> s.name.equals("Duolingo")
                        && s.category.equals("Educação")));
        check("varios wellhub saude", variosSugg.stream().anyMatch(
                s -> s.name.equals("Wellhub") && s.category.equals("Saúde")));
        check("varios notion produtividade", variosSugg.stream().anyMatch(
                s -> s.name.equals("Notion")
                        && s.category.equals("Produtividade")));
        check("varios dropbox nuvem", variosSugg.stream().anyMatch(
                s -> s.name.equals("Dropbox")
                        && s.category.equals("Nuvem e apps")));
        check("varios generico continua generico",
                variosSugg.stream().anyMatch(s -> s.name.equals("Loja Teste")
                        && s.category.equals("Outros")));

        // ---- notificacao: servicos novos reconhecidos
        Detect.Charge cDisney = Detect.parseNotification("Compra aprovada",
                "Compra de R$ 33,90 em PAG*DISNEYPLUS aprovada no cartao");
        check("notif disney descritor", cDisney != null
                && cDisney.merchant.equals("Disney+")
                && Detect.guessCategory(cDisney.merchant)
                        .equals("Streaming"));
        Detect.Charge cDuo = Detect.parseNotification("Banco",
                "Assinatura renovada: pagamento aprovado de R$ 27,50 "
                        + "para Duolingo");
        check("notif duolingo", cDuo != null
                && cDuo.merchant.equals("Duolingo")
                && Detect.guessCategory(cDuo.merchant).equals("Educação"));
        Detect.Charge cDrop = Detect.parseNotification("Bank",
                "Your subscription was renewed: payment approved "
                        + "for Dropbox R$ 39.00");
        check("notif dropbox en", cDrop != null
                && cDrop.merchant.equals("Dropbox")
                && Detect.guessCategory(cDrop.merchant)
                        .equals("Nuvem e apps"));
        Detect.Charge cMax = Detect.parseNotification("Compra aprovada",
                "Compra de R$ 27,90 em MAX aprovada no cartao");
        check("notif max descritor inteiro", cMax != null
                && cMax.merchant.equals("Max"));
        Detect.Charge cMonday = Detect.parseNotification("Banco",
                "Pagamento aprovado: reuniao monday R$ 10,00");
        check("notif monday ambiguo nao vira servico", cMonday != null
                && !cMonday.merchant.equals("Monday.com"));
        Detect.Charge cLoja = Detect.parseNotification("Compra aprovada",
                "Compra de R$ 42,50 em LOJA TESTE aprovada no cartao");
        check("notif desconhecida continua generica", cLoja != null
                && cLoja.merchant.equals("Loja Teste")
                && Detect.guessCategory(cLoja.merchant).equals("Outros"));
        Detect.Charge cApple = Detect.parseNotification("Pix enviado",
                "Voce enviou um Pix de R$ 19,90 para Apple");
        Sub unica = new Sub();
        unica.name = "Servico Teste";
        unica.priceCents = 1990;
        unica.status = Sub.ACTIVE;
        check("pix apple casa unica pelo valor",
                Detect.matchCharge(cApple, List.of(unica, netflix)) == unica);

        // ---- notificacao: negativos nao afrouxam
        check("otp com servico ignorado", Detect.parseNotification("Banco",
                "Codigo de verificacao Netflix: 123456. "
                        + "Compra aprovada R$ 39,90") == null);
        check("saldo com servico ignorado", Detect.parseNotification("Banco",
                "Seu saldo e R$ 100,00. Assinatura Spotify ativa") == null);
        check("cupom ignorado", Detect.parseNotification("Oferta",
                "Cupom de desconto: assinatura Netflix por R$ 9,90")
                == null);
        check("proxima cobranca ignorada", Detect.parseNotification("Banco",
                "Proxima cobranca: Netflix R$ 39,90 em 3 dias") == null);
        check("recusada ignorada", Detect.parseNotification("Banco",
                "Assinatura Netflix recusada: R$ 39,90") == null);
        check("coupon en ignorado", Detect.parseNotification("Offer",
                "Coupon: subscription discount R$ 10.00") == null);
        check("declined en ignorado", Detect.parseNotification("Bank",
                "Subscription declined: Netflix R$ 39.90") == null);
        check("trial ends en ignorado", Detect.parseNotification("Bank",
                "Your free trial ends soon: subscription R$ 19.90")
                == null);

        // nome que normaliza vazio nao casa com tudo
        Sub vazio = new Sub();
        vazio.name = "BR";
        vazio.status = Sub.ACTIVE;
        check("ja cadastrada nome vazio nao casa",
                !Detect.alreadyTracked(ns, List.of(vazio)));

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
