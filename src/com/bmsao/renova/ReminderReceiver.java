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
                + Sub.money(found.priceCents)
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
        String body = Sub.money(found.priceCents) + " " + Sub.dueLabel(days)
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
