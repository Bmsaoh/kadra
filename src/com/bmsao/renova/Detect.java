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
        // ruido de descritor de fatura: sufixo de dominio/pais, forma
        // societaria, intermediario de pagamento ("PAG*SERVICO",
        // "PAYPAL *SERVICO", "EBANX*SERVICO", "SERVICO.COM.BR") e
        // palavras genericas de cobranca PT/EN. Intermediario sozinho
        // vira vazio/generico: nao da para saber qual servico foi pago.
        n = n.replaceAll("\\b(COM|BR|BRA|BRASIL|BRAZIL|US|USA|UK|EU|PT|ES|"
                + "MX|AR|CL|CO|PE|UY|CA|AU|NZ|DE|FR|NL|JP|KR|SA|LTDA|ME|"
                + "EIRELI|INC|LLC|LTD|BV|NV|GMBH|SAS|SRL|PTY|CORP|COMPANY|"
                + "AB|PLC|LLP|SARL|PAGAMENTO|PAGAMENTOS|PAG|PIX|BOLETO|"
                + "FATURA|PARCELA|PARC|MENSALIDADE|ANUIDADE|MENSAL|ANUAL|"
                + "DEBITO|CREDITO|CARTAO|COMPRA|APROVADA|APROVADO|"
                + "ASSINATURA|ASSINATURAS|RECORRENTE|AUTOMATICO|AUTOMATICA|"
                + "SERVICO|SERVICOS|SERVICE|SERVICES|"
                + "INTERNET|TECNOLOGIA|TECHNOLOGY|PLATAFORMA|PLATFORM|"
                + "BILL|BILLING|CHARGES|MEMBERSHIP|MONTHLY|ANNUAL|YEARLY|"
                + "INVOICE|RECEIPT|RECIBO|STORE|PAYPAL|EBANX|DLOCAL|DLO|"
                + "PAGSEGURO|PAGBANK|MERCADOPAGO|PICPAY|STRIPE|ADYEN|"
                + "WORLDPAY|RAPYD|BOACOMPRA|FASTSPRING|PADDLE|CHECKOUT|"
                + "PAGARME|VINDI|IUGU|ASAAS|GETNET|SAFRAPAY|CIELO|NUPAY|"
                + "PAYMENT|PAYMENTS|PURCHASE|APPROVED|SUBSCRIPTION|"
                + "SUBSCRIPTIONS|RECURRING|AUTOMATIC|CHARGE|DEBIT|CREDIT|"
                + "CARD|WWW|HTTP|HTTPS)\\b", " ");
        return n.replaceAll("\\s+", " ").trim();
    }

    /**
     * Servicos publicos conhecidos: chave na descricao normalizada ->
     * nome amigavel + categoria canonica (as de Sub.CATEGORIES).
     * A ordem importa: compostos especificos vem antes do nome generico
     * ("YOUTUBE MUSIC" antes de "YOUTUBE", "AMAZON PRIME" antes de
     * "AMAZON"), para a cobranca nao virar o servico errado.
     * Flags: "E" = chave ambigua (palavra comum/nome curto), so casa se
     * for o descritor inteiro ("MAX", "MAX.COM" -> Max; "MAXIMA" e
     * "LOJA MAX" nao); "P" = plataforma/intermediario, nao vence a
     * varredura do texto da notificacao (o servico citado vence).
     * Sem correspondencia segura, o nome continua generico.
     */
    private static final String[][] KNOWN = {
            // ---- compostos especificos
            {"YOUTUBE MUSIC", "YouTube Music", "Música", ""},
            {"YOUTUBE PREMIUM", "YouTube Premium", "Streaming", ""},
            {"YOUTUBEPREMIUM", "YouTube Premium", "Streaming", ""},
            {"YOUTUBEMUSIC", "YouTube Music", "Música", ""},
            {"APPLE MUSIC", "Apple Music", "Música", ""},
            {"APPLEMUSIC", "Apple Music", "Música", ""},
            {"APPLE TV", "Apple TV+", "Streaming", ""},
            {"APPLETVPLUS", "Apple TV+", "Streaming", ""},
            {"APPLE FITNESS", "Apple Fitness+", "Saúde", ""},
            {"AMAZON MUSIC", "Amazon Music", "Música", ""},
            {"AMAZON PRIME", "Amazon Prime", "Streaming", ""},
            {"AMAZONPRIME", "Amazon Prime", "Streaming", ""},
            {"AMZN PRIME", "Amazon Prime", "Streaming", ""},
            {"PRIME VIDEO", "Prime Video", "Streaming", ""},
            {"PRIMEVIDEO", "Prime Video", "Streaming", ""},
            {"KINDLE UNLIMITED", "Kindle Unlimited", "Educação", ""},
            {"KINDLEUNLIMITED", "Kindle Unlimited", "Educação", ""},
            {"AMAZON WEB", "Amazon Web Services", "Nuvem e apps", ""},
            {"GOOGLE ONE", "Google One", "Nuvem e apps", ""},
            {"GOOGLEONE", "Google One", "Nuvem e apps", ""},
            {"GOOGLE WORKSPACE", "Google Workspace", "Produtividade", ""},
            {"GOOGLEWORKSPACE", "Google Workspace", "Produtividade", ""},
            {"GOOGLE AI", "Google AI", "Nuvem e apps", ""},
            {"GEMINI ADVANCED", "Gemini Advanced", "Nuvem e apps", ""},
            {"MICROSOFT 365", "Microsoft 365", "Produtividade", ""},
            {"MICROSOFT365", "Microsoft 365", "Produtividade", ""},
            {"OFFICE 365", "Microsoft 365", "Produtividade", ""},
            {"OFFICE365", "Microsoft 365", "Produtividade", ""},
            {"MICROSOFT AZURE", "Microsoft Azure", "Nuvem e apps", ""},
            {"ADOBE CREATIVE CLOUD", "Adobe Creative Cloud", "Produtividade", ""},
            {"XBOX GAME PASS", "Game Pass", "Jogos", ""},
            {"GAME PASS", "Game Pass", "Jogos", ""},
            {"GAMEPASS", "Game Pass", "Jogos", ""},
            {"PLAYSTATION PLUS", "PlayStation Plus", "Jogos", ""},
            {"PLAYSTATIONPLUS", "PlayStation Plus", "Jogos", ""},
            {"PS PLUS", "PlayStation Plus", "Jogos", ""},
            {"NINTENDO SWITCH ONLINE", "Nintendo Switch Online", "Jogos", ""},
            {"EA PLAY", "EA Play", "Jogos", ""},
            {"EAPLAY", "EA Play", "Jogos", ""},
            {"UBISOFT PLUS", "Ubisoft+", "Jogos", ""},
            {"UBISOFTPLUS", "Ubisoft+", "Jogos", ""},
            {"GEFORCE NOW", "GeForce NOW", "Jogos", ""},
            {"GEFORCENOW", "GeForce NOW", "Jogos", ""},
            {"RIOT GAMES", "Riot Games", "Jogos", ""},
            {"BATTLE NET", "Battle.net", "Jogos", ""},
            {"LEVEL UP GAMES", "Level Up Games", "Jogos", ""},
            {"HUMBLE BUNDLE", "Humble Bundle", "Jogos", ""},
            {"ITCH IO", "itch.io", "Jogos", ""},
            {"EPIC GAMES", "Epic Games", "Jogos", ""},
            {"HBO MAX", "Max", "Streaming", ""},
            {"HBOMAX", "Max", "Streaming", ""},
            {"DISNEY PLUS", "Disney+", "Streaming", ""},
            {"DISNEYPLUS", "Disney+", "Streaming", ""},
            {"PARAMOUNT PLUS", "Paramount+", "Streaming", ""},
            {"PARAMOUNTPLUS", "Paramount+", "Streaming", ""},
            {"STAR PLUS", "Star+", "Streaming", ""},
            {"DISCOVERY PLUS", "Discovery+", "Streaming", ""},
            {"LIONSGATE PLUS", "Lionsgate+", "Streaming", ""},
            {"MGM PLUS", "MGM+", "Streaming", ""},
            {"AMC PLUS", "AMC+", "Streaming", ""},
            {"CLARO TV", "Claro TV+", "Streaming", ""},
            {"CLARO MUSICA", "Claro Música", "Música", ""},
            {"VIVO PLAY", "Vivo Play", "Streaming", ""},
            {"VIVO FIBRA", "Vivo Fibra", "Outros", ""},
            {"OI FIBRA", "Oi Fibra", "Outros", ""},
            {"TIM ULTRAFIBRA", "TIM Ultrafibra", "Outros", ""},
            {"SKY PLUS", "Sky+", "Streaming", ""},
            {"SKY TV", "Sky", "Streaming", ""},
            {"RAKUTEN VIKI", "Rakuten Viki", "Streaming", ""},
            {"CURIOSITY STREAM", "Curiosity Stream", "Streaming", ""},
            {"NBA LEAGUE PASS", "NBA League Pass", "Streaming", ""},
            {"UFC FIGHT PASS", "UFC Fight Pass", "Streaming", ""},
            {"SIRIUS XM", "SiriusXM", "Música", ""},
            {"INSIGHT TIMER", "Insight Timer", "Saúde", ""},
            {"SMART FIT", "Smart Fit", "Saúde", ""},
            {"LINKEDIN LEARNING", "LinkedIn Learning", "Produtividade", ""},
            {"DIGITAL OCEAN", "DigitalOcean", "Nuvem e apps", ""},
            {"PROTON VPN", "Proton VPN", "Nuvem e apps", ""},
            {"PROTON MAIL", "Proton Mail", "Nuvem e apps", ""},
            {"PROTON DRIVE", "Proton Drive", "Nuvem e apps", ""},
            {"ELEVEN LABS", "ElevenLabs", "Nuvem e apps", ""},
            {"CLAUDE AI", "Claude", "Nuvem e apps", ""},
            {"CHARACTER AI", "Character.AI", "Nuvem e apps", ""},
            {"UBER EATS", "Uber Eats", "Outros", ""},
            {"UBEREATS", "Uber Eats", "Outros", ""},
            {"MERCADO LIVRE", "Mercado Livre", "Outros", ""},
            {"MERCADOLIVRE", "Mercado Livre", "Outros", ""},
            {"MAGAZINE LUIZA", "Magazine Luiza", "Outros", ""},
            // ---- streaming (nome distintivo)
            {"NETFLIX", "Netflix", "Streaming", ""},
            {"NETFLIXCOM", "Netflix", "Streaming", ""},
            {"CRUNCHYROLL", "Crunchyroll", "Streaming", ""},
            {"YOUTUBE", "YouTube Premium", "Streaming", ""},
            {"DISNEY", "Disney+", "Streaming", ""},
            {"HBO", "Max", "Streaming", ""},
            {"GLOBOPLAY", "Globoplay", "Streaming", ""},
            {"PARAMOUNT", "Paramount+", "Streaming", ""},
            {"TWITCH", "Twitch", "Streaming", ""},
            {"HULU", "Hulu", "Streaming", ""},
            {"PEACOCK", "Peacock", "Streaming", ""},
            {"MUBI", "MUBI", "Streaming", ""},
            {"LOOKE", "Looke", "Streaming", ""},
            {"TELECINE", "Telecine", "Streaming", ""},
            {"PLAYPLUS", "PlayPlus", "Streaming", ""},
            {"BANDPLAY", "BandPlay", "Streaming", ""},
            {"DIRECTV", "DirecTV", "Streaming", ""},
            {"DGO", "DGO", "Streaming", "E"},
            {"ZAPPING", "Zapping", "Streaming", ""},
            {"OLDFLIX", "Oldflix", "Streaming", ""},
            {"HIDIVE", "HIDIVE", "Streaming", ""},
            {"FUNIMATION", "Funimation", "Streaming", ""},
            {"DAZN", "DAZN", "Streaming", ""},
            {"ESPN", "ESPN", "Streaming", ""},
            {"STARZ", "Starz", "Streaming", ""},
            {"BRITBOX", "BritBox", "Streaming", ""},
            {"ACORN TV", "Acorn TV", "Streaming", ""},
            {"SHUDDER", "Shudder", "Streaming", ""},
            {"NEBULA", "Nebula", "Streaming", ""},
            {"DROPOUT", "Dropout", "Streaming", ""},
            {"LIONSGATE", "Lionsgate+", "Streaming", ""},
            {"FUBO", "Fubo", "Streaming", ""},
            // ---- musica e audio
            {"SPOTIFY", "Spotify", "Música", ""},
            {"SPOTIFYAB", "Spotify", "Música", ""},
            {"DEEZER", "Deezer", "Música", ""},
            {"TIDAL", "Tidal", "Música", ""},
            {"QOBUZ", "Qobuz", "Música", ""},
            {"NAPSTER", "Napster", "Música", ""},
            {"SOUNDCLOUD", "SoundCloud", "Música", ""},
            {"BANDCAMP", "Bandcamp", "Música", ""},
            {"AUDIOMACK", "Audiomack", "Música", ""},
            {"ANGHAMI", "Anghami", "Música", ""},
            {"BOOMPLAY", "Boomplay", "Música", ""},
            {"KKBOX", "KKBOX", "Música", ""},
            {"SIRIUSXM", "SiriusXM", "Música", ""},
            {"TUNEIN", "TuneIn", "Música", ""},
            {"IHEARTRADIO", "iHeartRadio", "Música", ""},
            // ---- jogos
            {"XBOX", "Game Pass", "Jogos", ""},
            {"PLAYSTATION", "PlayStation Plus", "Jogos", ""},
            {"PSN", "PlayStation Plus", "Jogos", ""},
            {"NINTENDO", "Nintendo", "Jogos", ""},
            {"STEAM", "Steam", "Jogos", ""},
            {"NUUVEM", "Nuuvem", "Jogos", ""},
            {"UBISOFT", "Ubisoft", "Jogos", ""},
            {"BLIZZARD", "Battle.net", "Jogos", ""},
            {"ROBLOX", "Roblox", "Jogos", ""},
            {"FORTNITE", "Fortnite", "Jogos", ""},
            {"MINECRAFT", "Minecraft", "Jogos", ""},
            {"VALORANT", "Valorant", "Jogos", ""},
            {"HOYOVERSE", "HoYoverse", "Jogos", ""},
            {"MIHOYO", "HoYoverse", "Jogos", ""},
            {"GARENA", "Garena", "Jogos", ""},
            {"SUPERCELL", "Supercell", "Jogos", ""},
            {"PLAYRIX", "Playrix", "Jogos", ""},
            // ---- nuvem, apps, seguranca e IA
            {"ICLOUD", "iCloud+", "Nuvem e apps", ""},
            {"DROPBOX", "Dropbox", "Nuvem e apps", ""},
            {"ONEDRIVE", "OneDrive", "Nuvem e apps", ""},
            {"PCLOUD", "pCloud", "Nuvem e apps", ""},
            {"BACKBLAZE", "Backblaze", "Nuvem e apps", ""},
            {"NORDVPN", "NordVPN", "Nuvem e apps", ""},
            {"EXPRESSVPN", "ExpressVPN", "Nuvem e apps", ""},
            {"SURFSHARK", "Surfshark", "Nuvem e apps", ""},
            {"PROTON", "Proton", "Nuvem e apps", ""},
            {"MULLVAD", "Mullvad VPN", "Nuvem e apps", ""},
            {"WINDSCRIBE", "Windscribe", "Nuvem e apps", ""},
            {"NORTON", "Norton", "Nuvem e apps", ""},
            {"MCAFEE", "McAfee", "Nuvem e apps", ""},
            {"AVAST", "Avast", "Nuvem e apps", ""},
            {"KASPERSKY", "Kaspersky", "Nuvem e apps", ""},
            {"BITDEFENDER", "Bitdefender", "Nuvem e apps", ""},
            {"MALWAREBYTES", "Malwarebytes", "Nuvem e apps", ""},
            {"1PASSWORD", "1Password", "Nuvem e apps", ""},
            {"BITWARDEN", "Bitwarden", "Nuvem e apps", ""},
            {"LASTPASS", "LastPass", "Nuvem e apps", ""},
            {"DASHLANE", "Dashlane", "Nuvem e apps", ""},
            {"CHATGPT", "ChatGPT", "Nuvem e apps", ""},
            {"OPENAI", "ChatGPT", "Nuvem e apps", ""},
            {"ANTHROPIC", "Claude", "Nuvem e apps", ""},
            {"PERPLEXITY", "Perplexity", "Nuvem e apps", ""},
            {"MIDJOURNEY", "Midjourney", "Nuvem e apps", ""},
            {"ELEVENLABS", "ElevenLabs", "Nuvem e apps", ""},
            {"DISCORD", "Discord Nitro", "Nuvem e apps", ""},
            {"AZURE", "Microsoft Azure", "Nuvem e apps", ""},
            {"AWS", "Amazon Web Services", "Nuvem e apps", ""},
            {"CLOUDFLARE", "Cloudflare", "Nuvem e apps", ""},
            {"DIGITALOCEAN", "DigitalOcean", "Nuvem e apps", ""},
            {"VERCEL", "Vercel", "Nuvem e apps", ""},
            {"NETLIFY", "Netlify", "Nuvem e apps", ""},
            {"HEROKU", "Heroku", "Nuvem e apps", ""},
            {"NAMECHEAP", "Namecheap", "Nuvem e apps", ""},
            {"GODADDY", "GoDaddy", "Nuvem e apps", ""},
            {"HOSTINGER", "Hostinger", "Nuvem e apps", ""},
            {"HOSTGATOR", "HostGator", "Nuvem e apps", ""},
            {"LOCAWEB", "Locaweb", "Nuvem e apps", ""},
            // ---- produtividade
            {"ADOBE", "Adobe", "Produtividade", ""},
            {"CANVA", "Canva", "Produtividade", ""},
            {"NOTION", "Notion", "Produtividade", ""},
            {"EVERNOTE", "Evernote", "Produtividade", ""},
            {"TODOIST", "Todoist", "Produtividade", ""},
            {"TRELLO", "Trello", "Produtividade", ""},
            {"ASANA", "Asana", "Produtividade", ""},
            {"CLICKUP", "ClickUp", "Produtividade", ""},
            {"AIRTABLE", "Airtable", "Produtividade", ""},
            {"MIRO", "Miro", "Produtividade", ""},
            {"LOOM", "Loom", "Produtividade", ""},
            {"CALENDLY", "Calendly", "Produtividade", ""},
            {"ZAPIER", "Zapier", "Produtividade", ""},
            {"IFTTT", "IFTTT", "Produtividade", ""},
            {"FIGMA", "Figma", "Produtividade", ""},
            {"SLACK", "Slack", "Produtividade", ""},
            {"ZOOM", "Zoom", "Produtividade", ""},
            {"GITHUB", "GitHub", "Produtividade", ""},
            {"GITLAB", "GitLab", "Produtividade", ""},
            {"JETBRAINS", "JetBrains", "Produtividade", ""},
            {"GRAMMARLY", "Grammarly", "Produtividade", ""},
            {"LINKEDIN", "LinkedIn Premium", "Produtividade", ""},
            // ---- saude
            {"WELLHUB", "Wellhub", "Saúde", ""},
            {"GYMPASS", "Gympass", "Saúde", ""},
            {"TOTALPASS", "TotalPass", "Saúde", ""},
            {"SMARTFIT", "Smart Fit", "Saúde", ""},
            {"STRAVA", "Strava", "Saúde", ""},
            {"HEADSPACE", "Headspace", "Saúde", ""},
            {"MEDITOPIA", "Meditopia", "Saúde", ""},
            {"MYFITNESSPAL", "MyFitnessPal", "Saúde", ""},
            {"FITBIT", "Fitbit Premium", "Saúde", ""},
            {"PELOTON", "Peloton", "Saúde", ""},
            {"NOOM", "Noom", "Saúde", ""},
            {"ZENKLUB", "Zenklub", "Saúde", ""},
            {"VITTUDE", "Vittude", "Saúde", ""},
            {"DOCTORALIA", "Doctoralia", "Saúde", ""},
            // ---- educacao e leitura
            {"DUOLINGO", "Duolingo", "Educação", ""},
            {"BABBEL", "Babbel", "Educação", ""},
            {"BUSUU", "Busuu", "Educação", ""},
            {"MEMRISE", "Memrise", "Educação", ""},
            {"COURSERA", "Coursera", "Educação", ""},
            {"UDEMY", "Udemy", "Educação", ""},
            {"SKILLSHARE", "Skillshare", "Educação", ""},
            {"MASTERCLASS", "MasterClass", "Educação", ""},
            {"ALURA", "Alura", "Educação", ""},
            {"DESCOMPLICA", "Descomplica", "Educação", ""},
            {"HOTMART", "Hotmart", "Educação", ""},
            {"KIWIFY", "Kiwify", "Educação", ""},
            {"EDUZZ", "Eduzz", "Educação", ""},
            {"CODECADEMY", "Codecademy", "Educação", ""},
            {"DATACAMP", "DataCamp", "Educação", ""},
            {"PLURALSIGHT", "Pluralsight", "Educação", ""},
            {"AUDIBLE", "Audible", "Educação", ""},
            {"KINDLE", "Kindle", "Educação", ""},
            {"SCRIBD", "Scribd", "Educação", ""},
            {"EVERAND", "Everand", "Educação", ""},
            {"BLINKIST", "Blinkist", "Educação", ""},
            // ---- entrega, transporte e compras
            {"IFOOD", "iFood", "Outros", ""},
            {"RAPPI", "Rappi", "Outros", ""},
            {"UBER", "Uber", "Outros", ""},
            {"DOORDASH", "DoorDash", "Outros", ""},
            {"DELIVEROO", "Deliveroo", "Outros", ""},
            {"GLOVO", "Glovo", "Outros", ""},
            {"CABIFY", "Cabify", "Outros", ""},
            {"INDRIVE", "inDrive", "Outros", ""},
            {"LYFT", "Lyft", "Outros", ""},
            {"SHOPEE", "Shopee", "Outros", ""},
            {"ALIEXPRESS", "AliExpress", "Outros", ""},
            {"SHEIN", "Shein", "Outros", ""},
            {"MAGALU", "Magalu", "Outros", ""},
            {"GUMROAD", "Gumroad", "Outros", ""},
            // ---- ambiguos: so o descritor inteiro casa
            {"MAX", "Max", "Streaming", "E"},
            {"PREMIERE", "Premiere", "Streaming", "E"},
            {"COMBATE", "Combate", "Streaming", "E"},
            {"DISCOVERY", "Discovery+", "Streaming", "E"},
            {"VIKI", "Rakuten Viki", "Streaming", "E"},
            {"SBT", "+SBT", "Streaming", "E"},
            {"NFL", "NFL+", "Streaming", "E"},
            {"UFC", "UFC Fight Pass", "Streaming", "E"},
            {"EPIC", "Epic Games", "Jogos", "E"},
            {"GOG", "GOG", "Jogos", "E"},
            {"CHESS", "Chess.com", "Jogos", "E"},
            {"RIOT", "Riot Games", "Jogos", "E"},
            {"MEGA", "MEGA", "Nuvem e apps", "E"},
            {"AVG", "AVG", "Nuvem e apps", "E"},
            {"CLAUDE", "Claude", "Nuvem e apps", "E"},
            {"GEMINI", "Gemini Advanced", "Nuvem e apps", "E"},
            {"COPILOT", "Copilot", "Nuvem e apps", "E"},
            {"RUNWAY", "Runway", "Nuvem e apps", "E"},
            {"MONDAY", "Monday.com", "Produtividade", "E"},
            {"CALM", "Calm", "Saúde", "E"},
            {"99", "99", "Outros", "E"},
            {"99APP", "99", "Outros", ""},
            {"MELI", "Meli+", "Outros", "E"},
            {"SKY", "Sky", "Streaming", "E"},
            {"STAR", "Star+", "Streaming", "E"},
            {"MGM", "MGM+", "Streaming", "E"},
            {"AMC", "AMC+", "Streaming", "E"},
            // ---- genericos e plataformas (por ultimo)
            {"AMAZON", "Amazon", "Outros", ""},
            {"AMZN", "Amazon", "Outros", ""},
            {"MICROSOFT", "Microsoft", "Nuvem e apps", ""},
            {"MSFT", "Microsoft", "Nuvem e apps", ""},
            {"GOOGLE PLAY", "Google Play", "Nuvem e apps", "P"},
            {"GOOGLEPLAY", "Google Play", "Nuvem e apps", "P"},
            {"GOOGLE", "Google", "Nuvem e apps", "P"},
            {"APPLE", "Apple", "Nuvem e apps", "P"}};

    /** Entrada conhecida da descricao normalizada, ou null se incerta. */
    private static String[] knownFor(String normalized) {
        for (String[] k : KNOWN) {
            if (k[3].contains("E")) {
                if (normalized.equals(k[0])) return k;
            } else if (containsWord(normalized, k[0])) return k;
        }
        return null;
    }

    /** Nome amigavel a partir da descricao do extrato. */
    public static String prettyName(String description) {
        String n = normalize(description);
        String[] k = knownFor(n);
        if (k != null) return k[1];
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

    /**
     * Categoria provavel do nome/descricao: servico conhecido primeiro;
     * senao palavra-chave generica PT/EN (palavra inteira, sem substring,
     * para "MAXIMA" nao virar streaming); incerto continua "Outros".
     */
    public static String guessCategory(String name) {
        String n = normalize(name);
        String[] k = knownFor(n);
        if (k != null) return k[2];
        if (hasWord(n, "STREAMING", "CINEMA", "FILME", "FILMES", "MOVIE",
                "MOVIES", "SERIES", "TV", "VIDEO", "VIDEOS"))
            return "Streaming";
        if (hasWord(n, "MUSICA", "MUSIC", "MUSICAL", "PODCAST", "AUDIO"))
            return "Música";
        if (hasWord(n, "JOGO", "JOGOS", "GAME", "GAMES", "GAMING"))
            return "Jogos";
        if (hasWord(n, "ACADEMIA", "GYM", "FITNESS", "YOGA", "PILATES",
                "SAUDE", "HEALTH", "MEDITACAO", "MEDITATION", "TERAPIA",
                "THERAPY", "CLINICA", "CROSSFIT", "RUNNING"))
            return "Saúde";
        if (hasWord(n, "CURSO", "CURSOS", "ESCOLA", "COURSE", "COURSES",
                "SCHOOL", "AULA", "AULAS", "IDIOMAS", "LANGUAGE", "LIVRO",
                "LIVROS", "BOOK", "BOOKS", "LEITURA", "READING", "ESTUDO",
                "STUDY", "FACULDADE", "UNIVERSIDADE", "COLLEGE"))
            return "Educação";
        if (hasWord(n, "TRABALHO", "OFFICE", "ESCRITORIO", "PRODUTIVIDADE",
                "PRODUCTIVITY", "PLANILHA"))
            return "Produtividade";
        if (hasWord(n, "NUVEM", "CLOUD", "BACKUP", "VPN", "ANTIVIRUS",
                "ARMAZENAMENTO", "STORAGE", "IA", "AI"))
            return "Nuvem e apps";
        return "Outros";
    }

    private static boolean hasWord(String normalized, String... words) {
        for (String w : words) if (containsWord(normalized, w)) return true;
        return false;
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
            // servico conhecido agrupa pelo nome canonico: variantes de
            // descritor ("PAG*SPOTIFY", "SPOTIFYAB", "EBANX*SPOTIFY")
            // sao a mesma cobranca recorrente
            String normalized = normalize(t.description);
            String[] known = knownFor(normalized);
            String key = known != null
                    ? "K:" + normalize(known[1]) : normalized;
            if (known == null && key.length() < 3) continue;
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
            // categoria pelo descritor original ("HBO MAX" -> Streaming)
            // e nao so pelo nome bonito ("Max" sozinho seria ambiguo)
            String[] known = knownFor(normalize(last.description));
            s.category = known != null ? known[2] : guessCategory(s.name);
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
        if (sn.isEmpty()) return false;
        for (Sub sub : subs) {
            String n = normalize(sub.name);
            if (n.isEmpty()) continue;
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
            "pagamento confirmado", "compra confirmada", "foi pago",
            "debito em conta", "cobranca realizada",
            "purchase approved", "payment approved", "payment made",
            "payment confirmed", "purchase confirmed", "you paid",
            "charged to", "subscription", "auto debit",
            "automatic payment", "was charged", "charge of", "renewal",
            "renewed", "recurring payment", "debit card purchase"};
    private static final String[] IGNORE_WORDS = {
            "codigo", "verificacao", "token", "senha", "limite",
            "fatura fechou", "vencimento da fatura", "saldo",
            "recebeu", "deposito", "estorno", "reembolso", "cashback",
            // aviso de cobranca futura nao e cobranca feita
            "agendado", "agendada", "programado", "programada",
            "sera cobrado", "sera debitado", "vai ser debitado",
            "sera renovada", "proxima cobranca", "lembrete",
            // propaganda e cobranca que nao aconteceu
            "cupom", "sorteio", "propaganda", "publicidade",
            "recusada", "recusado", "negada", "negado", "falhou",
            "periodo de teste termina", "teste gratis termina",
            "verification code", "security code", "one-time code",
            "otp", "auth code", "password", "credit limit",
            "statement closed", "balance", "received", "deposit",
            "refund", "chargeback", "scheduled", "will be charged",
            "will be debited", "will be renewed", "renews on",
            "upcoming charge", "next charge", "reminder", "coupon",
            "declined", "payment failed", "trial ends"};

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
        // mesmo com "Google Play" no titulo. Plataforma ("P") nao vence
        // e chave ambigua ("E", ex.: MAX/MEGA/MONDAY) nao casa solta no
        // texto: ela so vale como descritor inteiro, via marcador abaixo
        // ("compra aprovada em MAX" -> Max).
        String n = normalize(full);
        for (String[] k : KNOWN)
            if (k[3].isEmpty() && containsWord(n, k[0])) return k[1];
        // padroes comuns: "em NETFLIX", "para Spotify", "no estabelecimento X"
        String[] markers = {"estabelecimento ", "merchant ", " em ",
                " para ", " no ", " na ", " at ", " to ", ": "};
        for (String marker : markers) {
            int at = low.lastIndexOf(marker);
            if (at < 0) continue;
            String tail = full.substring(at + marker.length())
                    .replaceAll("(?i)r\\$.*$", "")
                    .replaceAll("[.\\n].*$", "")
                    .replaceAll("(?i)\\s+(foi|was|via|no cartao|na conta|"
                            + "on your card|using)\\b.*$", "")
                    .trim();
            if (tail.length() >= 2 && tail.length() <= 40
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
            boolean nameMatch = !merchant.isEmpty() && !n.isEmpty()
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
