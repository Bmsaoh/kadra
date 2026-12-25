import com.bmsao.renova.Detect;
import com.bmsao.renova.I18n;
import com.bmsao.renova.Sub;

import java.util.ArrayList;
import java.util.List;

/** Testes do idioma PT/EN: resolucao, formato, rotulos e deteccao EN. */
public class I18nTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) passed++;
        else { failed++; System.out.println("FALHOU: " + name); }
    }

    static void eq(String name, Object a, Object b) {
        check(name + " [" + a + " vs " + b + "]",
                a == null ? b == null : a.equals(b));
    }

    public static void main(String[] args) {
        // ---------- resolucao do idioma ----------
        check("system pt-BR -> PT",
                !I18n.resolveEnglish("system", "pt"));
        check("system en -> EN", I18n.resolveEnglish("system", "en"));
        check("system es -> EN (padrao internacional)",
                I18n.resolveEnglish("system", "es"));
        check("system sem locale -> EN",
                I18n.resolveEnglish("system", null));
        check("pt forca PT mesmo em aparelho EN",
                !I18n.resolveEnglish("pt", "en"));
        check("en forca EN mesmo em aparelho PT",
                I18n.resolveEnglish("en", "pt"));
        check("valor desconhecido segue o sistema",
                I18n.resolveEnglish("x", "en"));

        // ---------- portugues (padrao) ----------
        I18n.setEnglish(false);
        eq("money PT", Sub.money(123456), "R$ 1.234,56");
        eq("date PT", Sub.dateLabel(Sub.epochDay(2027, 3, 12)),
                "12 de mar de 2027");
        eq("due hoje PT", Sub.dueLabel(0), "vence hoje");
        eq("due amanha PT", Sub.dueLabel(1), "vence amanhã");
        eq("due em dias PT", Sub.dueLabel(5), "em 5 dias");
        eq("due vencida PT", Sub.dueLabel(-2), "vencida há 2 dias");
        eq("percent PT", I18n.percent(12.34), "12,3");
        eq("monthYear PT", I18n.monthYear(12, 2026), "dezembro de 2026");
        eq("tr nao traduz em PT", I18n.tr("Ajustes"), "Ajustes");
        eq("categoria PT", I18n.categoryLabel("Música"), "Música");

        // ---------- ingles ----------
        I18n.setEnglish(true);
        eq("money EN mantem R$", Sub.money(123456), "R$ 1,234.56");
        eq("money EN negativo", Sub.money(-990), "-R$ 9.90");
        eq("date EN", Sub.dateLabel(Sub.epochDay(2027, 3, 12)),
                "Mar 12, 2027");
        eq("due today EN", Sub.dueLabel(0), "due today");
        eq("due tomorrow EN", Sub.dueLabel(1), "due tomorrow");
        eq("due in days EN", Sub.dueLabel(5), "in 5 days");
        eq("due overdue 1 EN", Sub.dueLabel(-1), "overdue by 1 day");
        eq("due overdue EN", Sub.dueLabel(-2), "overdue by 2 days");
        eq("dueWhen EN", Sub.dueWhen(0), "today");
        eq("percent EN", I18n.percent(12.34), "12.3");
        eq("monthYear EN", I18n.monthYear(12, 2026), "December 2026");
        eq("monthShort EN", I18n.monthShort(2), "Feb");
        eq("weekday EN", I18n.weekdayInitials()[3], "W");

        // ---------- traducao de exibicao ----------
        eq("tr exato", I18n.tr("Ajustes"), "Settings");
        eq("secao Aparencia EN", I18n.tr("Aparência"), "Appearance");
        eq("secao Seguranca EN", I18n.tr("Segurança"), "Security");
        eq("secao Automacao e lembretes EN",
                I18n.tr("Automação e lembretes"),
                "Automation and reminders");
        eq("secao Seus dados EN", I18n.tr("Seus dados"), "Your data");
        eq("secao Sobre o app EN", I18n.tr("Sobre o app"),
                "About the app");
        eq("tr padrao dinamico",
                I18n.tr("Excluir Cinema Casa?"), "Delete Cinema Casa?");
        eq("tr plural assinaturas",
                I18n.tr("2 ativas · 1 pausadas · 0 canceladas"),
                "2 active · 1 paused · 0 cancelled");
        eq("desfazer restaurada EN",
                I18n.tr("Cine Casa restaurada."),
                "Cine Casa restored.");
        eq("desfazer botao EN", I18n.tr("Desfazer"), "Undo");
        eq("tr sufixo ciclo", I18n.tr("R$ 29.90/mês"), "R$ 29.90/month");
        eq("tr categoria composta",
                I18n.tr("Música · Cartão de crédito"),
                "Music · Credit card");
        eq("tr nome do usuario intacto",
                I18n.tr("Cinema Casa"), "Cinema Casa");

        // ---------- categorias/pagamentos canonicos ----------
        eq("categoria EN", I18n.categoryLabel("Nuvem e apps"),
                "Cloud & apps");
        eq("categoria customizada intacta",
                I18n.categoryLabel("Trabalho remoto"), "Trabalho remoto");
        eq("pagamento EN", I18n.paymentLabel("Cartão de crédito"),
                "Credit card");
        eq("pagamento Pix intacto", I18n.paymentLabel("Pix"), "Pix");
        check("indice categoria pelo rotulo EN",
                Sub.CATEGORIES[I18n.categoryIndex("Music")]
                        .equals("Música"));
        check("indice pagamento pelo rotulo EN",
                Sub.PAYMENTS[I18n.paymentIndex("Credit card")]
                        .equals("Cartão de crédito"));
        check("rotulos de categoria traduzidos",
                I18n.categoryLabels()[1].equals("Music"));

        // ---------- widget e compartilhar em EN ----------
        List<Sub> subs = new ArrayList<>();
        Sub s = new Sub();
        s.id = 1; s.name = "Cinema Casa"; s.priceCents = 2990;
        s.cycle = Sub.MONTHLY; s.status = Sub.ACTIVE;
        s.category = "Streaming"; s.payment = "Cartão de crédito";
        s.nextChargeDay = Sub.epochDay(2027, 1, 10);
        s.anchorDay = 10;
        subs.add(s);
        String[] lines = Sub.widgetLines(subs, Sub.epochDay(2027, 1, 9));
        check("widget EN detalhe", lines[1].contains("Charge tomorrow"));
        check("widget EN rodape", lines[2].startsWith("Total per month:"));
        String share = Sub.shareSummary(subs, Sub.epochDay(2027, 1, 9));
        check("share EN titulo", share.startsWith("My Kadra summary"));
        check("share EN proxima", share.contains("Next charge: Cinema Casa"));
        check("share EN sem portugues",
                !share.contains("Total por") && !share.contains("Próxima"));

        // ---------- deteccao em ingles ----------
        Detect.Charge en = Detect.parseNotification(
                "Google Play",
                "Your subscription payment was approved: Music App "
                        + "R$ 19.90");
        check("notificacao EN detecta", en != null && en.cents == 1990);
        check("notificacao EN codigo ignorado",
                Detect.parseNotification("Bank",
                        "Your verification code is 123456. "
                                + "Charge of R$ 10.00") == null);
        check("notificacao EN saldo ignorado",
                Detect.parseNotification("Bank",
                        "Balance: R$ 1,000.00. Payment approved")
                        == null);
        check("notificacao PT continua",
                Detect.parseNotification("Banco",
                        "Compra aprovada no cartao: LOJA TESTE "
                                + "R$ 42,50") != null);
        String csv = "Date,Description,Amount\n"
                + "10/01/2027,MUSIC APP,-19.90\n"
                + "10/02/2027,MUSIC APP,-19.90\n"
                + "10/03/2027,MUSIC APP,-19.90\n";
        List<Detect.Suggestion> sugg = Detect.findRecurring(
                Detect.parseStatement(csv), Sub.epochDay(2027, 3, 15));
        check("csv EN detecta recorrente", sugg.size() == 1);

        I18n.setEnglish(true);
        check("duplicada titulo EN",
                I18n.tr("Parece duplicada").equals("Looks like a duplicate"));
        check("duplicada corpo EN",
                I18n.tr("Você já tem \u201cCine Casa\u201d cadastrada, "
                        + "R$ 30.00/mês. Quer cadastrar outra mesmo assim?")
                        .equals("You already have \u201cCine Casa\u201d saved, "
                                + "R$ 30.00/month. Add another one anyway?"));
        check("atalho sem cobranca EN",
                I18n.tr("Nenhuma cobrança próxima por aqui. "
                        + "Cadastre uma assinatura para começar.")
                        .startsWith("No upcoming charges"));

        check("resumo vazio EN",
                I18n.tr("Nada para resumir ainda")
                        .equals("Nothing to summarize yet"));
        check("busca vazia acao EN",
                I18n.tr("Limpar busca e filtros")
                        .equals("Clear search and filters"));
        check("sobre versao EN",
                I18n.tr("Versão 1.19.1 · Feito por Bmsao")
                        .equals("Version 1.19.1 · Made by Bmsao"));
        check("sobre site EN",
                I18n.tr("Site do Kadra").equals("Kadra website"));
        check("horario EN consistente",
                I18n.tr("Amanhã às 9h").equals("Tomorrow at 9 AM")
                        && I18n.tr("No dia, às 9h")
                                .equals("On the day, at 9 AM"));
        check("plural pagamentos antigos EN",
                I18n.tr("3 pagamentos antigos entram no total, mas "
                        + "não têm lançamento detalhado para mostrar "
                        + "por ano.").contains("older payments"));

        I18n.setEnglish(false);
        System.out.println("I18nTest: " + passed + " passaram, "
                + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
