package com.bmsao.renova;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/**
 * Le notificacoes de apps bancarios (com autorizacao do usuario nas
 * configuracoes do Android) e guarda cobrancas detectadas para revisao.
 * So olha pacotes de banco conhecidos; todo o resto e descartado sem
 * ler o texto. Nada sai do aparelho.
 */
public class BankListener extends NotificationListenerService {

    private static final String PREFS = "renova";
    private static final String KEY_PENDING = "pending_charges";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !Detect.isBankPackage(sbn.getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle extras = n.extras;
        if (extras == null) return;
        String title = extras.getString(Notification.EXTRA_TITLE, "");
        CharSequence big = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        String body = big != null ? big.toString()
                : text != null ? text.toString() : "";
        Detect.Charge charge = Detect.parseNotification(title, body);
        if (charge == null) return;
        addPending(this, charge, Sub.today());
        notifyDetected(charge);
    }

    private void notifyDetected(Detect.Charge charge) {
        Store.applyLanguage(this);
        Reminders.ensureChannel(this);
        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 9001, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String who = charge.merchant.isEmpty()
                ? I18n.t("cobrança", "charge") : charge.merchant;
        Notification notif = new Notification.Builder(this, Reminders.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(I18n.t("Cobrança detectada: ", "Charge detected: ") + who)
                .setContentText(Sub.money(charge.cents)
                        + I18n.t(" — toque para revisar no Renova",
                                " — tap to review in Renova"))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        nm.notify(9001, notif);
    }

    // ------------------------------------------------------------ fila pendente

    public static class Pending {
        public String merchant;
        public long cents;
        public long day;
    }

    public static synchronized void addPending(Context ctx, Detect.Charge c,
                                               long day) {
        List<Pending> list = loadPending(ctx);
        for (Pending p : list) {
            // mesma cobranca no mesmo dia: nao duplica
            if (p.day == day && p.cents == c.cents
                    && p.merchant.equalsIgnoreCase(c.merchant)) return;
        }
        Pending p = new Pending();
        p.merchant = c.merchant;
        p.cents = c.cents;
        p.day = day;
        list.add(p);
        savePending(ctx, list);
    }

    public static synchronized List<Pending> loadPending(Context ctx) {
        SharedPreferences prefs =
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_PENDING, "");
        List<Pending> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            String[] parts = line.split("\\|", -1);
            if (parts.length != 3) continue;
            try {
                Pending p = new Pending();
                p.merchant = parts[0];
                p.cents = Long.parseLong(parts[1]);
                p.day = Long.parseLong(parts[2]);
                out.add(p);
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static synchronized void savePending(Context ctx,
                                                List<Pending> list) {
        StringBuilder sb = new StringBuilder();
        for (Pending p : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(p.merchant.replace("|", " ").replace("\n", " "))
                    .append('|').append(p.cents).append('|').append(p.day);
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PENDING, sb.toString()).apply();
    }

    /** O usuario ja autorizou a leitura de notificacoes? */
    public static boolean isEnabled(Context ctx) {
        String enabled = android.provider.Settings.Secure.getString(
                ctx.getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(ctx.getPackageName());
    }
}
