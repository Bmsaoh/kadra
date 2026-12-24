package com.bmsao.renova;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deteccao automatica de assinaturas, sem internet:
 * 1) extrato bancario OFX/CSV -> transacoes -> padrao recorrente;
 * 2) texto de notificacao do banco -> cobranca (valor + estabelecimento).
 * Logica pura (sem Android) para ser testavel na JVM.
 */
public class Detect {

    public static class Txn {
        public long day;          // epoch day
        public long cents;        // positivo = saida (cobranca)
        public String description = "";
    }

    public static class Suggestion {
        public String name;
        public long priceCents;
        public int cycle;
        public long nextChargeDay;
        public int occurrences;
        public String category = "Outros";
    }

    public static class Charge {
        public String merchant;
        public long cents;
    }

    // ------------------------------------------------------------ normalizacao

    public static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase();
        n = n.replaceAll("[^A-Z0-9 ]", " ");
        // ids de transacao mudam a cada cobranca (ex.: "IFOOD 88273645"):
        // sem remover, o agrupamento do extrato nunca junta as repeticoes
        n = n.replaceAll("\\b\\w*\\d{4,}\\w*\\b", " ");
        n = n.replaceAll("\\b(COM|BR|SA|LTDA|ME|EIRELI|PAGAMENTO|PAG|PIX|"
                + "DEBITO|CREDITO|CARTAO|COMPRA|APROVADA|APROVADO|"
                + "ASSINATURA|RECORRENTE|AUTOMATICO|AUTOMATICA|"
                + "PAYMENT|PURCHASE|APPROVED|SUBSCRIPTION|RECURRING|"
                + "AUTOMATIC|CHARGE|DEBIT|CREDIT|CARD|WWW|HTTP|HTTPS)\\b", " ");
        return n.replaceAll("\\s+", " ").trim();
    }

    /** Servicos conhecidos: chave na descricao -> nome amigavel. */
    private static final String[][] KNOWN = {
                {"NETFLIX", "Netflix"}, {"SPOTIFY", "Spotify"},
                {"CRUNCHYROLL", "Crunchyroll"}, {"YOUTUBE", "YouTube Premium"},
                {"GOOGLE", "Google"}, {"AMAZON", "Amazon Prime"},
                {"PRIME VIDEO", "Prime Video"}, {"DISNEY", "Disney+"},
                {"HBO", "Max"}, {"MAX", "Max"}, {"APPLE", "Apple"},
                {"MICROSOFT", "Microsoft"}, {"XBOX", "Game Pass"},
                {"PLAYSTATION", "PlayStation Plus"}, {"STEAM", "Steam"},
                {"IFOOD", "iFood"}, {"UBER", "Uber"}, {"GLOBOPLAY", "Globoplay"},
                {"PARAMOUNT", "Paramount+"}, {"DEEZER", "Deezer"},
                {"TWITCH", "Twitch"}, {"DISCORD", "Discord Nitro"},
                {"CHATGPT", "ChatGPT"}, {"OPENAI", "ChatGPT"},
                {"NUUVEM", "Nuuvem"}, {"EPIC", "Epic Games"}};

    /** Nome amigavel a partir da descricao do extrato. */
    public static String prettyName(String description) {
        String n = normalize(description);
        for (String[] k : KNOWN)
            if (containsWord(n, k[0])) return k[1];
        if (n.isEmpty()) return I18n.t("Assinatura", "Subscription");
        String[] words = n.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(words.length, 3); i++) {
            if (i > 0) sb.append(' ');
            String w = words[i];
            sb.append(w.charAt(0)).append(w.substring(1).toLowerCase());
        }
        return sb.toString();
    }

    /** "MAX" casa em "MAX" mas nao em "MAXIMA". */
    private static boolean containsWord(String normalized, String key) {
        return (" " + normalized + " ").contains(" " + key + " ");
    }

    public static String guessCategory(String name) {
        String n = normalize(name);
        if (n.matches(".*(NETFLIX|CRUNCHYROLL|YOUTUBE|DISNEY|HBO|MAX|"
                + "GLOBOPLAY|PARAMOUNT|PRIME).*")) return "Streaming";
        if (n.matches(".*(SPOTIFY|DEEZER|APPLE MUSIC|YOUTUBE MUSIC).*"))
            return "Música";
        if (n.matches(".*(XBOX|GAME PASS|PLAYSTATION|STEAM|EPIC|NUUVEM|"
                + "NINTENDO).*")) return "Jogos";
        if (n.matches(".*(GOOGLE ONE|ICLOUD|DROPBOX|MICROSOFT|CHATGPT|"
                + "OPENAI).*")) return "Nuvem e apps";
        if (n.matches(".*(IFOOD|UBER).*")) return "Outros";
        return "Outros";
    }

    // ------------------------------------------------------------ extrato OFX

    private static final Pattern OFX_TXN =
            Pattern.compile("(?is)<STMTTRN>(.*?)</STMTTRN>");
    private static final Pattern OFX_DATE =
            Pattern.compile("(?is)<DTPOSTED>\\s*(\\d{8})");
    private static final Pattern OFX_AMOUNT =
            Pattern.compile("(?is)<TRNAMT>\\s*(-?[\\d.,]+)");
    private static final Pattern OFX_NAME =
            Pattern.compile("(?is)<(?:NAME|MEMO)>\\s*([^<\\r\\n]+)");

    public static List<Txn> parseOfx(String content) {
        List<Txn> out = new ArrayList<>();
        if (content == null) return out;
        Matcher m = OFX_TXN.matcher(content);
        while (m.find()) {
            String block = m.group(1);
            Matcher d = OFX_DATE.matcher(block);
            Matcher a = OFX_AMOUNT.matcher(block);
            Matcher n = OFX_NAME.matcher(block);
            if (!d.find() || !a.find()) continue;
            String ds = d.group(1);
            Txn t = new Txn();
            t.day = Sub.epochDay(Integer.parseInt(ds.substring(0, 4)),
                    Integer.parseInt(ds.substring(4, 6)),
                    Integer.parseInt(ds.substring(6, 8)));
            long cents = parseAmountCents(a.group(1));
            if (cents >= 0) continue;          // so saidas
            t.cents = -cents;
            t.description = n.find() ? n.group(1).trim() : "";
            if (!t.description.isEmpty()) out.add(t);
        }
        return out;
    }

    // ------------------------------------------------------------ extrato CSV

    /**
     * CSV generico de banco brasileiro: detecta separador (, ou ;),
     * colunas de data/descricao/valor pelo cabecalho ou pelo conteudo.
     * Aceita datas dd/mm/aaaa, aaaa-mm-dd e valores -39,90 / -39.90.
     */
    public static List<Txn> parseCsv(String content) {
        List<Txn> out = new ArrayList<>();
        if (content == null) return out;
        String[] lines = content.split("\\r?\\n");
        char sep = ';';
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            sep = line.contains(";") ? ';' : ',';
            break;
        }
        int dateCol = -1, descCol = -1, amountCol = -1;
        boolean headerChecked = false;
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            List<String> cells = splitCsv(line, sep);
            if (!headerChecked) {
                headerChecked = true;
                String joined = normalize(line);
                if (joined.contains("DATA") || joined.contains("VALOR")
                        || joined.contains("DESCRI")
                        || joined.contains("DATE")
                        || joined.contains("AMOUNT")
                        || joined.contains("DESCRIPTION")) {
                    for (int i = 0; i < cells.size(); i++) {
                        String c = normalize(cells.get(i));
                        if (c.contains("DATA") || c.contains("DATE"))
                            dateCol = i;
                        else if (c.contains("VALOR") || c.contains("AMOUNT"))
                            amountCol = i;
                        else if (c.contains("DESCRI") || c.contains("HISTORICO")
                                || c.contains("TITULO") || c.contains("NOME")
                                || c.contains("DESCRIPTION")
                                || c.contains("NAME")
                                || c.contains("MERCHANT"))
                            descCol = i;
                    }
                    continue;
                }
            }
            Txn t = new Txn();
            boolean gotDate = false, gotAmount = false;
            StringBuilder desc = new StringBuilder();
            for (int i = 0; i < cells.size(); i++) {
                String cell = cells.get(i).trim();
                if (i == dateCol || (dateCol < 0 && !gotDate)) {
                    long day = parseDateCell(cell);
                    if (day != Long.MIN_VALUE) {
                        t.day = day;
                        gotDate = true;
                        continue;
                    }
                }
                if (i == amountCol || (amountCol < 0 && !gotAmount)) {
                    long cents = parseAmountCents(cell);
                    if (cents != Long.MIN_VALUE && looksLikeAmount(cell)) {
                        t.cents = cents;
                        gotAmount = true;
                        continue;
                    }
                }
                if (i == descCol || descCol < 0) {
                    if (desc.length() > 0) desc.append(' ');
                    desc.append(cell);
                }
            }
            if (!gotDate || !gotAmount) continue;
            if (t.cents >= 0) continue;        // so saidas
            t.cents = -t.cents;
            t.description = desc.toString().trim();
            if (!t.description.isEmpty()) out.add(t);
        }
        return out;
    }

    private static List<String> splitCsv(String line, char sep) {
        List<String> cells = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') quoted = !quoted;
            else if (c == sep && !quoted) {
                cells.add(cur.toString());
                cur.setLength(0);
            } else cur.append(c);
        }
        cells.add(cur.toString());
        return cells;
    }

    private static final Pattern DATE_BR =
            Pattern.compile("^(\\d{1,2})/(\\d{1,2})/(\\d{4})");
    private static final Pattern DATE_ISO =
            Pattern.compile("^(\\d{4})-(\\d{1,2})-(\\d{1,2})");

    public static long parseDateCell(String cell) {
        Matcher m = DATE_BR.matcher(cell.trim());
        if (m.find())
            return Sub.epochDay(Integer.parseInt(m.group(3)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
        m = DATE_ISO.matcher(cell.trim());
        if (m.find())
            return Sub.epochDay(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        return Long.MIN_VALUE;
    }

    private static boolean looksLikeAmount(String cell) {
        String c = cell.trim().replace("R$", "").trim();
        return c.matches("-?\\d{1,3}(\\.\\d{3})*,\\d{2}")
                || c.matches("-?\\d+,\\d{2}")
                || c.matches("-?\\d+\\.\\d{2}")
                || c.matches("-\\d+");
    }

    /** "-39,90" / "-39.90" / "1.234,56" -> centavos com sinal. */
    public static long parseAmountCents(String raw) {
        if (raw == null) return Long.MIN_VALUE;
        String c = raw.trim().replace("R$", "").replace(" ", "");
        if (c.isEmpty()) return Long.MIN_VALUE;
        boolean negative = c.startsWith("-") || c.startsWith("(");
        c = c.replace("-", "").replace("(", "").replace(")", "")
                .replace("+", "");
        try {
            long cents;
            if (c.contains(",")) {
                c = c.replace(".", "").replace(",", ".");
                cents = Math.round(Double.parseDouble(c) * 100);
            } else {
                cents = Math.round(Double.parseDouble(c) * 100);
            }
            return negative ? -cents : cents;
        } catch (NumberFormatException e) {
            return Long.MIN_VALUE;
        }
    }

    public static List<Txn> parseStatement(String content) {
        if (content == null) return new ArrayList<>();
        String upper = content.toUpperCase();
        if (upper.contains("<OFX") || upper.contains("<STMTTRN"))
            return parseOfx(content);
        return parseCsv(content);
    }

    // ------------------------------------------------------------ recorrencia

    /**
     * Agrupa por estabelecimento normalizado e sugere assinatura quando
     * ha pelo menos 2 cobrancas de valor parecido em intervalo regular
     * (semanal, mensal, trimestral, semestral ou anual).
     */
    public static List<Suggestion> findRecurring(List<Txn> txns, long today) {
        Map<String, List<Txn>> groups = new LinkedHashMap<>();
        for (Txn t : txns) {
            String key = normalize(t.description);
            if (key.length() < 3) continue;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(t);
        }
        List<Suggestion> out = new ArrayList<>();
        for (List<Txn> group : groups.values()) {
            if (group.size() < 2) continue;
            group.sort((a, b) -> Long.compare(a.day, b.day));
            // valores parecidos: maior dentro de 25% do menor (ou R$ 2)
            long min = Long.MAX_VALUE, max = 0;
            for (Txn t : group) {
                min = Math.min(min, t.cents);
                max = Math.max(max, t.cents);
            }
            if (max - min > Math.max(200, min / 4)) continue;
            // intervalos entre cobrancas consecutivas
            List<Long> gaps = new ArrayList<>();
            for (int i = 1; i < group.size(); i++) {
                long gap = group.get(i).day - group.get(i - 1).day;
                if (gap > 0) gaps.add(gap);
            }
            if (gaps.isEmpty()) continue;
            Collections.sort(gaps);
            long median = gaps.get(gaps.size() / 2);
            int cycle = cycleForGap(median);
            if (cycle < 0) continue;
            // regularidade: maioria dos intervalos perto da mediana
            int regular = 0;
            for (long g : gaps) if (Math.abs(g - median) <= tolerance(median))
                regular++;
            if (regular < gaps.size() * 0.6) continue;

            Txn last = group.get(group.size() - 1);
            Suggestion s = new Suggestion();
            s.name = prettyName(last.description);
            s.priceCents = last.cents;
            s.cycle = cycle;
            s.occurrences = group.size();
            s.category = guessCategory(s.name);
            int anchor = Sub.ymd(last.day)[2];
            long next = Sub.advance(last.day, cycle, anchor);
            while (next < today) next = Sub.advance(next, cycle, anchor);
            s.nextChargeDay = next;
            out.add(s);
        }
        out.sort((a, b) -> Long.compare(b.priceCents, a.priceCents));
        return out;
    }

    private static long tolerance(long median) {
        if (median <= 10) return 3;
        if (median <= 45) return 7;
        return 20;
    }

    public static int cycleForGap(long gapDays) {
        if (gapDays >= 5 && gapDays <= 10) return Sub.WEEKLY;
        if (gapDays >= 24 && gapDays <= 38) return Sub.MONTHLY;
        if (gapDays >= 75 && gapDays <= 105) return Sub.QUARTERLY;
        if (gapDays >= 160 && gapDays <= 200) return Sub.SEMIANNUAL;
        if (gapDays >= 330 && gapDays <= 400) return Sub.YEARLY;
        return -1;
    }

    /** Sugestao ja existe na lista? (nome parecido ou mesmo valor+nome) */
    public static boolean alreadyTracked(Suggestion s, List<Sub> subs) {
        String sn = normalize(s.name);
        for (Sub sub : subs) {
            String n = normalize(sub.name);
            if (n.equals(sn) || n.contains(sn) || sn.contains(n))
                return true;
        }
        return false;
    }

    // ------------------------------------------------------------ notificacao

    private static final Pattern MONEY_IN_TEXT = Pattern.compile(
            "R\\$\\s*(\\d{1,3}(?:\\.\\d{3})*,\\d{2}|\\d+,\\d{2}|\\d+\\.\\d{2})");
    private static final String[] CHARGE_WORDS = {
            "compra aprovada", "compra no credito", "compra no debito",
            "pagamento aprovado", "pagamento realizado", "cobranca",
            "assinatura", "debito automatico", "pix enviado",
            "pix automatico", "foi debitado", "debito realizado",
            "pagamento de", "foi cobrado", "renovacao", "renovada",
            "purchase approved", "payment approved", "payment made",
            "subscription", "auto debit", "automatic payment",
            "was charged", "charge of", "renewal", "renewed",
            "recurring payment", "debit card purchase"};
    private static final String[] IGNORE_WORDS = {
            "codigo", "verificacao", "token", "senha", "limite",
            "fatura fechou", "vencimento da fatura", "saldo",
            "recebeu", "deposito", "estorno", "reembolso", "cashback",
            // aviso de cobranca futura nao e cobranca feita
            "agendado", "agendada", "programado", "programada",
            "sera cobrado", "sera debitado", "vai ser debitado",
            "lembrete",
            "verification code", "security code", "one-time code",
            "password", "credit limit", "statement closed",
            "balance", "received", "deposit", "refund", "chargeback",
            "scheduled", "will be charged", "will be debited",
            "upcoming charge", "reminder"};

    /**
     * Extrai cobranca do texto de uma notificacao bancaria.
     * Retorna null se nao parecer cobranca (OTP, saldo, propaganda...).
     */
    public static Charge parseNotification(String title, String text) {
        String full = ((title == null ? "" : title) + " "
                + (text == null ? "" : text)).trim();
        String low = Normalizer.normalize(full, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
        for (String w : IGNORE_WORDS) if (low.contains(w)) return null;
        boolean looks = false;
        for (String w : CHARGE_WORDS) if (low.contains(w)) { looks = true; break; }
        if (!looks) return null;
        Matcher m = MONEY_IN_TEXT.matcher(full);
        if (!m.find()) return null;
        long cents = parseAmountCents(m.group(1));
        if (cents <= 0) return null;
        Charge c = new Charge();
        c.cents = cents;
        c.merchant = merchantFromText(full, low);
        return c;
    }

    private static String merchantFromText(String full, String low) {
        // servico conhecido citado em qualquer lugar do texto vence:
        // "sua assinatura do Crunchyroll foi renovada" -> Crunchyroll,
        // mesmo com "Google Play" no titulo
        String n = normalize(full);
        for (String[] k : KNOWN)
            if (!k[0].equals("GOOGLE") && !k[0].equals("APPLE")
                    && containsWord(n, k[0])) return k[1];
        // padroes comuns: "em NETFLIX", "para Spotify", "no estabelecimento X"
        String[] markers = {"estabelecimento ", "merchant ", " em ",
                " para ", " no ", " na ", " at ", " to ", ": "};
        for (String marker : markers) {
            int at = low.lastIndexOf(marker);
            if (at < 0) continue;
            String tail = full.substring(at + marker.length())
                    .replaceAll("(?i)r\\$.*$", "")
                    .replaceAll("[.\\n].*$", "").trim();
            if (tail.length() >= 3 && tail.length() <= 40
                    && !tail.matches(".*\\d{4,}.*"))
                return prettyName(tail);
        }
        return "";
    }

    /** Casa a cobranca detectada com uma assinatura ativa conhecida. */
    public static Sub matchCharge(Charge charge, List<Sub> subs) {
        if (charge == null) return null;
        String merchant = normalize(charge.merchant);
        Sub best = null;
        for (Sub s : subs) {
            if (s.status != Sub.ACTIVE) continue;
            String n = normalize(s.name);
            boolean nameMatch = !merchant.isEmpty()
                    && (merchant.contains(n) || n.contains(merchant));
            boolean priceMatch = Math.abs(s.priceCents - charge.cents)
                    <= Math.max(100, s.priceCents / 10);
            if (nameMatch && priceMatch) return s;
            if (nameMatch && best == null) best = s;
        }
        if (best != null) return best;
        // cobranca via intermediario ("Pix para Google Play" de uma
        // assinatura do Crunchyroll): se so uma assinatura ativa tem
        // esse valor, e ela -- o usuario confirma no card de revisao
        if (merchant.equals("GOOGLE") || merchant.equals("GOOGLE PLAY")
                || merchant.equals("APPLE") || merchant.isEmpty()) {
            Sub only = null;
            for (Sub s : subs) {
                if (s.status != Sub.ACTIVE) continue;
                if (Math.abs(s.priceCents - charge.cents)
                        <= Math.max(100, s.priceCents / 10)) {
                    if (only != null) return null;   // ambiguo
                    only = s;
                }
            }
            return only;
        }
        return null;
    }

    /** Pacotes de apps bancarios brasileiros conhecidos. */
    public static final String[] BANK_PACKAGES = {
            "com.nu.production",              // Nubank
            "br.com.intermedium",             // Inter
            "com.itau", "com.itau.iti",       // Itau
            "br.com.bradesco", "com.bradesco",// Bradesco
            "com.bb.android",                 // Banco do Brasil
            "com.santander.app",              // Santander
            "br.gov.caixa.tem", "br.com.gabba.Caixa", // Caixa
            "com.mercadopago.wallet",         // Mercado Pago
            "com.picpay",                     // PicPay
            "br.com.c6bank.app",              // C6
            "com.neon", "br.com.neon",        // Neon
            "com.original.bank",              // Original
            "br.com.sicoobnet",               // Sicoob
            "br.com.sicredi.app",             // Sicredi
            "com.btgpactual.btgmais",         // BTG
            "br.com.xp.carteira",             // XP
            "com.willbank",                   // Will Bank
            "br.com.pan.android",             // Pan
            "com.google.android.apps.walletnfcrel", // Google Wallet
            "com.android.vending",            // Google Play (assinaturas)
    };

    public static boolean isBankPackage(String pkg) {
        if (pkg == null) return false;
        for (String b : BANK_PACKAGES) if (b.equals(pkg)) return true;
        return false;
    }
}
