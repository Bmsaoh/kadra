package com.bmsao.renova;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Camada leve de idioma (PT/EN), sem bibliotecas.
 *
 * O portugues e o idioma-fonte dos textos no codigo; quando o ingles
 * esta ativo, tr() traduz nos pontos de exibicao (helpers de UI,
 * notificacoes, widget, canvas). Valores persistidos (categoria,
 * forma de pagamento, backup) continuam canonicos em portugues e so
 * a exibicao e traduzida, entao dados antigos nao quebram.
 */
public final class I18n {

    private static volatile boolean english = false;

    private I18n() {}

    public static boolean isEnglish() { return english; }

    public static void setEnglish(boolean en) { english = en; }

    /**
     * Resolve o idioma: "pt" forca portugues, "en" forca ingles e
     * qualquer outro valor ("system"/ausente) segue o aparelho:
     * portugues so quando o sistema esta em portugues; nos demais
     * idiomas o ingles entra como idioma internacional padrao.
     */
    public static boolean resolveEnglish(String mode, String systemLanguage) {
        if ("en".equals(mode)) return true;
        if ("pt".equals(mode)) return false;
        return systemLanguage == null
                || !systemLanguage.toLowerCase(java.util.Locale.ROOT)
                        .startsWith("pt");
    }

    /** Texto inline nos dois idiomas. */
    public static String t(String pt, String en) {
        return english ? en : pt;
    }

    // ------------------------------------------------ categorias/pagamentos

    private static final String[][] CATEGORY_EN = {
            {"Streaming", "Streaming"}, {"Música", "Music"},
            {"Jogos", "Games"}, {"Produtividade", "Productivity"},
            {"Nuvem e apps", "Cloud & apps"}, {"Saúde", "Health"},
            {"Educação", "Education"}, {"Outros", "Other"}};
    private static final String[][] PAYMENT_EN = {
            {"Cartão de crédito", "Credit card"}, {"Pix", "Pix"},
            {"Boleto", "Boleto"}, {"Google Play", "Google Play"},
            {"Débito automático", "Auto debit"}, {"Outro", "Other"}};

    /** Categoria canonica (PT) -> exibicao no idioma atual. */
    public static String categoryLabel(String canonical) {
        if (!english || canonical == null) return canonical;
        for (String[] pair : CATEGORY_EN)
            if (pair[0].equals(canonical)) return pair[1];
        return canonical;
    }

    /** Pagamento canonico (PT) -> exibicao no idioma atual. */
    public static String paymentLabel(String canonical) {
        if (!english || canonical == null) return canonical;
        for (String[] pair : PAYMENT_EN)
            if (pair[0].equals(canonical)) return pair[1];
        return canonical;
    }

    public static String[] categoryLabels() {
        String[] out = new String[Sub.CATEGORIES.length];
        for (int i = 0; i < out.length; i++)
            out[i] = categoryLabel(Sub.CATEGORIES[i]);
        return out;
    }

    public static String[] paymentLabels() {
        String[] out = new String[Sub.PAYMENTS.length];
        for (int i = 0; i < out.length; i++)
            out[i] = paymentLabel(Sub.PAYMENTS[i]);
        return out;
    }

    /** Indice da categoria canonica; aceita tambem o rotulo em ingles. */
    public static int categoryIndex(String value) {
        for (int i = 0; i < Sub.CATEGORIES.length; i++)
            if (Sub.CATEGORIES[i].equals(value)) return i;
        for (int i = 0; i < CATEGORY_EN.length; i++)
            if (CATEGORY_EN[i][1].equals(value)) return i;
        return Sub.CATEGORIES.length - 1;
    }

    public static int paymentIndex(String value) {
        for (int i = 0; i < Sub.PAYMENTS.length; i++)
            if (Sub.PAYMENTS[i].equals(value)) return i;
        for (int i = 0; i < PAYMENT_EN.length; i++)
            if (PAYMENT_EN[i][1].equals(value)) return i;
        return Sub.PAYMENTS.length - 1;
    }

    // ------------------------------------------------ formatacao

    public static String percent(double value) {
        String s = String.format(java.util.Locale.ROOT, "%.1f", value);
        return english ? s : s.replace('.', ',');
    }

    public static String monthShort(int month1to12) {
        String[] pt = {"jan", "fev", "mar", "abr", "mai", "jun",
                "jul", "ago", "set", "out", "nov", "dez"};
        String[] en = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        int i = Math.max(0, Math.min(11, month1to12 - 1));
        return english ? en[i] : pt[i];
    }

    public static String monthFull(int month1to12) {
        String[] pt = {"janeiro", "fevereiro", "março", "abril",
                "maio", "junho", "julho", "agosto", "setembro",
                "outubro", "novembro", "dezembro"};
        String[] en = {"January", "February", "March", "April",
                "May", "June", "July", "August", "September",
                "October", "November", "December"};
        int i = Math.max(0, Math.min(11, month1to12 - 1));
        return english ? en[i] : pt[i];
    }

    /** "dezembro de 2026" / "December 2026" */
    public static String monthYear(int month1to12, int year) {
        return english ? monthFull(month1to12) + " " + year
                : monthFull(month1to12) + " de " + year;
    }

    public static String[] weekdayInitials() {
        return english
                ? new String[]{"S", "M", "T", "W", "T", "F", "S"}
                : new String[]{"D", "S", "T", "Q", "Q", "S", "S"};
    }

    // ------------------------------------------------ traducao de exibicao

    private static final Map<String, String> EXACT = new HashMap<>();
    private static final java.util.List<Object[]> PATTERNS =
            new java.util.ArrayList<>();

