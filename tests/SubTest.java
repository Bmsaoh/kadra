import com.bmsao.renova.I18n;
import com.bmsao.renova.Sub;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Testes da logica do Kadra, rodando na JVM (sem emulador).
 * Simula o uso real: cadastrar, filtrar, buscar, ordenar, marcar como
 * paga, pausar/cancelar, totais, lembrete e backup exportar/importar.
 * Rodar: javac -d /tmp/kadra-test src/com/bmsao/renova/Sub.java tests/SubTest.java
 *        java -cp /tmp/kadra-test SubTest
 */
public class SubTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean cond) {
        if (cond) { passed++; }
        else { failed++; System.out.println("FALHOU: " + name); }
    }

    static void eq(String name, Object a, Object b) {
        check(name + " [" + a + " vs " + b + "]",
                a == null ? b == null : a.equals(b));
    }

    static Sub make(long id, String name, long cents, int cycle,
                    int y, int m, int d, String cat, int status) {
        Sub s = new Sub();
        s.id = id; s.name = name; s.priceCents = cents; s.cycle = cycle;
        s.nextChargeDay = Sub.epochDay(y, m, d);
        s.anchorDay = d; s.category = cat; s.status = status;
        return s;
    }

    public static void main(String[] args) {
        // ---------- datas: confere contra java.time em 40 anos ----------
        boolean datesOk = true;
        for (long day = Sub.epochDay(1995, 1, 1); day < Sub.epochDay(2035, 12, 31); day += 37) {
            LocalDate ld = LocalDate.ofEpochDay(day);
            int[] p = Sub.ymd(day);
            if (p[0] != ld.getYear() || p[1] != ld.getMonthValue()
                    || p[2] != ld.getDayOfMonth()
                    || Sub.epochDay(p[0], p[1], p[2]) != day) datesOk = false;
        }
        check("epochDay/ymd batem com java.time", datesOk);
        eq("rotulo de data", Sub.dateLabel(Sub.epochDay(2027, 3, 12)), "12 de mar de 2027");

        // ---------- avanco de ciclo ----------
        eq("semanal +7", Sub.advance(Sub.epochDay(2026, 12, 21), Sub.WEEKLY, 21),
                Sub.epochDay(2026, 12, 28));
        eq("mensal vira o ano", Sub.advance(Sub.epochDay(2026, 12, 15), Sub.MONTHLY, 15),
                Sub.epochDay(2027, 1, 15));
        eq("31/jan -> 28/fev", Sub.advance(Sub.epochDay(2027, 1, 31), Sub.MONTHLY, 31),
                Sub.epochDay(2027, 2, 28));
        eq("28/fev volta pra 31/mar (anchor)", Sub.advance(Sub.epochDay(2027, 2, 28), Sub.MONTHLY, 31),
                Sub.epochDay(2027, 3, 31));
        eq("ano bissexto 31/jan -> 29/fev", Sub.advance(Sub.epochDay(2028, 1, 31), Sub.MONTHLY, 31),
                Sub.epochDay(2028, 2, 29));
        eq("trimestral", Sub.advance(Sub.epochDay(2026, 11, 30), Sub.QUARTERLY, 30),
                Sub.epochDay(2027, 2, 28));
        eq("semestral", Sub.advance(Sub.epochDay(2026, 8, 31), Sub.SEMIANNUAL, 31),
                Sub.epochDay(2027, 2, 28));
        eq("anual 29/fev -> 28/fev", Sub.advance(Sub.epochDay(2028, 2, 29), Sub.YEARLY, 29),
                Sub.epochDay(2029, 2, 28));

        // ---------- dinheiro: leitura e formato ----------
        eq("parse 29,90", Sub.parseMoney("29,90"), 2990L);
        eq("parse 29.90", Sub.parseMoney("29.90"), 2990L);
        eq("parse 1.234,56", Sub.parseMoney("1.234,56"), 123456L);
        eq("parse R$ 15", Sub.parseMoney("R$ 15"), 1500L);
        eq("parse 0", Sub.parseMoney("0"), 0L);
        eq("parse vazio invalido", Sub.parseMoney(""), -1L);
        eq("parse texto invalido", Sub.parseMoney("abc"), -1L);
        eq("parse negativo invalido", Sub.parseMoney("-5"), -1L);
        eq("formata 123456", Sub.money(123456), "R$ 1.234,56");
        eq("formata 5 centavos", Sub.money(5), "R$ 0,05");
        eq("formata milhao", Sub.money(123456789), "R$ 1.234.567,89");

        // ---------- cenario de uso real ----------
        long today = Sub.epochDay(2026, 12, 21);
        List<Sub> subs = new ArrayList<>(Arrays.asList(
                make(1, "Netflix", 4490, Sub.MONTHLY, 2026, 12, 25, "Streaming", Sub.ACTIVE),
                make(2, "Spotify", 2190, Sub.MONTHLY, 2026, 12, 21, "Música", Sub.ACTIVE),
                make(3, "Game Pass", 5999, Sub.MONTHLY, 2026, 12, 18, "Jogos", Sub.ACTIVE),
                make(4, "Dominio do site", 4000, Sub.YEARLY, 2027, 6, 10, "Nuvem e apps", Sub.ACTIVE),
                make(5, "Academia", 9900, Sub.MONTHLY, 2026, 12, 28, "Saúde", Sub.PAUSED),
                make(6, "Revista antiga", 3000, Sub.MONTHLY, 2026, 12, 22, "Outros", Sub.CANCELLED)));

        // total mensal so das ativas: 4490+2190+5999+4000/12 = 13012,33
        check("total mensal das ativas",
                Math.abs(Sub.totalMonthlyCents(subs, Sub.ACTIVE) - 13012.33) < 0.01);
        check("economia das canceladas",
                Math.abs(Sub.totalMonthlyCents(subs, Sub.CANCELLED) - 3000) < 0.01);
        // proximos 30 dias: Netflix+Spotify+Game Pass (vencida entra), sem pausada/cancelada
        eq("vencendo em 30 dias", Sub.dueWithinCents(subs, today, 30), 4490L + 2190 + 5999);
        eq("proxima cobranca e a vencida", Sub.nextDue(subs, today).name, "Game Pass");

        // rotulos de vencimento
        eq("vence hoje", Sub.dueLabel(0), "vence hoje");
        eq("vence amanha", Sub.dueLabel(1), "vence amanhã");
        eq("em 4 dias", Sub.dueLabel(4), "em 4 dias");
        eq("vencida ha 3", Sub.dueLabel(-3), "vencida há 3 dias");

        // lembrete 3 dias antes
        Sub netflix = subs.get(0);
        netflix.reminderDays = 3;
        eq("dia do lembrete", netflix.reminderDay(), Sub.epochDay(2026, 12, 22));

        // ---------- busca, filtro, ordenacao ----------
        eq("busca por nome", Sub.filterSort(subs, "net", -1, Sub.SORT_DUE).size(), 1);
        eq("busca por categoria", Sub.filterSort(subs, "streaming", -1, Sub.SORT_DUE).size(), 1);
        eq("filtro ativas", Sub.filterSort(subs, "", Sub.ACTIVE, Sub.SORT_DUE).size(), 4);
        eq("filtro pausadas", Sub.filterSort(subs, "", Sub.PAUSED, Sub.SORT_DUE).size(), 1);
        eq("busca sem resultado", Sub.filterSort(subs, "xyz", -1, Sub.SORT_DUE).size(), 0);
        List<Sub> byDue = Sub.filterSort(subs, "", Sub.ACTIVE, Sub.SORT_DUE);
        eq("ordenado por vencimento: 1o", byDue.get(0).name, "Game Pass");
        eq("ordenado por vencimento: ultimo", byDue.get(3).name, "Dominio do site");
        List<Sub> byPrice = Sub.filterSort(subs, "", Sub.ACTIVE, Sub.SORT_PRICE);
        eq("ordenado por valor mensal: 1o", byPrice.get(0).name, "Game Pass");
        eq("ordenado por valor mensal: ultimo (anual pesa pouco)",
                byPrice.get(3).name, "Dominio do site");
        List<Sub> byName = Sub.filterSort(subs, "", -1, Sub.SORT_NAME);
        eq("ordenado por nome: 1o", byName.get(0).name, "Academia");

        // ---------- marcar como paga ----------
        Sub gp = subs.get(2);
        gp.markPaid(today);
        eq("paga avanca um ciclo", gp.nextChargeDay, Sub.epochDay(2027, 1, 18));
        eq("conta pagamentos", gp.paymentsCount, 1);
        eq("soma total pago", gp.totalPaidCents, 5999L);
        eq("registra ultimo pagamento", gp.lastPaidDay, today);

        Sub trial = make(7, "Teste gratis", 1990, Sub.MONTHLY, 2026, 12, 28, "Streaming", Sub.ACTIVE);
        trial.trial = true;
        trial.markPaid(today);
        check("pagar encerra o teste gratis", !trial.trial);

        // ---------- equivalencia mensal de cada ciclo ----------
        check("semanal -> mensal", Math.abs(
                make(8, "S", 1000, Sub.WEEKLY, 2027, 1, 1, "Outros", Sub.ACTIVE)
                        .monthlyCents() - 1000 * 52.0 / 12) < 0.01);
        check("trimestral -> mensal", Math.abs(
                make(9, "T", 9000, Sub.QUARTERLY, 2027, 1, 1, "Outros", Sub.ACTIVE)
                        .monthlyCents() - 3000) < 0.01);
        check("semestral -> mensal", Math.abs(
                make(10, "Se", 12000, Sub.SEMIANNUAL, 2027, 1, 1, "Outros", Sub.ACTIVE)
                        .monthlyCents() - 2000) < 0.01);

        // ---------- backup: exportar e importar ----------
        subs.get(0).notes = "Plano \"familia\" \\ dividido\nsegunda linha çãõ";
        subs.get(0).payment = "Pix";
        subs.get(0).iconKind = 2;
        subs.get(0).iconPreset = 5;
        subs.get(0).iconPhoto = "aGVsbG8rd29ybGQ=";
        String json = Sub.toJson(subs);
        List<Sub> back = Sub.fromJson(json);
        check("backup importa", back != null && back.size() == subs.size());
        eq("backup mantem nome", back.get(0).name, "Netflix");
        eq("backup mantem notas com aspas/quebra/acento",
                back.get(0).notes, subs.get(0).notes);
        eq("backup mantem valor", back.get(0).priceCents, 4490L);
        eq("backup mantem pagamento", back.get(0).payment, "Pix");
        eq("backup mantem tipo de icone", back.get(0).iconKind, 2);
        eq("backup mantem simbolo pre-definido", back.get(0).iconPreset, 5);
        eq("backup mantem foto do icone", back.get(0).iconPhoto,
                "aGVsbG8rd29ybGQ=");
        eq("backup mantem status", back.get(4).status, Sub.PAUSED);
        eq("backup mantem historico", back.get(2).paymentsCount, 1);
        eq("backup mantem vencimento", back.get(3).nextChargeDay,
                Sub.epochDay(2027, 6, 10));
        check("arquivo invalido retorna null", Sub.fromJson("isso nao e json") == null);
        check("json vazio retorna null", Sub.fromJson("") == null);
        List<Sub> empty = Sub.fromJson(Sub.toJson(new ArrayList<>()));
        check("backup vazio importa vazio", empty != null && empty.isEmpty());

        // importar juntando: ids novos nao colidem (simula o botao Juntar)
        long nextId = 100;
        List<Sub> merged = new ArrayList<>(subs);
        for (Sub s : back) { s.id = nextId++; merged.add(s); }
        boolean idsUnique = true;
        for (int i = 0; i < merged.size(); i++)
            for (int j = i + 1; j < merged.size(); j++)
                if (merged.get(i).id == merged.get(j).id) idsUnique = false;
        check("juntar backup nao duplica ids", idsUnique);

        // copia (duplicar) e independente
        Sub copy = netflix.copy();
        copy.name = "Outra";
        eq("copia nao altera original", netflix.name, "Netflix");

        // ---------- widget da tela inicial ----------
        String[] w = Sub.widgetLines(subs, today);
        eq("widget titulo = proxima cobranca", w[0], "Spotify · R$ 21,90");
        check("widget detalhe vence hoje", w[1].contains("Cobrança hoje"));
        check("widget rodape total mensal", w[2].startsWith("Total por mês: R$"));
        String[] wEmpty = Sub.widgetLines(new ArrayList<>(), today);
        eq("widget vazio", wEmpty[0], "Nenhuma assinatura ativa");
        List<Sub> onlyPaused = new ArrayList<>(Arrays.asList(
                make(20, "Pausada", 1000, Sub.MONTHLY, 2026, 12, 22, "Outros", Sub.PAUSED)));
        eq("widget ignora pausadas", Sub.widgetLines(onlyPaused, today)[0],
                "Nenhuma assinatura ativa");
        List<Sub> upcoming = Sub.upcomingSubs(subs, 3);
        check("widget mostra tres cobrancas", upcoming.size() == 3);
        check("widget ordena por vencimento",
                upcoming.get(0).nextChargeDay <= upcoming.get(1).nextChargeDay
                        && upcoming.get(1).nextChargeDay
                        <= upcoming.get(2).nextChargeDay);
        check("widget proximas so ativas",
                upcoming.stream().allMatch(s -> s.status == Sub.ACTIVE));
        check("widget limite zero", Sub.upcomingSubs(subs, 0).isEmpty());
        String[] wc = Sub.widgetCompactLines(subs, today);
        eq("widget compacto nome sozinho", wc[0], "Spotify");
        eq("widget compacto valor em linha propria", wc[1], "R$ 21,90");
        check("widget compacto detalhe curto sem ano",
                wc[2].startsWith("Hoje") && !wc[2].contains("2026"));
        check("widget compacto rodape curto",
                wc[3].startsWith("Total R$") && wc[3].endsWith("/mês"));
        String[] wcEmpty = Sub.widgetCompactLines(new ArrayList<>(), today);
        eq("widget compacto vazio", wcEmpty[0], "Sem assinaturas");
        eq("widget compacto vazio sem valor", wcEmpty[1], "");

        Sub h = new Sub();
        h.priceCents = 1990; h.cycle = Sub.MONTHLY;
        h.nextChargeDay = Sub.epochDay(2026, 1, 10); h.anchorDay = 10;
        h.markPaid(Sub.epochDay(2026, 1, 10));
        h.priceCents = 2490;
        h.markPaid(Sub.epochDay(2026, 2, 10));
        check("historico 2 pagamentos", h.paymentHistory().size() == 2);
        check("historico valor antigo", h.paymentHistory().get(0)[1] == 1990);
        check("historico reajuste", h.paymentHistory().get(1)[1] == 2490);
        List<Sub> one = new ArrayList<>(Arrays.asList(h));
        Sub backH = Sub.fromJson(Sub.toJson(one)).get(0);
        check("historico no backup", backH.paymentHistory().size() == 2);

        // ---------- historico completo ----------
        eq("voltar mensal mantem ancora",
                Sub.retreat(Sub.epochDay(2027, 3, 31), Sub.MONTHLY, 31),
                Sub.epochDay(2027, 2, 28));
        eq("voltar anual bissexto",
                Sub.retreat(Sub.epochDay(2029, 2, 28), Sub.YEARLY, 29),
                Sub.epochDay(2028, 2, 29));

        Sub manual = make(30, "Servico ficticio", 1234, Sub.MONTHLY,
                2027, 4, 9, "Outros", Sub.ACTIVE);
        check("pagamento manual aceito",
                manual.addManualPayment(Sub.epochDay(2027, 3, 9), 1234));
        check("pagamento manual antigo entra ordenado",
                manual.addManualPayment(Sub.epochDay(2027, 2, 9), 1111));
        check("pagamento manual zero recusado",
                !manual.addManualPayment(Sub.epochDay(2027, 1, 9), 0));
        eq("manual conta pagamentos", manual.paymentsCount, 2);
        eq("manual soma total", manual.totalPaidCents, 2345L);
        eq("manual nao muda vencimento", manual.nextChargeDay,
                Sub.epochDay(2027, 4, 9));
        eq("manual ordena por data", manual.paymentHistory().get(0)[1], 1111L);
        eq("manual ultimo pagamento", manual.lastPaidDay,
                Sub.epochDay(2027, 3, 9));

        check("editar lancamento",
                manual.updatePayment(0, Sub.epochDay(2026, 12, 9), 1010));
        eq("editar ajusta total", manual.totalPaidCents, 2244L);
        eq("editar mantem ordem", manual.paymentHistory().get(0)[0],
                Sub.epochDay(2026, 12, 9));
        check("editar indice invalido recusado",
                !manual.updatePayment(9, Sub.epochDay(2026, 1, 1), 100));
        List<long[]> byYear = manual.paymentsByYear();
        eq("anos em ordem decrescente", byYear.get(0)[0], 2027L);
        eq("total do ano recente", byYear.get(0)[1], 1234L);
        eq("total do ano anterior", byYear.get(1)[1], 1010L);
        eq("quantidade do ano anterior", byYear.get(1)[2], 1L);
        check("variacao percentual do preco",
                Math.abs(manual.priceChangePercent()
                        - (1234 - 1010) * 100.0 / 1010) < 0.001);

        check("excluir lancamento", manual.removePayment(1));
        eq("excluir ajusta contagem", manual.paymentsCount, 1);
        eq("excluir ajusta total", manual.totalPaidCents, 1010L);
        eq("excluir recalcula ultimo", manual.lastPaidDay,
                Sub.epochDay(2026, 12, 9));
        check("excluir indice invalido recusado", !manual.removePayment(4));

        Sub undo = make(31, "Teste ficticio", 1500, Sub.MONTHLY,
                2027, 5, 14, "Outros", Sub.ACTIVE);
        undo.trial = true;
        undo.addManualPayment(Sub.epochDay(2027, 4, 14), 1400);
        undo.markPaid(Sub.epochDay(2027, 5, 14));
        eq("antes de desfazer avanca", undo.nextChargeDay,
                Sub.epochDay(2027, 6, 14));
        Sub undoBackup = Sub.fromJson(Sub.toJson(
                new ArrayList<>(Arrays.asList(undo)))).get(0);
        check("backup mantem desfazer", undoBackup.undoMarkPaidAvailable);
        check("desfazer marcar como paga", undoBackup.undoLastMarkPaid());
        eq("desfazer restaura vencimento", undoBackup.nextChargeDay,
                Sub.epochDay(2027, 5, 14));
        check("desfazer restaura teste gratis", undoBackup.trial);
        eq("desfazer restaura contagem", undoBackup.paymentsCount, 1);
        eq("desfazer restaura total", undoBackup.totalPaidCents, 1400L);
        eq("desfazer restaura ultimo", undoBackup.lastPaidDay,
                Sub.epochDay(2027, 4, 14));
        check("desfazer nao repete", !undoBackup.undoLastMarkPaid());

        Sub manualClearsUndo = make(32, "Outro ficticio", 1800,
                Sub.MONTHLY, 2027, 7, 3, "Outros", Sub.ACTIVE);
        manualClearsUndo.markPaid(Sub.epochDay(2027, 7, 3));
        manualClearsUndo.addManualPayment(Sub.epochDay(2027, 6, 3), 1700);
        check("manual limpa desfazer antigo",
                !manualClearsUndo.undoMarkPaidAvailable);

        Sub legacy = make(33, "Antigo ficticio", 2000, Sub.MONTHLY,
                2027, 8, 20, "Outros", Sub.ACTIVE);
        legacy.paymentsCount = 3;
        legacy.totalPaidCents = 5700;
        legacy.lastPaidDay = Sub.epochDay(2027, 7, 20);
        legacy.recordPayment(Sub.epochDay(2027, 6, 20), 1900);
        Sub legacyBack = Sub.fromJson(Sub.toJson(
                new ArrayList<>(Arrays.asList(legacy)))).get(0);
        eq("legado sem detalhe", legacyBack.paymentsWithoutDetail(), 2);
        legacyBack.addManualPayment(Sub.epochDay(2027, 5, 20), 1800);
        eq("legado preserva ultimo conhecido", legacyBack.lastPaidDay,
                Sub.epochDay(2027, 7, 20));
        eq("legado continua sem detalhe", legacyBack.paymentsWithoutDetail(), 2);

        Sub capped = new Sub();
        long firstDay = Sub.epochDay(2020, 1, 1);
        for (int i = 0; i < Sub.MAX_PAYMENT_HISTORY + 1; i++)
            capped.recordPayment(firstDay + i, 100);
        eq("historico detalhado tem limite",
                capped.paymentHistory().size(), Sub.MAX_PAYMENT_HISTORY);
        eq("limite descarta o mais antigo",
                capped.paymentHistory().get(0)[0], firstDay + 1);

        // ---------- visao e previsao ----------
        Sub chartA = make(40, "Grafico A", 1500, Sub.MONTHLY,
                2027, 7, 9, "Outros", Sub.ACTIVE);
        chartA.recordPayment(Sub.epochDay(2026, 6, 9), 900);
        chartA.recordPayment(Sub.epochDay(2026, 7, 9), 1000);
        chartA.recordPayment(Sub.epochDay(2027, 6, 9), 1500);
        Sub chartB = make(41, "Grafico B", 500, Sub.MONTHLY,
                2027, 7, 12, "Outros", Sub.CANCELLED);
        chartB.recordPayment(Sub.epochDay(2027, 6, 12), 500);
        long[] chart = Sub.last12MonthsCents(
                new ArrayList<>(Arrays.asList(chartA, chartB)),
                Sub.epochDay(2027, 6, 15));
        eq("grafico comeca 11 meses atras", chart[0], 1000L);
        eq("grafico soma mes atual", chart[11], 2000L);
        eq("grafico ignora fora da janela", chart[1], 0L);

        Sub weeklyForecast = make(42, "Semanal ficticio", 700, Sub.WEEKLY,
                2027, 1, 1, "Outros", Sub.ACTIVE);
        Sub overdueForecast = make(43, "Vencido ficticio", 2000, Sub.MONTHLY,
                2026, 12, 15, "Outros", Sub.ACTIVE);
        Sub annualForecast = make(44, "Anual ficticio", 12000, Sub.YEARLY,
                2027, 1, 31, "Outros", Sub.ACTIVE);
        Sub pausedForecast = make(45, "Pausado ficticio", 9999, Sub.MONTHLY,
                2027, 1, 10, "Outros", Sub.PAUSED);
        List<Sub> forecastSubs = new ArrayList<>(Arrays.asList(
                weeklyForecast, overdueForecast, annualForecast, pausedForecast));
        long[] forecast30 = Sub.forecast(
                forecastSubs, Sub.epochDay(2027, 1, 1), 30);
        eq("previsao 30 dias total", forecast30[0], 19500L);
        eq("previsao 30 dias quantidade", forecast30[1], 8L);
        long[] forecastToday = Sub.forecast(
                forecastSubs, Sub.epochDay(2027, 1, 1), 0);
        eq("previsao hoje inclui vencida uma vez", forecastToday[0], 2700L);
        eq("previsao hoje quantidade", forecastToday[1], 2L);

        Sub calendarMonthly = make(46, "Mensal ficticio", 3100, Sub.MONTHLY,
                2027, 1, 31, "Outros", Sub.ACTIVE);
        Sub calendarWeekly = make(47, "Semanal calendario", 800, Sub.WEEKLY,
                2027, 2, 1, "Outros", Sub.ACTIVE);
        List<Sub.Charge> february = Sub.chargesInMonth(
                new ArrayList<>(Arrays.asList(
                        calendarMonthly, calendarWeekly, pausedForecast)),
                2027, 2);
        eq("calendario quantidade fevereiro", february.size(), 5);
        eq("calendario primeira cobranca", february.get(0).day,
                Sub.epochDay(2027, 2, 1));
        eq("calendario ancora no fim do mes",
                february.get(february.size() - 1).day,
                Sub.epochDay(2027, 2, 28));

        Sub expensiveAnnual = make(48, "Anual caro", 12000, Sub.YEARLY,
                2027, 5, 1, "Outros", Sub.ACTIVE);
        Sub expensiveMonthly = make(49, "Mensal caro", 1500, Sub.MONTHLY,
                2027, 2, 1, "Outros", Sub.ACTIVE);
        Sub expensiveWeekly = make(50, "Semanal caro", 400, Sub.WEEKLY,
                2027, 1, 8, "Outros", Sub.ACTIVE);
        List<Sub> expensive = Sub.topExpensive(
                new ArrayList<>(Arrays.asList(
                        expensiveAnnual, expensiveMonthly, expensiveWeekly,
                        pausedForecast)), 2);
        eq("mais cara usa mensal equivalente", expensive.get(0).name,
                "Semanal caro");
        eq("segunda mais cara", expensive.get(1).name, "Mensal caro");
        eq("mais caras respeita limite", expensive.size(), 2);

        expensiveMonthly.payment = "Pix";
        expensiveWeekly.payment = "Pix";
        expensiveAnnual.payment = "Boleto";
        java.util.Map<String, Double> byPayment = Sub.monthlyByPayment(
                new ArrayList<>(Arrays.asList(
                        expensiveAnnual, expensiveMonthly, expensiveWeekly,
                        pausedForecast)));
        eq("pagamento maior primeiro",
                byPayment.keySet().iterator().next(), "Pix");
        check("total por forma de pagamento",
                Math.abs(byPayment.get("Pix")
                        - (1500 + 400 * 52.0 / 12.0)) < 0.01);
        check("pagamento ignora pausada", !byPayment.containsKey("Cartão de crédito"));

        eq("orcamento ausente", Sub.budgetStatus(1000, 0), 0);
        eq("orcamento dentro", Sub.budgetStatus(7000, 10000), 1);
        eq("orcamento perto", Sub.budgetStatus(8000, 10000), 2);
        eq("orcamento acima", Sub.budgetStatus(10001, 10000), 3);

        // ---------- tema e resumo compartilhavel (dados ficticios) ----------
        check("tema ausente mantem escuro",
                !Sub.resolveLightTheme(null, false));
        check("tema escuro explicito",
                !Sub.resolveLightTheme("dark", false));
        check("tema claro explicito",
                Sub.resolveLightTheme("light", true));
        check("tema do sistema claro",
                Sub.resolveLightTheme("system", false));
        check("tema do sistema escuro",
                !Sub.resolveLightTheme("system", true));
        check("tema invalido mantem escuro",
                !Sub.resolveLightTheme("azul", false));

        // ---------- aviso de permissao de lembrete (uma vez) ----------
        check("aviso lembrete android 13 sem permissao",
                Sub.shouldExplainNotifications(33, false, false));
        check("aviso lembrete android novo sem permissao",
                Sub.shouldExplainNotifications(35, false, false));
        check("sem aviso antes do android 13",
                !Sub.shouldExplainNotifications(32, false, false));
        check("sem aviso com permissao concedida",
                !Sub.shouldExplainNotifications(33, true, false));
        check("sem aviso depois de explicado ou recusado",
                !Sub.shouldExplainNotifications(33, false, true));

        Sub shareA = make(60, "Cine Casa", 3000, Sub.MONTHLY,
                2027, 3, 10, "Streaming", Sub.ACTIVE);
        shareA.payment = "Forma secreta ficticia";
        shareA.notes = "Nota secreta ficticia";
        Sub shareB = make(61, "Musica Livre", 2000, Sub.MONTHLY,
                2027, 3, 12, "Musica", Sub.ACTIVE);
        Sub shareC = make(62, "Jogo Arena", 12000, Sub.YEARLY,
                2027, 9, 1, "Jogos", Sub.ACTIVE);
        Sub sharePaused = make(63, "Pausada ficticia", 9900, Sub.MONTHLY,
                2027, 3, 9, "Streaming", Sub.PAUSED);
        String shared = Sub.shareSummary(
                new ArrayList<>(Arrays.asList(
                        shareA, shareB, shareC, sharePaused)),
                Sub.epochDay(2027, 3, 8));
        check("resumo mostra total mensal",
                shared.contains("Total por mês: R$ 60,00"));
        check("resumo mostra total anual",
                shared.contains("Total por ano: R$ 720,00"));
        check("resumo conta so ativas",
                shared.contains("Assinaturas ativas: 3"));
        check("resumo mostra proxima cobranca",
                shared.contains("Próxima cobrança: Cine Casa"));
        check("resumo mostra maior categoria",
                shared.contains("- Streaming: R$ 30,00/mês"));
        check("resumo nao vaza nota", !shared.contains("Nota secreta"));
        check("resumo nao vaza pagamento",
                !shared.contains("Forma secreta"));
        check("resumo ignora pausada",
                !shared.contains("Pausada ficticia"));
        String sharedEmpty = Sub.shareSummary(
                new ArrayList<Sub>(), Sub.epochDay(2027, 3, 8));
        check("resumo vazio sem proxima",
                sharedEmpty.contains("Nenhuma assinatura ativa.")
                        && sharedEmpty.contains("R$ 0,00"));
        java.util.Map<String, Double> byCategory = Sub.monthlyByCategory(
                new ArrayList<>(Arrays.asList(shareA, shareB, sharePaused)));
        eq("categoria maior primeiro",
                byCategory.keySet().iterator().next(), "Streaming");
        check("categoria ignora pausada",
                Math.abs(byCategory.get("Streaming") - 3000) < 0.01);

        // ---------- duplicada: so aviso, limiar conservador ----------
        check("duplicada igual", Sub.similarNames("Cine Casa", "Cine Casa"));
        check("duplicada acento e caixa",
                Sub.similarNames("Música Livre", "musica livre"));
        check("duplicada espacos e pontuacao",
                Sub.similarNames("Cine  Casa!", "cine casa"));
        check("duplicada contem palavra inteira",
                Sub.similarNames("Cine", "Cine Casa"));
        check("duplicada contem no fim",
                Sub.similarNames("Casa", "Cine Casa"));
        check("nome curto nao avisa", !Sub.similarNames("TV", "TV Box"));
        check("nomes diferentes nao avisam",
                !Sub.similarNames("Cine Casa", "Jogo Arena"));
        check("prefixo sem palavra inteira nao avisa",
                !Sub.similarNames("Cine", "Cinema Total"));
        check("erro de digitacao em nome longo avisa",
                Sub.similarNames("Musica Livre", "Musica Livri"));
        check("vazio nao avisa", !Sub.similarNames("", "Cine Casa"));
        Sub dupActive = make(90, "Cine Casa", 3000, Sub.MONTHLY,
                2027, 4, 10, "Streaming", Sub.ACTIVE);
        Sub dupPaused = make(91, "Jogo Arena", 5000, Sub.MONTHLY,
                2027, 4, 12, "Jogos", Sub.PAUSED);
        Sub dupCancelled = make(92, "Revista Digital", 1500, Sub.MONTHLY,
                2027, 4, 15, "Outros", Sub.CANCELLED);
        List<Sub> dupList = new ArrayList<>(
                Arrays.asList(dupActive, dupPaused, dupCancelled));
        check("findSimilar acha ativa",
                Sub.findSimilar(dupList, "cine casa") == dupActive);
        check("findSimilar acha pausada",
                Sub.findSimilar(dupList, "Jogo Arena") == dupPaused);
        check("findSimilar ignora cancelada",
                Sub.findSimilar(dupList, "Revista Digital") == null);
        check("findSimilar sem parecida",
                Sub.findSimilar(dupList, "Academia Bairro") == null);

        // ---------- alerta de fim de teste gratis ----------
        long trialToday = Sub.epochDay(2027, 5, 10);
        Sub trialSub = make(93, "Curso Idiomas", 4990, Sub.MONTHLY,
                2027, 5, 17, "Educação", Sub.ACTIVE);
        trialSub.trial = true;
        eq("trial avisa 2 dias antes",
                trialSub.trialAlertDay(trialToday, true),
                Sub.epochDay(2027, 5, 15));
        trialSub.nextChargeDay = trialToday + 2;
        eq("trial acaba em 2 dias, antes das 9h avisa hoje",
                trialSub.trialAlertDay(trialToday, true), trialToday);
        eq("trial acaba em 2 dias, depois das 9h avisa amanha",
                trialSub.trialAlertDay(trialToday, false), trialToday + 1);
        trialSub.nextChargeDay = trialToday + 1;
        eq("trial acaba amanha, antes das 9h avisa hoje",
                trialSub.trialAlertDay(trialToday, true), trialToday);
        eq("trial acaba amanha, depois das 9h nao dispara atrasado",
                trialSub.trialAlertDay(trialToday, false), -1L);
        trialSub.nextChargeDay = trialToday;
        eq("trial acaba hoje nao alerta",
                trialSub.trialAlertDay(trialToday, true), -1L);
        trialSub.nextChargeDay = trialToday + 5;
        trialSub.trial = false;
        eq("sem trial nao alerta",
                trialSub.trialAlertDay(trialToday, true), -1L);
        trialSub.trial = true;
        trialSub.status = Sub.PAUSED;
        eq("trial pausada nao alerta",
                trialSub.trialAlertDay(trialToday, true), -1L);
        trialSub.status = Sub.CANCELLED;
        eq("trial cancelada nao alerta",
                trialSub.trialAlertDay(trialToday, true), -1L);


        // ---------- relatorio CSV ----------
        Sub csvB = make(201, "Musica Livre", 2000, Sub.MONTHLY,
                2027, 2, 10, "Música", Sub.ACTIVE);
        csvB.payment = "Pix";
        csvB.notes = "nota secreta ficticia";
        csvB.recordPayment(Sub.epochDay(2027, 1, 10), 2000);
        csvB.paymentsCount = 1;
        csvB.totalPaidCents = 2000;
        Sub csvA = make(202, "Cine; Casa \"Plus\"", 36000, Sub.YEARLY,
                2027, 3, 15, "Streaming", Sub.PAUSED);
        csvA.trial = true;
        Sub csvC = make(203, "=Formula Ficticia", 1000, Sub.MONTHLY,
                2027, 1, 5, "Outros", Sub.CANCELLED);
        csvC.recordPayment(Sub.epochDay(2026, 12, 5), 1000);
        List<Sub> csvSubs = Arrays.asList(csvB, csvA, csvC);

        I18n.setEnglish(false);
        String csvPt = Sub.subscriptionsCsv(csvSubs);
        check("csv PT comeca com BOM", csvPt.startsWith("\uFEFF"));
        check("csv PT cabecalho",
                csvPt.contains("Nome;Valor;Dividir com;Sua parte;Ciclo;Valor mensal;"));
        check("csv PT ordenado por nome",
                csvPt.indexOf("Formula") < csvPt.indexOf("Cine")
                        && csvPt.indexOf("Cine") < csvPt.indexOf("Musica"));
        check("csv PT escape separador e aspas",
                csvPt.contains("\"Cine; Casa \"\"Plus\"\"\""));
        check("csv PT decimal virgula e mensal equivalente",
                csvPt.contains("360,00;1;360,00;Anual;30,00;2027-03-15"));
        check("csv PT status e trial",
                csvPt.contains("Pausada;Sim") && csvPt.contains("Cancelada;Não"));
        check("csv sem notas", !csvPt.contains("nota secreta"));
        check("csv anti-formula", csvPt.contains("'=Formula Ficticia"));
        String payPt = Sub.paymentsCsv(csvSubs);
        check("csv pagamentos PT cabecalho e ordem por data",
                payPt.contains("Assinatura;Data;Valor")
                        && payPt.indexOf("2026-12-05")
                                < payPt.indexOf("2027-01-10")
                        && payPt.contains("20,00"));
        check("csv pagamentos contagem detalhada",
                Sub.detailedPaymentsCount(csvSubs) == 2);
        check("csv vazio so cabecalho",
                Sub.subscriptionsCsv(new ArrayList<>())
                        .equals("\uFEFFNome;Valor;Dividir com;Sua parte;Ciclo;"
                                + "Valor mensal;Próxima cobrança;Categoria;"
                                + "Forma de pagamento;Status;Teste grátis;"
                                + "Total já pago;Pagamentos\r\n")
                        && Sub.detailedPaymentsCount(new ArrayList<>()) == 0);

        I18n.setEnglish(true);
        String csvEn = Sub.subscriptionsCsv(csvSubs);
        check("csv EN cabecalho e separador",
                csvEn.contains("Name,Price,Split people,Your share,Cycle,Monthly equivalent,"));
        check("csv EN decimal ponto e rotulos",
                csvEn.contains("360.00,1,360.00,Yearly,30.00,2027-03-15,Streaming")
                        && csvEn.contains("Paused,Yes")
                        && csvEn.contains("Music,Pix,Active,No"));
        check("csv EN pagamentos",
                Sub.paymentsCsv(csvSubs)
                        .contains("Subscription,Date,Amount")
                        && Sub.paymentsCsv(csvSubs).contains("20.00"));
        I18n.setEnglish(false);

        // ---- uso real: reajuste, resumo mensal, pausa, divisao
        long hoje = Sub.epochDay(2027, 1, 10);
        Sub reaj = make(301, "Cine Casa", 3000, Sub.MONTHLY,
                2027, 1, 15, "Streaming", Sub.ACTIVE);
        reaj.scheduledPriceCents = 3600;
        reaj.scheduledPriceDay = Sub.epochDay(2027, 2, 1);
        check("reajuste preco antes/depois",
                reaj.priceOn(hoje) == 3000
                        && reaj.priceOn(Sub.epochDay(2027, 2, 1)) == 3600);
        check("reajuste aviso 3 dias antes",
                reaj.scheduledPriceAlertDay(
                        Sub.epochDay(2027, 1, 20), true)
                        == Sub.epochDay(2027, 1, 29));
        check("reajuste aviso atrasado sem spam",
                reaj.scheduledPriceAlertDay(
                        Sub.epochDay(2027, 1, 31), false) == -1);
        check("reajuste nao aplica antes",
                !reaj.applyScheduledPrice(hoje) && reaj.priceCents == 3000);
        long[] prevReaj = Sub.forecast(Arrays.asList(reaj), hoje, 60);
        check("previsao usa valor novo apos data",
                prevReaj[0] == 3000 + 3600 && prevReaj[1] == 2);
        check("reajuste aplica na data",
                reaj.applyScheduledPrice(Sub.epochDay(2027, 2, 1))
                        && reaj.priceCents == 3600
                        && !reaj.hasScheduledPrice());

        Sub div = make(302, "Musica Livre", 4001, Sub.MONTHLY,
                2027, 1, 20, "Música", Sub.ACTIVE);
        div.splitPeople = 2;
        check("divisao arredonda centavo", div.shareCents() == 2001);
        check("divisao mensal usa sua parte", div.monthlyCents() == 2001);
        div.markPaid(hoje);
        check("divisao historico valor cheio",
                div.totalPaidCents == 4001
                        && div.paymentHistory().get(0)[1] == 4001);
        check("csv divisao colunas",
                Sub.subscriptionsCsv(Arrays.asList(div))
                        .contains("40,01;2;20,01;Mensal;20,01"));

        Sub pausa = make(303, "Jogo Arena", 4500, Sub.MONTHLY,
                2026, 12, 5, "Jogos", Sub.PAUSED);
        pausa.pausedUntilDay = Sub.epochDay(2027, 1, 10);
        check("pausa retorno devido", pausa.pauseReturnDue(hoje)
                && !pausa.pauseReturnDue(hoje - 1));
        pausa.reactivate(hoje);
        check("reativar avanca cobranca futura",
                pausa.status == Sub.ACTIVE && pausa.pausedUntilDay == -1
                        && pausa.nextChargeDay >= hoje);

        Sub hist = make(304, "Nuvem Pessoal", 1500, Sub.MONTHLY,
                2027, 1, 5, "Nuvem e apps", Sub.ACTIVE);
        hist.recordPayment(Sub.epochDay(2026, 11, 5), 1500);
        hist.recordPayment(Sub.epochDay(2026, 12, 5), 1500);
        hist.recordPayment(Sub.epochDay(2026, 12, 20), 500);
        long[] resumo = Sub.monthlySummary(Arrays.asList(hist),
                Sub.epochDay(2027, 1, 1));
        check("resumo mensal totais e contagem",
                resumo[0] == 2000 && resumo[1] == 2
                        && resumo[2] == 1500 && resumo[3] == 1);
        check("resumo mensal janela curta",
                Sub.shouldShowMonthlySummary(Sub.epochDay(2027, 1, 3), -1)
                        && !Sub.shouldShowMonthlySummary(
                                Sub.epochDay(2027, 1, 4), -1)
                        && !Sub.shouldShowMonthlySummary(
                                Sub.epochDay(2027, 1, 1),
                                Sub.monthIndexOf(Sub.epochDay(2027, 1, 1))));

        Sub backupNovo = make(305, "Academia Bairro", 6000, Sub.MONTHLY,
                2027, 2, 1, "Saúde", Sub.PAUSED);
        backupNovo.scheduledPriceCents = 6600;
        backupNovo.scheduledPriceDay = Sub.epochDay(2027, 3, 1);
        backupNovo.pausedUntilDay = Sub.epochDay(2027, 2, 15);
        backupNovo.splitPeople = 3;
        List<Sub> roundTrip = Sub.fromJson(
                Sub.toJson(Arrays.asList(backupNovo)));
        check("backup preserva campos novos",
                roundTrip != null && roundTrip.size() == 1
                        && roundTrip.get(0).scheduledPriceCents == 6600
                        && roundTrip.get(0).pausedUntilDay
                                == Sub.epochDay(2027, 2, 15)
                        && roundTrip.get(0).splitPeople == 3);
        List<Sub> backupAntigo = Sub.fromJson(
                "{\"app\":\"renova\",\"version\":1,\"subs\":[{"
                + "\"id\":9,\"name\":\"Antiga\",\"priceCents\":1000,"
                + "\"nextChargeDay\":20000}]}");
        check("backup novo se identifica como kadra",
                Sub.toJson(Arrays.asList(backupNovo))
                        .contains("{\"app\":\"kadra\""));
        check("backup antigo importa sem campos novos",
                backupAntigo != null && backupAntigo.size() == 1
                        && backupAntigo.get(0).splitPeople == 1
                        && !backupAntigo.get(0).hasScheduledPrice());

        // ---------- reserva para cobrancas grandes ----------
        Sub anual = make(401, "Plano Anual Ficticio", 24000, Sub.YEARLY,
                2027, 1, 15, "Nuvem e apps", Sub.ACTIVE);
        Sub trimestral = make(402, "Jogo Trimestral", 9000, Sub.QUARTERLY,
                2027, 2, 10, "Jogos", Sub.ACTIVE);
        Sub mensal = make(403, "Musica Mensal", 2000, Sub.MONTHLY,
                2027, 1, 5, "Música", Sub.ACTIVE);
        Sub anualPausado = make(404, "Anual Pausado", 12000, Sub.YEARLY,
                2027, 3, 1, "Outros", Sub.PAUSED);
        List<Sub> reservaSubs = Arrays.asList(
                anual, trimestral, mensal, anualPausado);
        check("reserva anual dividida por 12",
                Math.abs(anual.reserveMonthlyCents() - 2000) < 0.01);
        check("reserva trimestral dividida por 3",
                Math.abs(trimestral.reserveMonthlyCents() - 3000) < 0.01);
        check("reserva mensal e pausada fora",
                mensal.reserveMonthlyCents() == 0
                        && anualPausado.reserveMonthlyCents() == 0);
        check("reserva total e composicao ordenada",
                Math.abs(Sub.totalReserveMonthlyCents(reservaSubs) - 5000) < 0.01
                        && Sub.reserveSubs(reservaSubs).size() == 2
                        && Sub.reserveSubs(reservaSubs).get(0) == anual);
        check("reserva vazia sem plano grande",
                Sub.reserveSubs(Arrays.asList(mensal)).isEmpty()
                        && Sub.totalReserveMonthlyCents(
                                Arrays.asList(mensal)) == 0);
        Sub anualDividido = make(405, "Anual Dividido", 24000, Sub.YEARLY,
                2027, 1, 15, "Streaming", Sub.ACTIVE);
        anualDividido.splitPeople = 2;
        check("reserva usa sua parte",
                Math.abs(anualDividido.reserveMonthlyCents() - 1000) < 0.01);
        Sub anualReajuste = make(406, "Anual Reajuste", 24000, Sub.YEARLY,
                2027, 6, 15, "Streaming", Sub.ACTIVE);
        anualReajuste.scheduledPriceCents = 36000;
        anualReajuste.scheduledPriceDay = Sub.epochDay(2027, 6, 1);
        check("reserva pelo valor da proxima cobranca",
                Math.abs(anualReajuste.reserveMonthlyCents() - 3000) < 0.01);
        check("orcamento sem reserva igual ao total mensal",
                Math.abs(Sub.budgetMonthlyCents(reservaSubs, false)
                        - Sub.totalMonthlyCents(reservaSubs, Sub.ACTIVE)) < 0.01);
        check("orcamento com reserva nao conta duas vezes",
                Math.abs(Sub.budgetMonthlyCents(reservaSubs, true)
                        - Sub.totalMonthlyCents(reservaSubs, Sub.ACTIVE)) < 0.01);
        check("orcamento com reserva usa reajuste programado",
                Math.abs(Sub.budgetMonthlyCents(
                        Arrays.asList(anualReajuste), true) - 3000) < 0.01
                        && Math.abs(Sub.budgetMonthlyCents(
                                Arrays.asList(anualReajuste), false)
                                - 2000) < 0.01);

        // ---------- exportar tudo (.zip) ----------
        check("exportar tudo vazio retorna null",
                Sub.exportAllZip(new ArrayList<>()) == null
                        && Sub.exportAllZip(null) == null);
        Sub expA = make(407, "Cine Casa", 3000, Sub.MONTHLY,
                2027, 1, 10, "Streaming", Sub.ACTIVE);
        expA.notes = "nota ficticia so no backup";
        expA.recordPayment(Sub.epochDay(2026, 12, 10), 3000);
        byte[] zipBytes = Sub.exportAllZip(Arrays.asList(expA));
        check("exportar tudo gera zip", zipBytes != null
                && zipBytes.length > 100
                && zipBytes[0] == 'P' && zipBytes[1] == 'K');
        java.util.Map<String, String> entries = new java.util.HashMap<>();
        try {
            java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(
                    new java.io.ByteArrayInputStream(zipBytes));
            java.util.zip.ZipEntry entry;
            while ((entry = zin.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zin.readAllBytes(),
                        java.nio.charset.StandardCharsets.UTF_8));
            }
            zin.close();
        } catch (Exception e) {
            check("exportar tudo zip legivel", false);
        }
        check("exportar tudo tem backup e dois csv",
                entries.size() == 3
                        && entries.containsKey("kadra-backup.json")
                        && entries.containsKey("kadra-assinaturas.csv")
                        && entries.containsKey("kadra-pagamentos.csv"));
        check("exportar tudo backup importa de volta",
                Sub.fromJson(entries.get("kadra-backup.json")) != null
                        && Sub.fromJson(entries.get("kadra-backup.json"))
                                .size() == 1);
        check("exportar tudo csv sem notas, backup com notas",
                !entries.get("kadra-assinaturas.csv")
                        .contains("nota ficticia")
                        && entries.get("kadra-backup.json")
                        .contains("nota ficticia"));
        check("exportar tudo csv pagamentos com lancamento",
                entries.get("kadra-pagamentos.csv")
                        .contains("Cine Casa;2026-12-10;30,00"));

        System.out.println(passed + " testes passaram, " + failed + " falharam");
        if (failed > 0) System.exit(1);
    }
}
