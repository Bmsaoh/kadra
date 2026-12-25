package com.bmsao.renova;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/**
 * Agenda um alarme (inexato, sem permissao especial) as 9h do dia do
 * lembrete de cada assinatura ativa. O alarme acorda o ReminderReceiver,
 * que mostra a notificacao. Reagendado ao abrir o app, ao salvar e ao
 * ligar o celular (BootReceiver).
 */
public class Reminders {
    public static final String CHANNEL_ID = "vencimentos";
    public static final String EXTRA_SUB_ID = "sub_id";
    public static final String EXTRA_CHARGE_DAY = "charge_day";
    public static final String EXTRA_OPEN_SUB_ID = "open_sub_id";
    public static final String ACTION_SHOW =
            "com.bmsao.renova.action.SHOW_REMINDER";
    public static final String ACTION_MARK_PAID =
            "com.bmsao.renova.action.MARK_PAID";
    public static final String ACTION_SNOOZE_3H =
            "com.bmsao.renova.action.SNOOZE_3H";
    public static final String ACTION_SNOOZE_TOMORROW =
            "com.bmsao.renova.action.SNOOZE_TOMORROW";
    public static final String ACTION_TRIAL =
            "com.bmsao.renova.action.TRIAL_ENDING";
    public static final String ACTION_PRICE =
            "com.bmsao.renova.action.PRICE_CHANGE";
    public static final String ACTION_PAUSE_RETURN =
            "com.bmsao.renova.action.PAUSE_RETURN";
    public static final String ACTION_REACTIVATE =
            "com.bmsao.renova.action.REACTIVATE";
    public static final String ACTION_KEEP_PAUSED =
            "com.bmsao.renova.action.KEEP_PAUSED";
    public static final String ACTION_MONTHLY =
            "com.bmsao.renova.action.MONTHLY_SUMMARY";
    public static final String EXTRA_OPEN_SUMMARY = "open_summary";
    private static final int REQUEST_BASE = 7000;
    private static final int SNOOZE_BASE = 7100;
    private static final int TRIAL_BASE = 7200;
    private static final int PRICE_BASE = 7500;
    private static final int PAUSE_BASE = 7600;

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Store.applyLanguage(ctx);
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, I18n.t("Vencimentos", "Due dates"),
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(I18n.t(
                "Avisos de assinaturas perto de vencer",
                "Alerts for subscriptions about to renew"));
        nm.createNotificationChannel(ch);
    }

    private static PendingIntent pendingIntent(Context ctx, long subId, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.putExtra(EXTRA_SUB_ID, subId);
        return PendingIntent.getBroadcast(ctx, REQUEST_BASE + (int) (subId % 100000),
                intent, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static int notificationId(long subId) {
        return 9000 + (int) (subId % 100000);
    }

    static int trialNotificationId(long subId) {
        return 210000 + (int) (subId % 100000);
    }

    private static PendingIntent trialIntent(Context ctx, long subId,
                                             long chargeDay, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setAction(ACTION_TRIAL);
        intent.setData(Uri.parse("renova://trial/" + subId + "/" + chargeDay));
        intent.putExtra(EXTRA_SUB_ID, subId);
        intent.putExtra(EXTRA_CHARGE_DAY, chargeDay);
        return PendingIntent.getBroadcast(ctx,
                TRIAL_BASE + (int) (subId % 100000), intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static int priceNotificationId(long subId) {
        return 310000 + (int) (subId % 100000);
    }

    static int pauseNotificationId(long subId) {
        return 320000 + (int) (subId % 100000);
    }

    static final int MONTHLY_NOTIFICATION_ID = 330000;

    private static PendingIntent genericIntent(Context ctx, String action,
            long subId, long day, int requestBase, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setAction(action);
        intent.setData(Uri.parse("renova://" + action + "/" + subId
                + "/" + day));
        intent.putExtra(EXTRA_SUB_ID, subId);
        intent.putExtra(EXTRA_CHARGE_DAY, day);
        return PendingIntent.getBroadcast(ctx,
                requestBase + (int) (subId % 100000), intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent priceIntent(Context ctx, long subId, long day,
                                     int flags) {
        return genericIntent(ctx, ACTION_PRICE, subId, day, PRICE_BASE, flags);
    }

    static PendingIntent pauseIntent(Context ctx, long subId, long day,
                                     int flags) {
        return genericIntent(ctx, ACTION_PAUSE_RETURN, subId, day,
                PAUSE_BASE, flags);
    }

    static PendingIntent pauseActionIntent(Context ctx, String action,
                                           long subId, long day) {
        return genericIntent(ctx, action, subId, day,
                ACTION_REACTIVATE.equals(action) ? 7700 : 7800,
                PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent monthlyIntent(Context ctx, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setAction(ACTION_MONTHLY);
        intent.setData(Uri.parse("renova://monthly"));
        return PendingIntent.getBroadcast(ctx, 7900, intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Antes das 9h locais de hoje? (horario dos avisos) */
    static boolean beforeNineToday() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) < 9;
    }

    /** Acao da notificacao, amarrada a cobranca exibida. */
    static PendingIntent actionIntent(Context ctx, String action,
                                      long subId, long chargeDay) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setAction(action);
        intent.setData(Uri.parse("renova://reminder/" + subId + "/" + chargeDay));
        intent.putExtra(EXTRA_SUB_ID, subId);
        intent.putExtra(EXTRA_CHARGE_DAY, chargeDay);
        int request = 7300 + (int) (subId % 100000)
                + (ACTION_MARK_PAID.equals(action) ? 0
                : ACTION_SNOOZE_3H.equals(action) ? 100000 : 200000);
        return PendingIntent.getBroadcast(ctx, request, intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent snoozeIntent(Context ctx, long subId,
                                              long chargeDay, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.setAction(ACTION_SHOW);
        intent.setData(Uri.parse("renova://reminder/" + subId + "/" + chargeDay));
        intent.putExtra(EXTRA_SUB_ID, subId);
        intent.putExtra(EXTRA_CHARGE_DAY, chargeDay);
        return PendingIntent.getBroadcast(ctx,
                SNOOZE_BASE + (int) (subId % 100000), intent,
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Agenda o mesmo lembrete de novo no horario escolhido. */
    static void snooze(Context ctx, long subId, long chargeDay, long when) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when,
                snoozeIntent(ctx, subId, chargeDay,
                        PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static void cancelSnooze(Context ctx, long subId, long chargeDay) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(snoozeIntent(ctx, subId, chargeDay,
                PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static long tomorrowNineMillis() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, 1);
        c.set(Calendar.HOUR_OF_DAY, 9);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Cancela todos os alarmes conhecidos e agenda os atuais. */
    public static void rescheduleAll(Context ctx, List<Sub> subs) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        scheduleMonthly(ctx, am, now);
        for (Sub s : subs) {
            PendingIntent pi = pendingIntent(ctx, s.id, PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(pi);
            // Alerta de fim de teste gratis: cancela sempre e reagenda
            // so se continua ativa, em teste e ainda nao avisada desta
            // cobranca. Editar/pausar/cancelar/pagar limpa o alarme.
            PendingIntent trialPi = trialIntent(ctx, s.id, s.nextChargeDay,
                    PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(trialPi);
            long trialDay = s.trialAlertDay(Sub.today(), beforeNineToday());
            if (trialDay >= 0 && !trialAlreadyNotified(ctx, s)) {
                long trialWhen = triggerMillis(trialDay);
                if (trialWhen > now) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            trialWhen, trialPi);
                }
            }
            // Reajuste programado: aviso 3 dias antes; limpa ao
            // editar/remover/pausar/cancelar (cancela sempre antes).
            PendingIntent pricePi = priceIntent(ctx, s.id,
                    s.scheduledPriceDay, PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(pricePi);
            long priceDay = s.scheduledPriceAlertDay(Sub.today(),
                    beforeNineToday());
            if (priceDay >= 0 && !priceAlreadyNotified(ctx, s)) {
                long priceWhen = triggerMillis(priceDay);
                if (priceWhen > now) am.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, priceWhen, pricePi);
            }
            // Pausa com data: na data as 9h pergunta se reativa.
            PendingIntent pausePi = pauseIntent(ctx, s.id,
                    s.pausedUntilDay, PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(pausePi);
            if (s.status == Sub.PAUSED && s.pausedUntilDay >= 0) {
                long pauseWhen = triggerMillis(s.pausedUntilDay);
                if (pauseWhen > now) am.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, pauseWhen, pausePi);
                else if (s.pauseReturnDue(Sub.today())
                        && !pauseAlreadyNotified(ctx, s)) {
                    // Data chegou com aparelho desligado: avisa em 1 min.
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            now + 60_000, pausePi);
                }
            }
            if (s.status != Sub.ACTIVE) continue;
            long when = triggerMillis(s.reminderDay());
            // Lembrete ja passou mas a cobranca ainda nao (ex.: celular
            // desligado as 9h): avisa em 1 minuto, uma unica vez por
            // cobranca (marcado quando a notificacao e mostrada).
            if (when <= now && s.nextChargeDay >= Sub.today()
                    && !alreadyNotified(ctx, s)) {
                when = now + 60_000;
            }
            if (when <= now) continue; // vencida ha tempo: sem alarme
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    // Resumo mensal: dia 1o as 9h (janela ate o dia 3 no receiver).
    private static void scheduleMonthly(Context ctx, AlarmManager am,
                                        long now) {
        PendingIntent pi = monthlyIntent(ctx,
                PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        if (!new Store(ctx).monthlySummaryEnabled()) return;
        long today = Sub.today();
        int[] p = Sub.ymd(today);
        long firstThis = Sub.epochDay(p[0], p[1], 1);
        long when = triggerMillis(firstThis);
        if (when <= now) {
            if (Sub.shouldShowMonthlySummary(today,
                    new Store(ctx).monthlySummaryShownMonth())) {
                when = now + 60_000;
            } else {
                int y = p[1] == 12 ? p[0] + 1 : p[0];
                int m = p[1] == 12 ? 1 : p[1] + 1;
                when = triggerMillis(Sub.epochDay(y, m, 1));
            }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
    }

    private static String notifiedKey(Sub s) {
        return s.id + "_" + s.nextChargeDay;
    }

    static boolean alreadyNotified(Context ctx, Sub s) {
        return ctx.getSharedPreferences("renova_reminded", Context.MODE_PRIVATE)
                .getBoolean(notifiedKey(s), false);
    }

    static boolean trialAlreadyNotified(Context ctx, Sub s) {
        return ctx.getSharedPreferences("renova_trial_notified",
                Context.MODE_PRIVATE)
                .getBoolean(notifiedKey(s), false);
    }

    static void markTrialNotified(Context ctx, Sub s) {
        ctx.getSharedPreferences("renova_trial_notified",
                Context.MODE_PRIVATE)
                .edit().putBoolean(notifiedKey(s), true).apply();
    }

    static boolean priceAlreadyNotified(Context ctx, Sub s) {
        return ctx.getSharedPreferences("renova_price_notified",
                Context.MODE_PRIVATE).getBoolean(
                s.id + "_" + s.scheduledPriceDay, false);
    }

    static void markPriceNotified(Context ctx, Sub s) {
        ctx.getSharedPreferences("renova_price_notified",
                Context.MODE_PRIVATE).edit().putBoolean(
                s.id + "_" + s.scheduledPriceDay, true).apply();
    }

    static boolean pauseAlreadyNotified(Context ctx, Sub s) {
        return ctx.getSharedPreferences("renova_pause_notified",
                Context.MODE_PRIVATE).getBoolean(
                s.id + "_" + s.pausedUntilDay, false);
    }

    static void markPauseNotified(Context ctx, Sub s) {
        ctx.getSharedPreferences("renova_pause_notified",
                Context.MODE_PRIVATE).edit().putBoolean(
                s.id + "_" + s.pausedUntilDay, true).apply();
    }

    static void markNotified(Context ctx, Sub s) {
        ctx.getSharedPreferences("renova_reminded", Context.MODE_PRIVATE)
                .edit().putBoolean(notifiedKey(s), true).apply();
    }

    /** Millis das 9h locais do epoch day informado. */
    static long triggerMillis(long epochDay) {
        int[] p = Sub.ymd(epochDay);
        Calendar c = Calendar.getInstance();
        c.set(p[0], p[1] - 1, p[2], 9, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
