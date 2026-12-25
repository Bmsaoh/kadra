package com.bmsao.renova;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.KeyguardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Kadra: gerenciamento de assinaturas.
 * Lista com busca/filtros/ordenacao, formulario completo, resumo com
 * graficos por categoria, lembretes de vencimento e backup em JSON.
 * Tudo fica no aparelho; internet so para o backup na nuvem
 * opcional. Sem emojis na interface.
 */
public class MainActivity extends Activity {

    private static final int REQ_EXPORT = 101;
    private static final int REQ_IMPORT = 102;
    private static final int REQ_NOTIF = 103;
    private static final int REQ_STATEMENT = 104;
    private static final int REQ_ICON_PHOTO = 105;
    private static final int REQ_CLOUD_FILE = 106;
    private static final int REQ_CLOUD_OPEN = 107;
    private static final int REQ_KEYGUARD = 108;
    private static final int REQ_SHARE_IMAGE = 109;
    private static final int REQ_CSV_SUBS = 110;
    private static final int REQ_CSV_PAYMENTS = 111;
    private static final int REQ_EXPORT_ALL = 112;
    private boolean entranceDone;
    private double lastMonthlyShown = -1;
    private Sub pendingDraft;
    private Sub pendingExisting;
    private Runnable captureForm;
    private Runnable refreshIcons;
    private boolean scrollToIcons;

    private static int BG = Color.parseColor("#0B0E14");
    private static int SURFACE = Color.parseColor("#151A24");
    private static int SURFACE2 = Color.parseColor("#1C2330");
    private static int TEXT = Color.parseColor("#F2F5F9");
    private static int MUTED = Color.parseColor("#9AA6B5");
    private static int ACCENT = Color.parseColor("#8B5CF6");
    private static int GREEN = Color.parseColor("#22C55E");
    private static int AMBER = Color.parseColor("#F59E0B");
    private static int RED = Color.parseColor("#EF4444");
    private static int BORDER = Color.parseColor("#2A3446");
    private static int MINT = Color.parseColor("#34E6AA");
    private static int MINT_BG = Color.parseColor("#10201C");
    private static int MINT_BORDER = Color.parseColor("#18503E");
    private static int VIOLET_D = Color.parseColor("#4C1D95");

    private static final int[] PALETTE = {
            Color.parseColor("#8B5CF6"), Color.parseColor("#E50914"),
            Color.parseColor("#1DB954"), Color.parseColor("#38BDF8"),
            Color.parseColor("#F59E0B"), Color.parseColor("#EC4899"),
            Color.parseColor("#14B8A6"), Color.parseColor("#F97316")};

    private static final String[][] SUGGESTIONS = {
            {"Netflix", "Streaming"}, {"Spotify", "Música"},
            {"Crunchyroll", "Streaming"}, {"YouTube Premium", "Streaming"},
            {"Game Pass", "Jogos"}, {"Google One", "Nuvem e apps"}};

    private Store store;
    private List<Sub> subs = new ArrayList<>();
    private int tab = 0;              // 0 assinaturas, 1 resumo, 2 ajustes
    private int lastShownTab = -1;    // p/ transicao de aba na direcao certa
    private int settingsPage = -1;
    private View dialogOrigin;   // card tocado, p/ o dialogo crescer dele    // -1 lista, 0..4 sub-telas
    private int statusFilter = -1;    // -1 todas
    private int sort = Sub.SORT_DUE;
    private String query = "";
    private boolean formOpen = false;
    private boolean historyOpen = false;
    private long historySubId = -1;
    private boolean tourOpen = false;
    private final android.os.Handler autoSyncHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable autoSyncRunnable;
    private int tourStep = 0;
    private int summaryChartSelected = 11;
    private int summaryCalendarOffset = 0;
    private boolean lightTheme = false;
    private boolean unlocked = false;
    private boolean postUnlockDone = false;
    private boolean authInProgress = false;
    private boolean lockPromptPending = false;
    private Runnable authSuccess;
    private Runnable authFailure;
    private TextView lockStatus;
    private byte[] pendingShareImage;
    private String pendingCsv;
    private int pendingCsvCount;
    private byte[] pendingExportAll;
    private int pendingExportAllCount;
    // Atualizacao conhecida (release mais nova ja vista na checagem).
    private String knownUpdateTag;
    private String knownUpdateUrl;
    private String knownAssetUrl;
    private long knownAssetSize;
    private String knownUpdateNotes;
    private boolean awaitingInstallPermission;
    private boolean updateDownloading;
    private volatile boolean updateCancel;
    private volatile java.net.HttpURLConnection updateConnection;
    private long summaryCalendarSelectedDay = -1;
    private LinearLayout listContainer;
    // Desfazer excluir/cancelar: a acao ja foi persistida; a barra so
    // oferece reverter por alguns segundos. Fechar o app nao perde nem
    // duplica nada: sem tocar em Desfazer, vale o estado ja salvo.
    private Sub undoSub;
    private int undoIndex = -1;
    private int undoPrevStatus = -1;
    private long undoPrevPausedUntil = -1;
    private boolean undoIsDelete;
    private String undoMessage;
    private long undoExpiryMs;
    private View undoBarView;
    private final android.os.Handler undoHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable undoExpireRunnable;

