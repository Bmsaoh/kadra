package com.bmsao.renova;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Mostra a notificacao de vencimento e resolve as acoes dela:
 * marcar como paga, adiar 3 horas ou adiar para amanha as 9h.
 * Toda acao carrega o dia da cobranca exibida; se a assinatura ja
 * mudou, a acao antiga e ignorada.
 */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        long subId = intent.getLongExtra(Reminders.EXTRA_SUB_ID, -1);
        long chargeDay = intent.getLongExtra(Reminders.EXTRA_CHARGE_DAY, -1);
        String action = intent.getAction();
        if (Reminders.ACTION_MARK_PAID.equals(action)) {
            markPaid(ctx, subId, chargeDay);
            return;
        }
        if (Reminders.ACTION_TRIAL.equals(action)) {
            showTrial(ctx, subId, chargeDay,
                    intent.getBooleanExtra("debug_simulate", false));
            return;
        }
        if (Reminders.ACTION_PRICE.equals(action)) {
            showPrice(ctx, subId, chargeDay,
                    intent.getBooleanExtra("debug_simulate", false));
            return;
        }
        if (Reminders.ACTION_PAUSE_RETURN.equals(action)) {
            showPauseReturn(ctx, subId, chargeDay,
                    intent.getBooleanExtra("debug_simulate", false));
            return;
        }
        if (Reminders.ACTION_REACTIVATE.equals(action)
                || Reminders.ACTION_KEEP_PAUSED.equals(action)) {
            resolvePause(ctx, subId, chargeDay,
                    Reminders.ACTION_REACTIVATE.equals(action));
            return;
        }
        if (Reminders.ACTION_MONTHLY.equals(action)) {
            showMonthly(ctx,
                    intent.getBooleanExtra("debug_simulate", false));
            return;
        }
        if (Reminders.ACTION_SNOOZE_3H.equals(action)
                || Reminders.ACTION_SNOOZE_TOMORROW.equals(action)) {
            snooze(ctx, subId, chargeDay,
                    Reminders.ACTION_SNOOZE_3H.equals(action));
            return;
        }
        show(ctx, subId, chargeDay);
    }

    private Sub find(List<Sub> subs, long subId) {
        for (Sub s : subs) if (s.id == subId) return s;
        return null;
    }

    private void cancelNotification(Context ctx, long subId) {
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(
                        Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(Reminders.notificationId(subId));
    }

    private void markPaid(Context ctx, long subId, long chargeDay) {
        Store store = new Store(ctx);
        List<Sub> subs = store.load();
        Sub found = find(subs, subId);
        cancelNotification(ctx, subId);
        if (found == null || found.status != Sub.ACTIVE
                || found.nextChargeDay != chargeDay) return;
        Reminders.cancelSnooze(ctx, subId, chargeDay);
        found.markPaid(Sub.today());
        store.save(subs);
        Reminders.rescheduleAll(ctx, subs);
        RenovaWidget.updateAll(ctx);
        syncCloudFile(ctx, subs);
    }

    private void snooze(Context ctx, long subId, long chargeDay,
                        boolean threeHours) {
        List<Sub> subs = new Store(ctx).load();
        Sub found = find(subs, subId);
        cancelNotification(ctx, subId);
        if (found == null || found.status != Sub.ACTIVE
                || found.nextChargeDay != chargeDay) return;
        long when = threeHours
                ? System.currentTimeMillis() + 3L * 60 * 60 * 1000
                : Reminders.tomorrowNineMillis();
        Reminders.snooze(ctx, subId, chargeDay, when);
    }

    /** Mesmo backup automatico do app, para a acao fora dele. */
    private void syncCloudFile(Context ctx, List<Sub> subs) {
        SharedPreferences prefs =
                ctx.getSharedPreferences("renova_cloud", Context.MODE_PRIVATE);
        if ("0".equals(prefs.getString("cloud_auto", null))) return;
        String raw = prefs.getString("saf_uri", null);
        if (raw == null) return;
        String envelope = Cloud.wrap(Sub.toJson(subs),
                System.currentTimeMillis());
        PendingResult pending = goAsync();
        new Thread(() -> {
            try (OutputStream out = ctx.getContentResolver()
                    .openOutputStream(Uri.parse(raw), "wt")) {
                if (out != null) {
                    out.write(envelope.getBytes(StandardCharsets.UTF_8));
                    prefs.edit().putString("saf_last_sync",
                            String.valueOf(System.currentTimeMillis())).apply();
                }
            } catch (Exception ignored) {
                // O proximo salvamento no app tenta de novo.
            } finally {
                pending.finish();
            }
        }).start();
    }

/**
     * Alerta de fim de teste gratis (2 dias antes, as 9h). So mostra se
     * a assinatura continua ativa, em teste e com a mesma data de fim;
     * tocar abre os detalhes. Sem botoes de adiar: e um aviso unico.
     */
    private void showTrial(Context ctx, long subId, long chargeDay,
                           boolean simulate) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        Sub found = find(subs, subId);
        if (found == null || found.status != Sub.ACTIVE || !found.trial)
            return;
        if (chargeDay >= 0 && found.nextChargeDay != chargeDay) return;
        long days = found.daysUntil(Sub.today());
        if (days < 0 || days > 2) return;

        String title;
        if (days == 2) {
            title = I18n.t("Seu teste grátis de ", "Your free trial of ")
                    + found.name
                    + I18n.t(" acaba em 2 dias", " ends in 2 days");
        } else if (days == 1) {
            title = I18n.t("Seu teste grátis de ", "Your free trial of ")
                    + found.name
                    + I18n.t(" acaba amanhã", " ends tomorrow");
        } else {
            title = I18n.t("Seu teste grátis de ", "Your free trial of ")
                    + found.name
                    + I18n.t(" acaba hoje", " ends today");
        }
        String body = I18n.t("Depois disso, passa a cobrar ",
                        "After that, it starts charging ")
                + Sub.money(found.shareOf(found.priceCents))
                + I18n.t(" em ", " on ")
                + Sub.dateLabel(found.nextChargeDay)
                + I18n.t(". Cancele antes se não quiser continuar.",
                        ". Cancel before then if you don't want to continue.");

        Reminders.ensureChannel(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(Reminders.EXTRA_OPEN_SUB_ID, subId);
        PendingIntent pi = PendingIntent.getActivity(ctx,
                220000 + (int) (subId % 100000), open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(ctx, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(
                        Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(Reminders.trialNotificationId(subId), n);
        if (!simulate) Reminders.markTrialNotified(ctx, found);
    }

    private PendingIntent openSubIntent(Context ctx, long subId,
                                        int request) {
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(Reminders.EXTRA_OPEN_SUB_ID, subId);
        return PendingIntent.getActivity(ctx, request, open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }

    private void notify(Context ctx, int id, String title, String body,
                        PendingIntent pi,
                        Notification.Action... actions) {
        Reminders.ensureChannel(ctx);
        Notification.Builder b = new Notification.Builder(
                ctx, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true);
        for (Notification.Action a : actions) b.addAction(a);
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(id, b.build());
    }

    /** Aviso 3 dias antes do reajuste programado. */
    private void showPrice(Context ctx, long subId, long day,
                           boolean simulate) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        Sub found = find(subs, subId);
        if (found == null || found.status != Sub.ACTIVE
                || !found.hasScheduledPrice()) return;
        if (day >= 0 && found.scheduledPriceDay != day) return;
        if (!simulate && found.scheduledPriceDay <= Sub.today()) return;
        String title = I18n.t("Reajuste chegando: ", "Price change coming: ")
                + found.name;
        String body = I18n.t("Sobe de ", "Goes from ")
                + Sub.money(found.shareCents())
                + I18n.t(" para ", " to ")
                + Sub.money(found.shareOf(found.scheduledPriceCents))
                + I18n.t(" em ", " on ")
                + Sub.dateLabel(found.scheduledPriceDay) + ".";
        notify(ctx, Reminders.priceNotificationId(subId), title, body,
                openSubIntent(ctx, subId, 340000 + (int) (subId % 100000)));
        if (!simulate) Reminders.markPriceNotified(ctx, found);
    }

    /** Na data de retorno da pausa: pergunta, nunca reativa sozinha. */
    private void showPauseReturn(Context ctx, long subId, long day,
                                 boolean simulate) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        Sub found = find(subs, subId);
        if (found == null || found.status != Sub.PAUSED
                || found.pausedUntilDay < 0) return;
        if (day >= 0 && found.pausedUntilDay != day) return;
        if (!simulate && !found.pauseReturnDue(Sub.today())) return;
        String title = I18n.t("Pausa acabando: ", "Pause ending: ")
                + found.name;
        String body = I18n.t(
                "Você pausou até hoje. Quer reativar a assinatura?",
                "You paused it until today. Reactivate the subscription?");
        notify(ctx, Reminders.pauseNotificationId(subId), title, body,
                openSubIntent(ctx, subId, 350000 + (int) (subId % 100000)),
                new Notification.Action.Builder(null,
                        I18n.t("Reativar", "Reactivate"),
                        Reminders.pauseActionIntent(ctx,
                                Reminders.ACTION_REACTIVATE, subId,
                                found.pausedUntilDay)).build(),
                new Notification.Action.Builder(null,
                        I18n.t("Manter pausada", "Keep paused"),
                        Reminders.pauseActionIntent(ctx,
                                Reminders.ACTION_KEEP_PAUSED, subId,
                                found.pausedUntilDay)).build());
        if (!simulate) Reminders.markPauseNotified(ctx, found);
    }

    private void resolvePause(Context ctx, long subId, long day,
                              boolean reactivate) {
        Store store = new Store(ctx);
        List<Sub> subs = store.load();
        Sub found = find(subs, subId);
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(Reminders.pauseNotificationId(subId));
        if (found == null || found.status != Sub.PAUSED) return;
        if (day >= 0 && found.pausedUntilDay != day) return;
        if (reactivate) found.reactivate(Sub.today());
        else found.pausedUntilDay = -1;
        store.save(subs);
        Reminders.rescheduleAll(ctx, subs);
        RenovaWidget.updateAll(ctx);
        syncCloudFile(ctx, subs);
    }

    /**
     * Resumo mensal no dia 1o as 9h (janela ate o dia 3, uma vez por
     * mes): total pago no mes anterior e comparacao com o retrasado.
     */
    private void showMonthly(Context ctx, boolean simulate) {
        Store.applyLanguage(ctx);
        Store store = new Store(ctx);
        if (!simulate && !store.monthlySummaryEnabled()) return;
        long today = Sub.today();
        if (!simulate && !Sub.shouldShowMonthlySummary(today,
                store.monthlySummaryShownMonth())) return;
        List<Sub> subs = store.load();
        long[] sum = Sub.monthlySummary(subs, today);
        int[] p = Sub.ymd(today);
        int prevMonth = p[1] == 1 ? 12 : p[1] - 1;
        String title = I18n.t("Resumo de ", "Summary for ")
                + I18n.monthFull(prevMonth);
        StringBuilder body = new StringBuilder();
        body.append(I18n.t("Você pagou ", "You paid "))
                .append(Sub.money(sum[0]))
                .append(I18n.t(" em ", " across "))
                .append(sum[1])
                .append(sum[1] == 1
                        ? I18n.t(" cobrança", " charge")
                        : I18n.t(" cobranças", " charges"))
                .append(I18n.t(" no mês passado.", " last month."));
        if (sum[3] > 0) {
            long diff = sum[0] - sum[2];
            body.append(" ");
            if (diff > 0) body.append(Sub.money(diff))
                    .append(I18n.t(" a mais que no mês anterior.",
                            " more than the month before."));
            else if (diff < 0) body.append(Sub.money(-diff))
                    .append(I18n.t(" a menos que no mês anterior.",
                            " less than the month before."));
            else body.append(I18n.t("Mesmo total do mês anterior.",
                    "Same total as the month before."));
        }
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(Reminders.EXTRA_OPEN_SUMMARY, true);
        PendingIntent pi = PendingIntent.getActivity(ctx, 360000, open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
        notify(ctx, Reminders.MONTHLY_NOTIFICATION_ID, title,
                body.toString(), pi);
        if (!simulate)
            store.setMonthlySummaryShownMonth(Sub.monthIndexOf(today));
        Reminders.rescheduleAll(ctx, subs);
    }

    private void show(Context ctx, long subId, long chargeDay) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        Sub found = find(subs, subId);
        if (found == null || found.status != Sub.ACTIVE) return;
        // Lembrete adiado de uma cobranca que ja foi paga/editada.
        if (chargeDay >= 0 && found.nextChargeDay != chargeDay) return;

        long days = found.daysUntil(Sub.today());
        String title = found.trial
                ? I18n.t("Teste grátis acabando: ", "Free trial ending: ")
                        + found.name
                : I18n.t("Assinatura vencendo: ", "Subscription due: ")
                        + found.name;
        String body = Sub.money(found.shareOf(
                found.priceOn(found.nextChargeDay)))
                + " " + Sub.dueLabel(days)
                + " (" + Sub.dateLabel(found.nextChargeDay) + ") "
                + I18n.t("via ", "via ")
                + I18n.paymentLabel(found.payment) + ".";

        Reminders.ensureChannel(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra(Reminders.EXTRA_OPEN_SUB_ID, subId);
        PendingIntent pi = PendingIntent.getActivity(ctx,
                (int) (subId % 100000), open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(ctx, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(null,
                        I18n.t("Marcar como paga", "Mark as paid"),
                        Reminders.actionIntent(ctx,
                                Reminders.ACTION_MARK_PAID,
                                subId, found.nextChargeDay)).build())
                .addAction(new Notification.Action.Builder(null,
                        I18n.t("+3 horas", "+3 hours"),
                        Reminders.actionIntent(ctx,
                                Reminders.ACTION_SNOOZE_3H,
                                subId, found.nextChargeDay)).build())
                .addAction(new Notification.Action.Builder(null,
                        I18n.t("Amanhã às 9h", "Tomorrow at 9 a.m."),
                        Reminders.actionIntent(ctx,
                                Reminders.ACTION_SNOOZE_TOMORROW,
                                subId, found.nextChargeDay)).build())
                .build();
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(
                        Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(Reminders.notificationId(subId), n);
        Reminders.markNotified(ctx, found);
    }
}
