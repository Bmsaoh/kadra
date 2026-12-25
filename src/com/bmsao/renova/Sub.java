package com.bmsao.renova;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Modelo e logica pura do Kadra (sem Android), para poder testar tudo
 * na JVM: ciclos de cobranca, vencimentos, totais e backup em JSON.
 *
 * Datas sao guardadas como "dias desde 1970-01-01" (epoch day) para nao
 * depender de fuso horario. Valores em centavos (long).
 */
public class Sub {

    // ciclos
    public static final int WEEKLY = 0;
    public static final int MONTHLY = 1;
    public static final int QUARTERLY = 2;
    public static final int SEMIANNUAL = 3;
    public static final int YEARLY = 4;
    public static final String[] CYCLE_NAMES = {
            "Semanal", "Mensal", "Trimestral", "Semestral", "Anual"};
    public static final String[] CYCLE_SUFFIX = {
            "/semana", "/mês", "/trimestre", "/semestre", "/ano"};

    // status
    public static final int ACTIVE = 0;
    public static final int PAUSED = 1;
    public static final int CANCELLED = 2;
    public static final String[] STATUS_NAMES = {"Ativa", "Pausada", "Cancelada"};

    public static final String[] CATEGORIES = {
            "Streaming", "Música", "Jogos", "Produtividade",
            "Nuvem e apps", "Saúde", "Educação", "Outros"};
    public static final String[] PAYMENTS = {
            "Cartão de crédito", "Pix", "Boleto", "Google Play",
            "Débito automático", "Outro"};

    public long id;
    public String name = "";
    public long priceCents;
    public int cycle = MONTHLY;
    public long nextChargeDay;      // epoch day da proxima cobranca
    public int anchorDay = 1;       // dia do mes original (ex.: 31)
    public String category = "Outros";
    public String payment = "Cartão de crédito";
    public int status = ACTIVE;
    public int reminderDays = 3;    // avisar X dias antes (0 = no dia)
    public boolean trial;           // periodo de teste gratis ate nextChargeDay
    public String notes = "";
    public int colorIndex;
    public int iconKind;            // 0 letra, 1 pre-definido, 2 foto
    public int iconPreset;          // indice do simbolo pre-definido
    public String iconPhoto = "";   // foto personalizada em base64 (JPEG)
    public static final int MAX_PAYMENT_HISTORY = 600;

    public int paymentsCount;
    public long totalPaidCents;
    public long lastPaidDay = -1;
    public String paymentsHistory = "";  // "dia:centavos;dia:centavos"
    // Ultimo pagamento conhecido de antes do historico detalhado
    // (versoes antigas ou lancamentos alem do limite detalhado).
    public long paymentsBaselineLastDay = -1;
    // Instantaneo para desfazer o ultimo "marcar como paga".
    public boolean undoMarkPaidAvailable;
    public long undoMarkPaidNextChargeDay;
    public boolean undoMarkPaidTrial;
    public long undoMarkPaidPaymentDay;
    public long undoMarkPaidPaymentCents;
    // Reajuste programado: novo valor a partir de uma data (-1 = nenhum).
    public long scheduledPriceCents = -1;
    public long scheduledPriceDay = -1;
    // Pausada ate uma data (-1 = sem data); nao reativa sozinha.
    public long pausedUntilDay = -1;
    // Divisao: com quantas pessoas o valor e dividido (1 = so voce).
    public int splitPeople = 1;

    public Sub copy() {
        Sub s = new Sub();
        s.id = id; s.name = name; s.priceCents = priceCents; s.cycle = cycle;
        s.nextChargeDay = nextChargeDay; s.anchorDay = anchorDay;
        s.category = category; s.payment = payment; s.status = status;
        s.reminderDays = reminderDays; s.trial = trial; s.notes = notes;
        s.colorIndex = colorIndex; s.iconKind = iconKind;
        s.iconPreset = iconPreset; s.iconPhoto = iconPhoto;
        s.paymentsCount = paymentsCount;
        s.totalPaidCents = totalPaidCents; s.lastPaidDay = lastPaidDay;
        s.paymentsHistory = paymentsHistory;
        s.paymentsBaselineLastDay = paymentsBaselineLastDay;
        s.undoMarkPaidAvailable = undoMarkPaidAvailable;
        s.undoMarkPaidNextChargeDay = undoMarkPaidNextChargeDay;
        s.undoMarkPaidTrial = undoMarkPaidTrial;
        s.undoMarkPaidPaymentDay = undoMarkPaidPaymentDay;
        s.undoMarkPaidPaymentCents = undoMarkPaidPaymentCents;
        s.scheduledPriceCents = scheduledPriceCents;
        s.scheduledPriceDay = scheduledPriceDay;
        s.pausedUntilDay = pausedUntilDay;
        s.splitPeople = splitPeople;
        return s;
    }

    // ------------------------------------------------------------ datas