    // ------------------------------------------------------------ ciclo de vida

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        applyLanguage();
        applyTheme();
        loadSubs();
        Reminders.ensureChannel(this);
        Reminders.rescheduleAll(this, subs);
        RenovaWidget.updateAll(this);
        if (store.biometricLock()) {
            showLockScreen();
            lockPromptPending = true;
        } else {
            unlocked = true;
            afterUnlock();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        loadSubs();
        if (!unlocked) return;
        showMain();
        handleOpenIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store != null) { applyLanguage(); applyTheme(); }
        if (!unlocked && lockPromptPending && !authInProgress) {
            lockPromptPending = false;
            promptUnlock();
        }
        // Marcar como paga pela notificacao muda os dados fora da tela.
        if (store != null && unlocked && !formOpen && !tourOpen
                && !historyOpen) {
            loadSubs();
            showMain();
        }
        if (awaitingInstallPermission && unlocked) {
            awaitingInstallPermission = false;
            if (canInstallUpdates()) {
                startUpdateDownload();
            } else {
                toast("Sem a permissão de instalar, o Kadra não "
                        + "consegue atualizar pelo app. Você pode "
                        + "baixar pelo navegador em Ajustes → "
                        + "Atualizações.");
            }
        }
    }

    /**
     * Widget/notificacao: abre direto os detalhes da cobranca tocada.
     * Atalho do launcher (segurar o icone): nova assinatura, resumo ou
     * proxima cobranca. So roda depois do desbloqueio (afterUnlock /
     * onNewIntent desbloqueado), como widget e notificacao.
     * Retorna true quando um atalho foi tratado.
     */
    private boolean handleOpenIntent(Intent intent) {
        if (intent == null) return false;
        String shortcut = intent.getStringExtra("shortcut_action");
        if (shortcut != null) {
            intent.removeExtra("shortcut_action");
            if ("new".equals(shortcut)) {
                tab = 0;
                settingsPage = -1;
                showMain();
                showForm(null, null, null);
            } else if ("summary".equals(shortcut)) {
                tab = 1;
                settingsPage = -1;
                showMain();
            } else if ("next".equals(shortcut)) {
                tab = 0;
                settingsPage = -1;
                showMain();
                Sub next = Sub.nextDue(subs, Sub.today());
                if (next != null) showDetail(next);
                else toast("Nenhuma cobrança próxima por aqui. "
                        + "Cadastre uma assinatura para começar.");
            }
            return true;
        }
        if (intent.getBooleanExtra(Reminders.EXTRA_OPEN_SUMMARY, false)) {
            intent.removeExtra(Reminders.EXTRA_OPEN_SUMMARY);
            tab = 1;
            settingsPage = -1;
            showMain();
            return true;
        }
        long subId = intent.getLongExtra(Reminders.EXTRA_OPEN_SUB_ID, -1);
        if (subId < 0) return false;
        intent.removeExtra(Reminders.EXTRA_OPEN_SUB_ID);
        Sub target = byId(subId);
        if (target != null) showDetail(target);
        return false;
    }


    @Override
    public void onBackPressed() {
        if (!unlocked) {
            moveTaskToBack(true);
        } else if (tourOpen) {
            if (tourStep > 0) showTour(Tour.prev(tourStep), -1);
            else finishTour(false);
        } else if (historyOpen) {
            Sub s = byId(historySubId);
            showMain();
            if (s != null) showDetail(s);
        } else if (formOpen) showMain();
        else if (tab == 2 && settingsPage >= 0) {
            settingsPage = -1;
            showMain();
        }
        else super.onBackPressed();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean wasLight = lightTheme;
        boolean wasEnglish = I18n.isEnglish();
        applyLanguage();
        applyTheme();
        boolean changed = wasLight != lightTheme
                || wasEnglish != I18n.isEnglish();
        if (changed && unlocked && !formOpen && !tourOpen
                && !historyOpen) showMain();
        else if (changed && !unlocked) showLockScreen();
    }

    /** Idioma resolvido da preferencia + sistema; aplicado na hora. */
    private void applyLanguage() {
        if (store == null) return;
        String sys = getResources().getConfiguration()
                .getLocales().get(0).getLanguage();
        I18n.setEnglish(I18n.resolveEnglish(store.languageMode(), sys));
    }

    /** Depois do desbloqueio (ou direto, sem bloqueio): tela inicial. */
    private void afterUnlock() {
        showMain();
        boolean shortcutHandled = handleOpenIntent(getIntent());
        if (!postUnlockDone) {
            postUnlockDone = true;
            // Atalho ja levou a pessoa a uma tela: nao interromper com
            // o convite do tour nesta abertura.
            if (!shortcutHandled) maybeAskTour();
            maybeOfferPauseReturn();
            maybeCheckUpdate();
        }
    }

    private boolean pauseOfferShown;

    /** Pausa com data vencida: oferece reativar ao abrir (uma vez). */
    private void maybeOfferPauseReturn() {
        if (pauseOfferShown) return;
        for (Sub s : subs) {
            if (!s.pauseReturnDue(Sub.today())) continue;
            pauseOfferShown = true;
            LinearLayout shell = dialogShell();
            shell.addView(text("Pausa acabando: " + s.name, 20, TEXT, true));
            gap(shell, 8);
            shell.addView(text("Você pausou até "
                    + Sub.dateLabel(s.pausedUntilDay)
                    + ". Quer reativar a assinatura?", 15, MUTED, false));
            gap(shell, 18);
            final AlertDialog[] holder = new AlertDialog[1];
            Button reactivate = button("Reativar", ACCENT, Color.WHITE);
            reactivate.setLayoutParams(matchWrap());
            reactivate.setOnClickListener(v -> {
                s.reactivate(Sub.today());
                persist();
                dismissAnimated(holder[0]);
                toast(s.name + " reativada.");
                showMain();
            });
            shell.addView(reactivate);
            gap(shell, 10);
            Button keep = button("Manter pausada", SURFACE2, TEXT);
            keep.setLayoutParams(matchWrap());
            keep.setOnClickListener(v -> {
                s.pausedUntilDay = -1;
                persist();
                dismissAnimated(holder[0]);
                showMain();
            });
            shell.addView(keep);
            holder[0] = styledDialog(scrollableDialogContent(shell));
            holder[0].show();
            return;
        }
    }

    /** Aplica a paleta clara ou escura conforme a preferencia. */
    private void applyTheme() {
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        lightTheme = store != null
                && Sub.resolveLightTheme(store.themeMode(), night);
        if (lightTheme) {
            BG = Color.parseColor("#F5F6FA");
            SURFACE = Color.parseColor("#FFFFFF");
            SURFACE2 = Color.parseColor("#ECEFF5");
            TEXT = Color.parseColor("#141A26");
            MUTED = Color.parseColor("#556274");
            ACCENT = Color.parseColor("#7C3AED");
            GREEN = Color.parseColor("#15803D");
            AMBER = Color.parseColor("#B45309");
            RED = Color.parseColor("#DC2626");
            BORDER = Color.parseColor("#DCE2EC");
            MINT = Color.parseColor("#0B8A5F");
            MINT_BG = Color.parseColor("#E2F6EE");
            MINT_BORDER = Color.parseColor("#9ADFC4");
            VIOLET_D = Color.parseColor("#5B21B6");
        } else {
            BG = Color.parseColor("#0B0E14");
            SURFACE = Color.parseColor("#151A24");
            SURFACE2 = Color.parseColor("#1C2330");
            TEXT = Color.parseColor("#F2F5F9");
            MUTED = Color.parseColor("#9AA6B5");
            ACCENT = Color.parseColor("#8B5CF6");
            GREEN = Color.parseColor("#22C55E");
            AMBER = Color.parseColor("#F59E0B");
            RED = Color.parseColor("#EF4444");
            BORDER = Color.parseColor("#2A3446");
            MINT = Color.parseColor("#34E6AA");
            MINT_BG = Color.parseColor("#10201C");
            MINT_BORDER = Color.parseColor("#18503E");
            VIOLET_D = Color.parseColor("#4C1D95");
        }
        TourArtView.applyTheme(lightTheme);
        android.view.Window window = getWindow();
        if (window != null) {
            window.setStatusBarColor(BG);
            window.setNavigationBarColor(BG);
            window.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(BG));
            int flags = lightTheme
                    ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                    : 0;
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private int dialogTheme() {
        return lightTheme
                ? android.R.style.Theme_Material_Light_Dialog_Alert
                : android.R.style.Theme_Material_Dialog_Alert;
    }

    private void styleCheckBox(CheckBox box) {
        box.setTextColor(TEXT);
        box.setButtonTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ACCENT, MUTED}));
    }

    /** Carrega e aplica reajustes programados cuja data chegou. */
    private void loadSubs() {
        subs = store.load();
        if (Sub.applyScheduledPrices(subs, Sub.today()) > 0) {
            store.save(subs);
            Reminders.rescheduleAll(this, subs);
            RenovaWidget.updateAll(this);
        }
    }

    private void persist() {
        store.save(subs);
        scheduleAutoSync();
        Reminders.rescheduleAll(this, subs);
        RenovaWidget.updateAll(this);
    }

    private Sub byId(long id) {
        for (Sub s : subs) if (s.id == id) return s;
        return null;
    }

    // ------------------------------------------------------------ helpers de UI

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable roundedStroke(int color, int radiusDp, int strokeColor) {
        GradientDrawable g = rounded(color, radiusDp);
        g.setStroke(Math.max(1, dp(1)), strokeColor);
        return g;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(I18n.tr(s));
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    private LinearLayout column(int paddingDp) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(paddingDp), dp(paddingDp), dp(paddingDp), dp(paddingDp));
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    private void gap(LinearLayout parent, int hDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(hDp)));
        parent.addView(v);
    }

    private Button button(String label, int bg, int fg) {
        Button b = makeButton(label, bg, fg);
        pressable(b);
        return b;
    }

    private Button makeButton(String label, int bg, int fg) {
        Button b = new Button(this);
        b.setText(I18n.tr(label));
        b.setTextSize(15);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setBackground(bg == SURFACE2 ? roundedStroke(bg, 16, BORDER)
                : rounded(bg, 16));
        b.setMinHeight(dp(52));
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setStateListAnimator(null);
        return b;
    }

    private TextView chip(String label, boolean selected) {
        TextView t = text(label, 14, selected ? Color.WHITE : MUTED, selected);
        t.setBackground(selected ? rounded(ACCENT, 999)
                : roundedStroke(SURFACE, 999, BORDER));
        t.setPadding(dp(16), dp(10), dp(16), dp(10));
        t.setMinHeight(dp(48));
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(8), 0);
        t.setLayoutParams(lp);
        t.setClickable(true);
        pressable(t);
        return t;
    }

    /** Chips quebrando em linhas, sem vazar para fora da tela. */
    private LinearLayout chipRow(List<TextView> chips) {
        return chipWrap(chips, 3);
    }

    private LinearLayout chipWrap(List<TextView> chips, int perRow) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout current = null;
        for (int i = 0; i < chips.size(); i++) {
            if (i % perRow == 0) {
                current = row();
                if (i > 0) {
                    LinearLayout.LayoutParams lp = matchWrap();
                    lp.setMargins(0, dp(8), 0, 0);
                    current.setLayoutParams(lp);
                }
                outer.addView(current);
            }
            current.addView(chips.get(i));
        }
        return outer;
    }

    private EditText input(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(I18n.tr(hint));
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(16);
        e.setInputType(inputType);
        e.setBackground(roundedStroke(SURFACE, 16, BORDER));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setLayoutParams(matchWrap());
        e.setMinHeight(dp(52));
        e.setContentDescription(I18n.tr(hint));
        return e;
    }

    private Spinner spinner(String[] items, int selected) {
        String[] shown = new String[items.length];
        for (int i = 0; i < items.length; i++) shown[i] = I18n.tr(items[i]);
        items = shown;
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int pos, View convert, ViewGroup parent) {
                TextView v = (TextView) super.getView(pos, convert, parent);
                v.setTextColor(TEXT);
                return v;
            }
            @Override
            public View getDropDownView(int pos, View convert,
                                        ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(
                        pos, convert, parent);
                v.setTextColor(TEXT);
                v.setBackgroundColor(SURFACE);
                v.setPadding(dp(16), dp(14), dp(16), dp(14));
                return v;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setSelection(selected);
        sp.setBackground(roundedStroke(SURFACE, 16, BORDER));
        sp.setMinimumHeight(dp(52));
        sp.setPadding(dp(16), dp(8), dp(16), dp(8));
        sp.setLayoutParams(matchWrap());
        return sp;
    }

    private TextView label(String s) {
        TextView t = text(I18n.tr(s).toUpperCase(java.util.Locale.ROOT),
                12, MUTED, true);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, dp(16), 0, dp(8));
        return t;
    }

    /** Logo oficial M1 (R dobrado) sobre branco, como no icone. */
    private View brandMark() {
        android.widget.FrameLayout mark =
                new android.widget.FrameLayout(this);
        mark.setBackground(lightTheme
                ? roundedStroke(Color.WHITE, 14, BORDER)
                : rounded(Color.WHITE, 14));
        mark.setClipToOutline(true);
        mark.setContentDescription(I18n.tr("Logo do Kadra"));
        android.widget.ImageView logo =
                new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher_foreground);
        logo.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        // O foreground do icone tem margem de seguranca; amplia para
        // a logo ocupar o quadrado como no launcher.
        logo.setScaleX(1.35f);
        logo.setScaleY(1.35f);
        mark.addView(logo, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        mark.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        return mark;
    }

    private LinearLayout headerBlock(String title, String subtitle) {
        LinearLayout head = row();
        head.addView(brandMark());
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(text(title, 26, TEXT, true));
        titles.addView(text(subtitle, 14, MUTED, false));
        head.addView(titles, weight(1));
        return head;
    }

    private IconView iconFor(Sub s, int sizeDp) {
        IconView icon = new IconView(this);
        icon.setIcon(PALETTE[Math.abs(s.colorIndex) % PALETTE.length],
                s.iconKind, s.iconPreset,
                s.name.isEmpty() ? "?" : s.name.substring(0, 1).toUpperCase(),
                s.iconPhoto);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return icon;
    }

    private LinearLayout card() {
        LinearLayout c = column(0);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(roundedStroke(SURFACE, 20, BORDER));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(8));
        c.setLayoutParams(lp);
        return c;
    }

    // ------------------------------------------------------------ animacoes

    private static final android.view.animation.Interpolator EASE_OUT =
            new android.view.animation.DecelerateInterpolator(1.6f);

    private boolean reducedMotion() {
        try {
            return android.provider.Settings.Global.getFloat(
                    getContentResolver(),
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f) == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    private void haptic(View v) {
        if (v != null) v.performHapticFeedback(
                android.view.HapticFeedbackConstants.CONFIRM);
    }

    /** Saida de dialogo: mais rapida e sutil que a entrada. */
    private void dismissAnimated(AlertDialog dialog) {
        if (dialog == null || !dialog.isShowing()) return;
        if (reducedMotion() || dialog.getWindow() == null) {
            dialog.dismiss();
            return;
        }
        View decor = dialog.getWindow().getDecorView();
        decor.animate().alpha(0f).scaleX(0.96f).scaleY(0.96f)
                .setDuration(160).setInterpolator(EASE_OUT)
                .withEndAction(dialog::dismiss).start();
    }

    /** Entrada suave: sobe e aparece. */
    private void animateIn(View v, long delay) {
        if (reducedMotion()) return;
        v.setAlpha(0f);
        v.setTranslationY(dp(22));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(delay).setDuration(380)
                .setInterpolator(EASE_OUT).start();
    }

    /** Filhos entrando um apos o outro, em cascata. */
    private void staggerIn(LinearLayout parent) {
        if (reducedMotion()) return;
        for (int i = 0; i < parent.getChildCount(); i++)
            animateIn(parent.getChildAt(i), Math.min(i, 10) * 45L);
    }

    /** Resposta ao toque: encolhe um pouco e volta. */
    private void pressable(View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN)
                view.animate().scaleX(0.97f).scaleY(0.97f)
                        .setDuration(90).start();
            else if (event.getAction() == android.view.MotionEvent.ACTION_UP
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f)
                        .setDuration(140).setInterpolator(EASE_OUT).start();
            return false;
        });
    }

    /** Numero contando ate o valor final. */
    private void countUp(TextView tv, double targetCents) {
        if (reducedMotion() || targetCents == lastMonthlyShown) {
            tv.setText(Sub.moneyRounded(targetCents));
            lastMonthlyShown = targetCents;
            return;
        }
        lastMonthlyShown = targetCents;
        android.animation.ValueAnimator anim =
                android.animation.ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(650);
        anim.setInterpolator(EASE_OUT);
        anim.addUpdateListener(a -> {
            float f = (Float) a.getAnimatedValue();
            tv.setText(Sub.moneyRounded(targetCents * f));
        });
        anim.start();
    }

    private void toast(String msg) {
        Toast.makeText(this, I18n.tr(msg), Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------ tela principal

    private void showMain() {
        formOpen = false;
        historyOpen = false;
        tourOpen = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = column(0);
        header.setPadding(dp(16), dp(20), dp(16), dp(8));

        LinearLayout tabs = row();
        String[] tabNames = {"Assinaturas", "Resumo", "Ajustes"};
        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            TextView t = chip(tabNames[i], tab == i);
            t.setTextSize(15);
            t.setContentDescription(I18n.tr(tabNames[i])
                    + (tab == i ? I18n.t(", selecionado", ", selected") : ""));
            t.setOnClickListener(v -> { tab = idx; settingsPage = -1; showMain(); });
            tabs.addView(t);
        }
        header.addView(tabs);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = column(0);
        content.setPadding(dp(16), dp(8), dp(16), dp(16));
        scroll.addView(content);
        root.addView(scroll);

        if (tab == 0) buildListTab(content);
        else if (tab == 1) buildSummaryTab(content);
        else buildSettingsTab(content);

        View undoBar = buildUndoBar();
        if (undoBar != null) root.addView(undoBar);
        LinearLayout footer = column(0);
        if (tab == 0) {
            footer.setPadding(dp(16), dp(8), dp(16), dp(16));
            Button add = button("+  Adicionar assinatura", ACCENT, Color.WHITE);
            add.setTextSize(16);
            add.setLayoutParams(matchWrap());
            add.setOnClickListener(v -> showForm(null, null, null));
            footer.addView(add);
            root.addView(footer);
        }

        setContentView(root);
        boolean tabChanged = lastShownTab >= 0 && lastShownTab != tab;
        int tabDirection = tab > lastShownTab ? 1 : -1;
        lastShownTab = tab;
        if (!entranceDone) {
            entranceDone = true;
            animateIn(header, 0);
            staggerIn(content);
            footer.setAlpha(0f);
            footer.setTranslationY(dp(30));
            footer.animate().alpha(1f).translationY(0f)
                    .setStartDelay(160).setDuration(400)
                    .setInterpolator(EASE_OUT).start();
        } else if (tabChanged && !reducedMotion()) {
            // Transicao curta de aba: desliza na direcao da troca e
            // aparece, sem atrasar o toque (conteudo ja esta montado).
            // Atualizacoes na mesma aba nao animam, p/ nao piscar.
            content.setAlpha(0f);
            content.setTranslationX(dp(24) * tabDirection);
            content.animate().alpha(1f).translationX(0f)
                    .setDuration(220).setInterpolator(EASE_OUT).start();
        }
    }

    /**
     * Estado vazio cuidado, no mesmo padrao da tela inicial vazia:
     * logo discreta, titulo, texto util e uma acao clara.
     */
    private LinearLayout emptyStateCard(String title, String body,
                                        String actionLabel, Runnable action) {
        LinearLayout empty = card();
        empty.addView(brandMark());
        gap(empty, 12);
        empty.addView(text(title, 18, TEXT, true));
        gap(empty, 6);
        empty.addView(text(body, 14, MUTED, false));
        if (actionLabel != null && action != null) {
            gap(empty, 14);
            Button btn = button(actionLabel, ACCENT, Color.WHITE);
            btn.setLayoutParams(matchWrap());
            btn.setOnClickListener(v -> action.run());
            empty.addView(btn);
        }
        return empty;
    }

    private void buildListTab(LinearLayout content) {
        long today = Sub.today();
        buildPendingCard(content);
        double monthly = Sub.totalMonthlyCents(subs, Sub.ACTIVE);
        int activeCount = 0;
        for (Sub s : subs) if (s.status == Sub.ACTIVE) activeCount++;

        LinearLayout summary = card();
        TextView heroLabel = text("TOTAL POR MÊS", 12, MUTED, true);
        heroLabel.setLetterSpacing(0.08f);
        summary.addView(heroLabel);
        TextView heroValue = text(Sub.moneyRounded(0), 44, TEXT, true);
        summary.addView(heroValue);
        countUp(heroValue, monthly);
        gap(summary, 4);
        summary.addView(text(Sub.moneyRounded(monthly * 12) + " por ano  ·  "
                + activeCount + (activeCount == 1 ? " ativa" : " ativas")
                + "  ·  " + Sub.money(Sub.dueWithinCents(subs, today, 30))
                + " nos próximos 30 dias", 14, MUTED, false));
        content.addView(summary);

        Sub next = Sub.nextDue(subs, today);
        if (next != null) {
            long d = next.daysUntil(today);
            LinearLayout nextCard = column(0);
            nextCard.setPadding(dp(16), dp(14), dp(16), dp(14));
            nextCard.setBackground(roundedStroke(MINT_BG, 20, MINT_BORDER));
            LinearLayout.LayoutParams nlp = matchWrap();
            nlp.setMargins(0, 0, 0, dp(8));
            nextCard.setLayoutParams(nlp);
            TextView nl = text("PRÓXIMA COBRANÇA", 12, MINT, true);
            nl.setLetterSpacing(0.08f);
            nextCard.addView(nl);
            gap(nextCard, 6);
            LinearLayout nrow = row();
            LinearLayout nleft = new LinearLayout(this);
            nleft.setOrientation(LinearLayout.VERTICAL);
            nleft.addView(text(next.name, 19, TEXT, true));
            nleft.addView(text(Sub.dateLabel(next.nextChargeDay), 14, MUTED, false));
            nrow.addView(nleft, weight(1));
            LinearLayout nright = new LinearLayout(this);
            nright.setOrientation(LinearLayout.VERTICAL);
            nright.setGravity(Gravity.END);
            TextView nprice = text(Sub.money(next.shareOf(
                    next.priceOn(next.nextChargeDay))), 22, TEXT, true);
            nprice.setGravity(Gravity.END);
            nright.addView(nprice);
            TextView ndue = text(Sub.dueLabel(d), 13,
                    d < 0 ? RED : d <= 3 ? AMBER : MINT, true);
            ndue.setGravity(Gravity.END);
            nright.addView(ndue);
            nrow.addView(nright);
            nextCard.addView(nrow);
            final Sub nextTarget = next;
            nextCard.setOnClickListener(v -> { dialogOrigin = v; showDetail(nextTarget); });
            content.addView(nextCard);
        }

        EditText search = input("Buscar assinatura",
                InputType.TYPE_CLASS_TEXT);
        search.setText(query);
        search.setSelection(query.length());
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString();
                refreshList();
            }
            public void afterTextChanged(Editable s) {}
        });
        content.addView(search);
        gap(content, 8);

        List<TextView> chips = new ArrayList<>();
        String[] filters = {"Todas", "Ativas", "Pausadas", "Canceladas"};
        int[] filterValues = {-1, Sub.ACTIVE, Sub.PAUSED, Sub.CANCELLED};
        for (int i = 0; i < filters.length; i++) {
            final int fv = filterValues[i];
            TextView c = chip(filters[i], statusFilter == fv);
            c.setOnClickListener(v -> { statusFilter = fv; showMain(); });
            chips.add(c);
        }
        TextView sortChip = chip("Ordenar: " + Sub.SORT_NAMES[sort], false);
        sortChip.setOnClickListener(v -> {
            sort = (sort + 1) % Sub.SORT_NAMES.length;
            showMain();
        });
        chips.add(sortChip);
        content.addView(chipRow(chips));
        gap(content, 10);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(listContainer);
        refreshList();
    }

    private LinearLayout statBox(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(text(value, 16, TEXT, true));
        box.addView(text(label, 12, MUTED, false));
        return box;
    }

    private void refreshList() {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        long today = Sub.today();
        List<Sub> visible = Sub.filterSort(subs, query, statusFilter, sort);

        if (subs.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("Nenhuma assinatura ainda", 18, TEXT, true));
            gap(empty, 6);
            empty.addView(text("Adicione a primeira para acompanhar valores, "
                    + "vencimentos e receber lembretes antes da cobrança. "
                    + "Toque numa sugestão para começar:", 14, MUTED, false));
            gap(empty, 12);
            List<TextView> sugg = new ArrayList<>();
            for (String[] s : SUGGESTIONS) {
                TextView c = chip(s[0], false);
                c.setOnClickListener(v -> showForm(null, s[0], s[1]));
                sugg.add(c);
            }
            empty.addView(chipRow(sugg));
            listContainer.addView(empty);
            return;
        }
        if (visible.isEmpty()) {
            boolean searching = !query.trim().isEmpty();
            listContainer.addView(emptyStateCard(
                    "Nada encontrado",
                    searching
                            ? "Nenhuma assinatura combina com a busca "
                                    + "e o filtro atuais. Confira o nome "
                                    + "digitado ou limpe para ver todas."
                            : "Nenhuma assinatura neste filtro por "
                                    + "enquanto. Limpe o filtro para ver "
                                    + "todas as assinaturas.",
                    "Limpar busca e filtros",
                    () -> { query = ""; statusFilter = -1; showMain(); }));
            return;
        }
        for (Sub s : visible) listContainer.addView(subCard(s, today));
    }

    private View subCard(Sub s, long today) {
        LinearLayout c = card();
        LinearLayout top = row();

        top.addView(iconFor(s, 52));

        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(LinearLayout.VERTICAL);
        middle.setPadding(dp(12), 0, dp(8), 0);
        String badges = "";
        if (s.trial) badges += " · Teste grátis";
        if (s.status == Sub.PAUSED && s.pausedUntilDay >= 0)
            badges += " · Pausada até " + Sub.dateLabel(s.pausedUntilDay);
        else if (s.status == Sub.PAUSED) badges += " · Pausada";
        if (s.splitPeople > 1)
            badges += " · Dividida com " + s.splitPeople;
        if (s.status == Sub.CANCELLED) badges += " · Cancelada";
        middle.addView(text(s.name + badges, 17, TEXT, true));
        middle.addView(text(s.category + " · " + s.payment, 13, MUTED, false));
        top.addView(middle, weight(1));

        LinearLayout priceBox = new LinearLayout(this);
        priceBox.setOrientation(LinearLayout.VERTICAL);
        priceBox.setGravity(Gravity.END);
        TextView price = text(Sub.money(s.shareCents()), 17, TEXT, true);
        price.setGravity(Gravity.END);
        priceBox.addView(price);
        TextView suffix = text(Sub.CYCLE_SUFFIX[s.cycle].replace("/", "por "),
                12, MUTED, false);
        suffix.setGravity(Gravity.END);
        priceBox.addView(suffix);
        top.addView(priceBox);
        c.addView(top);

        gap(c, 8);
        long d = s.daysUntil(today);
        String dueText;
        int dueColor;
        if (s.status == Sub.PAUSED && s.pausedUntilDay >= 0) {
            dueText = "Pausada até " + Sub.dateLabel(s.pausedUntilDay);
            dueColor = AMBER;
        } else if (s.status != Sub.ACTIVE) {
            dueText = "Próxima cobrança seria em " + Sub.dateLabel(s.nextChargeDay);
            dueColor = MUTED;
        } else {
            String when = d < 0 ? Sub.dueLabel(d)
                    : Sub.dueLabel(d).replace("vence ", "");
            dueText = (s.trial
                    ? (d < 0 ? "Teste acabou · " : "Teste acaba ")
                    : (d < 0 ? "Cobrança " : "Cobrança "))
                    + when + " · " + Sub.dateLabel(s.nextChargeDay);
            dueColor = d < 0 ? RED : d <= 3 ? AMBER : MUTED;
        }
        c.addView(text(dueText, 14, dueColor, d <= 3 && s.status == Sub.ACTIVE));
        if (s.hasScheduledPrice() && s.status == Sub.ACTIVE) {
            gap(c, 4);
            c.addView(text("Sobe para "
                    + Sub.money(s.shareOf(s.scheduledPriceCents))
                    + " em " + Sub.dateLabel(s.scheduledPriceDay),
                    13, AMBER, true));
        }

        if (s.status == Sub.ACTIVE) {
            gap(c, 8);
            LinearLayout actions = row();
            Button paid = button("Marcar como paga", SURFACE2, MINT);
            paid.setOnClickListener(v -> markPaid(s));
            actions.addView(paid, weight(1));
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
            actions.addView(spacer);
            Button edit = button("Editar", SURFACE2, TEXT);
            edit.setOnClickListener(v -> showForm(s, null, null));
            actions.addView(edit, weight(1));
            c.addView(actions);
        }

        pressable(c);
        c.setContentDescription(I18n.tr(s.name) + ". "
                + I18n.tr(dueText));
        c.setOnClickListener(v -> { dialogOrigin = v; showDetail(s); });
        c.setOnLongClickListener(v -> { dialogOrigin = v; showActions(s); return true; });
        return c;
    }

    private void markPaid(Sub s) {
        haptic(getWindow().getDecorView());
        s.markPaid(Sub.today());
        persist();
        toast(s.name + " paga. Próxima cobrança em "
                + Sub.dateLabel(s.nextChargeDay)
                + ". Para desfazer, abra o histórico dela.");
        showMain();
    }

    /** Casca de dialogo no visual do app (superficie escura, cantos 24). */
    private AlertDialog styledDialog(View content) {
        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme())
                .setView(content).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setDimAmount(0.62f);
        }
        dialog.setOnShowListener(d -> {
            if (reducedMotion()) return;
            // Cresce a partir do card tocado, quando houver um.
            if (dialogOrigin != null && dialogOrigin.isShown()) {
                int[] originAt = new int[2];
                int[] contentAt = new int[2];
                dialogOrigin.getLocationOnScreen(originAt);
                content.getLocationOnScreen(contentAt);
                content.setPivotX(originAt[0]
                        + dialogOrigin.getWidth() / 2f - contentAt[0]);
                content.setPivotY(originAt[1]
                        + dialogOrigin.getHeight() / 2f - contentAt[1]);
                content.setAlpha(0f);
                content.setScaleX(0.55f);
                content.setScaleY(0.55f);
            } else {
                content.setAlpha(0f);
                content.setScaleX(0.92f);
                content.setScaleY(0.92f);
                content.setTranslationY(dp(18));
            }
            dialogOrigin = null;
            content.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .translationY(0f).setDuration(300)
                    .setInterpolator(EASE_OUT).start();
        });
        return dialog;
    }

    private LinearLayout dialogShell() {
        LinearLayout shell = column(24);
        shell.setBackground(roundedStroke(SURFACE, 24, BORDER));
        return shell;
    }

    /** Dialogo rolavel para telas pequenas e fontes grandes. */
    private ScrollView scrollableDialogContent(LinearLayout shell) {
        ScrollView scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                super.onMeasure(widthSpec, heightSpec);
                int maxHeight = Math.round(getResources()
                        .getDisplayMetrics().heightPixels * 0.88f);
                if (getMeasuredHeight() > maxHeight)
                    setMeasuredDimension(getMeasuredWidth(), maxHeight);
            }
        };
        scroll.setFillViewport(true);
        scroll.setBackground(roundedStroke(SURFACE, 24, BORDER));
        shell.setBackground(null);
        scroll.addView(shell, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private LinearLayout infoRow(String label, String value, int valueColor) {
        LinearLayout line = row();
        line.setPadding(0, dp(7), 0, dp(7));
        line.addView(text(label, 14, MUTED, false), weight(1));
        TextView v = text(value, 15, valueColor, true);
        v.setGravity(Gravity.END);
        line.addView(v, weight(1));
        return line;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(BORDER);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        return v;
    }

    private void showDetail(Sub s) {
        long today = Sub.today();
        LinearLayout shell = dialogShell();

        LinearLayout top = row();
        top.addView(iconFor(s, 56));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(text(s.name, 22, TEXT, true));
        titles.addView(text(s.category + " · " + s.payment, 14, MUTED, false));
        top.addView(titles, weight(1));
        shell.addView(top);

        gap(shell, 18);
        LinearLayout priceRow = row();
        priceRow.setGravity(Gravity.BOTTOM);
        priceRow.addView(text(Sub.money(s.priceCents), 34, TEXT, true));
        TextView suffix = text(" " + Sub.CYCLE_SUFFIX[s.cycle], 16, MUTED, false);
        suffix.setPadding(0, 0, 0, dp(6));
        priceRow.addView(suffix);
        shell.addView(priceRow);
        if (s.cycle != Sub.MONTHLY)
            shell.addView(text("Equivale a " + Sub.moneyRounded(s.monthlyCents())
                    + " por mês", 14, MUTED, false));
        if (s.splitPeople > 1)
            shell.addView(text("Dividida com " + s.splitPeople
                    + " pessoas: sua parte é "
                    + Sub.money(s.shareCents())
                    + Sub.CYCLE_SUFFIX[s.cycle], 14, MINT, true));
        if (s.hasScheduledPrice())
            shell.addView(text("Sobe para "
                    + Sub.money(s.shareOf(s.scheduledPriceCents))
                    + " em " + Sub.dateLabel(s.scheduledPriceDay),
                    14, AMBER, true));

        gap(shell, 14);
        shell.addView(divider());
        long d = s.daysUntil(today);
        String status = Sub.STATUS_NAMES[s.status] + (s.trial ? " · teste grátis" : "");
        if (s.status == Sub.PAUSED && s.pausedUntilDay >= 0)
            status += " · até " + Sub.dateLabel(s.pausedUntilDay);
        shell.addView(infoRow("Status", status,
                s.status == Sub.ACTIVE ? MINT : AMBER));
        shell.addView(infoRow("Próxima cobrança",
                Sub.dateLabel(s.nextChargeDay), TEXT));
        shell.addView(infoRow("Vencimento", Sub.dueLabel(d),
                d < 0 ? RED : d <= 3 ? AMBER : TEXT));
        shell.addView(infoRow("Lembrete", s.reminderDays == 0
                ? "No dia, às 9h"
                : s.reminderDays + (s.reminderDays == 1 ? " dia" : " dias")
                        + " antes, às 9h", TEXT));
        shell.addView(infoRow("Pagamentos registrados",
                String.valueOf(s.paymentsCount), TEXT));
        shell.addView(infoRow("Total já pago", Sub.money(s.totalPaidCents), MINT));
        final AlertDialog[] holder = new AlertDialog[1];
        java.util.List<long[]> history = s.paymentHistory();
        gap(shell, 14);
        shell.addView(divider());
        gap(shell, 12);
        TextView historyTitle = text("HISTÓRICO DE PAGAMENTOS", 12, MUTED, true);
        historyTitle.setLetterSpacing(0.08f);
        shell.addView(historyTitle);
        if (history.isEmpty()) {
            gap(shell, 6);
            shell.addView(text("Nenhum lançamento detalhado ainda. "
                    + "Registre pagamentos anteriores para completar "
                    + "o histórico.", 14, MUTED, false));
        } else {
            int shown = 0;
            for (int i = history.size() - 1; i >= 0 && shown < 4; i--, shown++) {
                long[] pay = history.get(i);
                shell.addView(infoRow(Sub.dateLabel(pay[0]),
                        Sub.money(pay[1]), TEXT));
            }
            double change = s.priceChangePercent();
            if (!Double.isNaN(change)) {
                long first = history.get(0)[1];
                long current = history.size() > 1
                        ? history.get(history.size() - 1)[1] : s.priceCents;
                shell.addView(infoRow("Variação desde o 1º lançamento",
                        percentLabel(change), change > 0 ? AMBER : MINT));
                shell.addView(text(Sub.money(first) + " → "
                        + Sub.money(current), 13, MUTED, false));
            }
        }
        if (s.paymentsWithoutDetail() > 0) {
            gap(shell, 6);
            shell.addView(text(s.paymentsWithoutDetail()
                    + (s.paymentsWithoutDetail() == 1
                            ? " pagamento antigo entra" : " pagamentos antigos entram")
                    + " no total, sem lançamento detalhado.", 13, MUTED, false));
        }
        gap(shell, 12);
        if (s.undoMarkPaidAvailable) {
            Button undo = button("Desfazer último pagamento", SURFACE2, AMBER);
            undo.setLayoutParams(matchWrap());
            undo.setOnClickListener(v -> {
                dismissAnimated(holder[0]);
                confirmUndoMarkPaid(s, () -> showDetail(s));
            });
            shell.addView(undo);
            gap(shell, 10);
        }
        Button addPayment = button("Registrar pagamento anterior",
                SURFACE2, MINT);
        addPayment.setLayoutParams(matchWrap());
        addPayment.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            showPaymentEditor(s, -1, () -> showDetail(s));
        });
        shell.addView(addPayment);
        gap(shell, 10);
        Button fullHistory = button("Ver histórico completo", SURFACE2, TEXT);
        fullHistory.setLayoutParams(matchWrap());
        fullHistory.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            showHistory(s);
        });
        shell.addView(fullHistory);
        if (s.lastPaidDay >= 0)
            shell.addView(infoRow("Último pagamento",
                    Sub.dateLabel(s.lastPaidDay), TEXT));
        if (!s.notes.trim().isEmpty()) {
            gap(shell, 10);
            shell.addView(text(s.notes.trim(), 14, MUTED, false));
        }

        gap(shell, 20);
        if (s.status == Sub.ACTIVE) {
            Button paid = button("Marcar como paga", ACCENT, Color.WHITE);
            paid.setLayoutParams(matchWrap());
            paid.setOnClickListener(v -> { dismissAnimated(holder[0]); markPaid(s); });
            shell.addView(paid);
            gap(shell, 10);
        }
        LinearLayout actions = row();
        Button edit = button("Editar", SURFACE2, TEXT);
        edit.setOnClickListener(v -> { dismissAnimated(holder[0]); showForm(s, null, null); });
        actions.addView(edit, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        actions.addView(spacer);
        Button close = button("Fechar", SURFACE2, TEXT);
        close.setOnClickListener(v -> dismissAnimated(holder[0]));
        actions.addView(close, weight(1));
        shell.addView(actions);

        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    private String percentLabel(double percent) {
        String sign = percent > 0 ? "+" : "";
        return sign + I18n.percent(percent) + "%";
    }

    private String moneyInputText(long cents) {
        String v = String.format(java.util.Locale.ROOT, "%.2f",
                cents / 100.0);
        return I18n.isEnglish() ? v : v.replace('.', ',');
    }

    private long defaultManualPaymentDay(Sub s) {
        long today = Sub.today();
        java.util.List<long[]> history = s.paymentHistory();
        long candidate;
        if (!history.isEmpty()) {
            // Ao completar o passado, sugere um ciclo antes do
            // lancamento mais antigo que ja existe.
            candidate = Sub.retreat(history.get(0)[0], s.cycle, s.anchorDay);
        } else {
            candidate = Sub.retreat(s.nextChargeDay, s.cycle, s.anchorDay);
        }
        return Math.min(candidate, today);
    }

    /** Tela com todos os lancamentos detalhados, agrupados por ano. */
    private void showHistory(Sub s) {
        formOpen = false;
        tourOpen = false;
        historyOpen = true;
        historySubId = s.id;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = column(20);
        header.setPadding(dp(20), dp(20), dp(20), dp(8));
        header.addView(headerBlock("Histórico de pagamentos", s.name));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = column(20);
        content.setPadding(dp(20), dp(8), dp(20), dp(20));
        scroll.addView(content);
        root.addView(scroll);

        java.util.List<long[]> history = s.paymentHistory();
        LinearLayout summary = card();
        summary.addView(infoRow("Total já pago",
                Sub.money(s.totalPaidCents), MINT));
        summary.addView(infoRow("Pagamentos registrados",
                String.valueOf(s.paymentsCount), TEXT));
        summary.addView(infoRow("Lançamentos detalhados",
                String.valueOf(history.size()), TEXT));
        double change = s.priceChangePercent();
        if (!history.isEmpty() && !Double.isNaN(change)) {
            long first = history.get(0)[1];
            long current = history.size() > 1
                    ? history.get(history.size() - 1)[1] : s.priceCents;
            summary.addView(infoRow("Variação desde o 1º lançamento",
                    percentLabel(change), change > 0 ? AMBER : MINT));
            summary.addView(text(Sub.money(first) + " → "
                    + Sub.money(current), 13, MUTED, false));
        }
        if (s.paymentsWithoutDetail() > 0) {
            gap(summary, 8);
            summary.addView(text(s.paymentsWithoutDetail()
                    + (s.paymentsWithoutDetail() == 1
                            ? " pagamento antigo entra" : " pagamentos antigos entram")
                    + (s.paymentsWithoutDetail() == 1
                            ? " no total, mas não tem lançamento "
                                    + "detalhado para mostrar por ano."
                            : " no total, mas não têm lançamento "
                                    + "detalhado para mostrar por ano."),
                    13, MUTED, false));
        }
        content.addView(summary);

        Button addPayment = button("Registrar pagamento anterior",
                ACCENT, Color.WHITE);
        addPayment.setLayoutParams(matchWrap());
        addPayment.setOnClickListener(v ->
                showPaymentEditor(s, -1, () -> showHistory(s)));
        content.addView(addPayment);
        gap(content, 10);

        if (s.undoMarkPaidAvailable) {
            Button undo = button("Desfazer último pagamento",
                    SURFACE2, AMBER);
            undo.setLayoutParams(matchWrap());
            undo.setOnClickListener(v ->
                    confirmUndoMarkPaid(s, () -> showHistory(s)));
            content.addView(undo);
            gap(content, 10);
        }

        if (history.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("Nenhum lançamento detalhado ainda",
                    17, TEXT, true));
            gap(empty, 6);
            empty.addView(text("Use “Registrar pagamento anterior” para "
                    + "lançar cobranças que já aconteceram. Isso não muda "
                    + "a próxima data de cobrança.", 14, MUTED, false));
            content.addView(empty);
        } else {
            // Indices da lista ordenada, para editar/excluir o item certo
            // mesmo exibindo do mais recente para o mais antigo.
            java.util.Map<Integer, List<Integer>> indexesByYear =
                    new java.util.TreeMap<>(
                            java.util.Collections.reverseOrder());
            for (int i = 0; i < history.size(); i++) {
                int year = Sub.ymd(history.get(i)[0])[0];
                List<Integer> indexes = indexesByYear.get(year);
                if (indexes == null) {
                    indexes = new ArrayList<>();
                    indexesByYear.put(year, indexes);
                }
                indexes.add(i);
            }

            for (long[] yearTotal : s.paymentsByYear()) {
                int year = (int) yearTotal[0];
                LinearLayout yearCard = card();
                LinearLayout yearHead = row();
                yearHead.addView(text(String.valueOf(year), 19, TEXT, true),
                        weight(1));
                LinearLayout yearValues = new LinearLayout(this);
                yearValues.setOrientation(LinearLayout.VERTICAL);
                yearValues.setGravity(Gravity.END);
                TextView yearAmount = text(Sub.money(yearTotal[1]),
                        17, MINT, true);
                yearAmount.setGravity(Gravity.END);
                yearValues.addView(yearAmount);
                TextView yearCount = text(yearTotal[2]
                        + (yearTotal[2] == 1 ? " pagamento" : " pagamentos"),
                        12, MUTED, false);
                yearCount.setGravity(Gravity.END);
                yearValues.addView(yearCount);
                yearHead.addView(yearValues);
                yearCard.addView(yearHead);
                gap(yearCard, 8);
                yearCard.addView(divider());

                List<Integer> indexes = indexesByYear.get(year);
                if (indexes != null) {
                    for (int pos = indexes.size() - 1; pos >= 0; pos--) {
                        int index = indexes.get(pos);
                        long[] pay = history.get(index);
                        LinearLayout line = row();
                        line.setPadding(0, dp(6), 0, dp(6));
                        LinearLayout labels = new LinearLayout(this);
                        labels.setOrientation(LinearLayout.VERTICAL);
                        labels.addView(text(Sub.dateLabel(pay[0]),
                                15, TEXT, true));
                        labels.addView(text(Sub.money(pay[1]),
                                14, MUTED, false));
                        line.addView(labels, weight(1));
                        Button edit = button("Editar", SURFACE2, TEXT);
                        edit.setContentDescription(I18n.tr("Editar pagamento de "
                                + Sub.dateLabel(pay[0]) + ", "
                                + Sub.money(pay[1])));
                        edit.setOnClickListener(v -> showPaymentEditor(
                                s, index, () -> showHistory(s)));
                        line.addView(edit);
                        yearCard.addView(line);
                        if (pos > 0) yearCard.addView(divider());
                    }
                }
                content.addView(yearCard);
            }
        }

        LinearLayout footer = column(20);
        footer.setPadding(dp(20), dp(8), dp(20), dp(20));
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setLayoutParams(matchWrap());
        back.setOnClickListener(v -> {
            showMain();
            showDetail(s);
        });
        footer.addView(back);
        root.addView(footer);

        setContentView(root);
        if (!reducedMotion()) {
            content.setAlpha(0f);
            content.setTranslationY(dp(18));
            content.animate().alpha(1f).translationY(0f)
                    .setDuration(260).setInterpolator(EASE_OUT).start();
        }
    }

    /**
     * Registra ou edita um lancamento. index -1 cria um pagamento
     * anterior; qualquer fechamento volta para a tela de origem.
     */
    private void showPaymentEditor(Sub s, int index, Runnable afterClose) {
        java.util.List<long[]> history = s.paymentHistory();
        boolean editing = index >= 0 && index < history.size();
        final long[] selectedDay = {editing
                ? history.get(index)[0] : defaultManualPaymentDay(s)};
        long initialCents = editing ? history.get(index)[1] : s.priceCents;

        LinearLayout shell = dialogShell();
        shell.addView(text(editing ? "Editar pagamento"
                : "Registrar pagamento anterior", 20, TEXT, true));
        gap(shell, 6);
        shell.addView(text(editing
                ? "Ajuste a data ou o valor deste lançamento."
                : "Lance uma cobrança que já aconteceu. A próxima data "
                        + "de cobrança não muda.", 14, MUTED, false));

        shell.addView(label("Data do pagamento"));
        Button dateButton = button(Sub.dateLabel(selectedDay[0]),
                SURFACE2, TEXT);
        dateButton.setLayoutParams(matchWrap());
        dateButton.setContentDescription(I18n.tr("Data do pagamento: "
                + Sub.dateLabel(selectedDay[0])));
        dateButton.setOnClickListener(v -> {
            int[] p = Sub.ymd(selectedDay[0]);
            DatePickerDialog picker = new DatePickerDialog(this, dialogTheme(),
                    (view, year, month, dayOfMonth) -> {
                        selectedDay[0] = Sub.epochDay(
                                year, month + 1, dayOfMonth);
                        dateButton.setText(Sub.dateLabel(selectedDay[0]));
                        dateButton.setContentDescription(I18n.tr(
                                "Data do pagamento: "
                                        + Sub.dateLabel(selectedDay[0])));
                    }, p[0], p[1] - 1, p[2]);
            picker.getDatePicker().setMaxDate(System.currentTimeMillis());
            picker.show();
        });
        shell.addView(dateButton);

        shell.addView(label("Valor pago (R$)"));
        EditText valueInput = input("Ex.: 29,90",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (initialCents > 0) valueInput.setText(moneyInputText(initialCents));
        valueInput.setSelection(valueInput.getText().length());
        shell.addView(valueInput);

        TextView error = text("", 14, RED, true);
        error.setPadding(0, dp(10), 0, 0);
        error.setVisibility(View.GONE);
        shell.addView(error);

        gap(shell, 18);
        final AlertDialog[] holder = new AlertDialog[1];
        Button save = button(editing ? "Salvar lançamento"
                : "Registrar pagamento", ACCENT, Color.WHITE);
        save.setLayoutParams(matchWrap());
        save.setOnClickListener(v -> {
            long cents = Sub.parseMoney(valueInput.getText().toString());
            if (selectedDay[0] > Sub.today()) {
                error.setText(I18n.tr("Escolha uma data de hoje ou anterior."));
                error.setVisibility(View.VISIBLE);
                dateButton.requestFocus();
                return;
            }
            if (cents <= 0) {
                error.setText(I18n.tr("Informe um valor maior que zero, "
                        + "por exemplo 29,90."));
                error.setVisibility(View.VISIBLE);
                valueInput.requestFocus();
                return;
            }
            boolean ok = editing
                    ? s.updatePayment(index, selectedDay[0], cents)
                    : s.addManualPayment(selectedDay[0], cents);
            if (!ok) {
                error.setText(I18n.tr("Não foi possível salvar este lançamento."));
                error.setVisibility(View.VISIBLE);
                return;
            }
            persist();
            haptic(getWindow().getDecorView());
            toast(editing ? "Lançamento atualizado."
                    : "Pagamento anterior registrado.");
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        shell.addView(save);

        if (editing) {
            gap(shell, 10);
            Button delete = button("Excluir lançamento", SURFACE2, RED);
            delete.setLayoutParams(matchWrap());
            delete.setOnClickListener(v -> {
                dismissAnimated(holder[0]);
                confirmDeletePayment(s, index, afterClose);
            });
            shell.addView(delete);
        }

        gap(shell, 10);
        Button cancel = button("Voltar", SURFACE2, TEXT);
        cancel.setLayoutParams(matchWrap());
        cancel.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        shell.addView(cancel);

        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].setOnCancelListener(d -> afterClose.run());
        holder[0].show();
    }

    private void confirmDeletePayment(Sub s, int index, Runnable afterClose) {
        java.util.List<long[]> history = s.paymentHistory();
        if (index < 0 || index >= history.size()) {
            afterClose.run();
            return;
        }
        long[] pay = history.get(index);
        LinearLayout shell = dialogShell();
        shell.addView(text("Excluir este lançamento?", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text(Sub.dateLabel(pay[0]) + " · "
                + Sub.money(pay[1]) + "\n\nO total já pago e a contagem "
                + "de pagamentos serão ajustados.", 15, MUTED, false));
        gap(shell, 20);
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout actions = row();
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        actions.addView(back, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        actions.addView(spacer);
        Button delete = button("Excluir", RED, Color.WHITE);
        delete.setOnClickListener(v -> {
            if (s.removePayment(index)) {
                persist();
                haptic(getWindow().getDecorView());
                toast("Lançamento excluído.");
            }
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        actions.addView(delete, weight(1));
        shell.addView(actions);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].setOnCancelListener(d -> afterClose.run());
        holder[0].show();
    }

    private void confirmUndoMarkPaid(Sub s, Runnable afterClose) {
        if (!s.undoMarkPaidAvailable) {
            afterClose.run();
            return;
        }
        LinearLayout shell = dialogShell();
        shell.addView(text("Desfazer último pagamento?", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("O lançamento de "
                + Sub.money(s.undoMarkPaidPaymentCents) + " em "
                + Sub.dateLabel(s.undoMarkPaidPaymentDay)
                + " será removido e a próxima cobrança volta para "
                + Sub.dateLabel(s.undoMarkPaidNextChargeDay) + ".",
                15, MUTED, false));
        gap(shell, 20);
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout actions = row();
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        actions.addView(back, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        actions.addView(spacer);
        Button undo = button("Desfazer", AMBER, Color.WHITE);
        undo.setOnClickListener(v -> {
            if (s.undoLastMarkPaid()) {
                persist();
                haptic(getWindow().getDecorView());
                toast("Pagamento desfeito. Próxima cobrança em "
                        + Sub.dateLabel(s.nextChargeDay) + ".");
            } else {
                toast("Não foi possível desfazer este pagamento.");
            }
            dismissAnimated(holder[0]);
            afterClose.run();
        });
        actions.addView(undo, weight(1));
        shell.addView(actions);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].setOnCancelListener(d -> afterClose.run());
        holder[0].show();
    }

    private void showActions(Sub s) {
        LinearLayout shell = dialogShell();
        shell.addView(text(s.name, 20, TEXT, true));
        gap(shell, 6);
        shell.addView(text(Sub.money(s.priceCents) + " "
                + Sub.CYCLE_SUFFIX[s.cycle] + " · " + Sub.STATUS_NAMES[s.status],
                14, MUTED, false));
        gap(shell, 16);
        final AlertDialog[] holder = new AlertDialog[1];
        List<String> items = new ArrayList<>();
        items.add("Editar");
        if (s.status == Sub.ACTIVE) items.add("Pausar");
        if (s.status != Sub.ACTIVE) items.add("Reativar");
        if (s.status != Sub.CANCELLED) items.add("Cancelar assinatura");
        items.add("Duplicar");
        items.add("Excluir");
        for (String item : items) {
            Button b = button(item, SURFACE2,
                    item.equals("Excluir") ? RED : TEXT);
            b.setLayoutParams(matchWrap());
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setOnClickListener(v -> {
                dismissAnimated(holder[0]);
                switch (item) {
                    case "Editar":
                        showForm(s, null, null);
                        break;
                    case "Pausar":
                        showPauseOptions(s);
                        break;
                    case "Reativar":
                        s.reactivate(Sub.today());
                        persist(); showMain();
                        toast(s.name + " reativada.");
                        break;
                    case "Cancelar assinatura":
                        undoPrevStatus = s.status;
                        undoPrevPausedUntil = s.pausedUntilDay;
                        s.status = Sub.CANCELLED;
                        s.pausedUntilDay = -1;
                        persist();
                        offerUndo(s, false,
                                s.name + " cancelada. Ela sai dos totais.");
                        showMain();
                        break;
                    case "Duplicar": {
                        Sub copy = s.copy();
                        copy.id = store.nextId();
                        copy.name = s.name + " (cópia)";
                        copy.paymentsCount = 0;
                        copy.totalPaidCents = 0;
                        copy.paymentsHistory = "";
                        copy.lastPaidDay = -1;
                        copy.paymentsBaselineLastDay = -1;
                        copy.clearUndoMarkPaid();
                        subs.add(copy);
                        persist(); showMain();
                        toast("Cópia criada: " + copy.name);
                        break;
                    }
                    case "Excluir":
                        confirmDelete(s);
                        break;
                }
            });
            shell.addView(b);
            gap(shell, 8);
        }
        holder[0] = styledDialog(shell);
        holder[0].show();
    }

    /** Pausar sem data ou ate uma data de retorno escolhida. */
    private void showPauseOptions(Sub s) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Pausar " + s.name, 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("Pausada, ela sai dos totais e dos "
                + "lembretes. Com data de retorno, o Kadra pergunta "
                + "na data se você quer reativar — nunca reativa "
                + "sozinho.", 15, MUTED, false));
        gap(shell, 18);
        final AlertDialog[] holder = new AlertDialog[1];
        Button until = button("Pausar até uma data", ACCENT, Color.WHITE);
        until.setLayoutParams(matchWrap());
        until.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            long base = Sub.today() + 30;
            int[] pp = Sub.ymd(base);
            new DatePickerDialog(this, dialogTheme(),
                    (view, year, month, dayOfMonth) -> {
                        s.status = Sub.PAUSED;
                        s.pausedUntilDay =
                                Sub.epochDay(year, month + 1, dayOfMonth);
                        persist(); showMain();
                        toast(s.name + " pausada até "
                                + Sub.dateLabel(s.pausedUntilDay) + ".");
                    }, pp[0], pp[1] - 1, pp[2]).show();
        });
        shell.addView(until);
        gap(shell, 10);
        Button noDate = button("Pausar sem data", SURFACE2, TEXT);
        noDate.setLayoutParams(matchWrap());
        noDate.setOnClickListener(v -> {
            s.status = Sub.PAUSED;
            s.pausedUntilDay = -1;
            persist();
            dismissAnimated(holder[0]);
            showMain();
            toast(s.name + " pausada.");
        });
        shell.addView(noDate);
        gap(shell, 10);
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setLayoutParams(matchWrap());
        back.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(back);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    private void confirmDelete(Sub s) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Excluir " + s.name + "?", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("A assinatura e o histórico de pagamentos dela "
                + "serão apagados do aparelho.", 15, MUTED, false));
        gap(shell, 20);
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout actions = row();
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setOnClickListener(v -> dismissAnimated(holder[0]));
        actions.addView(back, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        actions.addView(spacer);
        Button delete = button("Excluir", RED, Color.WHITE);
        delete.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            undoIndex = subs.indexOf(s);
            subs.remove(s);
            persist();
            offerUndo(s, true, s.name + " excluída.");
            showMain();
        });
        actions.addView(delete, weight(1));
        shell.addView(actions);
        holder[0] = styledDialog(shell);
        holder[0].show();
    }

    /** Oferece desfazer por 7 segundos apos excluir/cancelar. */
    private void offerUndo(Sub s, boolean isDelete, String message) {
        undoSub = s;
        undoIsDelete = isDelete;
        undoMessage = message;
        undoExpiryMs = System.currentTimeMillis() + 7000;
        if (undoExpireRunnable != null)
            undoHandler.removeCallbacks(undoExpireRunnable);
        undoExpireRunnable = () -> {
            clearUndo();
            if (undoBarView != null && undoBarView.getParent() != null)
                ((ViewGroup) undoBarView.getParent()).removeView(undoBarView);
            undoBarView = null;
        };
        undoHandler.postDelayed(undoExpireRunnable, 7000);
    }

    private void clearUndo() {
        undoSub = null;
        undoMessage = null;
        undoIndex = -1;
        undoPrevStatus = -1;
        undoPrevPausedUntil = -1;
    }

    private View buildUndoBar() {
        if (undoSub == null
                || System.currentTimeMillis() > undoExpiryMs) {
            clearUndo();
            return null;
        }
        LinearLayout bar = row();
        bar.setPadding(dp(16), dp(8), dp(8), dp(8));
        bar.setBackground(roundedStroke(SURFACE2, 16, BORDER));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(dp(16), dp(4), dp(16), dp(8));
        bar.setLayoutParams(lp);
        bar.addView(text(undoMessage, 15, TEXT, false), weight(1));
        Button undo = button("Desfazer", SURFACE2, MINT);
        undo.setMinHeight(dp(48));
        undo.setOnClickListener(v -> performUndo());
        bar.addView(undo);
        undoBarView = bar;
        return bar;
    }

    private void performUndo() {
        if (undoSub == null) return;
        Sub s = undoSub;
        if (undoExpireRunnable != null)
            undoHandler.removeCallbacks(undoExpireRunnable);
        if (undoIsDelete) {
            if (!subs.contains(s)) {
                int at = undoIndex < 0 ? subs.size()
                        : Math.min(undoIndex, subs.size());
                subs.add(at, s);
            }
        } else {
            s.status = undoPrevStatus >= 0 ? undoPrevStatus : Sub.ACTIVE;
            s.pausedUntilDay = undoPrevPausedUntil;
        }
        clearUndo();
        undoBarView = null;
        persist();
        toast(s.name + " restaurada.");
        showMain();
    }

    // ------------------------------------------------------------ formulario

    private void showFormDraft(Sub draft, Sub existing) {
        // reaproveita showForm tratando o rascunho como base
        Sub base = draft.copy();
        if (existing == null) base.id = 0;
        showFormInternal(base, existing, true);
    }

    private void showForm(Sub existing, String prefillName, String prefillCategory) {
        showFormInternal(existing, existing, false, prefillName, prefillCategory);
    }

    private void showFormInternal(Sub base, Sub existing, boolean isDraft) {
        showFormInternal(base, existing, isDraft, null, null);
    }

    private void showFormInternal(Sub base, Sub existing, boolean isDraft,
                                  String prefillName, String prefillCategory) {
        formOpen = true;
        final Sub draft = base != null ? base.copy() : new Sub();
        if (existing == null && !isDraft) {
            draft.nextChargeDay = Sub.today();
            draft.anchorDay = Sub.ymd(draft.nextChargeDay)[2];
            draft.colorIndex = subs.size() % PALETTE.length;
            if (prefillName != null) draft.name = prefillName;
            if (prefillCategory != null) draft.category = prefillCategory;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = column(20);
        header.setPadding(dp(20), dp(20), dp(20), dp(4));
        header.addView(headerBlock(
                existing == null && !isDraft ? "Nova assinatura"
                        : existing == null ? "Nova assinatura"
                        : "Editar assinatura",
                "Preencha e a gente lembra você"));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout form = column(20);
        form.setPadding(dp(20), dp(4), dp(20), dp(20));
        scroll.addView(form);
        root.addView(scroll);

        form.addView(label("Nome"));
        EditText nameInput = input("Ex.: Netflix", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameInput.setText(draft.name);
        form.addView(nameInput);

        form.addView(label("Valor da cobrança (R$)"));
        EditText priceInput = input("Ex.: 29,90",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (draft.priceCents > 0)
            priceInput.setText(moneyInputText(draft.priceCents));
        form.addView(priceInput);

        form.addView(label("Ciclo de cobrança"));
        LinearLayout cycleRow = new LinearLayout(this);
        cycleRow.setOrientation(LinearLayout.VERTICAL);
        form.addView(cycleRow);
        final Runnable[] rebuildCycles = new Runnable[1];
        rebuildCycles[0] = () -> {
            cycleRow.removeAllViews();
            List<TextView> chips = new ArrayList<>();
            for (int i = 0; i < Sub.CYCLE_NAMES.length; i++) {
                final int idx = i;
                TextView c = chip(Sub.CYCLE_NAMES[i], draft.cycle == i);
                c.setOnClickListener(v -> { draft.cycle = idx; rebuildCycles[0].run(); });
                chips.add(c);
            }
            cycleRow.addView(chipRow(chips));
        };
        rebuildCycles[0].run();

        form.addView(label("Próxima cobrança"));
        Button dateButton = button(Sub.dateLabel(draft.nextChargeDay), SURFACE2, TEXT);
        dateButton.setLayoutParams(matchWrap());
        dateButton.setOnClickListener(v -> {
            int[] p = Sub.ymd(draft.nextChargeDay);
            new DatePickerDialog(this, dialogTheme(), (view, year, month, dayOfMonth) -> {
                draft.nextChargeDay = Sub.epochDay(year, month + 1, dayOfMonth);
                draft.anchorDay = dayOfMonth;
                dateButton.setText(Sub.dateLabel(draft.nextChargeDay));
            }, p[0], p[1] - 1, p[2]).show();
        });
        form.addView(dateButton);

        CheckBox trialBox = new CheckBox(this);
        trialBox.setText(I18n.tr("Estou em teste grátis (a data acima é o fim do teste)"));
        styleCheckBox(trialBox);
        trialBox.setTextSize(15);
        trialBox.setChecked(draft.trial);
        trialBox.setPadding(0, dp(12), 0, 0);
        form.addView(trialBox);

        form.addView(label("Dividir com quantas pessoas"));
        EditText splitInput = input("Ex.: 2 (1 = só você)",
                InputType.TYPE_CLASS_NUMBER);
        splitInput.setText(String.valueOf(Math.max(1, draft.splitPeople)));
        form.addView(splitInput);
        form.addView(text("Os totais usam a sua parte do valor.",
                13, MUTED, false));

        form.addView(label("Reajuste programado (opcional)"));
        EditText scheduledInput = input("Novo valor, ex.: 34,90",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (draft.hasScheduledPrice())
            scheduledInput.setText(
                    moneyInputText(draft.scheduledPriceCents));
        form.addView(scheduledInput);
        gap(form, 8);
        final long[] scheduledDay = {draft.scheduledPriceDay};
        Button scheduledDate = button(scheduledDay[0] >= 0
                ? "A partir de " + Sub.dateLabel(scheduledDay[0])
                : "Escolher a data do reajuste", SURFACE2, TEXT);
        scheduledDate.setLayoutParams(matchWrap());
        scheduledDate.setOnClickListener(v -> {
            long baseDay = scheduledDay[0] >= 0
                    ? scheduledDay[0] : Sub.today() + 30;
            int[] pp = Sub.ymd(baseDay);
            new DatePickerDialog(this, dialogTheme(),
                    (view, year, month, dayOfMonth) -> {
                        scheduledDay[0] =
                                Sub.epochDay(year, month + 1, dayOfMonth);
                        scheduledDate.setText("A partir de "
                                + Sub.dateLabel(scheduledDay[0]));
                    }, pp[0], pp[1] - 1, pp[2]).show();
        });
        form.addView(scheduledDate);
        form.addView(text("Deixe o novo valor vazio para não "
                + "programar reajuste. Avisamos 3 dias antes.",
                13, MUTED, false));

        form.addView(label("Categoria"));
        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.VERTICAL);
        form.addView(catRow);
        final Runnable[] rebuildCats = new Runnable[1];
        rebuildCats[0] = () -> {
            catRow.removeAllViews();
            List<TextView> chips = new ArrayList<>();
            for (String cat : Sub.CATEGORIES) {
                TextView c = chip(cat, cat.equals(draft.category));
                c.setOnClickListener(v -> { draft.category = cat; rebuildCats[0].run(); });
                chips.add(c);
            }
            catRow.addView(chipRow(chips));
        };
        rebuildCats[0].run();

        form.addView(label("Forma de pagamento"));
        Spinner paymentSpinner = spinner(I18n.paymentLabels(),
                I18n.paymentIndex(draft.payment));
        form.addView(paymentSpinner);

        form.addView(label("Status"));
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.VERTICAL);
        form.addView(statusRow);
        final Runnable[] rebuildStatus = new Runnable[1];
        rebuildStatus[0] = () -> {
            statusRow.removeAllViews();
            List<TextView> chips = new ArrayList<>();
            for (int i = 0; i < Sub.STATUS_NAMES.length; i++) {
                final int idx = i;
                TextView c = chip(Sub.STATUS_NAMES[i], draft.status == i);
                c.setOnClickListener(v -> { draft.status = idx; rebuildStatus[0].run(); });
                chips.add(c);
            }
            statusRow.addView(chipRow(chips));
        };
        rebuildStatus[0].run();

        form.addView(label("Lembrete de vencimento"));
        String[] reminderLabels = {"No dia, às 9h", "1 dia antes, às 9h",
                "3 dias antes, às 9h", "7 dias antes, às 9h"};
        int[] reminderValues = {0, 1, 3, 7};
        int reminderSel = 2;
        for (int i = 0; i < reminderValues.length; i++)
            if (reminderValues[i] == draft.reminderDays) reminderSel = i;
        Spinner reminderSpinner = spinner(reminderLabels, reminderSel);
        form.addView(reminderSpinner);

        form.addView(label("Cor do ícone"));
        LinearLayout colorRow = row();
        final Runnable[] rebuildColors = new Runnable[1];
        rebuildColors[0] = () -> {
            colorRow.removeAllViews();
            for (int i = 0; i < PALETTE.length; i++) {
                final int idx = i;
                TextView dot = text("", 14, Color.WHITE, true);
                dot.setContentDescription(I18n.tr("Cor " + (i + 1)));
                GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(PALETTE[i]);
                if (draft.colorIndex == i) circle.setStroke(dp(3),
                        lightTheme ? TEXT : Color.WHITE);
                dot.setBackground(circle);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
                dot.setLayoutParams(lp);
                dot.setClickable(true);
                dot.setOnClickListener(v -> {
                    draft.colorIndex = idx;
                    rebuildColors[0].run();
                    if (refreshIcons != null) refreshIcons.run();
                });
                LinearLayout cell = new LinearLayout(this);
                cell.setGravity(Gravity.CENTER);
                cell.addView(dot);
                colorRow.addView(cell, weight(1));
            }
        };
        rebuildColors[0].run();
        form.addView(colorRow);

        form.addView(label("Ícone"));
        LinearLayout iconBox = new LinearLayout(this);
        iconBox.setOrientation(LinearLayout.VERTICAL);
        form.addView(iconBox);
        final Runnable[] rebuildIcons = new Runnable[1];
        rebuildIcons[0] = () -> {
            iconBox.removeAllViews();
            // linha de tipos: letra, foto
            LinearLayout typeRow = row();
            TextView letterChip = chip("Letra inicial",
                    draft.iconKind == IconView.KIND_LETTER);
            letterChip.setOnClickListener(v -> {
                draft.iconKind = IconView.KIND_LETTER;
                rebuildIcons[0].run();
            });
            typeRow.addView(letterChip);
            TextView photoChip = chip(draft.iconPhoto.isEmpty()
                    ? "Foto personalizada" : "Trocar foto",
                    draft.iconKind == IconView.KIND_PHOTO);
            photoChip.setOnClickListener(v -> {
                if (captureForm != null) captureForm.run();
                pendingDraft = draft;
                pendingExisting = existing;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                startActivityForResult(intent, REQ_ICON_PHOTO);
            });
            typeRow.addView(photoChip);
            if (draft.iconKind == IconView.KIND_PHOTO
                    && !draft.iconPhoto.isEmpty()) {
                IconView preview = iconFor(draft, 44);
                typeRow.addView(preview);
            }
            iconBox.addView(typeRow);
            gap(iconBox, 12);
            // grade de simbolos pre-definidos, 6 por linha
            for (int rowStart = 0; rowStart < IconView.PRESET_NAMES.length;
                 rowStart += 6) {
                LinearLayout gridRow = row();
                for (int i = rowStart;
                     i < Math.min(rowStart + 6, IconView.PRESET_NAMES.length);
                     i++) {
                    final int idx = i;
                    LinearLayout cell = new LinearLayout(this);
                    cell.setOrientation(LinearLayout.VERTICAL);
                    cell.setGravity(Gravity.CENTER);
                    IconView iv = new IconView(this);
                    iv.setIcon(PALETTE[Math.abs(draft.colorIndex)
                                    % PALETTE.length],
                            IconView.KIND_PRESET, idx, "", "");
                    iv.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
                    iv.setContentDescription(I18n.tr(IconView.PRESET_NAMES[idx]));
                    cell.addView(iv);
                    TextView name = text(IconView.PRESET_NAMES[idx], 11,
                            draft.iconKind == IconView.KIND_PRESET
                                    && draft.iconPreset == idx ? MINT : MUTED,
                            draft.iconKind == IconView.KIND_PRESET
                                    && draft.iconPreset == idx);
                    name.setGravity(Gravity.CENTER);
                    cell.addView(name);
                    cell.setPadding(0, dp(6), 0, dp(6));
                    if (draft.iconKind == IconView.KIND_PRESET
                            && draft.iconPreset == idx)
                        cell.setBackground(roundedStroke(SURFACE2, 16, MINT));
                    cell.setClickable(true);
                    cell.setContentDescription(
                            I18n.tr(IconView.PRESET_NAMES[idx]));
                    cell.setOnClickListener(v -> {
                        draft.iconKind = IconView.KIND_PRESET;
                        draft.iconPreset = idx;
                        rebuildIcons[0].run();
                    });
                    gridRow.addView(cell, weight(1));
                }
                iconBox.addView(gridRow);
            }
        };
        rebuildIcons[0].run();
        refreshIcons = rebuildIcons[0];

        form.addView(label("Notas (opcional)"));
        EditText notesInput = input("Ex.: plano família, divido com meu irmão",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        notesInput.setMinLines(2);
        notesInput.setText(draft.notes);
        form.addView(notesInput);

        // Guarda o que ja foi digitado/escolhido no rascunho. Sem isso,
        // voltar do seletor de foto reconstruia o formulario e apagava
        // nome, valor, pagamento, lembrete, teste gratis e notas.
        captureForm = () -> {
            draft.name = nameInput.getText().toString();
            draft.priceCents = Sub.parseMoney(priceInput.getText().toString());
            draft.trial = trialBox.isChecked();
            draft.payment =
                    Sub.PAYMENTS[paymentSpinner.getSelectedItemPosition()];
            draft.reminderDays =
                    reminderValues[reminderSpinner.getSelectedItemPosition()];
            draft.notes = notesInput.getText().toString();
            try {
                draft.splitPeople = Integer.parseInt(
                        splitInput.getText().toString().trim());
            } catch (Exception ignored) { draft.splitPeople = 1; }
            long sched = Sub.parseMoney(
                    scheduledInput.getText().toString());
            if (sched >= 0 && scheduledDay[0] >= 0) {
                draft.scheduledPriceCents = sched;
                draft.scheduledPriceDay = scheduledDay[0];
            } else {
                draft.scheduledPriceCents = -1;
                draft.scheduledPriceDay = -1;
            }
        };

        if (existing != null) {
            gap(form, 18);
            Button delete = button("Excluir assinatura", SURFACE2, RED);
            delete.setLayoutParams(matchWrap());
            delete.setOnClickListener(v -> confirmDelete(existing));
            form.addView(delete);
        }

        LinearLayout footer = column(20);
        footer.setPadding(dp(20), dp(8), dp(20), dp(20));
        LinearLayout footerRow = row();
        Button cancel = button("Voltar", SURFACE2, TEXT);
        cancel.setOnClickListener(v -> showMain());
        footerRow.addView(cancel, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        footerRow.addView(spacer);
        Button save = button("Salvar assinatura", ACCENT, Color.WHITE);
        save.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            long price = Sub.parseMoney(priceInput.getText().toString());
            if (name.isEmpty()) {
                toast("Dê um nome para a assinatura.");
                nameInput.requestFocus();
                return;
            }
            if (price < 0) {
                toast("Informe o valor, por exemplo 29,90.");
                priceInput.requestFocus();
                return;
            }
            draft.name = name;
            draft.priceCents = price;
            draft.trial = trialBox.isChecked();
            draft.payment = Sub.PAYMENTS[paymentSpinner.getSelectedItemPosition()];
            draft.reminderDays =
                    reminderValues[reminderSpinner.getSelectedItemPosition()];
            draft.notes = notesInput.getText().toString().trim();
            int split = 1;
            try {
                split = Integer.parseInt(
                        splitInput.getText().toString().trim());
            } catch (Exception ignored) { }
            if (split < 1 || split > 100) {
                toast("Dividir com quantas pessoas? Use de 1 a 100.");
                splitInput.requestFocus();
                return;
            }
            draft.splitPeople = split;
            String schedText = scheduledInput.getText().toString().trim();
            if (schedText.isEmpty()) {
                draft.scheduledPriceCents = -1;
                draft.scheduledPriceDay = -1;
            } else {
                long sched = Sub.parseMoney(schedText);
                if (sched < 0 || scheduledDay[0] < 0) {
                    toast("Informe o novo valor e a data do reajuste.");
                    scheduledInput.requestFocus();
                    return;
                }
                draft.scheduledPriceCents = sched;
                draft.scheduledPriceDay = scheduledDay[0];
            }
            if (draft.status != Sub.PAUSED) draft.pausedUntilDay = -1;
            // Cadastro novo com nome parecido: so avisa, nunca bloqueia.
            // Quem paga duas da mesma confirma e cadastra mesmo assim.
            if (existing == null) {
                Sub similar = Sub.findSimilar(subs, name);
                if (similar != null) {
                    confirmDuplicate(similar, () -> finishSaveForm(
                            draft, existing, name));
                    return;
                }
            }
            finishSaveForm(draft, existing, name);
        });
        footerRow.addView(save, weight(1));
        footer.addView(footerRow);
        root.addView(footer);

        setContentView(root);
        root.setAlpha(0f);
        root.setTranslationX(dp(36));
        root.animate().alpha(1f).translationX(0f).setDuration(320)
                .setInterpolator(EASE_OUT).start();
        if (scrollToIcons) {
            scrollToIcons = false;
            scroll.post(() -> scroll.scrollTo(0,
                    Math.max(0, iconBox.getTop() - dp(48))));
        }
    }

    /** Aviso de possivel duplicada: cadastrar mesmo assim ou voltar. */
    private void confirmDuplicate(Sub similar, Runnable onConfirm) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Parece duplicada", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("Você já tem \u201c" + similar.name
                + "\u201d cadastrada, "
                + Sub.money(similar.priceCents)
                + Sub.CYCLE_SUFFIX[similar.cycle]
                + ". Quer cadastrar outra mesmo assim?",
                15, MUTED, false));
        gap(shell, 18);
        final AlertDialog[] holder = new AlertDialog[1];
        Button confirm = button("Cadastrar mesmo assim", ACCENT, Color.WHITE);
        confirm.setLayoutParams(matchWrap());
        confirm.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            onConfirm.run();
        });
        shell.addView(confirm);
        gap(shell, 10);
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setLayoutParams(matchWrap());
        back.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(back);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    /** Grava o formulario (novo ou edicao) e volta para a lista. */
    private void finishSaveForm(Sub draft, Sub existing, String name) {
            if (existing == null) {
                draft.id = store.nextId();
                subs.add(draft);
            } else {
                Sub target = byId(existing.id);
                if (target != null) {
                    if (draft.cycle != target.cycle
                            || draft.nextChargeDay != target.nextChargeDay
                            || draft.anchorDay != target.anchorDay)
                        draft.clearUndoMarkPaid();
                    int at = subs.indexOf(target);
                    subs.set(at, draft);
                }
            }
            persist();
            if (draft.status == Sub.ACTIVE) maybeAskNotificationPermission();
            haptic(getWindow().getDecorView());
            toast(name + " salva.");
            showMain();
    }

    private int indexOf(String[] items, String value) {
        for (int i = 0; i < items.length; i++)
            if (items[i].equals(value)) return i;
        return items.length - 1;
    }


    // ------------------------------------------------- avisos de permissao

    /** Topico com ponto menta, como na previa dos avisos. */
    private void permissionBullet(LinearLayout shell, String text) {
        LinearLayout line = row();
        line.setGravity(Gravity.TOP);
        View dot = new View(this);
        dot.setBackground(rounded(MINT, 999));
        LinearLayout.LayoutParams dotLp =
                new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.setMargins(0, dp(7), dp(10), 0);
        dot.setLayoutParams(dotLp);
        dot.setImportantForAccessibility(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        line.addView(dot);
        line.addView(text(text, 15, MUTED, false), weight(1));
        shell.addView(line);
        gap(shell, 8);
    }

    /**
     * Dialogo de explicacao de permissao sensivel: titulo, paragrafo,
     * topicos e botoes primario/secundario, no visual do app.
     */
    private void permissionDialog(String title, String body,
            String[] bullets, String primaryLabel,
            Runnable primaryAction, String secondaryLabel) {
        LinearLayout shell = dialogShell();
        shell.addView(text(title, 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text(body, 15, MUTED, false));
        gap(shell, 12);
        for (String bullet : bullets) permissionBullet(shell, bullet);
        gap(shell, 10);
        final AlertDialog[] holder = new AlertDialog[1];
        Button primary = button(primaryLabel, ACCENT, Color.WHITE);
        primary.setLayoutParams(matchWrap());
        primary.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            primaryAction.run();
        });
        shell.addView(primary);
        gap(shell, 10);
        Button secondary = button(secondaryLabel, SURFACE2, TEXT);
        secondary.setLayoutParams(matchWrap());
        secondary.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(secondary);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    /** Aviso antes de ativar a leitura de notificacoes bancarias. */
    private void showBankNotificationExplanation(boolean simulated) {
        permissionDialog("Ler notificações do banco?",
                "Com a sua permissão, o Kadra lê só notificações "
                        + "de apps de banco conhecidos e da Google "
                        + "Play para detectar cobranças e sugerir a "
                        + "confirmação.",
                new String[]{
                        "Códigos de verificação, saldos e propagandas "
                                + "são ignorados.",
                        "Nada sai do aparelho. Dá para desligar "
                                + "quando quiser.",
                        "No Android 13+, pode ser preciso liberar "
                                + "\"configurações restritas\". O Play "
                                + "Protect também pode avisar."},
                "Continuar",
                () -> {
                    if (simulated) {
                        toast("Simulação: abriria as configurações "
                                + "de acesso às notificações.");
                        return;
                    }
                    try {
                        startActivity(new Intent(
                                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                    } catch (Exception e) {
                        toast("Não consegui abrir as configurações "
                                + "do Android.");
                    }
                },
                "Agora não");
    }

    /** Aviso antes do pedido de notificacoes de lembrete. */
    private void showReminderExplanation(boolean simulated) {
        permissionDialog("Avisar dos vencimentos?",
                "Com a permissão de notificações, o Kadra avisa "
                        + "às 9h quando uma assinatura está para "
                        + "vencer, com botões para marcar como paga "
                        + "ou adiar.",
                new String[]{
                        "Sem propaganda e sem avisos de outras coisas.",
                        "Se recusar, o app continua funcionando; "
                                + "só não avisa.",
                        "Dá para mudar depois nas configurações "
                                + "do Android."},
                "Permitir avisos",
                () -> {
                    if (simulated) {
                        toast("Simulação: pediria a permissão "
                                + "ao Android.");
                        return;
                    }
                    store.setNotificationExplained();
                    requestPermissions(new String[]{
                            Manifest.permission.POST_NOTIFICATIONS},
                            REQ_NOTIF);
                },
                "Agora não");
        if (!simulated) store.setNotificationExplained();
    }

    /** Aviso antes de liberar a instalacao da atualizacao. */
    private void showInstallExplanation(boolean simulated,
            Runnable openSettings) {
        permissionDialog("Permitir instalar a atualização",
                "Para atualizar pelo app, o Android precisa da sua "
                        + "permissão para o Kadra instalar apps. "
                        + "Ative \"Permitir desta fonte\" e volte: "
                        + "o download continua sozinho.",
                new String[]{
                        "Só o APK oficial da release é baixado.",
                        "A confirmação final continua sendo sua, "
                                + "na tela do Android.",
                        "O Play Protect pode avisar por ser app "
                                + "fora da Play Store."},
                "Abrir configurações",
                () -> {
                    if (simulated) {
                        toast("Simulação: abriria as configurações "
                                + "de instalação.");
                        return;
                    }
                    openSettings.run();
                },
                "Cancelar");
    }

    private void maybeAskNotificationPermission() {
        boolean granted = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_GRANTED;
        if (Sub.shouldExplainNotifications(Build.VERSION.SDK_INT,
                granted, store.notificationExplained()))
            showReminderExplanation(false);
    }

    // ------------------------------------------------------------ resumo

    private void buildSummaryTab(LinearLayout content) {
        if (subs.isEmpty()) {
            content.addView(emptyStateCard(
                    "Nada para resumir ainda",
                    "Quando você adicionar assinaturas, o Resumo mostra "
                            + "totais por mês e por ano, orçamento, "
                            + "gráfico de pagamentos e as próximas "
                            + "cobranças.",
                    "Adicionar assinatura",
                    () -> { tab = 0; showForm(null, null, null); }));
            return;
        }
        long today = Sub.today();
        double monthly = Sub.totalMonthlyCents(subs, Sub.ACTIVE);
        double cancelledMonthly = Sub.totalMonthlyCents(subs, Sub.CANCELLED);
        long totalPaid = 0;
        int active = 0, paused = 0, cancelled = 0;
        for (Sub s : subs) {
            totalPaid += s.totalPaidCents;
            if (s.status == Sub.ACTIVE) active++;
            else if (s.status == Sub.PAUSED) paused++;
            else cancelled++;
        }

        String[][] stats = {
                {"Por mês", Sub.moneyRounded(monthly)},
                {"Por ano", Sub.moneyRounded(monthly * 12)},
                {"Próximos 30 dias", Sub.money(Sub.dueWithinCents(subs, today, 30))},
                {"Já pago no total", Sub.money(totalPaid)}};
        int[] statColors = {TEXT, TEXT, AMBER, MINT};
        for (int r = 0; r < 2; r++) {
            LinearLayout statRow = row();
            statRow.setGravity(Gravity.TOP);
            for (int cIdx = 0; cIdx < 2; cIdx++) {
                int i = r * 2 + cIdx;
                LinearLayout box = column(14);
                box.setBackground(roundedStroke(SURFACE, 20, BORDER));
                TextView sl = text(I18n.tr(stats[i][0])
                        .toUpperCase(java.util.Locale.ROOT),
                        11, MUTED, true);
                sl.setLetterSpacing(0.06f);
                box.addView(sl);
                gap(box, 6);
                box.addView(text(stats[i][1], 24, statColors[i], true));
                LinearLayout.LayoutParams blp = weight(1);
                blp.setMargins(cIdx == 0 ? 0 : dp(4), 0, cIdx == 0 ? dp(4) : 0, dp(8));
                statRow.addView(box, blp);
            }
            content.addView(statRow);
        }
        content.addView(text(active + " ativas · " + paused + " pausadas · "
                + cancelled + " canceladas", 14, MUTED, false));
        gap(content, 10);

        content.addView(summaryBudgetCard(monthly));
        LinearLayout reserveCard = summaryReserveCard(today);
        if (reserveCard != null) content.addView(reserveCard);
        content.addView(summaryChartCard(today));
        content.addView(summaryForecastCard(today));
        content.addView(summaryCalendarCard(today));
        LinearLayout topCard = summaryTopCard(monthly);
        if (topCard != null) content.addView(topCard);
        LinearLayout paymentCard = summaryPaymentCard();
        if (paymentCard != null) content.addView(paymentCard);

        if (cancelledMonthly > 0) {
            LinearLayout eco = column(0);
            eco.setPadding(dp(16), dp(14), dp(16), dp(14));
            eco.setBackground(roundedStroke(MINT_BG, 20, MINT_BORDER));
            LinearLayout.LayoutParams elp = matchWrap();
            elp.setMargins(0, 0, 0, dp(8));
            eco.setLayoutParams(elp);
            eco.addView(text("Você economiza", 14, MUTED, false));
            eco.addView(text(Sub.moneyRounded(cancelledMonthly) + "/mês",
                    28, MINT, true));
            eco.addView(text("com as assinaturas canceladas", 14, MUTED, false));
            content.addView(eco);
        }

        // gasto mensal por categoria (so ativas)
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Sub s : subs) {
            if (s.status != Sub.ACTIVE) continue;
            Double cur = byCategory.get(s.category);
            byCategory.put(s.category, (cur == null ? 0 : cur) + s.monthlyCents());
        }
        if (!byCategory.isEmpty()) {
            LinearLayout cats = card();
            cats.addView(text("Gasto mensal por categoria", 18, TEXT, true));
            gap(cats, 10);
            double max = 0;
            for (double v : byCategory.values()) max = Math.max(max, v);
            List<Map.Entry<String, Double>> entries =
                    new ArrayList<>(byCategory.entrySet());
            entries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            int catIdx = 0;
            for (Map.Entry<String, Double> e : entries) {
                LinearLayout line = row();
                line.addView(text(e.getKey(), 14, TEXT, false), weight(1));
                line.addView(text(Sub.moneyRounded(e.getValue()), 14, TEXT, true));
                cats.addView(line);
                gap(cats, 4);
                LinearLayout barTrack = row();
                View bar = new View(this);
                bar.setBackground(rounded(
                        PALETTE[catIdx++ % PALETTE.length], 999));
                float frac = max > 0 ? (float) (e.getValue() / max) : 0f;
                bar.setLayoutParams(new LinearLayout.LayoutParams(0, dp(8),
                        Math.max(frac, 0.02f)));
                View rest = new View(this);
                rest.setBackground(rounded(SURFACE2, 999));
                rest.setLayoutParams(new LinearLayout.LayoutParams(0, dp(8),
                        Math.max(1f - frac, 0.001f)));
                barTrack.addView(bar);
                barTrack.addView(rest);
                cats.addView(barTrack);
                gap(cats, 10);
            }
            content.addView(cats);
        }

        // proximas cobrancas
        List<Sub> upcoming = Sub.filterSort(subs, "", Sub.ACTIVE, Sub.SORT_DUE);
        if (!upcoming.isEmpty()) {
            LinearLayout up = card();
            up.addView(text("Próximas cobranças", 18, TEXT, true));
            gap(up, 8);
            int shown = 0;
            for (Sub s : upcoming) {
                if (shown++ >= 5) break;
                long d = s.daysUntil(today);
                LinearLayout line = row();
                LinearLayout left = new LinearLayout(this);
                left.setOrientation(LinearLayout.VERTICAL);
                left.addView(text(s.name, 15, TEXT, true));
                left.addView(text(Sub.dateLabel(s.nextChargeDay) + " · "
                        + Sub.dueLabel(d), 13,
                        d < 0 ? RED : d <= 3 ? AMBER : MUTED, false));
                line.addView(left, weight(1));
                line.addView(text(Sub.money(s.priceCents), 15, TEXT, true));
                line.setPadding(0, dp(6), 0, dp(6));
                final Sub target = s;
                line.setOnClickListener(v -> { dialogOrigin = v; showDetail(target); });
                up.addView(line);
            }
            content.addView(up);
        }

    }


    private LinearLayout horizontalBar(double frac, int color) {
        LinearLayout track = row();
        View bar = new View(this);
        bar.setBackground(rounded(color, 999));
        double clamped = Math.max(0, Math.min(1, frac));
        bar.setLayoutParams(new LinearLayout.LayoutParams(0, dp(8),
                (float) Math.max(clamped, 0.02)));
        View rest = new View(this);
        rest.setBackground(rounded(SURFACE2, 999));
        rest.setLayoutParams(new LinearLayout.LayoutParams(0, dp(8),
                (float) Math.max(1 - clamped, 0.001)));
        track.addView(bar);
        track.addView(rest);
        return track;
    }

    private void summaryBarRow(LinearLayout parent, String label,
                               String value, double frac, int color) {
        LinearLayout line = row();
        line.addView(text(label, 15, TEXT, true), weight(1));
        TextView amount = text(value, 15, TEXT, true);
        amount.setGravity(Gravity.END);
        line.addView(amount);
        parent.addView(line);
        gap(parent, 5);
        parent.addView(horizontalBar(frac, color));
        gap(parent, 12);
    }

    private LinearLayout summaryBudgetCard(double monthly) {
        LinearLayout card = card();
        long budget = store.budgetCents();
        // Com o interruptor da reserva ligado, o valor comparado usa a
        // reserva pelo preco vigente na proxima cobranca (sem somar a
        // reserva duas vezes: o total mensal ja inclui anual/12 etc.).
        boolean includeReserve = store.reserveInBudget();
        double budgetMonthly = Sub.budgetMonthlyCents(subs, includeReserve);
        double reserve = Sub.totalReserveMonthlyCents(subs);
        LinearLayout head = row();
        head.addView(text("Orçamento mensal", 18, TEXT, true), weight(1));
        if (budget > 0) {
            TextView edit = text("Editar", 15, ACCENT, true);
            edit.setGravity(Gravity.CENTER);
            edit.setMinHeight(dp(48));
            edit.setPadding(dp(12), 0, dp(4), 0);
            edit.setClickable(true);
            edit.setContentDescription(I18n.tr("Editar orçamento mensal"));
            pressable(edit);
            edit.setOnClickListener(v -> showBudgetEditor(monthly));
            head.addView(edit);
        }
        card.addView(head);
        gap(card, 8);
        if (budget <= 0) {
            card.addView(text("Defina um limite para acompanhar quanto "
                    + "suas assinaturas ativas pesam por mês.",
                    14, MUTED, false));
            gap(card, 14);
            Button define = button("Definir orçamento", ACCENT, Color.WHITE);
            define.setLayoutParams(matchWrap());
            define.setOnClickListener(v -> showBudgetEditor(monthly));
            card.addView(define);
            return card;
        }

        LinearLayout values = row();
        values.addView(text(Sub.moneyRounded(budgetMonthly), 27, TEXT, true),
                weight(1));
        TextView limit = text("de " + Sub.money(budget), 15, MUTED, false);
        limit.setGravity(Gravity.END);
        values.addView(limit);
        card.addView(values);
        gap(card, 10);
        int status = Sub.budgetStatus(budgetMonthly, budget);
        int color = status == 3 ? RED : status == 2 ? AMBER : MINT;
        card.addView(horizontalBar(budgetMonthly / budget, color));
        gap(card, 8);
        long diff = Math.abs(Math.round(budgetMonthly) - budget);
        String message;
        if (status == 3) {
            message = "Acima do limite por " + Sub.money(diff) + ".";
        } else if (diff == 0) {
            message = "Você atingiu o limite do orçamento.";
        } else if (status == 2) {
            message = "Perto do limite: faltam " + Sub.money(diff) + ".";
        } else {
            message = "Dentro do orçamento: faltam " + Sub.money(diff) + ".";
        }
        card.addView(text(message, 14, color, true));
        if (includeReserve && reserve > 0) {
            gap(card, 6);
            card.addView(text("Inclui a reserva de "
                    + Sub.moneyRounded(reserve)
                    + "/mês para as cobranças grandes.",
                    13, MUTED, false));
        }
        return card;
    }

    /**
     * Reserva para cobrancas trimestrais/semestrais/anuais: quanto
     * guardar por mes para elas nao pesarem de uma vez. Sem plano
     * grande ativo, o card nao aparece.
     */
    private LinearLayout summaryReserveCard(long today) {
        List<Sub> reserveSubs = Sub.reserveSubs(subs);
        if (reserveSubs.isEmpty()) return null;
        double reserve = Sub.totalReserveMonthlyCents(subs);
        LinearLayout card = card();
        card.addView(text("Reserva para cobranças grandes", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Guarde esse valor todo mês para as cobranças "
                + "trimestrais, semestrais e anuais não pesarem de "
                + "uma vez.", 14, MUTED, false));
        gap(card, 12);
        card.addView(text(Sub.moneyRounded(reserve) + "/mês",
                28, MINT, true));
        gap(card, 12);
        for (Sub s : reserveSubs) {
            LinearLayout line = row();
            line.setPadding(0, dp(6), 0, dp(6));
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.addView(text(s.name, 15, TEXT, true));
            String detail = Sub.money(s.priceOn(s.nextChargeDay))
                    + " · " + Sub.dateLabel(s.nextChargeDay);
            if (s.splitPeople > 1)
                detail += " · sua parte "
                        + Sub.money(s.shareOf(s.priceOn(s.nextChargeDay)));
            left.addView(text(detail, 13, MUTED, false));
            line.addView(left, weight(1));
            TextView amount = text(
                    Sub.moneyRounded(s.reserveMonthlyCents()) + "/mês",
                    15, TEXT, true);
            amount.setGravity(Gravity.END);
            line.addView(amount);
            final Sub target = s;
            line.setClickable(true);
            line.setContentDescription(I18n.tr("Abrir " + target.name));
            pressable(line);
            line.setOnClickListener(v -> {
                dialogOrigin = v;
                showDetail(target);
            });
            card.addView(line);
        }
        gap(card, 10);
        CheckBox reserveBox = new CheckBox(this);
        reserveBox.setText(I18n.tr("Contar a reserva no orçamento"));
        styleCheckBox(reserveBox);
        reserveBox.setTextSize(15);
        reserveBox.setMinHeight(dp(52));
        reserveBox.setChecked(store.reserveInBudget());
        reserveBox.setOnCheckedChangeListener((v, checked) -> {
            store.setReserveInBudget(checked);
            showMain();
        });
        card.addView(reserveBox);
        card.addView(text("O total mensal já inclui a parte mensal dos "
                + "planos grandes. Ligando, o orçamento mostra essa "
                + "reserva separada, pelo valor da próxima cobrança.",
                13, MUTED, false));
        return card;
    }

    private void showBudgetEditor(double monthly) {
        long budget = store.budgetCents();
        LinearLayout shell = dialogShell();
        shell.addView(text(budget > 0 ? "Editar orçamento mensal"
                : "Definir orçamento mensal", 20, TEXT, true));
        gap(shell, 6);
        shell.addView(text("O Kadra compara o limite com o valor mensal "
                + "equivalente das assinaturas ativas e avisa no Resumo "
                + "quando estiver perto ou acima.", 14, MUTED, false));
        shell.addView(label("Limite por mês (R$)"));
        EditText input = input("Ex.: 180,00",
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (budget > 0) input.setText(moneyInputText(budget));
        input.setSelection(input.getText().length());
        shell.addView(input);
        TextView error = text("", 14, RED, true);
        error.setPadding(0, dp(10), 0, 0);
        error.setVisibility(View.GONE);
        shell.addView(error);
        gap(shell, 18);

        final AlertDialog[] holder = new AlertDialog[1];
        Button save = button("Salvar orçamento", ACCENT, Color.WHITE);
        save.setLayoutParams(matchWrap());
        save.setOnClickListener(v -> {
            long cents = Sub.parseMoney(input.getText().toString());
            if (cents <= 0) {
                error.setText(I18n.tr("Informe um limite maior que zero, "
                        + "por exemplo 180,00."));
                error.setVisibility(View.VISIBLE);
                input.requestFocus();
                return;
            }
            store.setBudgetCents(cents);
            haptic(getWindow().getDecorView());
            toast(monthly > cents
                    ? "Orçamento salvo. Suas assinaturas já passam do limite."
                    : "Orçamento mensal salvo.");
            dismissAnimated(holder[0]);
            showMain();
        });
        shell.addView(save);
        if (budget > 0) {
            gap(shell, 10);
            Button remove = button("Remover orçamento", SURFACE2, RED);
            remove.setLayoutParams(matchWrap());
            remove.setOnClickListener(v -> {
                store.setBudgetCents(0);
                toast("Orçamento mensal removido.");
                dismissAnimated(holder[0]);
                showMain();
            });
            shell.addView(remove);
        }
        gap(shell, 10);
        Button cancel = button("Voltar", SURFACE2, TEXT);
        cancel.setLayoutParams(matchWrap());
        cancel.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(cancel);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    private LinearLayout summaryChartCard(long today) {
        LinearLayout card = card();
        card.addView(text("Pagamentos nos últimos 12 meses", 18, TEXT, true));
        gap(card, 4);
        card.addView(text("Toque numa barra para ver o mês",
                13, MUTED, false));
        long[] totals = Sub.last12MonthsCents(subs, today);
        long max = 0;
        for (long total : totals) max = Math.max(max, total);
        if (max <= 0) {
            gap(card, 14);
            card.addView(text("Nenhum pagamento detalhado neste período.",
                    15, TEXT, true));
            gap(card, 6);
            card.addView(text("Registre pagamentos anteriores no histórico "
                    + "de uma assinatura para o gráfico ganhar forma. "
                    + "Pagamentos antigos sem lançamento detalhado não entram.",
                    14, MUTED, false));
            return card;
        }

        String[] shortMonths = {"jan", "fev", "mar", "abr", "mai", "jun",
                "jul", "ago", "set", "out", "nov", "dez"};
        int[] todayParts = Sub.ymd(today);
        int currentMonth = todayParts[0] * 12 + todayParts[1] - 1;
        if (summaryChartSelected < 0 || summaryChartSelected > 11)
            summaryChartSelected = 11;

        gap(card, 14);
        LinearLayout selectedRow = row();
        TextView selectedMonth = text("", 15, TEXT, true);
        selectedRow.addView(selectedMonth, weight(1));
        TextView selectedValue = text("", 16, MINT, true);
        selectedValue.setGravity(Gravity.END);
        selectedRow.addView(selectedValue);
        card.addView(selectedRow);
        gap(card, 8);

        LinearLayout bars = row();
        bars.setGravity(Gravity.BOTTOM);
        bars.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(170)));
        View[] barViews = new View[12];
        Runnable refreshSelection = () -> {
            int monthIndex = currentMonth - 11 + summaryChartSelected;
            int year = Math.floorDiv(monthIndex, 12);
            int month = Math.floorMod(monthIndex, 12);
            selectedMonth.setText(I18n.monthYear(month + 1, year));
            selectedValue.setText(Sub.money(totals[summaryChartSelected]));
            for (int i = 0; i < barViews.length; i++) {
                if (barViews[i] != null) {
                    barViews[i].setBackground(rounded(
                            i == summaryChartSelected ? MINT : ACCENT, 7));
                }
            }
        };
        for (int i = 0; i < 12; i++) {
            final int index = i;
            int monthIndex = currentMonth - 11 + i;
            int year = Math.floorDiv(monthIndex, 12);
            int month = Math.floorMod(monthIndex, 12);
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            column.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
            column.setClickable(true);
            column.setContentDescription(I18n.monthYear(month + 1, year)
                    + ": " + Sub.money(totals[i])
                    + I18n.t(" em pagamentos", " in payments"));
            pressable(column);
            View bar = new View(this);
            int height = totals[i] <= 0 ? 3
                    : Math.max(10, (int) Math.round(124.0 * totals[i] / max));
            bar.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(height)));
            bar.setBackground(rounded(
                    i == summaryChartSelected ? MINT : ACCENT, 7));
            barViews[i] = bar;
            column.addView(bar);
            gap(column, 8);
            TextView monthLabel = text(shortMonths[month], 11, MUTED, false);
            monthLabel.setGravity(Gravity.CENTER);
            column.addView(monthLabel);
            column.setOnClickListener(v -> {
                summaryChartSelected = index;
                refreshSelection.run();
            });
            bars.addView(column);
        }
        card.addView(bars);
        refreshSelection.run();
        gap(card, 10);
        card.addView(text("Só lançamentos do histórico entram no gráfico.",
                13, MUTED, false));
        return card;
    }

    private LinearLayout summaryForecastCard(long today) {
        LinearLayout card = card();
        card.addView(text("Quanto vai sair", 18, TEXT, true));
        gap(card, 8);
        int[] periods = {30, 60, 90};
        for (int i = 0; i < periods.length; i++) {
            long[] forecast = Sub.forecast(subs, today, periods[i]);
            LinearLayout line = row();
            line.setPadding(0, dp(7), 0, dp(7));
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.addView(text("Próximos " + periods[i] + " dias",
                    15, TEXT, true));
            labels.addView(text(forecast[1]
                    + (forecast[1] == 1 ? " cobrança" : " cobranças"),
                    13, MUTED, false));
            line.addView(labels, weight(1));
            TextView amount = text(Sub.money(forecast[0]), 19,
                    i == 0 ? AMBER : TEXT, true);
            amount.setGravity(Gravity.END);
            line.addView(amount);
            card.addView(line);
            if (i < periods.length - 1) card.addView(divider());
        }
        gap(card, 6);
        card.addView(text("Conta cada cobrança ativa que cai no período, "
                + "incluindo uma vencida uma única vez.",
                13, MUTED, false));
        return card;
    }

    private LinearLayout summaryCalendarCard(long today) {
        LinearLayout card = card();
        renderSummaryCalendar(card, today);
        return card;
    }

    private void renderSummaryCalendar(LinearLayout card, long today) {
        card.removeAllViews();
        int[] todayParts = Sub.ymd(today);
        int displayedMonth = todayParts[0] * 12 + todayParts[1] - 1
                + summaryCalendarOffset;
        int year = Math.floorDiv(displayedMonth, 12);
        int month = Math.floorMod(displayedMonth, 12) + 1;
        List<Sub.Charge> charges = Sub.chargesInMonth(subs, year, month);
        Map<Long, List<Sub.Charge>> byDay = new LinkedHashMap<>();
        Map<Long, Long> totalsByDay = new LinkedHashMap<>();
        for (Sub.Charge charge : charges) {
            List<Sub.Charge> dayCharges = byDay.get(charge.day);
            if (dayCharges == null) {
                dayCharges = new ArrayList<>();
                byDay.put(charge.day, dayCharges);
            }
            dayCharges.add(charge);
            Long total = totalsByDay.get(charge.day);
            totalsByDay.put(charge.day,
                    (total == null ? 0 : total) + charge.sub.priceCents);
        }

        int[] selectedParts = Sub.ymd(summaryCalendarSelectedDay);
        if (summaryCalendarSelectedDay < 0
                || selectedParts[0] != year || selectedParts[1] != month) {
            summaryCalendarSelectedDay = summaryCalendarOffset == 0
                    ? today
                    : charges.isEmpty()
                            ? Sub.epochDay(year, month, 1)
                            : charges.get(0).day;
        }

        card.addView(text("Calendário de vencimentos", 18, TEXT, true));
        gap(card, 10);
        LinearLayout nav = row();
        Button prev = button("<", SURFACE2, TEXT);
        prev.setContentDescription(I18n.tr("Mês anterior"));
        prev.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        prev.setEnabled(summaryCalendarOffset > -24);
        prev.setAlpha(prev.isEnabled() ? 1f : 0.35f);
        prev.setOnClickListener(v -> {
            summaryCalendarOffset--;
            renderSummaryCalendar(card, today);
        });
        nav.addView(prev);
        TextView monthLabel = text(I18n.monthYear(month, year),
                17, TEXT, true);
        monthLabel.setGravity(Gravity.CENTER);
        nav.addView(monthLabel, weight(1));
        Button next = button(">", SURFACE2, TEXT);
        next.setContentDescription(I18n.tr("Próximo mês"));
        next.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        next.setEnabled(summaryCalendarOffset < 36);
        next.setAlpha(next.isEnabled() ? 1f : 0.35f);
        next.setOnClickListener(v -> {
            summaryCalendarOffset++;
            renderSummaryCalendar(card, today);
        });
        nav.addView(next);
        card.addView(nav);
        gap(card, 10);

        String[] weekdays = I18n.weekdayInitials();
        LinearLayout weekdayRow = row();
        for (String weekday : weekdays) {
            TextView label = text(weekday, 13, MUTED, true);
            label.setGravity(Gravity.CENTER);
            weekdayRow.addView(label, weight(1));
        }
        card.addView(weekdayRow);
        gap(card, 4);

        long firstDay = Sub.epochDay(year, month, 1);
        int firstColumn = (int) Math.floorMod(firstDay + 4, 7);
        int days = Sub.daysInMonth(year, month);
        int weeks = (firstColumn + days + 6) / 7;
        for (int week = 0; week < weeks; week++) {
            LinearLayout weekRow = row();
            for (int col = 0; col < 7; col++) {
                int dayNumber = week * 7 + col - firstColumn + 1;
                if (dayNumber < 1 || dayNumber > days) {
                    View spacer = new View(this);
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(
                            0, dp(52), 1));
                    weekRow.addView(spacer);
                    continue;
                }
                long day = Sub.epochDay(year, month, dayNumber);
                boolean selected = day == summaryCalendarSelectedDay;
                List<Sub.Charge> dayCharges = byDay.get(day);
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setLayoutParams(new LinearLayout.LayoutParams(
                        0, dp(52), 1));
                if (selected) cell.setBackground(rounded(ACCENT, 14));
                cell.setClickable(true);
                pressable(cell);
                long dayTotal = totalsByDay.containsKey(day)
                        ? totalsByDay.get(day) : 0;
                cell.setContentDescription(I18n.tr(Sub.dateLabel(day)
                        + (day == today ? ", hoje" : "")
                        + (dayCharges == null
                                ? ", sem cobranças"
                                : ", " + dayCharges.size()
                                        + (dayCharges.size() == 1
                                                ? " cobrança de "
                                                : " cobranças somando ")
                                        + Sub.money(dayTotal))));
                TextView number = text(String.valueOf(dayNumber), 16,
                        selected ? Color.WHITE : day == today ? MINT : TEXT,
                        selected || day == today);
                number.setGravity(Gravity.CENTER);
                cell.addView(number);
                View dot = new View(this);
                int dotColor = selected ? Color.WHITE
                        : dayCharges == null ? SURFACE
                        : PALETTE[Math.abs(dayCharges.get(0).sub.colorIndex)
                                % PALETTE.length];
                dot.setBackground(rounded(dotColor, 999));
                LinearLayout.LayoutParams dotParams =
                        new LinearLayout.LayoutParams(dp(7), dp(7));
                dotParams.setMargins(0, dp(3), 0, 0);
                dot.setLayoutParams(dotParams);
                cell.addView(dot);
                cell.setOnClickListener(v -> {
                    summaryCalendarSelectedDay = day;
                    renderSummaryCalendar(card, today);
                });
                weekRow.addView(cell);
            }
            card.addView(weekRow);
        }

        gap(card, 10);
        card.addView(divider());
        gap(card, 10);
        List<Sub.Charge> selectedCharges =
                byDay.get(summaryCalendarSelectedDay);
        long selectedTotal = totalsByDay.containsKey(summaryCalendarSelectedDay)
                ? totalsByDay.get(summaryCalendarSelectedDay) : 0;
        LinearLayout selectedHead = row();
        selectedHead.addView(text(Sub.dateLabel(summaryCalendarSelectedDay),
                16, TEXT, true), weight(1));
        if (selectedCharges != null) {
            TextView total = text(Sub.money(selectedTotal) + " no dia",
                    15, MINT, true);
            total.setGravity(Gravity.END);
            selectedHead.addView(total);
        }
        card.addView(selectedHead);
        if (selectedCharges == null) {
            gap(card, 6);
            card.addView(text(charges.isEmpty()
                    ? "Nenhuma cobrança ativa neste mês."
                    : "Nenhuma cobrança neste dia. Toque num dia com ponto "
                            + "para ver os vencimentos.",
                    14, MUTED, false));
        } else {
            for (Sub.Charge charge : selectedCharges) {
                LinearLayout line = row();
                line.setPadding(0, dp(7), 0, dp(7));
                LinearLayout labels = new LinearLayout(this);
                labels.setOrientation(LinearLayout.VERTICAL);
                labels.addView(text(charge.sub.name, 15, TEXT, true));
                labels.addView(text(charge.sub.category + " · "
                        + charge.sub.payment, 13, MUTED, false));
                line.addView(labels, weight(1));
                TextView amount = text(Sub.money(charge.sub.priceCents),
                        15, TEXT, true);
                amount.setGravity(Gravity.END);
                line.addView(amount);
                final Sub target = charge.sub;
                line.setClickable(true);
                line.setContentDescription(I18n.tr("Abrir " + target.name));
                pressable(line);
                line.setOnClickListener(v -> {
                    dialogOrigin = v;
                    showDetail(target);
                });
                card.addView(line);
            }
        }
    }

    private LinearLayout summaryTopCard(double monthly) {
        List<Sub> top = Sub.topExpensive(subs, 5);
        if (top.isEmpty()) return null;
        LinearLayout card = card();
        card.addView(text("Assinaturas mais caras", 18, TEXT, true));
        gap(card, 4);
        card.addView(text("Valor mensal equivalente", 13, MUTED, false));
        gap(card, 14);
        double max = top.get(0).monthlyCents();
        for (Sub s : top) {
            double value = s.monthlyCents();
            int percent = monthly > 0
                    ? (int) Math.round(value * 100.0 / monthly) : 0;
            LinearLayout line = row();
            line.addView(text(s.name, 15, TEXT, true), weight(1));
            TextView amount = text(Sub.moneyRounded(value)
                    + " · " + percent + "%", 15, TEXT, true);
            amount.setGravity(Gravity.END);
            line.addView(amount);
            final Sub target = s;
            line.setClickable(true);
            line.setContentDescription(I18n.tr("Abrir " + target.name));
            pressable(line);
            line.setOnClickListener(v -> {
                dialogOrigin = v;
                showDetail(target);
            });
            card.addView(line);
            gap(card, 5);
            card.addView(horizontalBar(max > 0 ? value / max : 0,
                    PALETTE[Math.abs(s.colorIndex) % PALETTE.length]));
            gap(card, 12);
        }
        return card;
    }

    private LinearLayout summaryPaymentCard() {
        Map<String, Double> byPayment = Sub.monthlyByPayment(subs);
        if (byPayment.isEmpty()) return null;
        LinearLayout card = card();
        card.addView(text("Por forma de pagamento", 18, TEXT, true));
        gap(card, 14);
        double max = 0;
        for (double value : byPayment.values()) max = Math.max(max, value);
        int index = 0;
        for (Map.Entry<String, Double> entry : byPayment.entrySet()) {
            summaryBarRow(card, entry.getKey(),
                    Sub.moneyRounded(entry.getValue()) + "/mês",
                    max > 0 ? entry.getValue() / max : 0,
                    PALETTE[index++ % PALETTE.length]);
        }
        return card;
    }

    // ------------------------------------------------------------ ajustes

    private void buildSettingsTab(LinearLayout content) {
        if (settingsPage >= 0) {
            Button back = button("<  Ajustes", SURFACE2, TEXT);
            back.setOnClickListener(v -> { settingsPage = -1; showMain(); });
            content.addView(back);
            gap(content, 14);
            switch (settingsPage) {
                case 0: content.addView(themeCard()); break;
                case 1: content.addView(languageCard()); break;
                case 2: content.addView(shareCard()); break;
                case 3: content.addView(biometricCard()); break;
                case 4: content.addView(automationCard()); break;
                case 5: content.addView(cloudCard()); break;
                case 6: content.addView(backupFileCard()); break;
                case 11: content.addView(csvCard()); break;
                case 13: content.addView(exportAllCard()); break;
                case 12: content.addView(remindersCard()); break;
                case 7: content.addView(tourCard()); break;
                case 8: content.addView(updateCard()); break;
                default: content.addView(aboutCard()); break;
            }
            return;
        }
        content.addView(settingsSection("Aparência", true));
        content.addView(settingsEntry(0, "Tema",
                "Claro, escuro ou do sistema", themeLabel()));
        content.addView(settingsEntry(1, "Idioma",
                "Português, English ou do sistema", languageLabel()));
        content.addView(settingsSection("Segurança", false));
        content.addView(settingsEntry(3, "Biometria",
                "Pedir digital ao abrir o app",
                store.biometricLock() ? "Ligado" : "Desligado"));
        content.addView(settingsSection("Automação e lembretes", false));
        content.addView(settingsEntry(4, "Automação",
                "Notificações do banco e extrato"));
        content.addView(settingsEntry(12, "Lembretes",
                "Resumo mensal e avisos",
                store.monthlySummaryEnabled() ? "Ligado" : "Desligado"));
        content.addView(settingsSection("Seus dados", false));
        content.addView(settingsEntry(5, "Backup na nuvem",
                "Arquivo no Drive, OneDrive ou Dropbox"));
        content.addView(settingsEntry(6, "Backup em arquivo",
                "Exportar e importar"));
        content.addView(settingsEntry(13, "Exportar tudo",
                "Backup e CSVs num arquivo só"));
        content.addView(settingsEntry(11, "Relatório CSV",
                "Assinaturas e pagamentos em planilha"));
        content.addView(settingsEntry(2, "Compartilhar resumo",
                "Texto ou imagem com os totais"));
        content.addView(settingsSection("Sobre o app", false));
        content.addView(settingsEntry(8, "Atualizações",
                "Verificar novas versões"));
        content.addView(settingsEntry(7, "Tour inicial",
                "Rever a apresentação"));
        content.addView(settingsEntry(9, "Sobre",
                "Kadra v1.19.1 · Bmsao"));
    }