    static {
        put("+  Adicionar assinatura", "+  Add subscription");
        put("+3 horas", "+3 hours");
        put("/ano", "/year");
        put("/mês", "/month");
        put("/semana", "/week");
        put("/semestre", "/6 months");
        put("/trimestre", "/quarter");
        put("1 dia antes, às 9h", "1 day before, at 9 AM");
        put("3 dias antes, às 9h", "3 days before, at 9 AM");
        put("30 dias", "30 days");
        put("60 dias", "60 days");
        put("7 dias antes, às 9h", "7 days before, at 9 AM");
        put("90 dias", "90 days");
        put("<  Ajustes", "<  Settings");
        put("A assinatura e o histórico de pagamentos dela serão apagados do aparelho.", "The subscription and its payment history will be erased from this device.");
        put("A confirmação final continua sendo sua, na tela do Android.", "The final confirmation is still yours, on the Android screen.");
        put("Abrir configurações", "Open settings");
        put("Abrir no navegador", "Open in browser");
        pat("Abrir {0}", "Open {0}");
        pat("Acima do limite por {0}.", "Over the limit by {0}.");
        put("Gráfico de 12 meses e previsão de 30, 60 e 90 dias. Vai subir de preço? Cadastre o reajuste programado e seja avisado antes.", "12-month chart and 30, 60 and 90-day forecast. Price going up? Schedule the increase and get warned ahead.");
        put("Adicionar ao Kadra", "Add to Kadra");
        put("Adicionar assinatura", "Add subscription");
        put("Adicione a primeira para acompanhar valores, vencimentos e receber lembretes antes da cobrança. Toque numa sugestão para começar:", "Add your first one to track amounts and due dates and get reminders before you're charged. Tap a suggestion to get started:");
        put("Adicione em segundos", "Add in seconds");
        put("Agora não", "Not now");
        put("Ajuste a data ou o valor deste lançamento.", "Adjust the date or amount of this entry.");
        put("Ajustes", "Settings");
        put("Amanhã às 9h", "Tomorrow at 9 AM");
        put("Anual", "Yearly");
        pat("Arquivo escolhido. O Kadra mantém o backup atualizado nesse local. Último envio: {0}.", "File chosen. Kadra keeps the backup updated in that location. Last upload: {0}.");
        put("Arquivo no Drive, OneDrive ou Dropbox", "File in Drive, OneDrive or Dropbox");
        pat("Assinatura vencendo: {0}", "Subscription due: {0}");
        put("Assinaturas", "Subscriptions");
        pat("Assinaturas ativas: {0}\n", "Active subscriptions: {0}\n");
        put("Assinaturas mais caras", "Most expensive subscriptions");
        put("Ativa", "Active");
        put("Ativar leitura de notificações", "Turn on notification reading");
        put("Ativas", "Active");
        put("Ative a leitura de notificações e o Kadra detecta as cobranças sozinho, sem conectar conta nenhuma. Só apps de banco e a Google Play são lidos; nada sai do aparelho.", "Turn on notification reading and Kadra detects charges on its own, without connecting any account. Only bank apps and Google Play are read; nothing leaves your device.");
        put("Atualização não concluída", "Update not completed");
        put("Atualizações", "Updates");
        put("Aparência", "Appearance");
        put("Automação", "Automation");
        put("Automação e lembretes", "Automation and reminders");
        put("Automação gratuita e privada", "Free, private automation");
        put("Do seu jeito", "Your way");
        put("Divida o valor com outras pessoas, pause até uma data e exporte em CSV para planilha. Tema, idioma e biometria ficam em Ajustes.", "Split the amount with other people, pause until a date and export to CSV for a spreadsheet. Theme, language and biometrics live in Settings.");
        put("Avisar dos vencimentos?", "Notify about due dates?");
        put("Avisos de assinaturas perto de vencer", "Alerts for subscriptions that are almost due");
        put("Backup em arquivo", "File backup");
        pat("Backup exportado com {0} assinatura(s).", "Backup exported with {0} subscription(s).");
        put("Backup importado e juntado.", "Backup imported and merged.");
        put("Backup importado.", "Backup imported.");
        put("Backup na nuvem", "Cloud backup");
        put("Backup restaurado do arquivo na nuvem.", "Backup restored from the cloud file.");
        put("Backup restaurado do arquivo na nuvem. Ele continua se atualizando aqui.", "Backup restored from the cloud file. It will keep updating here.");
        put("Backup salvo no local escolhido. Ele se atualiza sozinho.", "Backup saved to the chosen location. It updates itself.");
        put("Baixando atualização", "Downloading update");
        put("Baixar e atualizar", "Download and update");
        put("Biometria", "Biometrics");
        put("Bloqueio desligado.", "Lock turned off.");
        put("Bloqueio ligado. Ele vale na próxima abertura do Kadra.", "Lock turned on. It applies the next time you open Kadra.");
        put("Bloqueio ligado: o Kadra pede sua digital, rosto ou a senha do aparelho ao abrir.", "Lock on: Kadra asks for your fingerprint, face or device password when it opens.");
        put("Boleto", "Boleto");
        put("Buscar assinatura", "Search subscriptions");
        put("COBRANÇAS DETECTADAS", "DETECTED CHARGES");
        put("Café", "Coffee");
        put("Calendário de vencimentos", "Due date calendar");
        put("Cancelada", "Cancelled");
        put("Canceladas", "Cancelled");
        put("Cancelar", "Cancel");
        put("Cancelar assinatura", "Cancel subscription");
        put("Cancelar download", "Cancel download");
        put("Carrinho", "Cart");
        put("Carro", "Car");
        put("Cartão de crédito", "Credit card");
        put("Casa", "Home");
        put("Categoria", "Category");
        put("Ciclo de cobrança", "Billing cycle");
        put("Claro", "Light");
        put("Claro, escuro ou do sistema", "Light, dark or system");
        put("Cobrança", "Charge");
        pat("Cobrança detectada: {0}", "Charge detected: {0}");
        pat("Cobrança {0} · {1}", "Charge {0} · {1}");
        put("Com a permissão de notificações, o Kadra avisa às 9h quando uma assinatura está para vencer, com botões para marcar como paga ou adiar.", "With notification permission, Kadra lets you know at 9 AM when a subscription is about to be due, with buttons to mark it as paid or snooze it.");
        put("Com a sua permissão, o Kadra lê só notificações de apps de banco conhecidos e da Google Play para detectar cobranças e sugerir a confirmação.", "With your permission, Kadra reads only notifications from known banking apps and Google Play to detect charges and suggest confirming them.");
        put("Começar agora", "Get started");
        put("Comida", "Food");
        put("Compartilhar imagem", "Share image");
        put("Compartilhar resumo", "Share summary");
        put("Compartilhar texto", "Share text");
        pat("Confirmar pagamento de {0}", "Confirm payment for {0}");
        put("Confirme com biometria ou a senha do aparelho", "Confirm with biometrics or your device password");
        put("Confirme com sua digital, rosto ou a senha do aparelho para entrar.", "Confirm with your fingerprint, face or device password to continue.");
        put("Conta cada cobrança ativa que cai no período, incluindo uma vencida uma única vez.", "Counts every active charge that falls in the period, including an overdue one just once.");
        put("Continuar", "Continue");
        put("Cor do ícone", "Icon color");
        pat("Cor {0}", "Color {0}");
        put("Coração", "Heart");
        put("Códigos de verificação, saldos e propagandas são ignorados.", "Verification codes, balances and ads are ignored.");
        pat("Cópia criada: {0}", "Copy created: {0}");
        put("D,S,T,Q,Q,S,S", "S,M,T,W,T,F,S");
        put("Data do pagamento", "Payment date");
        pat("Data do pagamento: {0}", "Payment date: {0}");
        put("Defina um limite para acompanhar quanto suas assinaturas ativas pesam por mês.", "Set a limit to track how much your active subscriptions add up to each month.");
        put("Definir orçamento", "Set budget");
        put("Definir orçamento mensal", "Set monthly budget");
        pat("Dentro do orçamento: faltam {0}.", "Within budget: {0} left.");
        put("Depois", "Later");
        put("Desbloquear", "Unlock");
        put("Desbloquear o Kadra", "Unlock Kadra");
        put("Desfazer", "Undo");
        put("Desfazer último pagamento", "Undo last payment");
        put("Desfazer último pagamento?", "Undo last payment?");
        put("Desligado", "Off");
        put("Desligar bloqueio", "Turn off lock");
        put("Desligar o bloqueio", "Turn off lock");
        put("Detectadas no extrato", "Found in statement");
        put("Detecte cobranças sem conectar a conta do banco, guarde um backup na sua nuvem e atualize pelo próprio app.", "Detect charges without connecting your bank account, keep a backup in your cloud and update from inside the app.");
        put("Do sistema", "System");
        put("Download cancelado.", "Download cancelled.");
        put("Duplicar", "Duplicate");
        put("Parece duplicada", "Looks like a duplicate");
        put("Cadastrar mesmo assim", "Add it anyway");
        pat("Você já tem \u201c{0}\u201d cadastrada, {1}. Quer cadastrar outra mesmo assim?",
                "You already have \u201c{0}\u201d saved, {1}. Add another one anyway?");
        put("Dividir com quantas pessoas", "Split with how many people");
        put("Ex.: 2 (1 = só você)", "E.g. 2 (1 = just you)");
        put("Os totais usam a sua parte do valor.", "Totals use your share of the price.");
        put("Reajuste programado (opcional)", "Scheduled price change (optional)");
        put("Novo valor, ex.: 34,90", "New price, e.g. 34.90");
        put("Escolher a data do reajuste", "Choose the price change date");
        pat("A partir de {0}", "From {0}");
        put("Deixe o novo valor vazio para não programar reajuste. Avisamos 3 dias antes.", "Leave the new price empty for no scheduled change. We warn you 3 days before.");
        put("Dividir com quantas pessoas? Use de 1 a 100.", "Split with how many people? Use 1 to 100.");
        put("Informe o novo valor e a data do reajuste.", "Enter the new price and the change date.");
        pat("Sobe para {0} em {1}", "Goes up to {0} on {1}");
        pat("Pausada até {0}", "Paused until {0}");
        pat("Dividida com {0}", "Split with {0}");
        pat("Dividida com {0} pessoas: sua parte é {1}", "Split with {0} people: your share is {1}");
        pat("Pausa acabando: {0}", "Pause ending: {0}");
        pat("Você pausou até {0}. Quer reativar a assinatura?", "You paused it until {0}. Reactivate the subscription?");
        put("Manter pausada", "Keep paused");
        pat("Pausar {0}", "Pause {0}");
        put("Pausada, ela sai dos totais e dos lembretes. Com data de retorno, o Kadra pergunta na data se você quer reativar — nunca reativa sozinho.", "While paused, it leaves your totals and reminders. With a return date, Kadra asks on that date whether to reactivate — it never reactivates on its own.");
        put("Pausar até uma data", "Pause until a date");
        put("Pausar sem data", "Pause with no date");
        pat("{0} pausada até {1}.", "{0} paused until {1}.");
        put("Lembretes", "Reminders");
        put("Resumo mensal e avisos", "Monthly summary and alerts");
        put("No dia 1º de cada mês, às 9h, o Kadra pode avisar quanto você pagou em assinaturas no mês anterior e como isso compara com o mês retrasado.", "On the 1st of each month at 9 AM, Kadra can tell you how much you paid in subscriptions last month and how it compares with the month before.");
        put("Resumo mensal por notificação", "Monthly summary notification");
        put("Ligado", "On");
        put("Nenhuma cobrança próxima por aqui. Cadastre uma assinatura para começar.",
                "No upcoming charges here. Add a subscription to get started.");
        put("Dá para mudar depois nas configurações do Android.", "You can change this later in the Android settings.");
        put("Débito automático", "Auto debit");
        put("Dê um nome para a assinatura.", "Give the subscription a name.");
        put("Editar", "Edit");
        put("Editar assinatura", "Edit subscription");
        put("Editar orçamento mensal", "Edit monthly budget");
        put("Editar pagamento", "Edit payment");
        pat("Editar pagamento de {0}, {1}", "Edit payment from {0}, {1}");
        put("Educação", "Education");
        put("Entrar e desligar o bloqueio", "Continue and turn off the lock");
        put("Envie os totais para quem você quiser. Só vai o que está na prévia abaixo: nada de notas nem formas de pagamento.", "Send your totals to whoever you like. Only what's in the preview below is included: no notes or payment methods.");
        pat("Equivale a {0} por mês", "That's {0} per month");
        put("Escolha como o Kadra aparece. \"Do sistema\" acompanha o tema claro ou escuro do Android.", "Choose how Kadra looks. \"System\" follows Android's light or dark theme.");
        put("Escolha o idioma do Kadra. \"Do sistema\" acompanha o idioma do Android: português quando o aparelho está em português, inglês nos demais idiomas.", "Choose Kadra's language. \"System\" follows your Android language: Portuguese when your device is in Portuguese, English otherwise.");
        put("Escolha um local na sua nuvem uma vez e o Kadra mantém o arquivo de backup atualizado lá. Se desinstalar ou trocar de aparelho, é só apontar para o mesmo arquivo e restaurar. Sem login no app: quem guarda o arquivo é o seu app de nuvem.", "Choose a location in your cloud once and Kadra keeps the backup file updated there. If you uninstall or switch devices, just point to the same file and restore. No in-app login: your cloud app is what stores the file.");
        put("Escolha um local no Google Drive, OneDrive ou Dropbox pelo seletor do Android e o Kadra mantém o arquivo de backup atualizado lá. Funciona já, sem configurar login.", "Choose a location in Google Drive, OneDrive or Dropbox through the Android picker and Kadra keeps the backup file updated there. It works right away, with no login to set up.");
        put("Escolha uma data de hoje ou anterior.", "Choose today or an earlier date.");
        put("Escolha uma sugestão ou cadastre do zero. O Kadra avisa antes de o teste grátis acabar e se algo parecer duplicado.", "Pick a suggestion or add one from scratch. Kadra warns you before a free trial ends and if something looks duplicated.");
        put("Escolher local na nuvem", "Choose cloud location");
        put("Escuro", "Dark");
        put("Esporte", "Sports");
        put("Esse arquivo não é um backup do Kadra.", "That file is not a Kadra backup.");
        put("Este aparelho não tem bloqueio de tela. Defina um PIN, padrão, senha ou biometria nas configurações do Android e tente de novo.", "This device has no screen lock. Set a PIN, pattern, password or biometrics in Android settings and try again.");
        put("Estou em teste grátis (a data acima é o fim do teste)", "I'm on a free trial (the date above is when the trial ends)");
        put("Estrela", "Star");
        put("Ex.: 180,00", "E.g.: 180.00");
        put("Ex.: 29,90", "E.g. 29.90");
        put("Ex.: Netflix", "E.g. Netflix");
        put("Ex.: plano família, divido com meu irmão", "E.g.: family plan, I split it with my brother");
        put("Excluir", "Delete");
        put("Excluir assinatura", "Delete subscription");
        put("Excluir este lançamento?", "Delete this entry?");
        put("Excluir lançamento", "Delete entry");
        pat("Excluir {0}?", "Delete {0}?");
        put("Exportar backup", "Export backup");
        put("Exportar e importar", "Export and import");
        put("Exporte um arquivo com todas as assinaturas para guardar ou levar para outro celular. Os dados ficam só no aparelho, a menos que você ative o backup na nuvem.", "Export a file with all your subscriptions to keep or move to another phone. Your data stays only on your device unless you enable cloud backup.");
        put("Fazer o tour", "Take the tour");
        put("Fechar", "Close");
        put("Feito com o Kadra", "Made with Kadra");
        put("Filme", "Movie");
        put("Forma de pagamento", "Payment method");
        put("Foto personalizada", "Custom photo");
        put("Gasto mensal por categoria", "Monthly spending by category");
        put("Gerenciamento de assinaturas sem conta e sem servidor. Seus dados ficam no aparelho, a menos que você ative um backup.", "Subscription management with no account and no server. Your data stays on your device unless you enable a backup.");
        put("Versão 1.19.1 · Feito por Bmsao", "Version 1.19.1 · Made by Bmsao");
        put("Código aberto, licença MIT. A única coisa que usa internet é verificar se há versão nova; nenhum dado seu é enviado.", "Open source, MIT license. The only thing that uses the internet is checking for a new version; none of your data is sent.");
        put("Site do Kadra", "Kadra website");
        put("Código no GitHub", "Code on GitHub");
        put("Nada para resumir ainda", "Nothing to summarize yet");
        put("Quando você adicionar assinaturas, o Resumo mostra totais por mês e por ano, orçamento, gráfico de pagamentos e as próximas cobranças.", "Once you add subscriptions, Summary shows monthly and yearly totals, budget, a payments chart and upcoming charges.");
        put("Nada encontrado", "Nothing found");
        put("Nenhuma assinatura combina com a busca e o filtro atuais. Confira o nome digitado ou limpe para ver todas.", "No subscription matches the current search and filter. Check the name you typed or clear them to see everything.");
        put("Nenhuma assinatura neste filtro por enquanto. Limpe o filtro para ver todas as assinaturas.", "No subscriptions in this filter yet. Clear the filter to see all subscriptions.");
        put("Limpar busca e filtros", "Clear search and filters");
        put("Gerenciar acesso às notificações", "Manage notification access");
        put("Google Play", "Google Play");
        put("HISTÓRICO DE PAGAMENTOS", "PAYMENT HISTORY");
        put("Histórico de pagamentos", "Payment history");
        put("Idioma", "Language");
        pat("Idioma {0}", "Language {0}");
        pat("Idioma {0}, selecionado", "Language {0}, selected");
        put("Ignorar", "Ignore");
        put("Ilustração do tour", "Tour illustration");
        put("Imagem do resumo salva no local escolhido.", "Summary image saved to the chosen location.");
        put("Imagem salva em Pictures/Kadra.", "Image saved to Pictures/Kadra.");
        put("Importar backup", "Import backup");
        put("Importar extrato (OFX/CSV)", "Import statement (OFX/CSV)");
        pat("Importar {0} assinatura(s)?", "Import {0} subscription(s)?");
        put("Informe o valor, por exemplo 29,90.", "Enter the amount, for example 29.90.");
        put("Informe um limite maior que zero, por exemplo 180,00.", "Enter a limit greater than zero, for example 180.00.");
        put("Informe um valor maior que zero, por exemplo 29,90.", "Enter an amount greater than zero, for example 29.90.");
        put("Jogo", "Game");
        put("Jogos", "Games");
        put("Juntar com as atuais", "Merge with current ones");
        put("Já pago no total", "Total paid so far");
        put("Já tenho um arquivo de backup", "I already have a backup file");
        put("Lance uma cobrança que já aconteceu. A próxima data de cobrança não muda.", "Record a charge that already happened. The next charge date won't change.");
        put("Lançamento atualizado.", "Entry updated.");
        put("Lançamento excluído.", "Entry deleted.");
        put("Lançamentos detalhados", "Detailed entries");
        put("Leitura de notificações: ativada. Cobranças detectadas aparecem na tela inicial para você confirmar.", "Notification reading: on. Detected charges appear on the home screen for you to confirm.");
        put("Lembrete", "Reminder");
        put("Lembrete de vencimento", "Due date reminder");
        put("Ler notificações do banco?", "Read bank notifications?");
        put("Letra inicial", "Initial letter");
        put("Ligado", "On");
        put("Ligar bloqueio", "Turn on lock");
        put("Ligar o bloqueio", "Turn on lock");
        put("Limite por mês (R$)", "Monthly limit (R$)");
        put("Livro", "Book");
        put("Logo do Kadra", "Kadra logo");
        put("Maior valor", "Highest amount");
        put("Maiores categorias", "Top categories");
        put("Maiores categorias:", "Top categories:");
        put("Marcar como paga", "Mark as paid");
        put("Mensal", "Monthly");
        put("Meu resumo no Kadra", "My Kadra summary");
        put("Meu resumo no Kadra\n", "My Kadra summary\n");
        put("Mês anterior", "Previous month");
        put("Música", "Music");
        put("Nada encontrado com esse filtro.", "Nothing found with this filter.");
        put("Nada sai do aparelho. Dá para desligar quando quiser.", "Nothing leaves your device. You can turn it off anytime.");
        put("Nenhum app para compartilhar foi encontrado.", "No sharing app found.");
        put("Nenhum lançamento detalhado ainda", "No detailed entries yet");
        put("Nenhum lançamento detalhado ainda. Registre pagamentos anteriores para completar o histórico.", "No detailed entries yet. Record past payments to complete the history.");
        put("Nenhum pagamento detalhado neste período.", "No detailed payments in this period.");
        put("Nenhuma assinatura ainda", "No subscriptions yet");
        put("Nenhuma assinatura ativa", "No active subscriptions");
        put("Nenhuma assinatura ativa.", "No active subscriptions.");
        put("Nenhuma cobrança ativa neste mês.", "No active charges this month.");
        put("Nenhuma cobrança neste dia. Toque num dia com ponto para ver os vencimentos.", "No charges on this day. Tap a day with a dot to see what's due.");
        put("Nenhuma cobrança recorrente nova encontrada nesse extrato. Tente um período maior (3 meses ou mais) para o padrão aparecer.", "No new recurring charges found in this statement. Try a longer period (3 months or more) for the pattern to appear.");
        put("Neste Android, compartilhe o texto ou atualize para o Android 10+ para enviar a imagem.", "On this version of Android, share the text or update to Android 10+ to send the image.");
        put("No Android 13+, pode ser preciso liberar \"configurações restritas\". O Play Protect também pode avisar.", "On Android 13+, you may need to allow \"restricted settings\". Play Protect may also show a warning.");
        put("No dia, às 9h", "On the day, at 9 AM");
        put("Nome", "Name");
        put("Notas (opcional)", "Notes (optional)");
        put("Notificações do banco e extrato", "Bank notifications and statements");
        put("Nova assinatura", "New subscription");
        put("Nova versão disponível", "New version available");
        pat("Nova versão disponível: {0} ({1}).", "New version available: {0} ({1}).");
        pat("Nova versão disponível: {0}.", "New version available: {0}.");
        put("Novidades", "What's new");
        put("Novidades da atualização", "What's new in this update");
        put("Nunca perca um vencimento", "Never miss a due date");
        put("Nuvem", "Cloud");
        put("Nuvem e apps", "Cloud & apps");
        put("Não confirmado. O bloqueio continua desligado.", "Not confirmed. The lock is still off.");
        put("Não confirmado. O bloqueio continua ligado.", "Not confirmed. The lock is still on.");
        put("Não confirmado. Toque em Desbloquear para tentar de novo.", "Not confirmed. Tap Unlock to try again.");
        put("Não consegui abrir o seletor de arquivos.", "Couldn't open the file picker.");
        put("Não consegui abrir as configurações do Android.", "Couldn't open the Android settings.");
        put("Não consegui abrir as configurações. Você pode baixar pelo navegador.", "Couldn't open settings. You can download it in your browser.");
        put("Não consegui abrir o instalador do Android. Você pode baixar pelo navegador.", "Couldn't open the Android installer. You can download it in your browser.");
        put("Não consegui abrir o navegador.", "Couldn't open the browser.");
        put("Não consegui baixar a atualização. Confira a conexão e tente de novo.", "Couldn't download the update. Check your connection and try again.");
        put("Não consegui exportar o backup.", "I could not export the backup.");
        put("Não consegui gerar a imagem do resumo.", "Couldn't generate the summary image.");
        put("Não consegui gravar nesse local.", "I could not write to that location.");
        put("Não consegui ler essa imagem.", "I could not read that image.");
        put("Não consegui ler o backup desse arquivo. Ele ainda existe na nuvem?", "I could not read the backup from that file. Does it still exist in the cloud?");
        put("Não consegui ler transações desse arquivo. Use um extrato OFX ou CSV do seu banco.", "I could not read transactions from that file. Use an OFX or CSV statement from your bank.");
        put("Não consegui salvar o relatório CSV.", "Couldn't save the CSV report.");
        put("Não consegui salvar a imagem na galeria.", "Couldn't save the image to the gallery.");
        put("Não consegui salvar a imagem.", "I could not save the image.");
        put("Não consegui verificar agora. Confira a conexão e tente de novo.", "Couldn't check right now. Check your connection and try again.");
        put("Não foi possível desfazer este pagamento.", "Couldn't undo this payment.");
        put("Não foi possível salvar este lançamento.", "Couldn't save this entry.");
        put("O Play Protect pode avisar por ser app fora da Play Store.", "Play Protect may warn you because the app is outside the Play Store.");
        put("O Kadra compara o limite com o valor mensal equivalente das assinaturas ativas e avisa no Resumo quando estiver perto ou acima.", "Kadra compares the limit with the monthly equivalent of your active subscriptions and flags it in Summary when you're close or over.");
        pat("O Kadra {0} já saiu (você está na {1}). Baixar e atualizar leva {2} e o Android confirma a instalação por cima, mantendo seus dados.", "Kadra {0} is out (you're on {1}). The download is {2} and Android will ask you to confirm installing it over your current version, keeping your data.");
        pat("O Kadra {0} já saiu (você está na {1}). Baixar e atualizar leva {2} e o Android confirma a instalação por cima, mantendo seus dados.\n\nSimulação: nada será baixado nem instalado.", "Kadra {0} is out (you're on {1}). The download is {2} and Android will ask you to confirm installing it over your current version, keeping your data.\n\nSimulation: nothing will be downloaded or installed.");
        pat("O Kadra {0} já saiu (você está na {1}). Quer abrir a página da release para baixar?", "Kadra {0} is out (you're on {1}). Want to open the release page to download it?");
        pat("O Kadra {0} já saiu (você está na {1}). Quer abrir a página da release para baixar?\n\nSimulação: nada será baixado nem instalado.", "Kadra {0} is out (you're on {1}). Want to open the release page to download it?\n\nSimulation: nothing will be downloaded or installed.");
        put("O arquivo da atualização não foi encontrado. Tente baixar de novo.", "The update file wasn't found. Try downloading it again.");
        put("O bloqueio de tela deste aparelho foi removido. Você pode entrar e o bloqueio do Kadra será desligado.", "This device's screen lock was removed. You can continue and Kadra's lock will be turned off.");
        put("O endereço de download não é o oficial da release, então nada foi baixado.", "The download address isn't the official one from the release, so nothing was downloaded.");
        put("O extrato é analisado no aparelho: o Kadra encontra cobranças recorrentes e sugere o cadastro.", "The statement is analyzed on your device: Kadra finds recurring charges and suggests adding them.");
        pat("O lançamento de {0} em {1} será removido e a próxima cobrança volta para {2}.", "The {0} entry from {1} will be removed and the next charge goes back to {2}.");
        pat("Ordenar: {0}", "Sort: {0}");
        put("Orçamento mensal", "Monthly budget");
        put("Orçamento mensal removido.", "Monthly budget removed.");
        put("Orçamento mensal salvo.", "Monthly budget saved.");
        put("Orçamento salvo. Suas assinaturas já passam do limite.", "Budget saved. Your subscriptions are already over the limit.");
        put("Outro", "Other");
        put("Outros", "Other");
        put("PRÓXIMA COBRANÇA", "NEXT CHARGE");
        put("Pagamento anterior registrado.", "Past payment recorded.");
        pat("Pagamento desfeito. Próxima cobrança em {0}.", "Payment undone. Next charge on {0}.");
        put("Pagamentos (CSV)", "Payments (CSV)");
        put("Pagamentos nos últimos 12 meses", "Payments in the last 12 months");
        put("Pagamentos registrados", "Payments recorded");
        put("Para atualizar pelo app, o Android precisa da sua permissão para o Kadra instalar apps. Ative \"Permitir desta fonte\" e volte: o download continua sozinho.", "To update in the app, Android needs your permission for Kadra to install apps. Turn on \"Allow from this source\" and come back: the download resumes on its own.");
        put("Pausada", "Paused");
        put("Pausadas", "Paused");
        put("Pausar", "Pause");
        put("Pedir digital ao abrir o app", "Ask for fingerprint when opening the app");
        put("Permitir avisos", "Allow notifications");
        put("Permitir instalar a atualização", "Allow installing the update");
        pat("Perto do limite: faltam {0}.", "Close to the limit: {0} left.");
        put("Pet", "Pet");
        put("Peça sua digital, rosto ou a senha do aparelho ao abrir o Kadra. Fica desligado até você ligar.", "Require your fingerprint, face or device password to open Kadra. It stays off until you turn it on.");
        put("Pix", "Pix");
        put("Play", "Play");
        put("Por ano", "Per year");
        put("Por forma de pagamento", "By payment method");
        put("Por mês", "Per month");
        put("Português, English ou do sistema", "Portuguese, English or system");
        put("Preencha e a gente lembra você", "Fill it in and we'll remind you");
        put("Primeira vez por aqui?", "First time here?");
        put("Produtividade", "Productivity");
        put("Progresso do download da atualização", "Update download progress");
        put("Próxima cobrança", "Next charge");
        pat("Próxima cobrança estimada: {0}", "Estimated next charge: {0}");
        pat("Próxima cobrança seria em {0}", "Next charge would be on {0}");
        pat("Próxima cobrança: {0} — {1} ({2}, {3})\n", "Next charge: {0} — {1} ({2}, {3})\n");
        put("Próximas cobranças", "Upcoming charges");
        put("Próximo", "Next");
        put("Próximo mês", "Next month");
        put("Próximos 30 dias", "Next 30 days");
        pat("Próximos {0} dias", "Next {0} days");
        put("Pular tour", "Skip tour");
        put("Quando houver versão nova, dá para baixar e atualizar direto pelo app: o Kadra baixa o APK oficial da release e o Android pede a sua confirmação para instalar por cima, mantendo seus dados. Na primeira vez o Android pede para permitir que o Kadra instale apps; ele só pede isso quando você toca em atualizar. Se o arquivo não tiver a assinatura oficial, o próprio Android recusa a instalação.", "When a new version is available, you can download and update right in the app: Kadra downloads the official APK from the release and Android asks you to confirm installing it over the current version, keeping your data. The first time, Android asks you to allow Kadra to install apps; it only asks when you tap update. If the file doesn't have the official signature, Android itself will refuse to install it.");
        put("Quanto vai sair", "How much is going out");
        put("Quer fazer um tour rápido, de menos de um minuto, para conhecer o Kadra?", "Want a quick tour, under a minute, to get to know Kadra?");
        put("Raio", "Bolt");
        put("Assinaturas (CSV)", "Subscriptions (CSV)");
        put("Assinaturas e pagamentos em planilha", "Subscriptions and payments as a spreadsheet");
        put("Ainda não há assinaturas para exportar.", "There are no subscriptions to export yet.");
        put("Ainda não há pagamentos no histórico para exportar.", "There are no payments in the history to export yet.");
        put("Exportação cancelada.", "Export cancelled.");
        put("Salve um arquivo CSV para abrir em planilha. O de assinaturas traz nome, valor, ciclo, próxima cobrança, categoria, forma de pagamento, status e totais; o de pagamentos traz cada pagamento do histórico, com data e valor. Suas notas não entram.", "Save a CSV file to open in a spreadsheet. The subscriptions one includes name, price, cycle, next charge, category, payment method, status and totals; the payments one includes every payment in the history, with date and amount. Your notes are not included.");
        put("Reativar", "Reactivate");
        put("Lembretes, calendário e widget mostram o que vence. No dia 1º, um resumo conta quanto saiu no mês anterior.", "Reminders, calendar and widget show what is due. On the 1st, a summary tells you what went out last month.");
        put("Relatório CSV", "CSV report");
        pat("Relatório exportado com {0} assinatura(s).", "Report exported with {0} subscription(s).");
        pat("Relatório exportado com {0} pagamento(s).", "Report exported with {0} payment(s).");
        put("Registrar pagamento", "Record payment");
        put("Registrar pagamento anterior", "Record a past payment");
        put("Registre pagamentos anteriores no histórico de uma assinatura para o gráfico ganhar forma. Pagamentos antigos sem lançamento detalhado não entram.", "Record past payments in a subscription's history to bring the chart to life. Older payments without a detailed entry aren't included.");
        put("Remover orçamento", "Remove budget");
        put("Kadra bloqueado", "Kadra is locked");
        pat("Kadra {0} · {1} de {2}", "Kadra {0} · {1} of {2}");
        pat("Kadra {0} · {1} de {2} ({3}%)", "Kadra {0} · {1} of {2} ({3}%)");
        put("Restaurar daqui", "Restore from here");
        pat("Restaurar {0} assinatura(s)?", "Restore {0} subscription(s)?");
        put("Resumo", "Summary");
        put("Reveja o passo a passo rápido de como o Kadra funciona.", "Review the quick walkthrough of how Kadra works.");
        put("Rever a apresentação", "See the intro again");
        put("Salvar assinatura", "Save subscription");
        put("Salvar automaticamente ao alterar assinaturas", "Save automatically when subscriptions change");
        put("Salvar lançamento", "Save entry");
        put("Salvar orçamento", "Save budget");
        put("Saúde", "Health");
        put("Se recusar, o app continua funcionando; só não avisa.", "If you decline, the app keeps working; it just won't notify you.");
        put("Sem a permissão de instalar, o Kadra não consegue atualizar pelo app. Você pode baixar pelo navegador em Ajustes → Atualizações.", "Without permission to install, Kadra can't update from within the app. You can download it in your browser under Settings → Updates.");
        put("Sem propaganda e sem avisos de outras coisas.", "No ads and no notifications about anything else.");
        put("Semanal", "Weekly");
        put("Semestral", "Every 6 months");
        put("Simulação: abriria as configurações de acesso às notificações.", "Simulation: would open the notification access settings.");
        put("Simulação: abriria as configurações de instalação.", "Simulation: would open the install settings.");
        put("Simulação: nada foi baixado nem instalado.", "Simulation: nothing was downloaded or installed.");
        put("Simulação: o navegador não foi aberto.", "Simulation: the browser wasn't opened.");
        put("Simulação: pediria a permissão ao Android.", "Simulation: would request the permission from Android.");
        put("Segurança", "Security");
        put("Seus dados", "Your data");
        put("Sobre", "About");
        put("Sobre o app", "About the app");
        put("Status", "Status");
        put("Streaming", "Streaming");
        put("Suas assinaturas num lugar só", "All your subscriptions in one place");
        put("Substituir tudo", "Replace everything");
        put("Só lançamentos do histórico entram no gráfico.", "Only history entries are included in the chart.");
        put("Só o APK oficial da release é baixado.", "Only the official release APK is downloaded.");
        put("TOTAL POR MÊS", "TOTAL PER MONTH");
        put("TV", "TV");
        put("Tema", "Theme");
        pat("Tema {0}", "Theme {0}");
        pat("Tema {0}, selecionado", "Theme {0}, selected");
        pat("Teste acaba {0} · {1}", "Trial ends {0} · {1}");
        pat("Teste acabou · {0} · {1}", "Trial ended · {0} · {1}");
        pat("Teste grátis acabando: {0}", "Free trial ending: {0}");
        put("Texto ou imagem com os totais", "Text or image with your totals");
        put("Todas", "All");
        put("Toque numa barra para ver o mês", "Tap a bar to see the month");
        put("Toque para cadastrar a primeira", "Tap to add your first one");
        put("Total já pago", "Total paid so far");
        pat("Total por ano: {0}\n", "Total per year: {0}\n");
        pat("Total por mês: {0}", "Total per month: {0}");
        pat("Total por mês: {0}\n", "Total per month: {0}\n");
        put("Tour inicial", "Welcome tour");
        put("Trabalho", "Work");
        put("Trimestral", "Quarterly");
        put("Trocar foto", "Change photo");
        put("Trocar local", "Change location");
        put("Use “Registrar pagamento anterior” para lançar cobranças que já aconteceram. Isso não muda a próxima data de cobrança.", "Use “Record a past payment” to add charges that have already happened. This doesn't change the next charge date.");
        put("Valor da cobrança (R$)", "Charge amount (R$)");
        put("Valor mensal equivalente", "Equivalent monthly amount");
        pat("Valor mudou: era {0}, veio {1}. Confirmar atualiza o cadastro.", "Amount changed: it was {0}, now it is {1}. Confirming updates the subscription.");
        put("Valor pago (R$)", "Amount paid (R$)");
        put("Variação desde o 1º lançamento", "Change since the 1st entry");
        put("Veja o total por mês e por ano, a próxima cobrança e se você está dentro do orçamento mensal.", "See your monthly and yearly totals, your next charge and whether you are within your monthly budget.");
        put("Veja para onde o dinheiro vai", "See where your money goes");
        put("Vencimento", "Due date");
        put("Vencimentos", "Due dates");
        put("Ver histórico completo", "View full history");
        put("Ver o tour", "View the tour");
        put("Verificar agora", "Check now");
        put("Verificar automaticamente (1 vez por dia)", "Check automatically (once a day)");
        put("Verificar novas versões", "Check for new versions");
        pat("Versão instalada: {0}. O Kadra consulta a release mais recente no GitHub e avisa se houver uma nova. É a única coisa que usa internet, e nenhum dado seu é enviado.", "Installed version: {0}. Kadra checks the latest release on GitHub and lets you know if there's a new one. It's the only thing that uses the internet, and none of your data is sent.");
        put("Viagem", "Travel");
        put("Você atingiu o limite do orçamento.", "You've reached your budget limit.");
        put("Você economiza", "You're saving");
        pat("Você já está na versão mais recente ({0}).", "You're already on the latest version ({0}).");
        put("Você pode juntar com as atuais ou substituir tudo pelo backup.", "You can merge with your current ones or replace everything with the backup.");
        put("Você pode juntar com as atuais ou substituir tudo.", "You can merge with your current ones or replace everything.");
        put("Você pode rever quando quiser, em Ajustes → Tour inicial.", "You can replay it anytime under Settings → Welcome tour.");
        put("Voltar", "Back");
        pat("\n- {0}: {1}/mês", "\n- {0}: {1}/month");
        put("abr", "Apr");
        put("abril", "April");
        put("ago", "Aug");
        put("agosto", "August");
        put("amanhã", "tomorrow");
        put("cobrança", "charge");
        put("com as assinaturas canceladas", "with cancelled subscriptions");
        pat("de {0}", "of {0}");
        put("dez", "Dec");
        put("dezembro", "December");
        pat("em {0} dias", "in {0} days");
        put("fev", "Feb");
        put("fevereiro", "February");
        put("hoje", "today");
        put("jan", "Jan");
        put("janeiro", "January");
        put("jul", "Jul");
        put("julho", "July");
        put("jun", "Jun");
        put("junho", "June");
        put("mai", "May");
        put("maio", "May");
        put("mar", "Mar");
        put("março", "March");
        put("nov", "Nov");
        put("novembro", "November");
        put("nunca", "never");
        put("out", "Oct");
        put("outubro", "October");
        pat("por {0}", "per {0}");
        put("set", "Sep");
        put("setembro", "September");
        put("vence amanhã", "due tomorrow");
        put("vence hoje", "due today");
        put("vencida há 1 dia", "overdue by 1 day");
        pat("vencida há {0} dias", "overdue by {0} days");
        pat("{0} (cópia)", "{0} (copy)");
        pat("{0} adicionada.", "{0} added.");
        pat("{0} ativas · {1} pausadas · {2} canceladas", "{0} active · {1} paused · {2} cancelled");
        pat("{0} cancelada. Ela sai dos totais.", "{0} cancelled. It no longer counts toward totals.");
        pat("{0} cobrança", "{0} charge");
        pat("{0} cobrança(s) recorrente(s) encontrada(s)", "{0} recurring charge(s) found");
        pat("{0} cobranças", "{0} charges");
        pat("{0} de {1}: {2} em pagamentos", "{0} {1}: {2} in payments");
        pat("{0} dia antes, às 9h", "{0} day before, at 9 AM");
        pat("{0} dias antes, às 9h", "{0} days before, at 9 AM");
        pat("{0} excluída.", "{0} deleted.");
        pat("{0} restaurada.", "{0} restored.");
        pat("{0} no dia", "{0} for the day");
        pat("{0} paga. Próxima cobrança em {1}. Para desfazer, abra o histórico dela.", "{0} paid. Next charge on {1}. To undo, open its history.");
        pat("{0} pagamento", "{0} payment");
        pat("{0} pagamento antigo entra no total, mas não tem lançamento detalhado para mostrar por ano.", "{0} older payment counts toward the total, but has no detailed entry to show by year.");
        pat("{0} pagamento antigo entra no total, sem lançamento detalhado.", "{0} older payment counts toward the total, with no detailed entry.");
        pat("{0} pagamentos", "{0} payments");
        pat("{0} pagamentos antigos entram no total, mas não têm lançamento detalhado para mostrar por ano.", "{0} older payments count toward the total, but have no detailed entry to show by year.");
        pat("{0} pagamentos antigos entram no total, sem lançamento detalhado.", "{0} older payments count toward the total, with no detailed entry.");
        pat("{0} pausada.", "{0} paused.");
        pat("{0} por ano  ·  {1} ativa  ·  {2} nos próximos 30 dias", "{0} per year  ·  {1} active  ·  {2} in the next 30 days");
        pat("{0} por ano  ·  {1} ativas  ·  {2} nos próximos 30 dias", "{0} per year  ·  {1} active  ·  {2} in the next 30 days");
        pat("{0} por ano · {1} ativa", "{0} per year · {1} active");
        pat("{0} por ano · {1} ativas", "{0} per year · {1} active");
        pat("{0} reativada.", "{0} reactivated.");
        pat("{0} salva.", "{0} saved.");
        pat("{0} · Cancelada", "{0} · Cancelled");
        pat("{0} · Pausada", "{0} · Paused");
        pat("{0} · Teste grátis", "{0} · Free trial");
        pat("{0} · teste grátis", "{0} · free trial");
        pat("{0} · {1} cobranças no extrato", "{0} · {1} charges in statement");
        pat("{0} · {1}\n\nO total já pago e a contagem de pagamentos serão ajustados.", "{0} · {1}\n\nThe total paid so far and the payment count will be adjusted.");
        pat("{0} — toque para revisar no Kadra", "{0} — tap to review in Kadra");
        pat("{0}, hoje, sem cobranças", "{0}, today, no charges");
        pat("{0}, hoje, {1} cobrança de {2}", "{0}, today, {1} charge for {2}");
        pat("{0}, hoje, {1} cobranças somando {2}", "{0}, today, {1} charges totaling {2}");
        pat("{0}, sem cobranças", "{0}, no charges");
        pat("{0}, {1} cobrança de {2}", "{0}, {1} charge for {2}");
        pat("{0}, {1} cobranças somando {2}", "{0}, {1} charges totaling {2}");
        pat("{0}/mês", "{0}/month");
        put("Reserva para cobranças grandes", "Reserve for large charges");
        put("Guarde esse valor todo mês para as cobranças trimestrais, semestrais e anuais não pesarem de uma vez.", "Set this amount aside every month so quarterly, semiannual and yearly charges do not hit all at once.");
        put("Contar a reserva no orçamento", "Count the reserve in the budget");
        put("O total mensal já inclui a parte mensal dos planos grandes. Ligando, o orçamento mostra essa reserva separada, pelo valor da próxima cobrança.", "The monthly total already includes the monthly share of large plans. Turning this on shows that reserve separately in the budget, at the next charge amount.");
        pat("Inclui a reserva de {0}/mês para as cobranças grandes.", "Includes the {0}/month reserve for large charges.");
        pat("{0} · {1} · sua parte {2}", "{0} · {1} · your share {2}");
        put("Exportar tudo", "Export everything");
        put("Backup e CSVs num arquivo só", "Backup and CSVs in a single file");
        put("Um único arquivo .zip com o backup (para importar de volta), o CSV de assinaturas e o CSV de pagamentos. Bom para trocar de celular ou guardar tudo junto. Suas notas só vão no backup, nunca nos CSVs.", "A single .zip file with the backup (to import back), the subscriptions CSV and the payments CSV. Handy for switching phones or keeping everything together. Your notes only go in the backup, never in the CSVs.");
        put("Exportar tudo (.zip)", "Export everything (.zip)");
        put("Não consegui montar o arquivo de exportação.", "Could not build the export file.");
        put("Não consegui salvar o arquivo de exportação.", "Could not save the export file.");
        pat("Tudo exportado: backup e CSVs de {0} assinatura(s).", "Everything exported: backup and CSVs for {0} subscription(s).");
        put("Ícone", "Icon");
        put("Último pagamento", "Last payment");
    }