    /** Epoch day de hoje no fuso local. */
    public static long today() {
        Calendar c = Calendar.getInstance();
        return epochDay(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH));
    }

    public static long epochDay(int year, int month1to12, int day) {
        // Algoritmo civil -> dias (Howard Hinnant), sem fuso.
        int y = month1to12 <= 2 ? year - 1 : year;
        int era = (y >= 0 ? y : y - 399) / 400;
        int yoe = y - era * 400;
        int mp = (month1to12 + 9) % 12;
        int doy = (153 * mp + 2) / 5 + day - 1;
        int doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097L + doe - 719468L;
    }

    /** {ano, mes 1-12, dia} a partir do epoch day. */
    public static int[] ymd(long epochDay) {
        long z = epochDay + 719468;
        long era = (z >= 0 ? z : z - 146096) / 146097;
        long doe = z - era * 146097;
        long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        long y = yoe + era * 400;
        long doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        long mp = (5 * doy + 2) / 153;
        long d = doy - (153 * mp + 2) / 5 + 1;
        long m = mp < 10 ? mp + 3 : mp - 9;
        if (m <= 2) y++;
        return new int[]{(int) y, (int) m, (int) d};
    }

    public static int daysInMonth(int year, int month1to12) {
        switch (month1to12) {
            case 2:
                boolean leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0;
                return leap ? 29 : 28;
            case 4: case 6: case 9: case 11:
                return 30;
            default:
                return 31;
        }
    }

    /**
     * Avanca uma data por um ciclo. Para ciclos mensais usa o anchorDay,
     * entao 31/jan -> 28/fev -> 31/mar (volta ao dia original).
     */
    public static long advance(long day, int cycle, int anchorDay) {
        if (cycle == WEEKLY) return day + 7;
        int months = cycle == MONTHLY ? 1
                : cycle == QUARTERLY ? 3
                : cycle == SEMIANNUAL ? 6 : 12;
        return advanceMonths(day, months, anchorDay);
    }

    /** Volta um ciclo, mantendo o dia ancora nos ciclos mensais. */
    public static long retreat(long day, int cycle, int anchorDay) {
        if (cycle == WEEKLY) return day - 7;
        int months = cycle == MONTHLY ? 1
                : cycle == QUARTERLY ? 3
                : cycle == SEMIANNUAL ? 6 : 12;
        return advanceMonths(day, -months, anchorDay);
    }

    private static long advanceMonths(long day, int months, int anchorDay) {
        int[] p = ymd(day);
        int total = (p[0] * 12 + (p[1] - 1)) + months;
        int y = Math.floorDiv(total, 12);
        int m = Math.floorMod(total, 12) + 1;
        int d = Math.min(Math.max(anchorDay, 1), daysInMonth(y, m));
        return epochDay(y, m, d);
    }

    /** Dias ate a proxima cobranca (negativo = vencida). */
    public long daysUntil(long today) {
        return nextChargeDay - today;
    }

    /** Dia em que o lembrete deve disparar. */
    public long reminderDay() {
        return nextChargeDay - reminderDays;
    }

    /**
     * Dia (epoch day) do alerta de fim de teste gratis, as 9h, ou -1
     * quando nao ha alerta. Regra: avisa 2 dias antes do fim; se esse
     * horario ja passou mas ainda falta pelo menos 1 dia inteiro depois
     * de hoje, avisa no proximo dia as 9h; se o teste acaba amanha e
     * as 9h de hoje ja passaram, nao dispara atrasado (sem spam).
     * So assinatura ativa, em teste, com fim no futuro.
     */
    public long trialAlertDay(long today, boolean beforeNineToday) {
        if (!trial || status != ACTIVE) return -1;
        long daysLeft = nextChargeDay - today;
        if (daysLeft <= 0) return -1;
        long alertDay = nextChargeDay - 2;
        if (alertDay > today) return alertDay;
        if (alertDay == today) return beforeNineToday ? today : today + 1;
        // alertDay < today: teste acaba amanha.
        return beforeNineToday ? today : -1;
    }

    /** Nome normalizado p/ comparar: sem acento, minusculo, espacos simples. */
    public static String normalizeName(String name) {
        if (name == null) return "";
        String n = java.text.Normalizer.normalize(name,
                java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        return n;
    }

    /**
     * Nomes parecidos o bastante para avisar de possivel duplicada
     * (so aviso, nunca bloqueio). Conservador: iguais apos normalizar;
     * um e o comeco do outro como palavra inteira com pelo menos 4
     * letras ("Cine" x "Cine Casa" avisa; "TV" x "TV Box" nao); ou
     * distancia de edicao pequena em nomes longos (erro de digitacao).
     */
    public static boolean similarNames(String a, String b) {
        String x = normalizeName(a);
        String y = normalizeName(b);
        if (x.isEmpty() || y.isEmpty()) return false;
        if (x.equals(y)) return true;
        String shorter = x.length() <= y.length() ? x : y;
        String longer = x.length() <= y.length() ? y : x;
        if (shorter.length() >= 4
                && (longer.startsWith(shorter + " ")
                        || longer.endsWith(" " + shorter)
                        || longer.contains(" " + shorter + " ")))
            return true;
        int maxDist = shorter.length() >= 12 ? 2
                : shorter.length() >= 6 ? 1 : 0;
        return maxDist > 0 && editDistance(x, y) <= maxDist;
    }

    private static int editDistance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost);
            }
            prev = cur;
        }
        return prev[b.length()];
    }

    /**
     * Assinatura existente (ativa ou pausada; cancelada nao conta) com
     * nome parecido com o informado, ou null. Usado so para avisar ao
     * cadastrar uma nova; cadastrar mesmo assim continua permitido.
     */
    public static Sub findSimilar(List<Sub> subs, String name) {
        for (Sub s : subs) {
            if (s.status == CANCELLED) continue;
            if (similarNames(s.name, name)) return s;
        }
        return null;
    }

    // ------------------------------------------------- reajuste/pausa/divisao

    public boolean hasScheduledPrice() {
        return scheduledPriceCents >= 0 && scheduledPriceDay >= 0;
    }

    /** Valor cheio vigente numa data (considera reajuste programado). */
    public long priceOn(long day) {
        return hasScheduledPrice() && day >= scheduledPriceDay
                ? scheduledPriceCents : priceCents;
    }

    /**
     * Aplica o reajuste programado se a data chegou: o valor cadastrado
     * vira o novo e o programado limpa. Historico nao e reescrito.
     */
    public boolean applyScheduledPrice(long today) {
        if (!hasScheduledPrice() || today < scheduledPriceDay) return false;
        priceCents = scheduledPriceCents;
        scheduledPriceCents = -1;
        scheduledPriceDay = -1;
        return true;
    }

    /**
     * Dia do aviso de reajuste (3 dias antes, as 9h) ou -1. Se esse
     * horario passou mas o reajuste ainda nao chegou, avisa hoje (se
     * antes das 9h) ou amanha, sem disparar depois da data.
     */
    public long scheduledPriceAlertDay(long today, boolean beforeNineToday) {
        if (!hasScheduledPrice() || status != ACTIVE) return -1;
        long daysLeft = scheduledPriceDay - today;
        if (daysLeft <= 0) return -1;
        long alertDay = scheduledPriceDay - 3;
        if (alertDay > today) return alertDay;
        if (alertDay == today) return beforeNineToday ? today : today + 1;
        return beforeNineToday ? today
                : (daysLeft > 1 ? today + 1 : -1);
    }

    /** Aplica reajustes vencidos de todas; retorna quantos mudaram. */
    public static int applyScheduledPrices(List<Sub> subs, long today) {
        int changed = 0;
        for (Sub s : subs) if (s.applyScheduledPrice(today)) changed++;
        return changed;
    }

    /** Pausada com data de retorno ja chegada (aguarda confirmacao). */
    public boolean pauseReturnDue(long today) {
        return status == PAUSED && pausedUntilDay >= 0
                && today >= pausedUntilDay;
    }

    /**
     * Reativa apos pausa: volta a ativa, limpa a data e avanca a
     * proxima cobranca para o primeiro ciclo futuro (sem cobrar os
     * ciclos do periodo pausado).
     */
    public void reactivate(long today) {
        status = ACTIVE;
        pausedUntilDay = -1;
        int guard = 0;
        while (nextChargeDay < today && guard++ < 10000)
            nextChargeDay = advance(nextChargeDay, cycle, anchorDay);
    }

    /** Sua parte de um valor cheio, arredondada ao centavo. */
    public long shareOf(long fullCents) {
        int people = Math.max(1, splitPeople);
        return Math.round(fullCents / (double) people);
    }

    /** Sua parte da cobranca atual. */
    public long shareCents() {
        return shareOf(priceCents);
    }

    /**
     * Resumo do mes anterior para a notificacao do dia 1o:
     * {totalMesAnterior, cobrancasMesAnterior, totalMesRetrasado,
     * cobrancasMesRetrasado}, so lancamentos detalhados do historico
     * (valor cheio que saiu da conta).
     */
    public static long[] monthlySummary(List<Sub> subs, long today) {
        int current = monthIndex(today);
        long[] out = new long[4];
        for (Sub s : subs) {
            for (long[] pay : s.paymentHistory()) {
                int idx = monthIndex(pay[0]);
                if (idx == current - 1) { out[0] += pay[1]; out[1]++; }
                else if (idx == current - 2) { out[2] += pay[1]; out[3]++; }
            }
        }
        return out;
    }

    /**
     * Deve mostrar o resumo mensal hoje? Janela curta: dia 1o a 3 do
     * mes (aparelho desligado no dia 1o ainda recebe; depois disso,
     * nao dispara atrasado) e uma vez por mes.
     */
    public static boolean shouldShowMonthlySummary(long today,
            int lastShownMonthIndex) {
        int[] p = ymd(today);
        return p[2] <= 3 && monthIndex(today) != lastShownMonthIndex;
    }

    /** Indice absoluto do mes (ano*12+mes-1) de uma data. */
    public static int monthIndexOf(long day) {
        return monthIndex(day);
    }

    /** Marca a cobranca atual como paga e avanca um ciclo. */
    public void markPaid(long today) {
        // Cobranca na/apos a data do reajuste ja sai pelo valor novo.
        if (hasScheduledPrice()
                && scheduledPriceDay <= Math.max(today, nextChargeDay))
            applyScheduledPrice(Math.max(today, nextChargeDay));
        normalizePaymentBaseline();
        undoMarkPaidAvailable = true;
        undoMarkPaidNextChargeDay = nextChargeDay;
        undoMarkPaidTrial = trial;
        undoMarkPaidPaymentDay = today;
        undoMarkPaidPaymentCents = priceCents;
        paymentsCount++;
        totalPaidCents += priceCents;
        recordPayment(today, priceCents);
        lastPaidDay = Math.max(lastPaidDay, today);
        trial = false;
        nextChargeDay = advance(nextChargeDay, cycle, anchorDay);
    }

    /** Esquece o desfazer quando o historico muda por outro caminho. */
    public void clearUndoMarkPaid() {
        undoMarkPaidAvailable = false;
        undoMarkPaidPaymentCents = 0;
    }

    /**
     * Desfaz o ultimo "marcar como paga": remove o lancamento, volta os
     * totais e restaura a data de cobranca e o teste gratis anteriores.
     */
    public boolean undoLastMarkPaid() {
        if (!undoMarkPaidAvailable) return false;
        normalizePaymentBaseline();
        List<long[]> history = paymentHistory();
        int found = -1;
        for (int i = history.size() - 1; i >= 0; i--) {
            long[] pay = history.get(i);
            if (pay[0] == undoMarkPaidPaymentDay
                    && pay[1] == undoMarkPaidPaymentCents) {
                found = i;
                break;
            }
        }
        if (found < 0) {
            clearUndoMarkPaid();
            return false;
        }
        history.remove(found);
        writePaymentHistory(history);
        paymentsCount = Math.max(0, paymentsCount - 1);
        totalPaidCents = Math.max(0,
                totalPaidCents - undoMarkPaidPaymentCents);
        nextChargeDay = undoMarkPaidNextChargeDay;
        trial = undoMarkPaidTrial;
        clearUndoMarkPaid();
        recalculateLastPaidDay();
        return true;
    }

    /** Registra um pagamento no historico detalhado, em ordem de data. */
    public void recordPayment(long day, long cents) {
        if (cents < 0) return;
        List<long[]> history = paymentHistory();
        history.add(new long[]{day, cents});
        writePaymentHistory(history);
    }

    /**
     * Adiciona um pagamento anterior sem mexer na proxima cobranca.
     * Retorna false para valor invalido.
     */
    public boolean addManualPayment(long day, long cents) {
        if (cents <= 0) return false;
        normalizePaymentBaseline();
        recordPayment(day, cents);
        paymentsCount++;
        totalPaidCents += cents;
        clearUndoMarkPaid();
        recalculateLastPaidDay();
        return true;
    }

    /** Edita um lancamento pelo indice da lista ordenada por data. */
    public boolean updatePayment(int index, long newDay, long newCents) {
        if (newCents <= 0) return false;
        normalizePaymentBaseline();
        List<long[]> history = paymentHistory();
        if (index < 0 || index >= history.size()) return false;
        long oldCents = history.get(index)[1];
        history.set(index, new long[]{newDay, newCents});
        writePaymentHistory(history);
        totalPaidCents = Math.max(0, totalPaidCents + newCents - oldCents);
        clearUndoMarkPaid();
        recalculateLastPaidDay();
        return true;
    }

    /** Exclui um lancamento pelo indice da lista ordenada por data. */
    public boolean removePayment(int index) {
        normalizePaymentBaseline();
        List<long[]> history = paymentHistory();
        if (index < 0 || index >= history.size()) return false;
        long cents = history.remove(index)[1];
        writePaymentHistory(history);
        paymentsCount = Math.max(0, paymentsCount - 1);
        totalPaidCents = Math.max(0, totalPaidCents - cents);
        clearUndoMarkPaid();
        recalculateLastPaidDay();
        return true;
    }

    /** Historico como pares [dia, centavos], do mais antigo ao recente. */
    public List<long[]> paymentHistory() {
        List<long[]> out = new ArrayList<>();
        if (paymentsHistory == null || paymentsHistory.isEmpty()) return out;
        for (String part : paymentsHistory.split(";")) {
            String[] kv = part.split(":");
            if (kv.length != 2) continue;
            try {
                long day = Long.parseLong(kv[0]);
                long cents = Long.parseLong(kv[1]);
                if (cents >= 0) out.add(new long[]{day, cents});
            } catch (NumberFormatException ignored) { }
        }
        Collections.sort(out, (a, b) -> Long.compare(a[0], b[0]));
        return out;
    }

    private void writePaymentHistory(List<long[]> history) {
        Collections.sort(history, (a, b) -> Long.compare(a[0], b[0]));
        int from = Math.max(0, history.size() - MAX_PAYMENT_HISTORY);
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < history.size(); i++) {
            if (sb.length() > 0) sb.append(';');
            sb.append(history.get(i)[0]).append(':').append(history.get(i)[1]);
        }
        paymentsHistory = sb.toString();
    }

    /**
     * Em dados antigos, o total pode ter pagamentos sem lancamento
     * detalhado. Guarda a data conhecida desse bloco para editar o
     * historico nao apagar essa informacao.
     */
    private void normalizePaymentBaseline() {
        if (paymentsBaselineLastDay >= 0 || lastPaidDay < 0) return;
        List<long[]> history = paymentHistory();
        if (paymentsCount <= history.size()) return;
        long newestDetailed = history.isEmpty()
                ? -1 : history.get(history.size() - 1)[0];
        if (lastPaidDay != newestDetailed)
            paymentsBaselineLastDay = lastPaidDay;
    }

    private void recalculateLastPaidDay() {
        List<long[]> history = paymentHistory();
        long newestDetailed = history.isEmpty()
                ? -1 : history.get(history.size() - 1)[0];
        lastPaidDay = Math.max(paymentsBaselineLastDay, newestDetailed);
    }

    /** Pagamentos que entram no total, mas nao tem lancamento detalhado. */
    public int paymentsWithoutDetail() {
        return Math.max(0, paymentsCount - paymentHistory().size());
    }

    /**
     * Totais dos lancamentos detalhados por ano, do ano mais recente ao
     * mais antigo: cada item e {ano, centavos, quantidade}.
     */
    public List<long[]> paymentsByYear() {
        java.util.TreeMap<Integer, long[]> byYear =
                new java.util.TreeMap<>(Collections.reverseOrder());
        for (long[] pay : paymentHistory()) {
            int year = ymd(pay[0])[0];
            long[] total = byYear.get(year);
            if (total == null) {
                total = new long[]{year, 0, 0};
                byYear.put(year, total);
            }
            total[1] += pay[1];
            total[2]++;
        }
        return new ArrayList<>(byYear.values());
    }

    /**
     * Variacao percentual do primeiro lancamento ate o mais recente.
     * Com um lancamento so, compara com o valor atual da assinatura.
     * Retorna NaN quando nao ha base valida para comparar.
     */
    public double priceChangePercent() {
        List<long[]> history = paymentHistory();
        if (history.isEmpty() || history.get(0)[1] <= 0)
            return Double.NaN;
        long first = history.get(0)[1];
        long current = history.size() > 1
                ? history.get(history.size() - 1)[1] : priceCents;
        if (current < 0) return Double.NaN;
        return (current - first) * 100.0 / first;
    }

    // ------------------------------------------------------------ valores

    /**
     * Quanto esta assinatura pesa por mes para VOCE, em centavos:
     * sua parte (divisao) do valor mensal equivalente. Reajuste
     * programado futuro nao entra ate a data chegar (previsao usa
     * o valor de cada data).
     */
    public double monthlyCents() {
        double share = shareCents();
        switch (cycle) {
            case WEEKLY: return share * 52.0 / 12.0;
            case QUARTERLY: return share / 3.0;
            case SEMIANNUAL: return share / 6.0;
            case YEARLY: return share / 12.0;
            default: return share;
        }
    }

    public static double totalMonthlyCents(List<Sub> subs, int status) {
        double t = 0;
        for (Sub s : subs) if (s.status == status) t += s.monthlyCents();
        return t;
    }

    /** Meses de um ciclo grande (trimestral/semestral/anual); 0 nos demais. */
    public static int reserveCycleMonths(int cycle) {
        switch (cycle) {
            case QUARTERLY: return 3;
            case SEMIANNUAL: return 6;
            case YEARLY: return 12;
            default: return 0;
        }
    }

    /**
     * Reserva mensal desta assinatura: sua parte do valor vigente na
     * proxima cobranca (reajuste programado ja conta, pois e esse o
     * valor que vai sair) dividida pelos meses do ciclo. Zero para
     * semanal/mensal e para quem nao esta ativa.
     */
    public double reserveMonthlyCents() {
        int months = reserveCycleMonths(cycle);
        if (months == 0 || status != ACTIVE) return 0;
        return shareOf(priceOn(nextChargeDay)) / (double) months;
    }

    /** Assinaturas ativas que compoem a reserva, por vencimento. */
    public static List<Sub> reserveSubs(List<Sub> subs) {
        List<Sub> out = new ArrayList<>();
        for (Sub s : subs) if (s.reserveMonthlyCents() > 0) out.add(s);
        out.sort((a, b) -> {
            int c = Long.compare(a.nextChargeDay, b.nextChargeDay);
            return c != 0 ? c
                    : a.name.compareToIgnoreCase(b.name);
        });
        return out;
    }

    /** Quanto guardar por mes para as cobrancas grandes, em centavos. */
    public static double totalReserveMonthlyCents(List<Sub> subs) {
        double t = 0;
        for (Sub s : subs) t += s.reserveMonthlyCents();
        return t;
    }

    /**
     * Valor mensal comparado ao orcamento. O total mensal equivalente
     * ja inclui a parte mensal dos planos grandes (anual/12 etc.), entao
     * "contar a reserva no orcamento" nao soma a reserva de novo (seria
     * contar duas vezes): com o interruptor ligado, a reserva passa a
     * ser calculada pelo valor vigente na proxima cobranca (com
     * reajuste programado) e exibida dentro do card do orcamento.
     */
    public static double budgetMonthlyCents(List<Sub> subs,
            boolean includeReserve) {
        double total = totalMonthlyCents(subs, ACTIVE);
        if (!includeReserve) return total;
        double currentPortion = 0;
        for (Sub s : subs) {
            int months = reserveCycleMonths(s.cycle);
            if (months > 0 && s.status == ACTIVE)
                currentPortion += s.monthlyCents();
        }
        return total - currentPortion + totalReserveMonthlyCents(subs);
    }

    /** Soma das cobrancas ativas que vencem nos proximos N dias (inclui vencidas). */
    public static long dueWithinCents(List<Sub> subs, long today, int days) {
        long t = 0;
        for (Sub s : subs) {
            if (s.status != ACTIVE) continue;
            long d = s.daysUntil(today);
            if (d <= days) t += s.shareOf(s.priceOn(s.nextChargeDay));
        }
        return t;
    }

    public static Sub nextDue(List<Sub> subs, long today) {
        List<Sub> upcoming = upcomingSubs(subs, 1);
        return upcoming.isEmpty() ? null : upcoming.get(0);
    }

    /** Proximas cobrancas ativas, da mais urgente para a mais distante. */
    public static List<Sub> upcomingSubs(List<Sub> subs, int limit) {
        List<Sub> out = new ArrayList<>();
        if (limit <= 0) return out;
        for (Sub s : subs) if (s.status == ACTIVE) out.add(s);
        out.sort((a, b) -> {
            int byDay = Long.compare(a.nextChargeDay, b.nextChargeDay);
            return byDay != 0 ? byDay
                    : a.name.compareToIgnoreCase(b.name);
        });
        return out.size() > limit
                ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    // ------------------------------------------------------------ visao/previsao

    /** Uma cobranca projetada para o calendario. */
    public static class Charge {
        public final Sub sub;
        public final long day;

        public Charge(Sub sub, long day) {
            this.sub = sub;
            this.day = day;
        }
    }

    private static int monthIndex(long day) {
        int[] p = ymd(day);
        return p[0] * 12 + (p[1] - 1);
    }

    /**
     * Totais detalhados dos ultimos 12 meses, do mais antigo ao mes
     * atual. Pagamentos antigos sem lancamento detalhado nao entram.
     */
    public static long[] last12MonthsCents(List<Sub> subs, long today) {
        long[] totals = new long[12];
        int current = monthIndex(today);
        for (Sub s : subs) {
            for (long[] pay : s.paymentHistory()) {
                int offset = monthIndex(pay[0]) - (current - 11);
                if (offset >= 0 && offset < 12) totals[offset] += pay[1];
            }
        }
        return totals;
    }

    /**
     * Previsao de cobrancas ativas ate today+days, inclusive.
     * Retorna {totalCentavos, quantidade}. Uma cobranca vencida entra
     * uma vez; ciclos passados intermediarios nao sao contados de novo.
     */
    public static long[] forecast(List<Sub> subs, long today, int days) {
        long total = 0;
        long count = 0;
        if (days < 0) return new long[]{0, 0};
        long end = today + days;
        for (Sub s : subs) {
            if (s.status != ACTIVE || s.priceCents < 0) continue;
            long day = s.nextChargeDay;
            int guard = 0;
            if (day < today) {
                total += s.shareOf(s.priceOn(day));
                count++;
                while (day < today && guard++ < 10000)
                    day = advance(day, s.cycle, s.anchorDay);
            }
            while (day <= end && guard++ < 10000) {
                total += s.shareOf(s.priceOn(day));
                count++;
                day = advance(day, s.cycle, s.anchorDay);
            }
        }
        return new long[]{total, count};
    }

    /** Cobrancas ativas projetadas dentro de um mes do calendario. */
    public static List<Charge> chargesInMonth(
            List<Sub> subs, int year, int month1to12) {
        List<Charge> out = new ArrayList<>();
        if (month1to12 < 1 || month1to12 > 12) return out;
        long start = epochDay(year, month1to12, 1);
        long end = epochDay(year, month1to12, daysInMonth(year, month1to12));
        for (Sub s : subs) {
            if (s.status != ACTIVE) continue;
            long day = s.nextChargeDay;
            int guard = 0;
            while (day < start && guard++ < 10000)
                day = advance(day, s.cycle, s.anchorDay);
            while (day <= end && guard++ < 10000) {
                out.add(new Charge(s, day));
                day = advance(day, s.cycle, s.anchorDay);
            }
        }
        Collections.sort(out, (a, b) -> {
            int c = Long.compare(a.day, b.day);
            return c != 0 ? c : a.sub.name.compareToIgnoreCase(b.sub.name);
        });
        return out;
    }

    /** Assinaturas ativas mais caras pelo valor mensal equivalente. */
    public static List<Sub> topExpensive(List<Sub> subs, int limit) {
        List<Sub> active = new ArrayList<>();
        for (Sub s : subs) if (s.status == ACTIVE) active.add(s);
        Collections.sort(active, (a, b) -> {
            int c = Double.compare(b.monthlyCents(), a.monthlyCents());
            return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
        });
        if (limit < 0) limit = 0;
        if (active.size() > limit)
            return new ArrayList<>(active.subList(0, limit));
        return active;
    }

    /** Total mensal equivalente agrupado por forma de pagamento. */
    public static Map<String, Double> monthlyByPayment(List<Sub> subs) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Sub s : subs) {
            if (s.status != ACTIVE) continue;
            String payment = s.payment == null || s.payment.trim().isEmpty()
                    ? "Outro" : s.payment.trim();
            Double current = totals.get(payment);
            totals.put(payment,
                    (current == null ? 0 : current) + s.monthlyCents());
        }
        List<Map.Entry<String, Double>> entries =
                new ArrayList<>(totals.entrySet());
        Collections.sort(entries,
                (a, b) -> Double.compare(b.getValue(), a.getValue()));
        Map<String, Double> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : entries)
            sorted.put(e.getKey(), e.getValue());
        return sorted;
    }

    /** Total mensal equivalente agrupado por categoria. */
    public static Map<String, Double> monthlyByCategory(List<Sub> subs) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (Sub s : subs) {
            if (s.status != ACTIVE) continue;
            String category = s.category == null
                    || s.category.trim().isEmpty()
                    ? "Outros" : s.category.trim();
            Double current = totals.get(category);
            totals.put(category,
                    (current == null ? 0 : current) + s.monthlyCents());
        }
        List<Map.Entry<String, Double>> entries =
                new ArrayList<>(totals.entrySet());
        Collections.sort(entries,
                (a, b) -> Double.compare(b.getValue(), a.getValue()));
        Map<String, Double> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : entries)
            sorted.put(e.getKey(), e.getValue());
        return sorted;
    }

    /**
     * Tema claro vale? "light" sempre, "system" segue o aparelho e
     * qualquer outro valor (inclusive ausencia) mantem o escuro.
     */
    /**
     * Explicar a permissao de notificacoes de lembrete antes do
     * pedido do sistema? So no Android 13+, sem a permissao e uma
     * unica vez: quem ja viu/recusou nao e incomodado de novo.
     */
    public static boolean shouldExplainNotifications(int sdk,
            boolean granted, boolean explained) {
        return sdk >= 33 && !granted && !explained;
    }

    public static boolean resolveLightTheme(String mode,
                                            boolean systemNight) {
        if ("light".equals(mode)) return true;
        if ("system".equals(mode)) return !systemNight;
        return false;
    }

    /**
     * Resumo compartilhavel: so totais, quantidade de ativas, proxima
     * cobranca e maiores categorias. Notas e formas de pagamento
     * nunca entram.
     */
    public static String shareSummary(List<Sub> subs, long today) {
        boolean en = I18n.isEnglish();
        double monthly = totalMonthlyCents(subs, ACTIVE);
        int active = 0;
        for (Sub s : subs) if (s.status == ACTIVE) active++;
        StringBuilder sb = new StringBuilder();
        sb.append(en ? "My Kadra summary\n" : "Meu resumo no Kadra\n");
        sb.append(en ? "Total per month: " : "Total por mês: ")
                .append(moneyRounded(monthly)).append("\n");
        sb.append(en ? "Total per year: " : "Total por ano: ")
                .append(moneyRounded(monthly * 12)).append("\n");
        sb.append(en ? "Active subscriptions: " : "Assinaturas ativas: ")
                .append(active).append("\n");
        Sub next = nextDue(subs, today);
        if (next == null) {
            sb.append(en ? "No active subscriptions."
                    : "Nenhuma assinatura ativa.");
            return sb.toString();
        }
        sb.append(en ? "Next charge: " : "Próxima cobrança: ")
                .append(next.name)
                .append(" — ").append(money(next.shareOf(
                        next.priceOn(next.nextChargeDay))))
                .append(" (").append(dueLabel(next.daysUntil(today)))
                .append(", ").append(dateLabel(next.nextChargeDay))
                .append(")\n");
        Map<String, Double> categories = monthlyByCategory(subs);
        if (!categories.isEmpty()) {
            sb.append(en ? "Top categories:" : "Maiores categorias:");
            int shown = 0;
            for (Map.Entry<String, Double> e : categories.entrySet()) {
                if (shown++ >= 3) break;
                sb.append("\n- ").append(I18n.categoryLabel(e.getKey()))
                        .append(": ")
                        .append(moneyRounded(e.getValue()))
                        .append(en ? "/month" : "/mês");
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ relatorio CSV

    /**
     * Relatorio CSV das assinaturas (todas, com status), ordenado por
     * nome. Separador e decimal pelo idioma (PT: ";" e virgula; EN:
     * "," e ponto), valores como numero puro para somar na planilha,
     * datas ISO e BOM UTF-8 para o Excel reconhecer os acentos.
     * Notas nunca entram.
     */
    public static String subscriptionsCsv(List<Sub> subs) {
        boolean en = I18n.isEnglish();
        String sep = en ? "," : ";";
        List<Sub> sorted = new ArrayList<>(subs);
        Collections.sort(sorted, (a, b) -> {
            int c = String.CASE_INSENSITIVE_ORDER.compare(
                    a.name == null ? "" : a.name,
                    b.name == null ? "" : b.name);
            return c != 0 ? c : Long.compare(a.id, b.id);
        });
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(en
                ? "Name,Price,Split people,Your share,Cycle,"
                        + "Monthly equivalent,Next charge,"
                        + "Category,Payment method,Status,Free trial,"
                        + "Total paid,Payments"
                : "Nome;Valor;Dividir com;Sua parte;Ciclo;"
                        + "Valor mensal;Próxima cobrança;"
                        + "Categoria;Forma de pagamento;Status;"
                        + "Teste grátis;Total já pago;Pagamentos")
                .append("\r\n");
        for (Sub s : sorted) {
            sb.append(csvField(s.name, sep)).append(sep)
                    .append(csvMoney(s.priceCents, en)).append(sep)
                    .append(Math.max(1, s.splitPeople)).append(sep)
                    .append(csvMoney(s.shareCents(), en)).append(sep)
                    .append(csvField(cycleLabel(s.cycle, en), sep)).append(sep)
                    .append(csvMoney(Math.round(s.monthlyCents()), en))
                    .append(sep)
                    .append(isoDate(s.nextChargeDay)).append(sep)
                    .append(csvField(I18n.categoryLabel(s.category), sep))
                    .append(sep)
                    .append(csvField(I18n.paymentLabel(s.payment), sep))
                    .append(sep)
                    .append(csvField(statusLabel(s.status, en), sep))
                    .append(sep)
                    .append(s.trial ? (en ? "Yes" : "Sim")
                            : (en ? "No" : "Não")).append(sep)
                    .append(csvMoney(s.totalPaidCents, en)).append(sep)
                    .append(Math.max(0, s.paymentsCount))
                    .append("\r\n");
        }
        return sb.toString();
    }

    /**
     * Relatorio CSV dos pagamentos do historico detalhado, ordenado
     * por data (e nome, em empate). Pagamentos antigos sem detalhe
     * nao tem data/valor proprios e ficam de fora.
     */
    public static String paymentsCsv(List<Sub> subs) {
        boolean en = I18n.isEnglish();
        String sep = en ? "," : ";";
        List<Object[]> rows = new ArrayList<>();
        for (Sub s : subs)
            for (long[] pay : s.paymentHistory())
                rows.add(new Object[]{pay[0], s.name, pay[1]});
        Collections.sort(rows, (a, b) -> {
            int c = Long.compare((Long) a[0], (Long) b[0]);
            return c != 0 ? c : String.CASE_INSENSITIVE_ORDER.compare(
                    (String) a[1], (String) b[1]);
        });
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(en ? "Subscription,Date,Amount"
                : "Assinatura;Data;Valor").append("\r\n");
        for (Object[] row : rows) {
            sb.append(csvField((String) row[1], sep)).append(sep)
                    .append(isoDate((Long) row[0])).append(sep)
                    .append(csvMoney((Long) row[2], en))
                    .append("\r\n");
        }
        return sb.toString();
    }

    /**
     * Pacote "exportar tudo": um unico .zip com o backup JSON (como ja
     * e, para importar de volta) e os dois relatorios CSV no idioma
     * atual. Notas continuam fora dos CSV. Retorna null se nao houver
     * assinatura nenhuma ou se a montagem falhar.
     */
    public static byte[] exportAllZip(List<Sub> subs) {
        if (subs == null || subs.isEmpty()) return null;
        boolean en = I18n.isEnglish();
        try {
            java.io.ByteArrayOutputStream bytes =
                    new java.io.ByteArrayOutputStream();
            java.util.zip.ZipOutputStream zip =
                    new java.util.zip.ZipOutputStream(bytes);
            writeZipEntry(zip, "kadra-backup.json", toJson(subs));
            writeZipEntry(zip, en ? "kadra-subscriptions.csv"
                    : "kadra-assinaturas.csv", subscriptionsCsv(subs));
            writeZipEntry(zip, en ? "kadra-payments.csv"
                    : "kadra-pagamentos.csv", paymentsCsv(subs));
            zip.close();
            return bytes.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeZipEntry(java.util.zip.ZipOutputStream zip,
            String name, String content) throws java.io.IOException {
        zip.putNextEntry(new java.util.zip.ZipEntry(name));
        zip.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** Quantos pagamentos detalhados o relatorio de pagamentos teria. */
    public static int detailedPaymentsCount(List<Sub> subs) {
        int total = 0;
        for (Sub s : subs) total += s.paymentHistory().size();
        return total;
    }

    private static String cycleLabel(int cycle, boolean en) {
        String[] names = en
                ? new String[]{"Weekly", "Monthly", "Quarterly",
                        "Semiannual", "Yearly"}
                : CYCLE_NAMES;
        return names[Math.max(0, Math.min(names.length - 1, cycle))];
    }

    private static String statusLabel(int status, boolean en) {
        String[] names = en
                ? new String[]{"Active", "Paused", "Cancelled"}
                : STATUS_NAMES;
        return names[Math.max(0, Math.min(names.length - 1, status))];
    }

    private static String isoDate(long day) {
        int[] p = ymd(day);
        return String.format(Locale.ROOT, "%04d-%02d-%02d",
                p[0], p[1], p[2]);
    }

    /** Centavos como numero puro: 123456 -> "1234,56" (PT) / "1234.56" (EN). */
    private static String csvMoney(long cents, boolean en) {
        long abs = Math.abs(cents);
        return (cents < 0 ? "-" : "") + (abs / 100)
                + (en ? "." : ",") + (abs % 100 < 10 ? "0" : "")
                + (abs % 100);
    }

    /**
     * Campo de texto CSV: aspas quando contem separador, aspas ou
     * quebra de linha (aspas internas dobradas). Texto comecando com
     * =, +, - ou @ ganha apostrofo na frente para a planilha nao
     * interpretar como formula.
     */
    private static String csvField(String value, String sep) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0)
            v = "'" + v;
        if (v.contains(sep) || v.contains("\"")
                || v.contains("\n") || v.contains("\r"))
            return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    /** 0 sem orcamento, 1 dentro, 2 perto do limite, 3 acima. */
    public static int budgetStatus(double monthlyCents, long budgetCents) {
        if (budgetCents <= 0) return 0;
        if (monthlyCents > budgetCents) return 3;
        if (monthlyCents >= budgetCents * 0.8) return 2;
        return 1;
    }

    // ------------------------------------------------------------ ordenacao/filtro

    public static final int SORT_DUE = 0;
    public static final int SORT_PRICE = 1;
    public static final int SORT_NAME = 2;
    public static final String[] SORT_NAMES = {
            "Próxima cobrança", "Maior valor", "Nome"};

    public static List<Sub> filterSort(List<Sub> subs, String query,
                                       int statusFilter, int sort) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Sub> out = new ArrayList<>();
        for (Sub s : subs) {
            if (statusFilter >= 0 && s.status != statusFilter) continue;
            if (!q.isEmpty()
                    && !s.name.toLowerCase(Locale.ROOT).contains(q)
                    && !s.category.toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(s);
        }
        Comparator<Sub> cmp;
        if (sort == SORT_PRICE) {
            cmp = (a, b) -> Double.compare(b.monthlyCents(), a.monthlyCents());
        } else if (sort == SORT_NAME) {
            cmp = (a, b) -> a.name.compareToIgnoreCase(b.name);
        } else {
            cmp = (a, b) -> {
                int c = Long.compare(a.nextChargeDay, b.nextChargeDay);
                return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
            };
        }
        Collections.sort(out, cmp);
        return out;
    }

    // ------------------------------------------------------------ formatacao

    /** 123456 -> "R$ 1.234,56" */
    public static String money(long cents) {
        boolean neg = cents < 0;
        long abs = Math.abs(cents);
        long reais = abs / 100;
        long cent = abs % 100;
        String r = Long.toString(reais);
        char group = I18n.isEnglish() ? ',' : '.';
        char decimal = I18n.isEnglish() ? '.' : ',';
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < r.length(); i++) {
            if (i > 0 && (r.length() - i) % 3 == 0) sb.append(group);
            sb.append(r.charAt(i));
        }
        return (neg ? "-" : "") + "R$ " + sb + decimal
                + (cent < 10 ? "0" : "") + cent;
    }

    public static String moneyRounded(double cents) {
        return money(Math.round(cents));
    }

    /**
     * Le um valor digitado: "29,90", "29.90", "1.234,56", "R$ 15" -> centavos.
     * Retorna -1 se invalido.
     */
    public static long parseMoney(String input) {
        if (input == null) return -1;
        String s = input.trim().replace("R$", "").replace(" ", "");
        if (s.isEmpty()) return -1;
        try {
            if (s.contains(",") && s.contains(".")) {
                s = s.replace(".", "").replace(',', '.');
            } else if (s.contains(",")) {
                s = s.replace(',', '.');
            }
            double v = Double.parseDouble(s);
            if (v < 0 || Double.isNaN(v) || Double.isInfinite(v)) return -1;
            return Math.round(v * 100);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** "12 de mar de 2027" */
    public static String dateLabel(long day) {
        int[] p = ymd(day);
        if (I18n.isEnglish())
            return I18n.monthShort(p[1]) + " " + p[2] + ", " + p[0];
        return p[2] + " de " + I18n.monthShort(p[1]) + " de " + p[0];
    }

    /** Texto de vencimento: "hoje", "amanha", "em 5 dias", "vencida ha 2 dias". */
    public static String dueLabel(long daysUntil) {
        if (I18n.isEnglish()) {
            if (daysUntil == 0) return "due today";
            if (daysUntil == 1) return "due tomorrow";
            if (daysUntil > 1) return "in " + daysUntil + " days";
            if (daysUntil == -1) return "overdue by 1 day";
            return "overdue by " + (-daysUntil) + " days";
        }
        if (daysUntil == 0) return "vence hoje";
        if (daysUntil == 1) return "vence amanhã";
        if (daysUntil > 1) return "em " + daysUntil + " dias";
        if (daysUntil == -1) return "vencida há 1 dia";
        return "vencida há " + (-daysUntil) + " dias";
    }

    /** dueLabel sem o verbo, para "Cobrança hoje" / "Charge due today". */
    public static String dueWhen(long daysUntil) {
        String label = dueLabel(daysUntil);
        if (daysUntil < 0) return label;
        return label.replace("vence ", "").replace("due ", "");
    }

    /**
     * Textos do widget da tela inicial: {titulo, detalhe, rodape}.
     * Mostra a proxima cobranca ativa e o total por mes.
     */
    /** Titulo e detalhe de uma cobranca no widget. */
    public static String[] widgetRow(Sub sub, long today) {
        long d = sub.daysUntil(today);
        return new String[]{
                sub.name + " · " + money(sub.shareOf(
                        sub.priceOn(sub.nextChargeDay))),
                (sub.trial ? I18n.t("Teste acaba ", "Trial ends ")
                        : I18n.t("Cobrança ", "Charge "))
                        + dueWhen(d) + " · " + dateLabel(sub.nextChargeDay)};
    }

    public static String[] widgetLines(List<Sub> subs, long today) {
        Sub next = nextDue(subs, today);
        if (next == null) {
            return new String[]{I18n.t("Nenhuma assinatura ativa",
                    "No active subscriptions"),
                    I18n.t("Toque para cadastrar a primeira",
                    "Tap to add your first one"), "Kadra"};
        }
        long d = next.daysUntil(today);
        String title = next.name + " · " + money(next.shareOf(
                next.priceOn(next.nextChargeDay)));
        String detail = (next.trial ? I18n.t("Teste acaba ", "Trial ends ")
                : I18n.t("Cobrança ", "Charge "))
                + dueWhen(d) + " · " + dateLabel(next.nextChargeDay);
        String footer = I18n.t("Total por mês: ", "Total per month: ")
                + moneyRounded(totalMonthlyCents(subs, ACTIVE));
        return new String[]{title, detail, footer};
    }

    /** Data curta sem ano: "24 de dez" / "Dec 24". */
    public static String dateShort(long day) {
        int[] p = ymd(day);
        if (I18n.isEnglish())
            return I18n.monthShort(p[1]) + " " + p[2];
        return p[2] + " " + I18n.monthShort(p[1]);
    }

    /**
     * Textos do widget compacto (2x2): {nome, valor, detalhe, rodape}.
     * Curtos de proposito: nome sozinho numa linha, valor em linha
     * propria, data sem ano e total sem truncar.
     */
    public static String[] widgetCompactLines(List<Sub> subs, long today) {
        Sub next = nextDue(subs, today);
        if (next == null) {
            return new String[]{
                    I18n.t("Sem assinaturas", "Nothing yet"), "",
                    I18n.t("Toque para cadastrar", "Tap to add one"),
                    "Kadra"};
        }
        long d = next.daysUntil(today);
        String detail;
        if (d < 0) {
            detail = capitalize(dueWhen(d));
        } else if (next.trial) {
            detail = I18n.t("Teste: ", "Trial: ")
                    + dueWhen(d) + " · " + dateShort(next.nextChargeDay);
        } else {
            detail = capitalize(dueWhen(d))
                    + " · " + dateShort(next.nextChargeDay);
        }
        String footer = "Total "
                + moneyRounded(totalMonthlyCents(subs, ACTIVE))
                + I18n.t("/mês", "/mo");
        return new String[]{next.name,
                money(next.shareOf(next.priceOn(next.nextChargeDay))),
                detail, footer};
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------ JSON (backup)

    public static String toJson(List<Sub> subs) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"app\":\"kadra\",\"version\":1,\"subs\":[");
        for (int i = 0; i < subs.size(); i++) {
            Sub s = subs.get(i);
            if (i > 0) sb.append(',');
            sb.append('{');
            num(sb, "id", s.id, true);
            str(sb, "name", s.name);
            num(sb, "priceCents", s.priceCents, false);
            num(sb, "cycle", s.cycle, false);
            num(sb, "nextChargeDay", s.nextChargeDay, false);
            num(sb, "anchorDay", s.anchorDay, false);
            str(sb, "category", s.category);
            str(sb, "payment", s.payment);
            num(sb, "status", s.status, false);
            num(sb, "reminderDays", s.reminderDays, false);
            sb.append(",\"trial\":").append(s.trial);
            str(sb, "notes", s.notes);
            num(sb, "colorIndex", s.colorIndex, false);
            num(sb, "iconKind", s.iconKind, false);
            num(sb, "iconPreset", s.iconPreset, false);
            str(sb, "iconPhoto", s.iconPhoto);
            num(sb, "paymentsCount", s.paymentsCount, false);
            num(sb, "totalPaidCents", s.totalPaidCents, false);
            num(sb, "lastPaidDay", s.lastPaidDay, false);
            str(sb, "paymentsHistory", s.paymentsHistory);
            num(sb, "paymentsBaselineLastDay",
                    s.paymentsBaselineLastDay, false);
            sb.append(",\"undoMarkPaidAvailable\":")
                    .append(s.undoMarkPaidAvailable);
            num(sb, "undoMarkPaidNextChargeDay",
                    s.undoMarkPaidNextChargeDay, false);
            sb.append(",\"undoMarkPaidTrial\":")
                    .append(s.undoMarkPaidTrial);
            num(sb, "undoMarkPaidPaymentDay",
                    s.undoMarkPaidPaymentDay, false);
            num(sb, "undoMarkPaidPaymentCents",
                    s.undoMarkPaidPaymentCents, false);
            num(sb, "scheduledPriceCents", s.scheduledPriceCents, false);
            num(sb, "scheduledPriceDay", s.scheduledPriceDay, false);
            num(sb, "pausedUntilDay", s.pausedUntilDay, false);
            num(sb, "splitPeople", s.splitPeople, false);
            sb.append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    private static void num(StringBuilder sb, String key, long v, boolean first) {
        if (!first) sb.append(',');
        sb.append('"').append(key).append("\":").append(v);
    }

    private static void str(StringBuilder sb, String key, String v) {
        sb.append(",\"").append(key).append("\":\"").append(escape(v)).append('"');
    }

    private static String escape(String v) {
        if (v == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Le o JSON gerado por toJson. Retorna null se o formato nao bater. */
    public static List<Sub> fromJson(String json) {
        if (json == null) return null;
        try {
            Parser p = new Parser(json);
            List<Sub> out = new ArrayList<>();
            p.expect('{');
            while (true) {
                String key = p.string();
                p.expect(':');
                if (key.equals("subs")) {
                    p.expect('[');
                    if (!p.tryConsume(']')) {
                        while (true) {
                            out.add(readSub(p));
                            if (p.tryConsume(']')) break;
                            p.expect(',');
                        }
                    }
                } else {
                    p.skipValue();
                }
                if (p.tryConsume('}')) break;
                p.expect(',');
            }
            return out;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Sub readSub(Parser p) {
        Sub s = new Sub();
        p.expect('{');
        if (p.tryConsume('}')) return s;
        while (true) {
            String key = p.string();
            p.expect(':');
            switch (key) {
                case "id": s.id = p.number(); break;
                case "name": s.name = p.string(); break;
                case "priceCents": s.priceCents = p.number(); break;
                case "cycle": s.cycle = (int) p.number(); break;
                case "nextChargeDay": s.nextChargeDay = p.number(); break;
                case "anchorDay": s.anchorDay = (int) p.number(); break;
                case "category": s.category = p.string(); break;
                case "payment": s.payment = p.string(); break;
                case "status": s.status = (int) p.number(); break;
                case "reminderDays": s.reminderDays = (int) p.number(); break;
                case "trial": s.trial = p.bool(); break;
                case "notes": s.notes = p.string(); break;
                case "colorIndex": s.colorIndex = (int) p.number(); break;
                case "iconKind": s.iconKind = (int) p.number(); break;
                case "iconPreset": s.iconPreset = (int) p.number(); break;
                case "iconPhoto": s.iconPhoto = p.string(); break;
                case "paymentsCount": s.paymentsCount = (int) p.number(); break;
                case "totalPaidCents": s.totalPaidCents = p.number(); break;
                case "lastPaidDay": s.lastPaidDay = p.number(); break;
                case "paymentsHistory": s.paymentsHistory = p.string(); break;
                case "paymentsBaselineLastDay":
                    s.paymentsBaselineLastDay = p.number(); break;
                case "undoMarkPaidAvailable":
                    s.undoMarkPaidAvailable = p.bool(); break;
                case "undoMarkPaidNextChargeDay":
                    s.undoMarkPaidNextChargeDay = p.number(); break;
                case "undoMarkPaidTrial":
                    s.undoMarkPaidTrial = p.bool(); break;
                case "undoMarkPaidPaymentDay":
                    s.undoMarkPaidPaymentDay = p.number(); break;
                case "undoMarkPaidPaymentCents":
                    s.undoMarkPaidPaymentCents = p.number(); break;
                case "scheduledPriceCents":
                    s.scheduledPriceCents = p.number(); break;
                case "scheduledPriceDay":
                    s.scheduledPriceDay = p.number(); break;
                case "pausedUntilDay":
                    s.pausedUntilDay = p.number(); break;
                case "splitPeople":
                    s.splitPeople = (int) p.number(); break;
                default: p.skipValue(); break;
            }
            if (p.tryConsume('}')) break;
            p.expect(',');
        }
        // saneia valores fora do intervalo
        if (s.cycle < 0 || s.cycle > YEARLY) s.cycle = MONTHLY;
        if (s.status < 0 || s.status > CANCELLED) s.status = ACTIVE;
        if (s.anchorDay < 1 || s.anchorDay > 31) s.anchorDay = ymd(s.nextChargeDay)[2];
        if (s.reminderDays < 0) s.reminderDays = 0;
        if (s.paymentsHistory == null) s.paymentsHistory = "";
        if (s.paymentsCount < 0) s.paymentsCount = 0;
        if (s.totalPaidCents < 0) s.totalPaidCents = 0;
        if (s.undoMarkPaidPaymentCents < 0) s.clearUndoMarkPaid();
        if (s.scheduledPriceCents < 0 || s.scheduledPriceDay < 0) {
            s.scheduledPriceCents = -1;
            s.scheduledPriceDay = -1;
        }
        if (s.splitPeople < 1) s.splitPeople = 1;
        if (s.splitPeople > 100) s.splitPeople = 100;
        if (s.status != PAUSED) s.pausedUntilDay = -1;
        s.normalizePaymentBaseline();
        if (s.name == null) s.name = "";
        if (s.category == null) s.category = "Outros";
        if (s.payment == null) s.payment = "Outro";
        if (s.notes == null) s.notes = "";
        return s;
    }

    /** Parser minimo para o formato acima (objetos planos). */
    private static class Parser {
        private final String s;
        private int i;

        Parser(String s) { this.s = s; }

        private void ws() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }

        void expect(char c) {
            ws();
            if (i >= s.length() || s.charAt(i) != c)
                throw new IllegalArgumentException("esperava " + c + " em " + i);
            i++;
        }

        boolean tryConsume(char c) {
            ws();
            if (i < s.length() && s.charAt(i) == c) { i++; return true; }
            return false;
        }

        String string() {
            ws();
            if (i >= s.length() || s.charAt(i) != '"')
                throw new IllegalArgumentException("esperava texto em " + i);
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') return sb.toString();
                if (c == '\\' && i < s.length()) {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4;
                            break;
                        default: sb.append(e); break;
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("texto sem fechar");
        }

        long number() {
            ws();
            int start = i;
            if (i < s.length() && s.charAt(i) == '-') i++;
            while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
            if (start == i) throw new IllegalArgumentException("esperava numero em " + i);
            return Long.parseLong(s.substring(start, i));
        }

        boolean bool() {
            ws();
            if (s.startsWith("true", i)) { i += 4; return true; }
            if (s.startsWith("false", i)) { i += 5; return false; }
            throw new IllegalArgumentException("esperava true/false em " + i);
        }

        void skipValue() {
            ws();
            if (i >= s.length()) throw new IllegalArgumentException("fim inesperado");
            char c = s.charAt(i);
            if (c == '"') { string(); return; }
            if (c == '{' || c == '[') {
                char close = c == '{' ? '}' : ']';
                i++;
                if (tryConsume(close)) return;
                while (true) {
                    if (c == '{') { string(); expect(':'); }
                    skipValue();
                    if (tryConsume(close)) return;
                    expect(',');
                }
            }
            while (i < s.length() && ",}] \t\n\r".indexOf(s.charAt(i)) < 0) i++;
        }
    }
}