// Titulo discreto de grupo nos Ajustes; nao e clicavel.
    private TextView settingsSection(String title, boolean first) {
        TextView t = text(title, 13, MUTED, true);
        t.setPadding(dp(4), dp(first ? 2 : 16), dp(4), dp(8));
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }

    private LinearLayout settingsEntry(int page, String title,
                                       String subtitle) {
        return settingsEntry(page, title, subtitle, null);
    }

    private LinearLayout settingsEntry(int page, String title,
                                       String subtitle, String value) {
        LinearLayout card = card();
        // Entrada de Ajustes mais compacta que um card comum: a lista
        // inteira cabe com menos rolagem, sem perder o alvo de toque.
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setMinimumHeight(dp(56));
        LinearLayout.LayoutParams clp =
                (LinearLayout.LayoutParams) card.getLayoutParams();
        if (clp != null) clp.setMargins(0, 0, 0, dp(8));
        LinearLayout line = row();
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(text(title, 16, TEXT, true));
        gap(left, 3);
        left.addView(text(subtitle, 13, MUTED, false));
        line.addView(left, weight(1));
        if (value != null) {
            TextView badge = text(value, 13, ACCENT, true);
            badge.setBackground(rounded(SURFACE2, 999));
            badge.setPadding(dp(12), dp(7), dp(12), dp(7));
            line.addView(badge);
        } else {
            line.addView(text(">", 20, MUTED, true));
        }
        card.addView(line);
        card.setContentDescription(I18n.tr(title) + ". "
                + I18n.tr(subtitle)
                + (value == null ? "" : ". " + I18n.tr(value)));
        card.setOnClickListener(v -> { settingsPage = page; showMain(); });
        return card;
    }


    private LinearLayout remindersCard() {
        LinearLayout card = card();
        card.addView(text("Lembretes", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("No dia 1º de cada mês, às 9h, o Kadra "
                + "pode avisar quanto você pagou em assinaturas no "
                + "mês anterior e como isso compara com o mês "
                + "retrasado.", 14, MUTED, false));
        gap(card, 16);
        CheckBox monthlyBox = new CheckBox(this);
        monthlyBox.setText(I18n.tr("Resumo mensal por notificação"));
        styleCheckBox(monthlyBox);
        monthlyBox.setTextSize(15);
        monthlyBox.setMinHeight(dp(52));
        monthlyBox.setChecked(store.monthlySummaryEnabled());
        monthlyBox.setOnCheckedChangeListener((v, checked) -> {
            store.setMonthlySummaryEnabled(checked);
            Reminders.rescheduleAll(this, subs);
            if (checked) maybeAskNotificationPermission();
        });
        card.addView(monthlyBox);
        return card;
    }

    // ------------------------------------------------------------ tema

    private String themeLabel() {
        String mode = store.themeMode();
        if ("light".equals(mode)) return "Claro";
        if ("system".equals(mode)) return "Do sistema";
        return "Escuro";
    }

    private LinearLayout themeCard() {
        LinearLayout card = card();
        card.addView(text("Tema", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Escolha como o Kadra aparece. "
                + "\"Do sistema\" acompanha o tema claro ou escuro "
                + "do Android.", 14, MUTED, false));
        gap(card, 16);
        String[][] options = {
                {"light", "Claro"}, {"dark", "Escuro"},
                {"system", "Do sistema"}};
        List<TextView> chips = new ArrayList<>();
        for (String[] option : options) {
            boolean selected = option[0].equals(store.themeMode())
                    || ("dark".equals(option[0])
                            && !"light".equals(store.themeMode())
                            && !"system".equals(store.themeMode()));
            TextView chip = chip(option[1], selected);
            chip.setContentDescription(I18n.tr("Tema " + option[1]
                    + (selected ? ", selecionado" : "")));
            chip.setOnClickListener(v -> {
                store.setThemeMode(option[0]);
                applyTheme();
                tab = 2;
                settingsPage = 0;
                showMain();
            });
            chips.add(chip);
        }
        card.addView(chipRow(chips));
        return card;
    }

    // ------------------------------------------------------------ idioma

    private String languageLabel() {
        String mode = store.languageMode();
        if ("pt".equals(mode)) return "Português";
        if ("en".equals(mode)) return "English";
        return "Do sistema";
    }

    private LinearLayout languageCard() {
        LinearLayout card = card();
        card.addView(text("Idioma", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Escolha o idioma do Kadra. "
                + "\"Do sistema\" acompanha o idioma do Android: "
                + "português quando o aparelho está em português, "
                + "inglês nos demais idiomas.", 14, MUTED, false));
        gap(card, 16);
        String[][] options = {
                {"system", "Do sistema"}, {"pt", "Português"},
                {"en", "English"}};
        List<TextView> chips = new ArrayList<>();
        for (String[] option : options) {
            boolean selected = option[0].equals(store.languageMode())
                    || ("system".equals(option[0])
                            && !"pt".equals(store.languageMode())
                            && !"en".equals(store.languageMode()));
            TextView chip = chip(option[1], selected);
            chip.setContentDescription(I18n.tr("Idioma " + option[1]
                    + (selected ? ", selecionado" : "")));
            chip.setOnClickListener(v -> {
                store.setLanguageMode(option[0]);
                applyLanguage();
                RenovaWidget.updateAll(this);
                tab = 2;
                settingsPage = 1;
                showMain();
            });
            chips.add(chip);
        }
        card.addView(chipRow(chips));
        return card;
    }

    // ------------------------------------------------------------ compartilhar

    private LinearLayout shareCard() {
        LinearLayout card = card();
        card.addView(text("Compartilhar resumo", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Envie os totais para quem você quiser. "
                + "Só vai o que está na prévia abaixo: nada de notas "
                + "nem formas de pagamento.", 14, MUTED, false));
        gap(card, 14);
        TextView preview = text(
                Sub.shareSummary(subs, Sub.today()), 15, TEXT, false);
        preview.setBackground(roundedStroke(SURFACE2, 16, BORDER));
        preview.setPadding(dp(16), dp(14), dp(16), dp(14));
        preview.setTextIsSelectable(true);
        card.addView(preview);
        gap(card, 14);
        Button shareText = button("Compartilhar texto", ACCENT, Color.WHITE);
        shareText.setLayoutParams(matchWrap());
        shareText.setOnClickListener(v -> shareSummaryText());
        card.addView(shareText);
        gap(card, 10);
        Button shareImage = button("Compartilhar imagem", SURFACE2, TEXT);
        shareImage.setLayoutParams(matchWrap());
        shareImage.setOnClickListener(v -> shareSummaryImage());
        card.addView(shareImage);
        return card;
    }

    private void shareSummaryText() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, I18n.tr("Meu resumo no Kadra"));
        send.putExtra(Intent.EXTRA_TEXT,
                Sub.shareSummary(subs, Sub.today()));
        try {
            startActivity(Intent.createChooser(send,
                    I18n.tr("Compartilhar resumo")));
        } catch (Exception e) {
            toast("Nenhum app para compartilhar foi encontrado.");
        }
    }

    private void shareSummaryImage() {
        new Thread(() -> {
            byte[] png = renderShareImage();
            runOnUiThread(() -> {
                if (png == null) {
                    toast("Não consegui gerar a imagem do resumo.");
                    return;
                }
                if (Build.VERSION.SDK_INT >= 29) {
                    Uri uri = saveShareImageToGallery(png);
                    if (uri == null) {
                        toast("Não consegui salvar a imagem na galeria.");
                        return;
                    }
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("image/png");
                    send.putExtra(Intent.EXTRA_STREAM, uri);
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(Intent.createChooser(send,
                                I18n.tr("Compartilhar resumo")));
                    } catch (Exception e) {
                        toast("Imagem salva em Pictures/Kadra.");
                    }
                } else {
                    // Android 8/9: sem MediaStore livre, a pessoa
                    // escolhe onde salvar a imagem.
                    pendingShareImage = png;
                    Intent create = new Intent(
                            Intent.ACTION_CREATE_DOCUMENT);
                    create.addCategory(Intent.CATEGORY_OPENABLE);
                    create.setType("image/png");
                    create.putExtra(Intent.EXTRA_TITLE,
                            "kadra-resumo.png");
                    try {
                        startActivityForResult(create, REQ_SHARE_IMAGE);
                    } catch (Exception e) {
                        pendingShareImage = null;
                        toast("Neste Android, compartilhe o texto "
                                + "ou atualize para o Android 10+ "
                                + "para enviar a imagem.");
                    }
                }
            });
        }).start();
    }

    private Uri saveShareImageToGallery(byte[] png) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,
                "kadra-resumo-" + System.currentTimeMillis() + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/Kadra");
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) return null;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) return null;
            out.write(png);
        } catch (Exception e) {
            getContentResolver().delete(uri, null, null);
            return null;
        }
        values.clear();
        values.put(MediaStore.Images.Media.IS_PENDING, 0);
        getContentResolver().update(uri, values, null, null);
        return uri;
    }

    /** PNG do resumo no tema atual, só com os dados da prévia. */
    private byte[] renderShareImage() {
        try {
            int w = 1080, h = 1350;
            Bitmap bitmap = Bitmap.createBitmap(
                    w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(BG);
            canvas.drawRect(0, 0, w, h, paint);
            // marca
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(new RectF(72, 72, 168, 168),
                    28, 28, paint);
            if (lightTheme) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                paint.setColor(BORDER);
                canvas.drawRoundRect(new RectF(72, 72, 168, 168),
                        28, 28, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            // logo oficial M1, recortada da margem de seguranca
            Bitmap logo = android.graphics.BitmapFactory.decodeResource(
                    getResources(), R.drawable.ic_launcher_foreground);
            if (logo != null) {
                int side = Math.min(logo.getWidth(), logo.getHeight());
                int crop = Math.round(side * 0.70f);
                int start = (side - crop) / 2;
                canvas.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(new RectF(72, 72, 168, 168),
                        28, 28, android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawBitmap(logo,
                        new android.graphics.Rect(start, start,
                                start + crop, start + crop),
                        new RectF(72, 72, 168, 168), paint);
                canvas.restore();
                logo.recycle();
            }
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setColor(TEXT);
            paint.setTextSize(54);
            canvas.drawText(I18n.tr("Meu resumo no Kadra"), 196, 138, paint);

            double monthly = Sub.totalMonthlyCents(subs, Sub.ACTIVE);
            int active = 0;
            for (Sub s : subs) if (s.status == Sub.ACTIVE) active++;
            // card do total
            paint.setColor(SURFACE);
            canvas.drawRoundRect(new RectF(72, 224, w - 72, 560),
                    40, 40, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(BORDER);
            canvas.drawRoundRect(new RectF(72, 224, w - 72, 560),
                    40, 40, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(MUTED);
            paint.setTextSize(34);
            canvas.drawText(I18n.tr("TOTAL POR MÊS"), 120, 300, paint);
            paint.setColor(TEXT);
            String totalText = Sub.moneyRounded(monthly);
            float totalSize = 104;
            paint.setTextSize(totalSize);
            while (totalSize > 48
                    && paint.measureText(totalText) > w - 240) {
                totalSize -= 8;
                paint.setTextSize(totalSize);
            }
            canvas.drawText(totalText, 120, 420, paint);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setColor(MUTED);
            paint.setTextSize(40);
            canvas.drawText(Sub.moneyRounded(monthly * 12)
                    + " por ano · " + active
                    + (active == 1 ? " ativa" : " ativas"), 120, 500, paint);

            int y = 640;
            Sub next = Sub.nextDue(subs, Sub.today());
            paint.setColor(TEXT);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(44);
            canvas.drawText(I18n.tr("Próxima cobrança"), 72, y, paint);
            y += 64;
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(42);
            if (next == null) {
                paint.setColor(MUTED);
                canvas.drawText(I18n.tr("Nenhuma assinatura ativa."), 72, y, paint);
                y += 70;
            } else {
                paint.setColor(TEXT);
                String line = next.name + " — "
                        + Sub.money(next.priceCents);
                canvas.drawText(ellipsize(paint, line, w - 144),
                        72, y, paint);
                y += 58;
                paint.setColor(MUTED);
                paint.setTextSize(38);
                canvas.drawText(Sub.dueLabel(next.daysUntil(Sub.today()))
                        + ", " + Sub.dateLabel(next.nextChargeDay),
                        72, y, paint);
                y += 84;
            }
            Map<String, Double> categories = Sub.monthlyByCategory(subs);
            if (!categories.isEmpty()) {
                paint.setColor(TEXT);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(44);
                canvas.drawText(I18n.tr("Maiores categorias"), 72, y, paint);
                y += 36;
                double max = 0;
                for (double v : categories.values())
                    max = Math.max(max, v);
                int shown = 0;
                for (Map.Entry<String, Double> e
                        : categories.entrySet()) {
                    if (shown >= 3) break;
                    y += 62;
                    paint.setTypeface(Typeface.DEFAULT);
                    paint.setTextSize(40);
                    paint.setColor(TEXT);
                    canvas.drawText(ellipsize(paint, I18n.categoryLabel(e.getKey()), 560),
                            72, y, paint);
                    String value = Sub.moneyRounded(e.getValue())
                            + "/mês";
                    paint.setTextAlign(Paint.Align.RIGHT);
                    canvas.drawText(value, w - 72, y, paint);
                    paint.setTextAlign(Paint.Align.LEFT);
                    y += 26;
                    paint.setColor(SURFACE2);
                    canvas.drawRoundRect(new RectF(72, y, w - 72, y + 22),
                            11, 11, paint);
                    paint.setColor(PALETTE[shown % PALETTE.length]);
                    float barW = max > 0
                            ? (float) ((w - 144) * e.getValue() / max)
                            : 0;
                    if (barW > 22)
                        canvas.drawRoundRect(
                                new RectF(72, y, 72 + barW, y + 22),
                                11, 11, paint);
                    y += 30;
                    shown++;
                }
            }
            paint.setColor(MUTED);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(34);
            canvas.drawText(I18n.tr("Feito com o Kadra"), 72, h - 72, paint);
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            bitmap.recycle();
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private String ellipsize(Paint paint, String text, float maxWidth) {
        if (paint.measureText(text) <= maxWidth) return text;
        String suffix = "…";
        int end = text.length();
        while (end > 0 && paint.measureText(
                text.substring(0, end) + suffix) > maxWidth) end--;
        return text.substring(0, end) + suffix;
    }

    // ------------------------------------------------------------ biometria

    private boolean deviceSecure() {
        KeyguardManager km = (KeyguardManager)
                getSystemService(KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    private LinearLayout biometricCard() {
        LinearLayout card = card();
        card.addView(text("Biometria", 18, TEXT, true));
        gap(card, 6);
        boolean enabled = store.biometricLock();
        card.addView(text(enabled
                ? "Bloqueio ligado: o Kadra pede sua digital, rosto "
                        + "ou a senha do aparelho ao abrir."
                : "Peça sua digital, rosto ou a senha do aparelho "
                        + "ao abrir o Kadra. Fica desligado até "
                        + "você ligar.", 14, MUTED, false));
        gap(card, 14);
        Button toggle = button(enabled
                ? "Desligar bloqueio" : "Ligar bloqueio",
                enabled ? SURFACE2 : ACCENT,
                enabled ? RED : Color.WHITE);
        toggle.setLayoutParams(matchWrap());
        toggle.setOnClickListener(v -> toggleBiometricLock(!enabled));
        card.addView(toggle);
        return card;
    }

    private void toggleBiometricLock(boolean enable) {
        if (!deviceSecure()) {
            toast("Este aparelho não tem bloqueio de tela. "
                    + "Defina um PIN, padrão, senha ou biometria "
                    + "nas configurações do Android e tente de novo.");
            return;
        }
        authenticate(enable ? "Ligar o bloqueio" : "Desligar o bloqueio",
                "Confirme com biometria ou a senha do aparelho",
                () -> {
                    store.setBiometricLock(enable);
                    toast(enable
                            ? "Bloqueio ligado. Ele vale na próxima "
                                    + "abertura do Kadra."
                            : "Bloqueio desligado.");
                    tab = 2;
                    settingsPage = 3;
                    showMain();
                },
                () -> toast("Não confirmado. O bloqueio continua "
                        + (store.biometricLock() ? "ligado." : "desligado.")));
    }

    private void showLockScreen() {
        formOpen = false;
        historyOpen = false;
        tourOpen = false;
        LinearLayout root = column(28);
        root.setBackgroundColor(BG);
        root.setGravity(Gravity.CENTER);
        LinearLayout markRow = row();
        markRow.setGravity(Gravity.CENTER);
        markRow.addView(brandMark());
        root.addView(markRow);
        gap(root, 24);
        TextView title = text("Kadra bloqueado", 28, TEXT, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        gap(root, 10);
        TextView body = text(deviceSecure()
                ? "Confirme com sua digital, rosto ou a senha "
                        + "do aparelho para entrar."
                : "O bloqueio de tela deste aparelho foi removido. "
                        + "Você pode entrar e o bloqueio do Kadra "
                        + "será desligado.",
                16, MUTED, false);
        body.setGravity(Gravity.CENTER);
        root.addView(body);
        gap(root, 28);
        Button unlock = button(deviceSecure()
                ? "Desbloquear" : "Entrar e desligar o bloqueio",
                ACCENT, Color.WHITE);
        unlock.setLayoutParams(matchWrap());
        unlock.setOnClickListener(v -> {
            if (deviceSecure()) promptUnlock();
            else {
                store.setBiometricLock(false);
                unlocked = true;
                afterUnlock();
            }
        });
        root.addView(unlock);
        gap(root, 14);
        lockStatus = text("", 14, MUTED, false);
        lockStatus.setGravity(Gravity.CENTER);
        root.addView(lockStatus);
        setContentView(root);
    }

    private void promptUnlock() {
        if (!deviceSecure()) return;
        authenticate("Desbloquear o Kadra",
                "Confirme com biometria ou a senha do aparelho",
                () -> {
                    unlocked = true;
                    afterUnlock();
                },
                () -> {
                    if (lockStatus != null) lockStatus.setText(
                            "Não confirmado. Toque em Desbloquear "
                                    + "para tentar de novo.");
                });
    }

    /**
     * BiometricPrompt (API 28+) com credencial do aparelho como
     * alternativa; nas APIs 26/27, a tela de confirmacao do sistema.
     */
    private void authenticate(String title, String subtitle,
                              Runnable onSuccess, Runnable onFailure) {
        if (authInProgress) return;
        authInProgress = true;
        authSuccess = onSuccess;
        authFailure = onFailure;
        if (Build.VERSION.SDK_INT >= 28) {
            android.hardware.biometrics.BiometricPrompt.Builder builder =
                    new android.hardware.biometrics.BiometricPrompt
                            .Builder(this)
                            .setTitle(title)
                            .setSubtitle(subtitle);
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setAllowedAuthenticators(
                        android.hardware.biometrics.BiometricManager
                                .Authenticators.BIOMETRIC_WEAK
                                | android.hardware.biometrics
                                        .BiometricManager
                                        .Authenticators.DEVICE_CREDENTIAL);
            } else {
                builder.setDeviceCredentialAllowed(true);
            }
            android.hardware.biometrics.BiometricPrompt prompt =
                    builder.build();
            prompt.authenticate(new CancellationSignal(),
                    getMainExecutor(),
                    new android.hardware.biometrics.BiometricPrompt
                            .AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                android.hardware.biometrics
                                        .BiometricPrompt
                                        .AuthenticationResult result) {
                            finishAuth(true);
                        }

                        @Override
                        public void onAuthenticationError(
                                int errorCode, CharSequence errString) {
                            finishAuth(false);
                        }
                    });
        } else {
            KeyguardManager km = (KeyguardManager)
                    getSystemService(KEYGUARD_SERVICE);
            Intent intent = km == null ? null
                    : km.createConfirmDeviceCredentialIntent(
                            title, subtitle);
            if (intent == null) {
                finishAuth(false);
                return;
            }
            try {
                startActivityForResult(intent, REQ_KEYGUARD);
            } catch (Exception e) {
                finishAuth(false);
            }
        }
    }

    private void finishAuth(boolean success) {
        authInProgress = false;
        Runnable callback = success ? authSuccess : authFailure;
        authSuccess = null;
        authFailure = null;
        if (callback != null) callback.run();
    }

    // ------------------------------------------------------------ atualizacoes

    private String appVersion() {
        try {
            return getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    private boolean updateAuto() {
        return !"0".equals(cloudPref("update_auto"));
    }

    /** Carrega a atualizacao conhecida salva, se ainda for nova. */
    private void loadKnownUpdate() {
        if (knownUpdateTag != null) return;
        String tag = cloudPref("update_known_tag");
        if (tag == null || !Update.isNewer(appVersion(), tag)) return;
        knownUpdateTag = tag;
        knownUpdateNotes = cloudPref("update_known_notes");
        knownUpdateUrl = cloudPref("update_known_url");
        if (knownUpdateUrl == null) knownUpdateUrl = Update.RELEASES_URL;
        String asset = cloudPref("update_known_asset");
        long size = -1;
        try {
            String raw = cloudPref("update_known_size");
            size = raw == null ? -1 : Long.parseLong(raw);
        } catch (NumberFormatException ignored) {}
        if (Update.isOfficialApkUrl(asset, tag)
                && Update.isDownloadableSize(size)) {
            knownAssetUrl = asset;
            knownAssetSize = size;
        }
    }

    private void rememberKnownUpdate(String tag, String url,
                                     Update.Asset asset, String notes) {
        knownUpdateTag = tag;
        knownUpdateUrl = url;
        knownUpdateNotes = notes == null || notes.isEmpty() ? null : notes;
        knownAssetUrl = asset == null ? null : asset.url;
        knownAssetSize = asset == null ? 0 : asset.size;
        cloudPut("update_known_tag", tag);
        cloudPut("update_known_url", url);
        cloudPut("update_known_asset", knownAssetUrl);
        cloudPut("update_known_size",
                asset == null ? null : String.valueOf(asset.size));
        cloudPut("update_known_notes", knownUpdateNotes);
    }

    private LinearLayout updateCard() {
        loadKnownUpdate();
        LinearLayout card = card();
        card.addView(text("Atualizações", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Versão instalada: " + appVersion()
                + ". O Kadra consulta a release mais recente no "
                + "GitHub e avisa se houver uma nova. É a única "
                + "coisa que usa internet, e nenhum dado seu é "
                + "enviado.", 14, MUTED, false));
        gap(card, 8);
        card.addView(text("Quando houver versão nova, dá para "
                + "baixar e atualizar direto pelo app: o Kadra "
                + "baixa o APK oficial da release e o Android pede "
                + "a sua confirmação para instalar por cima, "
                + "mantendo seus dados. Na primeira vez o Android "
                + "pede para permitir que o Kadra instale apps; "
                + "ele só pede isso quando você toca em atualizar. "
                + "Se o arquivo não tiver a assinatura oficial, o "
                + "próprio Android recusa a instalação.",
                14, MUTED, false));
        if (knownUpdateTag != null) {
            gap(card, 12);
            card.addView(text("Nova versão disponível: "
                    + knownUpdateTag
                    + (knownAssetUrl != null
                            ? " (" + sizeLabel(knownAssetSize) + ")"
                            : "") + ".", 15, TEXT, true));
            if (knownUpdateNotes != null
                    && !knownUpdateNotes.isEmpty()) {
                gap(card, 12);
                card.addView(text("Novidades", 16, TEXT, true));
                gap(card, 6);
                card.addView(text(knownUpdateNotes, 15, MUTED, false));
            }
            if (knownAssetUrl != null) {
                gap(card, 10);
                Button download = button("Baixar e atualizar",
                        ACCENT, Color.WHITE);
                download.setLayoutParams(matchWrap());
                download.setOnClickListener(v -> requestUpdateInstall());
                card.addView(download);
            }
            gap(card, 10);
            Button browser = button("Abrir no navegador",
                    SURFACE2, TEXT);
            browser.setLayoutParams(matchWrap());
            browser.setOnClickListener(v -> openInBrowser(knownUpdateUrl));
            card.addView(browser);
        }
        gap(card, 12);
        CheckBox auto = new CheckBox(this);
        auto.setText(I18n.tr("Verificar automaticamente (1 vez por dia)"));
        styleCheckBox(auto);
        auto.setTextSize(15);
        auto.setChecked(updateAuto());
        auto.setOnCheckedChangeListener((v, checked) ->
                cloudPut("update_auto", checked ? "1" : "0"));
        card.addView(auto);
        gap(card, 12);
        Button check = button("Verificar agora", ACCENT, Color.WHITE);
        check.setLayoutParams(matchWrap());
        check.setOnClickListener(v -> checkUpdate(true));
        card.addView(check);
        return card;
    }

    private void maybeCheckUpdate() {
        if (!updateAuto()) return;
        String last = cloudPref("update_last_check");
        long lastMs = 0;
        try { lastMs = last == null ? 0 : Long.parseLong(last); }
        catch (NumberFormatException ignored) {}
        if (System.currentTimeMillis() - lastMs < 24L * 60 * 60 * 1000)
            return;
        checkUpdate(false);
    }

    private void checkUpdate(boolean announce) {
        cloudPut("update_last_check",
                String.valueOf(System.currentTimeMillis()));
        new Thread(() -> {
            String tag = null, url = null, notes = "";
            Update.Asset asset = null;
            try {
                java.net.HttpURLConnection conn =
                        (java.net.HttpURLConnection) new java.net.URL(
                                Update.LATEST_URL).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept",
                        "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "Kadra");
                if (conn.getResponseCode() == 200) {
                    java.io.InputStream in = conn.getInputStream();
                    java.io.ByteArrayOutputStream out =
                            new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > 2 * 1024 * 1024) break;
                    }
                    String json = out.toString("UTF-8");
                    tag = Update.jsonString(json, "tag_name");
                    url = Update.jsonString(json, "html_url");
                    asset = Update.assetFor(json, tag);
                    notes = Update.releaseNotes(json);
                }
                conn.disconnect();
            } catch (Exception ignored) {
                // sem rede ou repositorio privado: fica quieto
            }
            final String foundTag = tag;
            final String foundUrl = url == null ? Update.RELEASES_URL : url;
            final Update.Asset foundAsset = asset;
            final String foundNotes = notes;
            runOnUiThread(() -> {
                if (foundTag != null
                        && Update.isNewer(appVersion(), foundTag)) {
                    rememberKnownUpdate(foundTag, foundUrl,
                            foundAsset, foundNotes);
                    showUpdateDialog(foundTag, foundUrl,
                            foundAsset, foundNotes, false);
                } else if (announce) {
                    toast(foundTag == null
                            ? "Não consegui verificar agora. "
                                    + "Confira a conexão e tente de novo."
                            : "Você já está na versão mais recente ("
                                    + appVersion() + ").");
                }
            });
        }).start();
    }

    private String sizeLabel(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024)
            return Math.round(bytes / 1024.0) + " KB";
        return I18n.percent(bytes / (1024.0 * 1024)) + " MB";
    }

    private void openInBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {
            toast("Não consegui abrir o navegador.");
        }
    }

    private void showUpdateDialog(String tag, String url,
                                  Update.Asset asset, String notes,
                                  boolean simulated) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Nova versão disponível", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("O Kadra " + tag + " já saiu (você está "
                + "na " + appVersion() + ")."
                + (asset != null
                        ? " Baixar e atualizar leva "
                                + sizeLabel(asset.size)
                                + " e o Android confirma a instalação "
                                + "por cima, mantendo seus dados."
                        : " Quer abrir a página da release para baixar?")
                + (simulated
                        ? "\n\nSimulação: nada será "
                                + "baixado nem instalado."
                        : ""), 15, MUTED, false));
        if (notes != null && !notes.trim().isEmpty()) {
            gap(shell, 14);
            shell.addView(text("Novidades", 16, TEXT, true));
            gap(shell, 8);
            shell.addView(updateNotesView(notes.trim()));
        }
        gap(shell, 18);
        final AlertDialog[] holder = new AlertDialog[1];
        if (asset != null || simulated) {
            Button download = button("Baixar e atualizar",
                    ACCENT, Color.WHITE);
            download.setLayoutParams(matchWrap());
            download.setOnClickListener(v -> {
                dismissAnimated(holder[0]);
                if (simulated) {
                    toast("Simulação: nada foi baixado nem instalado.");
                } else {
                    requestUpdateInstall();
                }
            });
            shell.addView(download);
            gap(shell, 10);
        }
        Button browser = button("Abrir no navegador",
                asset != null || simulated ? SURFACE2 : ACCENT,
                asset != null || simulated ? TEXT : Color.WHITE);
        browser.setLayoutParams(matchWrap());
        browser.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            if (simulated)
                toast("Simulação: o navegador não foi aberto.");
            else openInBrowser(url);
        });
        shell.addView(browser);
        gap(shell, 10);
        Button later = button("Depois", SURFACE2, TEXT);
        later.setLayoutParams(matchWrap());
        later.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(later);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    /** Novidades em area rolavel: botoes do dialogo sempre visiveis. */
    private ScrollView updateNotesView(String notes) {
        TextView body = text(notes, 15, TEXT, false);
        body.setPadding(dp(14), dp(12), dp(14), dp(12));
        ScrollView scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                super.onMeasure(widthSpec, heightSpec);
                int maxHeight = Math.round(getResources()
                        .getDisplayMetrics().heightPixels * 0.40f);
                if (getMeasuredHeight() > maxHeight)
                    setMeasuredDimension(getMeasuredWidth(), maxHeight);
            }
        };
        scroll.setBackground(roundedStroke(SURFACE2, 16, BORDER));
        scroll.setContentDescription(I18n.tr("Novidades da atualização"));
        // Rolar as novidades sem arrastar o dialogo inteiro junto.
        scroll.setOnTouchListener((v, e) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
        scroll.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    /** O Android ja liberou este app para instalar atualizacoes? */
    private boolean canInstallUpdates() {
        return Build.VERSION.SDK_INT < 26
                || getPackageManager().canRequestPackageInstalls();
    }

    /**
     * Toque em "Baixar e atualizar": primeiro a permissao de
     * instalar (so pedida aqui, com explicacao), depois o download.
     */
    private void requestUpdateInstall() {
        loadKnownUpdate();
        if (knownAssetUrl == null
                || !Update.isOfficialApkUrl(knownAssetUrl, knownUpdateTag)) {
            openInBrowser(knownUpdateUrl == null
                    ? Update.RELEASES_URL : knownUpdateUrl);
            return;
        }
        if (updateDownloading) return;
        if (canInstallUpdates()) {
            startUpdateDownload();
            return;
        }
        showInstallExplanation(false, () -> {
            awaitingInstallPermission = true;
            try {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                awaitingInstallPermission = false;
                toast("Não consegui abrir as configurações. "
                        + "Você pode baixar pelo navegador.");
            }
        });
    }

    /** Baixa o APK oficial para o cache, com progresso e cancelar. */
    private void startUpdateDownload() {
        if (updateDownloading || knownAssetUrl == null) return;
        if (!Update.isOfficialApkUrl(knownAssetUrl, knownUpdateTag)) {
            showUpdateError("O endereço de download não é o oficial "
                    + "da release, então nada foi baixado.");
            return;
        }
        updateDownloading = true;
        updateCancel = false;
        final String assetUrl = knownAssetUrl;
        final long expectedSize = knownAssetSize;

        LinearLayout shell = dialogShell();
        shell.addView(text("Baixando atualização", 20, TEXT, true));
        gap(shell, 8);
        TextView status = text("Kadra " + knownUpdateTag + " · "
                + sizeLabel(expectedSize), 15, MUTED, false);
        shell.addView(status);
        gap(shell, 14);
        ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(BORDER));
        bar.setLayoutParams(matchWrap());
        bar.setContentDescription(I18n.tr("Progresso do download da atualização"));
        shell.addView(bar);
        gap(shell, 14);
        final AlertDialog[] holder = new AlertDialog[1];
        Button cancel = button("Cancelar download", SURFACE2, TEXT);
        cancel.setLayoutParams(matchWrap());
        cancel.setOnClickListener(v -> {
            updateCancel = true;
            java.net.HttpURLConnection conn = updateConnection;
            if (conn != null) conn.disconnect();
        });
        shell.addView(cancel);
        holder[0] = styledDialog(shell);
        holder[0].setCancelable(false);
        holder[0].setCanceledOnTouchOutside(false);
        holder[0].show();

        new Thread(() -> {
            String error = null;
            java.io.File tmp = new java.io.File(getCacheDir(),
                    UpdateProvider.FILE_NAME + ".tmp");
            java.io.File dest = new java.io.File(getCacheDir(),
                    UpdateProvider.FILE_NAME);
            try {
                java.net.HttpURLConnection conn =
                        (java.net.HttpURLConnection) new java.net.URL(
                                assetUrl).openConnection();
                updateConnection = conn;
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("User-Agent", "Kadra");
                conn.setRequestProperty("Accept",
                        "application/vnd.android.package-archive");
                int code = conn.getResponseCode();
                if (code != 200)
                    throw new java.io.IOException("HTTP " + code);
                long total = conn.getContentLengthLong();
                if (total <= 0) total = expectedSize;
                if (total > Update.MAX_APK_BYTES)
                    throw new java.io.IOException("arquivo grande demais");
                long done = 0;
                int lastPercent = -1;
                try (java.io.InputStream in = conn.getInputStream();
                     java.io.OutputStream out =
                             new java.io.FileOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (updateCancel)
                            throw new java.io.IOException("cancelado");
                        done += n;
                        if (done > Update.MAX_APK_BYTES)
                            throw new java.io.IOException(
                                    "arquivo grande demais");
                        out.write(buf, 0, n);
                        int percent = Update.progressPercent(done, total);
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            final int p = percent;
                            final long d = done;
                            final long t = total;
                            runOnUiThread(() -> {
                                if (p >= 0) bar.setProgress(p);
                                status.setText(I18n.tr("Kadra " + knownUpdateTag
                                        + " · " + sizeLabel(d) + " de "
                                        + sizeLabel(t)
                                        + (p >= 0 ? " (" + p + "%)" : "")));
                            });
                        }
                    }
                }
                conn.disconnect();
                if (updateCancel)
                    throw new java.io.IOException("cancelado");
                if (done == 0)
                    throw new java.io.IOException("download vazio");
                if (dest.exists() && !dest.delete())
                    throw new java.io.IOException("cache ocupado");
                if (!tmp.renameTo(dest))
                    throw new java.io.IOException("cache indisponível");
            } catch (Exception e) {
                error = updateCancel ? "cancelado"
                        : "Não consegui baixar a atualização. "
                                + "Confira a conexão e tente de novo.";
                tmp.delete();
            } finally {
                updateConnection = null;
            }
            final String result = error;
            runOnUiThread(() -> {
                updateDownloading = false;
                if (holder[0] != null && holder[0].isShowing())
                    holder[0].dismiss();
                if (result == null) {
                    openUpdateInstaller();
                } else if ("cancelado".equals(result)) {
                    toast("Download cancelado.");
                } else {
                    showUpdateError(result);
                }
            });
        }).start();
    }

    /** Abre o instalador do Android com o APK baixado do cache. */
    private void openUpdateInstaller() {
        java.io.File dest = new java.io.File(getCacheDir(),
                UpdateProvider.FILE_NAME);
        if (!dest.isFile()) {
            showUpdateError("O arquivo da atualização não foi "
                    + "encontrado. Tente baixar de novo.");
            return;
        }
        Uri uri = Uri.parse("content://" + getPackageName()
                + ".updateprovider/" + UpdateProvider.FILE_NAME);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, UpdateProvider.MIME);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (Exception e) {
            showUpdateError("Não consegui abrir o instalador do "
                    + "Android. Você pode baixar pelo navegador.");
        }
    }

    private void showUpdateError(String message) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Atualização não concluída", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text(message, 15, MUTED, false));
        gap(shell, 18);
        final AlertDialog[] holder = new AlertDialog[1];
        Button browser = button("Abrir no navegador",
                ACCENT, Color.WHITE);
        browser.setLayoutParams(matchWrap());
        browser.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            openInBrowser(knownUpdateUrl == null
                    ? Update.RELEASES_URL : knownUpdateUrl);
        });
        shell.addView(browser);
        gap(shell, 10);
        Button close = button("Fechar", SURFACE2, TEXT);
        close.setLayoutParams(matchWrap());
        close.setOnClickListener(v -> dismissAnimated(holder[0]));
        shell.addView(close);
        holder[0] = styledDialog(scrollableDialogContent(shell));
        holder[0].show();
    }

    private LinearLayout aboutCard() {
        LinearLayout card = card();
        LinearLayout head = row();
        head.addView(brandMark());
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(text("Kadra", 22, TEXT, true));
        titles.addView(text("Versão 1.19.1 · Feito por Bmsao",
                14, MUTED, false));
        head.addView(titles, weight(1));
        card.addView(head);
        gap(card, 14);
        card.addView(text("Gerenciamento de assinaturas sem conta e "
                + "sem servidor. Seus dados ficam no aparelho, a "
                + "menos que você ative um backup.", 14, MUTED, false));
        gap(card, 10);
        card.addView(text("Código aberto, licença MIT. A única coisa "
                + "que usa internet é verificar se há versão nova; "
                + "nenhum dado seu é enviado.", 14, MUTED, false));
        gap(card, 16);
        Button site = button("Site do Kadra", SURFACE2, TEXT);
        site.setLayoutParams(matchWrap());
        site.setOnClickListener(v ->
                openBrowser("https://bmsaoh.github.io/kadra/"));
        card.addView(site);
        gap(card, 10);
        Button github = button("Código no GitHub", SURFACE2, TEXT);
        github.setLayoutParams(matchWrap());
        github.setOnClickListener(v ->
                openBrowser("https://github.com/Bmsaoh/kadra"));
        card.addView(github);
        return card;
    }

    private void openBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)));
        } catch (Exception e) {
            toast("Não consegui abrir o navegador.");
        }
    }

    private LinearLayout backupFileCard() {
        LinearLayout backup = card();
        backup.addView(text("Backup em arquivo", 18, TEXT, true));
        gap(backup, 6);
        backup.addView(text("Exporte um arquivo com todas as assinaturas para "
                + "guardar ou levar para outro celular. Os dados ficam só no "
                + "aparelho, a menos que você ative o backup na nuvem.",
                14, MUTED, false));
        gap(backup, 12);
        LinearLayout backupRow = row();
        Button export = button("Exportar backup", SURFACE2, TEXT);
        export.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "kadra-backup.json");
            startActivityForResult(intent, REQ_EXPORT);
        });
        backupRow.addView(export, weight(1));
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        backupRow.addView(spacer);
        Button importBtn = button("Importar backup", SURFACE2, TEXT);
        importBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT);
        });
        backupRow.addView(importBtn, weight(1));
        backup.addView(backupRow);
        return backup;

    }


    private LinearLayout csvCard() {
        LinearLayout card = card();
        card.addView(text("Relatório CSV", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Salve um arquivo CSV para abrir em planilha. "
                + "O de assinaturas traz nome, valor, ciclo, próxima "
                + "cobrança, categoria, forma de pagamento, status e "
                + "totais; o de pagamentos traz cada pagamento do "
                + "histórico, com data e valor. Suas notas não entram.",
                14, MUTED, false));
        gap(card, 14);
        Button subsBtn = button("Assinaturas (CSV)", ACCENT, Color.WHITE);
        subsBtn.setLayoutParams(matchWrap());
        subsBtn.setOnClickListener(v -> exportCsv(false));
        card.addView(subsBtn);
        gap(card, 10);
        Button payBtn = button("Pagamentos (CSV)", SURFACE2, TEXT);
        payBtn.setLayoutParams(matchWrap());
        payBtn.setOnClickListener(v -> exportCsv(true));
        card.addView(payBtn);
        return card;
    }

    private void exportCsv(boolean payments) {
        int count = payments ? Sub.detailedPaymentsCount(subs)
                : subs.size();
        if (count == 0) {
            toast(payments
                    ? "Ainda não há pagamentos no histórico para exportar."
                    : "Ainda não há assinaturas para exportar.");
            return;
        }
        pendingCsv = payments ? Sub.paymentsCsv(subs)
                : Sub.subscriptionsCsv(subs);
        pendingCsvCount = count;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, I18n.isEnglish()
                ? (payments ? "kadra-payments.csv"
                        : "kadra-subscriptions.csv")
                : (payments ? "kadra-pagamentos.csv"
                        : "kadra-assinaturas.csv"));
        try {
            startActivityForResult(intent,
                    payments ? REQ_CSV_PAYMENTS : REQ_CSV_SUBS);
        } catch (Exception e) {
            pendingCsv = null;
            toast("Não consegui abrir o seletor de arquivos.");
        }
    }

    private LinearLayout exportAllCard() {
        LinearLayout card = card();
        card.addView(text("Exportar tudo", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Um único arquivo .zip com o backup "
                + "(para importar de volta), o CSV de assinaturas e o "
                + "CSV de pagamentos. Bom para trocar de celular ou "
                + "guardar tudo junto. Suas notas só vão no backup, "
                + "nunca nos CSVs.", 14, MUTED, false));
        gap(card, 14);
        Button exportBtn = button("Exportar tudo (.zip)", ACCENT, Color.WHITE);
        exportBtn.setLayoutParams(matchWrap());
        exportBtn.setOnClickListener(v -> exportAll());
        card.addView(exportBtn);
        return card;
    }

    private void exportAll() {
        if (subs.isEmpty()) {
            toast("Ainda não há assinaturas para exportar.");
            return;
        }
        // Montar o zip fora da thread principal.
        List<Sub> snapshot = new ArrayList<>(subs);
        new Thread(() -> {
            byte[] zip = Sub.exportAllZip(snapshot);
            runOnUiThread(() -> {
                if (zip == null) {
                    toast("Não consegui montar o arquivo de exportação.");
                    return;
                }
                pendingExportAll = zip;
                pendingExportAllCount = snapshot.size();
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/zip");
                intent.putExtra(Intent.EXTRA_TITLE, "kadra-export.zip");
                try {
                    startActivityForResult(intent, REQ_EXPORT_ALL);
                } catch (Exception e) {
                    pendingExportAll = null;
                    pendingExportAllCount = 0;
                    toast("Não consegui abrir o seletor de arquivos.");
                }
            });
        }).start();
    }

    private LinearLayout tourCard() {
        LinearLayout tour = card();
        tour.addView(text("Tour inicial", 18, TEXT, true));
        gap(tour, 6);
        tour.addView(text("Reveja o passo a passo rápido de como o "
                + "Kadra funciona.", 14, MUTED, false));
        gap(tour, 12);
        Button tourBtn = button("Ver o tour", SURFACE2, TEXT);
        tourBtn.setOnClickListener(v -> showTour(0, 1));
        tour.addView(tourBtn, matchWrap());
        return tour;

    }

    private View summaryLine(String label, String value) {
        LinearLayout line = row();
        line.setPadding(0, dp(5), 0, dp(5));
        line.addView(text(label, 14, MUTED, false), weight(1));
        line.addView(text(value, 15, TEXT, true));
        return line;
    }

    // ------------------------------------------------------------ tour inicial

    private static final String[][] TOUR_TEXT = {
            {"Suas assinaturas num lugar só",
                    "Veja o total por mês e por ano, a próxima cobrança "
                            + "e se você está dentro do orçamento mensal."},
            {"Adicione em segundos",
                    "Escolha uma sugestão ou cadastre do zero. O Kadra "
                            + "avisa antes de o teste grátis acabar e se "
                            + "algo parecer duplicado."},
            {"Nunca perca um vencimento",
                    "Lembretes, calendário e widget mostram o que vence. "
                            + "No dia 1º, um resumo conta quanto saiu no "
                            + "mês anterior."},
            {"Veja para onde o dinheiro vai",
                    "Gráfico de 12 meses e previsão de 30, 60 e 90 dias. "
                            + "Vai subir de preço? Cadastre o reajuste "
                            + "programado e seja avisado antes."},
            {"Do seu jeito",
                    "Divida o valor com outras pessoas, pause até uma "
                            + "data e exporte em CSV para planilha. Tema, "
                            + "idioma e biometria ficam em Ajustes."},
            {"Automação gratuita e privada",
                    "Detecte cobranças sem conectar a conta do banco, "
                            + "guarde um backup na sua nuvem e atualize "
                            + "pelo próprio app."}};

    /** Primeira abertura: pergunta antes de mostrar qualquer tour. */
    private void maybeAskTour() {
        if (!Tour.shouldAsk(store.tourSeen(), !subs.isEmpty())) return;
        LinearLayout shell = dialogShell();
        shell.setGravity(Gravity.CENTER_HORIZONTAL);

        View mark = brandMark();
        LinearLayout markRow = row();
        markRow.setGravity(Gravity.CENTER);
        markRow.addView(mark);
        shell.addView(markRow);
        gap(shell, 18);

        TextView title = text("Primeira vez por aqui?", 24, TEXT, true);
        title.setGravity(Gravity.CENTER);
        shell.addView(title);
        gap(shell, 8);
        TextView body = text("Quer fazer um tour rápido, de menos de "
                + "um minuto, para conhecer o Kadra?", 15, MUTED, false);
        body.setGravity(Gravity.CENTER);
        shell.addView(body);
        gap(shell, 22);

        final AlertDialog[] holder = new AlertDialog[1];
        Button yes = button("Fazer o tour", ACCENT, Color.WHITE);
        yes.setOnClickListener(v -> {
            store.setTourSeen();
            dismissAnimated(holder[0]);
            showTour(0, 1);
        });
        shell.addView(yes, matchWrap());
        gap(shell, 10);
        Button no = button("Agora não", SURFACE2, TEXT);
        no.setOnClickListener(v -> {
            store.setTourSeen();
            dismissAnimated(holder[0]);
        });
        shell.addView(no, matchWrap());
        gap(shell, 10);
        TextView hint = text("Você pode rever quando quiser, em Ajustes → Tour inicial.",
                13, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        shell.addView(hint);

        holder[0] = styledDialog(shell);
        holder[0].setCancelable(false);
        holder[0].show();
        if (!reducedMotion()) {
            mark.setScaleX(0.6f);
            mark.setScaleY(0.6f);
            mark.animate().scaleX(1f).scaleY(1f).setStartDelay(120)
                    .setDuration(420).setInterpolator(EASE_OUT).start();
            animateIn(title, 160);
            animateIn(body, 230);
            animateIn(yes, 320);
            animateIn(no, 390);
        }
    }

    /** Tela cheia do tour: ilustracao animada, texto e navegacao. */
    private void showTour(int step, int direction) {
        tourOpen = true;
        formOpen = false;
        tourStep = Tour.clamp(step);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(24), dp(20), dp(24), dp(24));

        // topo: marca + pular
        LinearLayout top = row();
        top.addView(brandMark());
        TextView skip = text("Pular tour", 15, MUTED, true);
        skip.setPadding(dp(16), dp(14), dp(4), dp(14));
        skip.setClickable(true);
        pressable(skip);
        skip.setOnClickListener(v -> finishTour(false));
        LinearLayout topRight = row();
        topRight.setGravity(Gravity.END);
        topRight.addView(skip);
        top.addView(topRight, weight(1));
        root.addView(top);

        // ilustracao animada (arrastar troca de passo)
        TourArtView art = new TourArtView(this);
        LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        art.setLayoutParams(artLp);
        final float[] downX = new float[1];
        art.setOnTouchListener((v, e) -> {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN)
                downX[0] = e.getX();
            else if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX[0];
                if (dx < -dp(56) && !Tour.isLast(tourStep))
                    showTour(Tour.next(tourStep), 1);
                else if (dx > dp(56) && !Tour.isFirst(tourStep))
                    showTour(Tour.prev(tourStep), -1);
            }
            return true;
        });
        root.addView(art);

        // texto do passo
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(TOUR_TEXT[tourStep][0], 28, TEXT, true);
        copy.addView(title);
        gap(copy, 10);
        copy.addView(text(TOUR_TEXT[tourStep][1], 16, MUTED, false));
        root.addView(copy);
        gap(root, 22);

        // pontos de progresso
        LinearLayout dots = row();
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < Tour.STEPS; i++) {
            View dot = new View(this);
            boolean current = i == tourStep;
            dot.setBackground(rounded(current ? MINT : BORDER, 999));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    dp(current ? 26 : 9), dp(9));
            dlp.setMargins(dp(4), 0, dp(4), 0);
            dot.setLayoutParams(dlp);
            dots.addView(dot);
        }
        root.addView(dots);
        gap(root, 20);

        // navegacao: voltar + principal
        LinearLayout nav = row();
        if (!Tour.isFirst(tourStep)) {
            Button back = button("Voltar", SURFACE2, TEXT);
            back.setOnClickListener(v -> showTour(Tour.prev(tourStep), -1));
            nav.addView(back, weight(1));
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
            nav.addView(spacer);
        }
        Button primary = button(Tour.primaryLabel(tourStep), ACCENT, Color.WHITE);
        primary.setOnClickListener(v -> {
            if (Tour.isLast(tourStep)) {
                haptic(v);
                finishTour(true);
            } else {
                showTour(Tour.next(tourStep), 1);
            }
        });
        nav.addView(primary, weight(Tour.isFirst(tourStep) ? 1f : 1.6f));
        root.addView(nav);

        setContentView(root);
        art.showStep(tourStep, !reducedMotion());

        if (!reducedMotion()) {
            float from = dp(46) * direction;
            copy.setAlpha(0f);
            copy.setTranslationX(from);
            copy.animate().alpha(1f).translationX(0f)
                    .setDuration(340).setInterpolator(EASE_OUT).start();
            dots.setAlpha(0f);
            dots.animate().alpha(1f).setStartDelay(90)
                    .setDuration(300).start();
            nav.setAlpha(0f);
            nav.setTranslationY(dp(18));
            nav.animate().alpha(1f).translationY(0f).setStartDelay(130)
                    .setDuration(340).setInterpolator(EASE_OUT).start();
        }
    }

    /** Fecha o tour; no fim, ja abre o cadastro da primeira assinatura. */
    private void finishTour(boolean openForm) {
        store.setTourSeen();
        tourOpen = false;
        if (openForm) showForm(null, null, null);
        else showMain();
    }

    // ------------------------------------------------------------ automacao

    private LinearLayout automationCard() {
        LinearLayout auto = card();
        auto.addView(text("Automação", 18, TEXT, true));
        gap(auto, 6);
        boolean enabled = BankListener.isEnabled(this);
        auto.addView(text(enabled
                ? "Leitura de notificações: ativada. Cobranças "
                        + "detectadas aparecem na tela inicial para você confirmar."
                : "Ative a leitura de notificações e o Kadra "
                        + "detecta as cobranças sozinho, sem conectar conta "
                        + "nenhuma. Só apps de banco e a Google Play são lidos; "
                        + "nada sai do aparelho.",
                14, MUTED, false));
        gap(auto, 12);
        LinearLayout row1 = row();
        Button notifBtn = button(enabled
                ? "Gerenciar acesso às notificações"
                : "Ativar leitura de notificações", ACCENT, Color.WHITE);
        notifBtn.setOnClickListener(v -> {
            if (enabled) {
                startActivity(new Intent(
                        Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } else {
                showBankNotificationExplanation(false);
            }
        });
        row1.addView(notifBtn, weight(1));
        auto.addView(row1);
        gap(auto, 10);
        LinearLayout row2 = row();
        Button stmtBtn = button("Importar extrato (OFX/CSV)", SURFACE2, TEXT);
        stmtBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_STATEMENT);
        });
        row2.addView(stmtBtn, weight(1));
        auto.addView(row2);
        gap(auto, 8);
        auto.addView(text("O extrato é analisado no aparelho: o Kadra "
                + "encontra cobranças recorrentes e sugere o cadastro.",
                13, MUTED, false));
        return auto;
    }

    private void buildPendingCard(LinearLayout content) {
        List<BankListener.Pending> pending = BankListener.loadPending(this);
        if (pending.isEmpty()) return;
        LinearLayout card = column(20);
        card.setBackground(roundedStroke(MINT_BG, 20, MINT_BORDER));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(lp);
        TextView title = text("COBRANÇAS DETECTADAS", 12, MINT, true);
        title.setLetterSpacing(0.08f);
        card.addView(title);
        for (BankListener.Pending p : pending) {
            gap(card, 12);
            Detect.Charge charge = new Detect.Charge();
            charge.merchant = p.merchant;
            charge.cents = p.cents;
            Sub match = Detect.matchCharge(charge, subs);
            String who = p.merchant.isEmpty() ? "Cobrança" : p.merchant;
            card.addView(text(who + " · " + Sub.money(p.cents) + " · "
                    + Sub.dateLabel(p.day), 16, TEXT, true));
            gap(card, 8);
            LinearLayout actions = row();
            if (match != null) {
                if (match.priceCents != p.cents) {
                    gap(card, 4);
                    card.addView(text("Valor mudou: era "
                            + Sub.money(match.priceCents) + ", veio "
                            + Sub.money(p.cents)
                            + ". Confirmar atualiza o cadastro.",
                            14, AMBER, false));
                    gap(card, 8);
                }
                Button confirm = button("Confirmar pagamento de " + match.name,
                        ACCENT, Color.WHITE);
                confirm.setOnClickListener(v -> {
                    removePending(p);
                    match.priceCents = p.cents;
                    markPaid(match);
                });
                actions.addView(confirm, weight(1));
            } else {
                Button add = button("Adicionar assinatura", ACCENT, Color.WHITE);
                add.setOnClickListener(v -> {
                    removePending(p);
                    Sub created = new Sub();
                    created.id = store.nextId();
                    created.name = who;
                    created.priceCents = p.cents;
                    created.cycle = Sub.MONTHLY;
                    created.anchorDay = Sub.ymd(p.day)[2];
                    created.nextChargeDay = Sub.advance(p.day, Sub.MONTHLY,
                            created.anchorDay);
                    created.category = Detect.guessCategory(who);
                    created.colorIndex = subs.size() % PALETTE.length;
                    created.paymentsCount = 1;
                    created.totalPaidCents = p.cents;
                    created.lastPaidDay = p.day;
                    created.recordPayment(p.day, p.cents);
                    subs.add(created);
                    persist();
                    toast(who + " adicionada.");
                    showMain();
                });
                actions.addView(add, weight(1));
            }
            View spacer = new View(this);
            spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
            actions.addView(spacer);
            Button ignore = button("Ignorar", SURFACE2, TEXT);
            ignore.setOnClickListener(v -> { removePending(p); showMain(); });
            actions.addView(ignore, weight(1));
            card.addView(actions);
        }
        content.addView(card);
    }

    private void removePending(BankListener.Pending target) {
        List<BankListener.Pending> list = BankListener.loadPending(this);
        list.removeIf(p -> p.day == target.day && p.cents == target.cents
                && p.merchant.equals(target.merchant));
        BankListener.savePending(this, list);
    }

    /** Tela de revisao das assinaturas detectadas no extrato. */
    private void showSuggestions(List<Detect.Suggestion> suggestions) {
        formOpen = true;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        LinearLayout header = column(20);
        header.setPadding(dp(20), dp(20), dp(20), dp(4));
        header.addView(headerBlock("Detectadas no extrato",
                suggestions.size() + " cobrança(s) recorrente(s) encontrada(s)"));
        root.addView(header);
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = column(20);
        content.setPadding(dp(20), dp(8), dp(20), dp(20));
        scroll.addView(content);
        root.addView(scroll);
        if (suggestions.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("Nenhuma cobrança recorrente nova encontrada "
                    + "nesse extrato. Tente um período maior (3 meses ou mais) "
                    + "para o padrão aparecer.", 15, MUTED, false));
            content.addView(empty);
        }
        for (Detect.Suggestion s : suggestions) {
            LinearLayout c = card();
            LinearLayout top = row();
            TextView avatar = text(s.name.substring(0, 1).toUpperCase(),
                    20, Color.WHITE, true);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(rounded(
                    PALETTE[Math.abs(s.name.hashCode()) % PALETTE.length], 16));
            avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
            top.addView(avatar);
            LinearLayout middle = new LinearLayout(this);
            middle.setOrientation(LinearLayout.VERTICAL);
            middle.setPadding(dp(12), 0, dp(8), 0);
            middle.addView(text(s.name, 17, TEXT, true));
            middle.addView(text(s.category + " · " + s.occurrences
                    + " cobranças no extrato", 13, MUTED, false));
            top.addView(middle, weight(1));
            LinearLayout priceBox = new LinearLayout(this);
            priceBox.setOrientation(LinearLayout.VERTICAL);
            priceBox.setGravity(Gravity.END);
            TextView price = text(Sub.money(s.priceCents), 17, TEXT, true);
            price.setGravity(Gravity.END);
            priceBox.addView(price);
            TextView suffix = text(Sub.CYCLE_SUFFIX[s.cycle].replace("/", "por "),
                    12, MUTED, false);
            suffix.setGravity(Gravity.END);
            priceBox.addView(suffix);
            top.addView(priceBox);
            c.addView(top);
            gap(c, 8);
            c.addView(text("Próxima cobrança estimada: "
                    + Sub.dateLabel(s.nextChargeDay), 14, MINT, true));
            gap(c, 10);
            Button add = button("Adicionar ao Kadra", ACCENT, Color.WHITE);
            add.setLayoutParams(matchWrap());
            add.setOnClickListener(v -> {
                Sub created = new Sub();
                created.id = store.nextId();
                created.name = s.name;
                created.priceCents = s.priceCents;
                created.cycle = s.cycle;
                created.nextChargeDay = s.nextChargeDay;
                created.anchorDay = Sub.ymd(s.nextChargeDay)[2];
                created.category = s.category;
                created.colorIndex = subs.size() % PALETTE.length;
                subs.add(created);
                persist();
                suggestions.remove(s);
                toast(s.name + " adicionada.");
                if (suggestions.isEmpty()) { tab = 0; showMain(); }
                else showSuggestions(suggestions);
            });
            c.addView(add);
            content.addView(c);
        }
        LinearLayout footer = column(20);
        footer.setPadding(dp(20), dp(8), dp(20), dp(20));
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setLayoutParams(matchWrap());
        back.setOnClickListener(v -> showMain());
        footer.addView(back);
        root.addView(footer);
        setContentView(root);
        staggerIn(content);
    }

    // ------------------------------------------------------------ backup na nuvem

    private String cloudPref(String key) {
        return getSharedPreferences("renova_cloud", MODE_PRIVATE)
                .getString(key, null);
    }

    private void cloudPut(String key, String value) {
        android.content.SharedPreferences.Editor e =
                getSharedPreferences("renova_cloud", MODE_PRIVATE).edit();
        if (value == null) e.remove(key); else e.putString(key, value);
        e.apply();
    }

    private boolean cloudAuto() {
        return !"0".equals(cloudPref("cloud_auto"));
    }

    private String cloudEnvelope() {
        return Cloud.wrap(Sub.toJson(subs), System.currentTimeMillis());
    }

    private String cloudDate(long millis) {
        if (millis <= 0) return I18n.t("nunca", "never");
        String pattern = I18n.isEnglish()
                ? "MM/dd/yyyy 'at' HH:mm" : "dd/MM/yyyy 'às' HH:mm";
        return new java.text.SimpleDateFormat(pattern,
                I18n.isEnglish() ? java.util.Locale.US
                        : new java.util.Locale("pt", "BR"))
                .format(new java.util.Date(millis));
    }

    /** Cartao do Resumo: login nos servicos + arquivo na nuvem. */
    private LinearLayout cloudCard() {
        LinearLayout card = card();
        card.addView(text("Backup na nuvem", 18, TEXT, true));
        gap(card, 6);
        card.addView(text("Escolha um local na sua nuvem uma vez e o "
                + "Kadra mantém o arquivo de backup atualizado lá. "
                + "Se desinstalar ou trocar de aparelho, é só apontar "
                + "para o mesmo arquivo e restaurar. Sem login no "
                + "app: quem guarda o arquivo é o seu app de nuvem.",
                14, MUTED, false));
        gap(card, 12);
        gap(card, 14);
        card.addView(divider());
        gap(card, 12);
        String safUri = cloudPref("saf_uri");
        card.addView(text(safUri == null
                ? "Escolha um local no Google Drive, OneDrive ou Dropbox "
                        + "pelo seletor do Android e o Kadra mantém o "
                        + "arquivo de backup atualizado lá. Funciona já, "
                        + "sem configurar login."
                : "Arquivo escolhido. O Kadra mantém o backup "
                        + "atualizado nesse local. Último envio: "
                        + cloudDate(safLastSync()) + ".",
                14, MUTED, false));
        gap(card, 10);
        LinearLayout safActions = row();
        Button choose = button(safUri == null
                ? "Escolher local na nuvem" : "Trocar local",
                safUri == null ? ACCENT : SURFACE2,
                safUri == null ? Color.WHITE : TEXT);
        choose.setOnClickListener(v -> chooseCloudFile());
        safActions.addView(choose, weight(1));
        if (safUri != null) {
            safActions.addView(spacerView());
            Button restore = button("Restaurar daqui", SURFACE2, TEXT);
            restore.setOnClickListener(v -> restoreFromCloudFile());
            safActions.addView(restore, weight(1));
        }
        card.addView(safActions);
        if (safUri == null) {
            gap(card, 10);
            Button open = button("Já tenho um arquivo de backup",
                    SURFACE2, TEXT);
            open.setLayoutParams(matchWrap());
            open.setOnClickListener(v -> openCloudFile());
            card.addView(open);
        }

        gap(card, 12);
        CheckBox auto = new CheckBox(this);
        auto.setText(I18n.tr("Salvar automaticamente ao alterar assinaturas"));
        styleCheckBox(auto);
        auto.setTextSize(15);
        auto.setChecked(cloudAuto());
        auto.setOnCheckedChangeListener((v, checked) ->
                cloudPut("cloud_auto", checked ? "1" : "0"));
        card.addView(auto);
        return card;
    }

    private View spacerView() {
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        return spacer;
    }

    private long safLastSync() {
        String v = cloudPref("saf_last_sync");
        try { return v == null ? 0 : Long.parseLong(v); }
        catch (NumberFormatException e) { return 0; }
    }

    private List<Sub> parseCloudBackup(String envelope) {
        String data = Cloud.unwrap(envelope);
        return data == null ? null : Sub.fromJson(data);
    }

    private void showRestoreChoice(List<Sub> imported, String doneMessage) {
        LinearLayout shell = dialogShell();
        shell.addView(text("Restaurar " + imported.size()
                + " assinatura(s)?", 20, TEXT, true));
        gap(shell, 8);
        shell.addView(text("Você pode juntar com as atuais ou substituir "
                + "tudo pelo backup.", 15, MUTED, false));
        gap(shell, 20);
        final AlertDialog[] holder = new AlertDialog[1];
        Button join = button("Juntar com as atuais", ACCENT, Color.WHITE);
        join.setLayoutParams(matchWrap());
        join.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            for (Sub sub : imported) {
                sub.id = store.nextId();
                subs.add(sub);
            }
            persist();
            toast(doneMessage);
            showMain();
        });
        shell.addView(join);
        gap(shell, 10);
        LinearLayout actions = row();
        Button replace = button("Substituir tudo", SURFACE2, RED);
        replace.setOnClickListener(v -> {
            dismissAnimated(holder[0]);
            subs = new ArrayList<>(imported);
            persist();
            toast(doneMessage);
            showMain();
        });
        actions.addView(replace, weight(1));
        actions.addView(spacerView());
        Button back = button("Voltar", SURFACE2, TEXT);
        back.setOnClickListener(v -> dismissAnimated(holder[0]));
        actions.addView(back, weight(1));
        shell.addView(actions);
        holder[0] = styledDialog(shell);
        holder[0].show();
    }

    // arquivo na nuvem pelo seletor do sistema (Drive/OneDrive/Dropbox)

    private void chooseCloudFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, Cloud.FILE_NAME);
        startActivityForResult(intent, REQ_CLOUD_FILE);
    }

    /** Aparelho novo: aponta para o arquivo que ja existe na nuvem. */
    private void openCloudFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQ_CLOUD_OPEN);
    }

    private boolean writeCloudFile(Uri uri, String envelope) {
        try (OutputStream out = getContentResolver()
                .openOutputStream(uri, "wt")) {
            if (out == null) return false;
            out.write(envelope.getBytes(StandardCharsets.UTF_8));
            cloudPut("saf_last_sync",
                    String.valueOf(System.currentTimeMillis()));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void restoreFromCloudFile() {
        String raw = cloudPref("saf_uri");
        if (raw == null) return;
        Uri uri = Uri.parse(raw);
        new Thread(() -> {
            String content = readAll(uri);
            List<Sub> remote = content == null
                    ? null : parseCloudBackup(content);
            runOnUiThread(() -> {
                if (remote == null) {
                    toast("Não consegui ler o backup desse arquivo. "
                            + "Ele ainda existe na nuvem?");
                    return;
                }
                showRestoreChoice(remote,
                        "Backup restaurado do arquivo na nuvem.");
            });
        }).start();
    }

    /** Salva sozinho depois de alterar, com uma pequena espera. */
    private void scheduleAutoSync() {
        if (!cloudAuto()) return;
        if (cloudPref("saf_uri") == null) return;
        if (autoSyncRunnable != null)
            autoSyncHandler.removeCallbacks(autoSyncRunnable);
        autoSyncRunnable = () -> {
            String envelope = cloudEnvelope();
            new Thread(() -> {
                String raw = cloudPref("saf_uri");
                if (raw != null) writeCloudFile(Uri.parse(raw), envelope);
            }).start();
        };
        autoSyncHandler.postDelayed(autoSyncRunnable, 3000);
    }

    // ------------------------------------------------------------ backup: arquivos

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_KEYGUARD) {
            finishAuth(resultCode == RESULT_OK);
            return;
        }
        if (requestCode == REQ_SHARE_IMAGE) {
            byte[] png = pendingShareImage;
            pendingShareImage = null;
            if (resultCode == RESULT_OK && data != null
                    && data.getData() != null && png != null) {
                Uri target = data.getData();
                new Thread(() -> {
                    boolean ok;
                    try (OutputStream out = getContentResolver()
                            .openOutputStream(target)) {
                        out.write(png);
                        ok = true;
                    } catch (Exception e) {
                        ok = false;
                    }
                    boolean done = ok;
                    runOnUiThread(() -> toast(done
                            ? "Imagem do resumo salva no local escolhido."
                            : "Não consegui salvar a imagem."));
                }).start();
            }
            return;
        }
        if (requestCode == REQ_EXPORT_ALL) {
            byte[] zip = pendingExportAll;
            int count = pendingExportAllCount;
            pendingExportAll = null;
            pendingExportAllCount = 0;
            if (resultCode != RESULT_OK || data == null
                    || data.getData() == null || zip == null) {
                toast("Exportação cancelada.");
                return;
            }
            Uri target = data.getData();
            new Thread(() -> {
                boolean ok;
                try (OutputStream out = getContentResolver()
                        .openOutputStream(target)) {
                    if (out == null) throw new Exception("sem destino");
                    out.write(zip);
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                boolean done = ok;
                runOnUiThread(() -> toast(done
                        ? "Tudo exportado: backup e CSVs de " + count
                                + " assinatura(s)."
                        : "Não consegui salvar o arquivo de exportação."));
            }).start();
            return;
        }
        if (requestCode == REQ_CSV_SUBS
                || requestCode == REQ_CSV_PAYMENTS) {
            String csv = pendingCsv;
            int count = pendingCsvCount;
            pendingCsv = null;
            pendingCsvCount = 0;
            if (resultCode != RESULT_OK || data == null
                    || data.getData() == null || csv == null) {
                toast("Exportação cancelada.");
                return;
            }
            Uri target = data.getData();
            boolean payments = requestCode == REQ_CSV_PAYMENTS;
            new Thread(() -> {
                boolean ok;
                try (OutputStream out = getContentResolver()
                        .openOutputStream(target)) {
                    if (out == null) throw new Exception("sem destino");
                    out.write(csv.getBytes(StandardCharsets.UTF_8));
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                boolean done = ok;
                runOnUiThread(() -> toast(done
                        ? (payments
                                ? "Relatório exportado com " + count
                                        + " pagamento(s)."
                                : "Relatório exportado com " + count
                                        + " assinatura(s).")
                        : "Não consegui salvar o relatório CSV."));
            }).start();
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        // Leitura e analise fora da thread principal: extrato, backup ou
        // foto grandes travariam a tela (ANR) se lidos na UI.
        new Thread(() -> {
            if (requestCode == REQ_ICON_PHOTO) {
                String base64 = readImageBase64(uri);
                runOnUiThread(() -> {
                    if (base64 == null || pendingDraft == null) {
                        toast("Não consegui ler essa imagem.");
                        return;
                    }
                    pendingDraft.iconKind = IconView.KIND_PHOTO;
                    pendingDraft.iconPhoto = base64;
                    Sub draft = pendingDraft;
                    Sub existing = pendingExisting;
                    pendingDraft = null;
                    pendingExisting = null;
                    scrollToIcons = true;
                    showFormDraft(draft, existing);
                });
            } else if (requestCode == REQ_STATEMENT) {
                String content = readAll(uri);
                List<Detect.Txn> txns = Detect.parseStatement(content);
                List<Detect.Suggestion> found = txns.isEmpty()
                        ? new ArrayList<>()
                        : Detect.findRecurring(txns, Sub.today());
                runOnUiThread(() -> {
                    if (txns.isEmpty()) {
                        toast("Não consegui ler transações desse arquivo. "
                                + "Use um extrato OFX ou CSV do seu banco.");
                        return;
                    }
                    found.removeIf(sg -> Detect.alreadyTracked(sg, subs));
                    showSuggestions(found);
                });
            } else if (requestCode == REQ_CLOUD_FILE) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Exception ignored) {
                    // alguns provedores nao dao permissao persistente
                }
                cloudPut("saf_uri", uri.toString());
                boolean ok = writeCloudFile(uri, cloudEnvelope());
                runOnUiThread(() -> {
                    toast(ok ? "Backup salvo no local escolhido. "
                                    + "Ele se atualiza sozinho."
                            : "Não consegui gravar nesse local.");
                    tab = 2;
                    settingsPage = 5;
                    showMain();
                });
            } else if (requestCode == REQ_CLOUD_OPEN) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Exception ignored) {
                    // alguns provedores nao dao permissao persistente
                }
                String content = readAll(uri);
                List<Sub> remote = content == null
                        ? null : parseCloudBackup(content);
                runOnUiThread(() -> {
                    if (remote == null) {
                        toast("Esse arquivo não é um backup do Kadra.");
                        return;
                    }
                    cloudPut("saf_uri", uri.toString());
                    tab = 2;
                    settingsPage = 5;
                    showRestoreChoice(remote,
                            "Backup restaurado do arquivo na nuvem. "
                                    + "Ele continua se atualizando aqui.");
                });
            } else if (requestCode == REQ_EXPORT) {
                boolean ok;
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(Sub.toJson(subs).getBytes(StandardCharsets.UTF_8));
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
                boolean done = ok;
                runOnUiThread(() -> toast(done
                        ? "Backup exportado com " + subs.size() + " assinatura(s)."
                        : "Não consegui exportar o backup."));
            } else if (requestCode == REQ_IMPORT) {
                String json = readAll(uri);
                List<Sub> imported = json == null ? null : Sub.fromJson(json);
                runOnUiThread(() -> {
                    if (imported == null) {
                        toast("Esse arquivo não é um backup do Kadra.");
                        return;
                    }
                    LinearLayout shell = dialogShell();
                    shell.addView(text("Importar " + imported.size()
                            + " assinatura(s)?", 20, TEXT, true));
                    gap(shell, 8);
                    shell.addView(text("Você pode juntar com as atuais "
                            + "ou substituir tudo.", 15, MUTED, false));
                    gap(shell, 20);
                    final AlertDialog[] holder = new AlertDialog[1];
                    Button join = button("Juntar com as atuais", ACCENT, Color.WHITE);
                    join.setLayoutParams(matchWrap());
                    join.setOnClickListener(v -> {
                        dismissAnimated(holder[0]);
                        for (Sub sub : imported) {
                            sub.id = store.nextId();
                            subs.add(sub);
                        }
                        persist();
                        toast("Backup importado e juntado.");
                        showMain();
                    });
                    shell.addView(join);
                    gap(shell, 10);
                    LinearLayout actions = row();
                    Button replace = button("Substituir tudo", SURFACE2, RED);
                    replace.setOnClickListener(v -> {
                        dismissAnimated(holder[0]);
                        subs = new ArrayList<>(imported);
                        persist();
                        toast("Backup importado.");
                        showMain();
                    });
                    actions.addView(replace, weight(1));
                    View spacer = new View(this);
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
                    actions.addView(spacer);
                    Button back = button("Voltar", SURFACE2, TEXT);
                    back.setOnClickListener(v -> dismissAnimated(holder[0]));
                    actions.addView(back, weight(1));
                    shell.addView(actions);
                    holder[0] = styledDialog(shell);
                    holder[0].show();
                });
            }
        }).start();
    }

    private String readImageBase64(Uri uri) {
        try {
            // Orientacao EXIF: foto de galeria costuma vir deitada nos
            // pixels e "em pe" so no EXIF; sem isso o icone sai de lado.
            int orientation = android.media.ExifInterface.ORIENTATION_NORMAL;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    orientation = new android.media.ExifInterface(in)
                            .getAttributeInt(
                                    android.media.ExifInterface.TAG_ORIENTATION,
                                    android.media.ExifInterface.ORIENTATION_NORMAL);
                }
            } catch (Exception ignored) {
                // imagem sem EXIF (PNG, captura de tela): segue normal
            }

            // Decodifica ja reduzida: foto de camera tem dezenas de MP e
            // decodificar inteira estoura a memoria do app.
            android.graphics.BitmapFactory.Options bounds =
                    new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                android.graphics.BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (Math.min(bounds.outWidth, bounds.outHeight) / (sample * 2)
                    >= 256) {
                sample *= 2;
            }
            android.graphics.BitmapFactory.Options opts =
                    new android.graphics.BitmapFactory.Options();
            opts.inSampleSize = sample;
            android.graphics.Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) return null;

            android.graphics.Matrix matrix = new android.graphics.Matrix();
            switch (orientation) {
                case android.media.ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90); break;
                case android.media.ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180); break;
                case android.media.ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270); break;
                case android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.postScale(-1, 1); break;
                case android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.postScale(1, -1); break;
                default:
                    break;
            }
            if (!matrix.isIdentity()) {
                bmp = android.graphics.Bitmap.createBitmap(
                        bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), matrix, true);
            }

            int side = Math.min(bmp.getWidth(), bmp.getHeight());
            android.graphics.Bitmap square = android.graphics.Bitmap.createBitmap(
                    bmp, (bmp.getWidth() - side) / 2,
                    (bmp.getHeight() - side) / 2, side, side);
            android.graphics.Bitmap small = android.graphics.Bitmap
                    .createScaledBitmap(square, 256, 256, true);
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            small.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out);
            return android.util.Base64.encodeToString(
                    out.toByteArray(), android.util.Base64.NO_WRAP);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    private String readAll(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
                if (sb.length() > 8_000_000) return null; // arquivo grande demais
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
