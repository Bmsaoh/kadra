package com.bmsao.renova;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

/** Mostra a notificacao de vencimento quando o alarme dispara. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        long subId = intent.getLongExtra(Reminders.EXTRA_SUB_ID, -1);
        List<Sub> subs = new Store(ctx).load();
        Sub found = null;
        for (Sub s : subs) if (s.id == subId) found = s;
        if (found == null || found.status != Sub.ACTIVE) return;

        long days = found.daysUntil(Sub.today());
        String title = found.trial
                ? "Teste grátis acabando: " + found.name
                : "Assinatura vencendo: " + found.name;
        String body = Sub.money(found.priceCents) + " " + Sub.dueLabel(days)
                + " (" + Sub.dateLabel(found.nextChargeDay) + ") via "
                + found.payment + ".";

        Reminders.ensureChannel(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, (int) (subId % 100000),
                open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(ctx, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(9000 + (int) (subId % 100000), n);
        Reminders.markNotified(ctx, found);
    }
}
