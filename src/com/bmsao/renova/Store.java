package com.bmsao.renova;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Guarda as assinaturas nas preferencias do app, em JSON. */
public class Store {
    private static final String PREFS = "renova";
    private static final String KEY_SUBS = "subs_json";
    private static final String KEY_NEXT_ID = "next_id";
    private static final String KEY_TOUR_SEEN = "tour_seen";
    private static final String KEY_BUDGET_CENTS = "monthly_budget_cents";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_BIOMETRIC_LOCK = "biometric_lock";
    private static final String KEY_NOTIF_EXPLAINED = "notif_explained";
    private static final String KEY_LANGUAGE_MODE = "language_mode";
    private static final String KEY_MONTHLY_SUMMARY = "monthly_summary";
    private static final String KEY_MONTHLY_SUMMARY_SHOWN =
            "monthly_summary_shown_month";
    private static final String KEY_RESERVE_IN_BUDGET =
            "reserve_in_budget";

    private final SharedPreferences prefs;

    public Store(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public List<Sub> load() {
        String json = prefs.getString(KEY_SUBS, null);
        if (json == null) return new ArrayList<>();
        List<Sub> subs = Sub.fromJson(json);
        return subs == null ? new ArrayList<>() : subs;
    }

    public void save(List<Sub> subs) {
        prefs.edit().putString(KEY_SUBS, Sub.toJson(subs)).apply();
    }

    /** Tour inicial ja foi oferecido/visto? */
    public boolean tourSeen() {
        return prefs.getBoolean(KEY_TOUR_SEEN, false);
    }

    public void setTourSeen() {
        prefs.edit().putBoolean(KEY_TOUR_SEEN, true).apply();
    }

    /** Orcamento mensal em centavos; 0 = nao definido. */
    public long budgetCents() {
        return Math.max(0, prefs.getLong(KEY_BUDGET_CENTS, 0));
    }

    public void setBudgetCents(long cents) {
        prefs.edit().putLong(KEY_BUDGET_CENTS, Math.max(0, cents)).apply();
    }

    /** "light", "dark" ou "system"; ausente = escuro (padrao antigo). */
    public String themeMode() {
        return prefs.getString(KEY_THEME_MODE, "dark");
    }

    public void setThemeMode(String mode) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply();
    }

    /** Bloqueio por biometria/credencial ao abrir; desligado padrao. */
    public boolean biometricLock() {
        return prefs.getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setBiometricLock(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply();
    }

    /** A explicacao dos avisos de vencimento ja foi mostrada? */
    public boolean notificationExplained() {
        return prefs.getBoolean(KEY_NOTIF_EXPLAINED, false);
    }

    public void setNotificationExplained() {
        prefs.edit().putBoolean(KEY_NOTIF_EXPLAINED, true).apply();
    }

    /** "system" (padrao), "pt" ou "en". */
    public String languageMode() {
        return prefs.getString(KEY_LANGUAGE_MODE, "system");
    }

    public void setLanguageMode(String mode) {
        prefs.edit().putString(KEY_LANGUAGE_MODE, mode).apply();
    }

    /** Aplica o idioma resolvido (para notificacao/widget sem Activity). */
    public static void applyLanguage(Context ctx) {
        String sys = ctx.getResources().getConfiguration()
                .getLocales().get(0).getLanguage();
        I18n.setEnglish(I18n.resolveEnglish(
                new Store(ctx).languageMode(), sys));
    }

    /** Resumo mensal por notificacao no dia 1o; ligado por padrao. */
    public boolean monthlySummaryEnabled() {
        return prefs.getBoolean(KEY_MONTHLY_SUMMARY, true);
    }

    public void setMonthlySummaryEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MONTHLY_SUMMARY, enabled).apply();
    }

    /** Ultimo mes (indice absoluto) em que o resumo foi mostrado. */
    public int monthlySummaryShownMonth() {
        return prefs.getInt(KEY_MONTHLY_SUMMARY_SHOWN, -1);
    }

    public void setMonthlySummaryShownMonth(int monthIndex) {
        prefs.edit().putInt(KEY_MONTHLY_SUMMARY_SHOWN, monthIndex).apply();
    }

    /** Contar a reserva das cobrancas grandes no orcamento; desligado padrao. */
    public boolean reserveInBudget() {
        return prefs.getBoolean(KEY_RESERVE_IN_BUDGET, false);
    }

    public void setReserveInBudget(boolean enabled) {
        prefs.edit().putBoolean(KEY_RESERVE_IN_BUDGET, enabled).apply();
    }

    public long nextId() {
        long id = prefs.getLong(KEY_NEXT_ID, 1);
        prefs.edit().putLong(KEY_NEXT_ID, id + 1).apply();
        return id;
    }
}