    private static void put(String pt, String en) { EXACT.put(pt, en); }

    /** Padrao com {0},{1}... para textos com partes dinamicas. */
    private static void pat(String ptPattern, String enPattern) {
        StringBuilder rx = new StringBuilder("^");
        String[] parts = ptPattern.split("\\{\\d+\\}", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) rx.append("(.+?)");
            rx.append(Pattern.quote(parts[i]));
        }
        rx.append("$");
        PATTERNS.add(new Object[]{
                Pattern.compile(rx.toString(), Pattern.DOTALL), enPattern,
                ptPattern.length()});
    }

    /**
     * Traduz um texto de exibicao ja montado. Fora do ingles, devolve
     * como esta. Ordem: exato, padroes dinamicos, substituicoes de
     * fragmentos conhecidos (categorias/pagamentos/ciclos dentro de
     * textos compostos) e, por fim, o texto original.
     */
    private static boolean patternsSorted = false;

    public static String tr(String s) {
        if (!english || s == null || s.isEmpty()) return s;
        if (!patternsSorted) {
            // Mais especificos primeiro (ex.: com percentual antes do
            // padrao simples), para nao casar o generico antes da hora.
            PATTERNS.sort((a, b) -> Integer.compare(
                    (Integer) b[2], (Integer) a[2]));
            patternsSorted = true;
        }
        String hit = EXACT.get(s);
        if (hit != null) return hit;
        for (Object[] p : PATTERNS) {
            Matcher m = ((Pattern) p[0]).matcher(s);
            if (m.matches()) {
                String out = (String) p[1];
                for (int i = 1; i <= m.groupCount(); i++)
                    out = out.replace("{" + (i - 1) + "}",
                            tr(m.group(i)));
                return out;
            }
        }
        String out = s;
        // Fragmentos canonicos dentro de textos compostos.
        for (String[] pair : CATEGORY_EN)
            if (!pair[0].equals(pair[1]))
                out = out.replace(pair[0], pair[1]);
        for (String[] pair : PAYMENT_EN)
            if (!pair[0].equals(pair[1]))
                out = out.replace(pair[0], pair[1]);
        out = out.replace("/mês", "/month").replace("/ano", "/year")
                .replace("/semana", "/week")
                .replace("/trimestre", "/quarter")
                .replace("/semestre", "/6 months")
                .replace("por mês", "per month")
                .replace("por ano", "per year")
                .replace("por semana", "per week")
                .replace("por trimestre", "per quarter")
                .replace("por semestre", "per 6 months");
        return out;
    }
}
