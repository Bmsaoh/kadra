package com.bmsao.renova;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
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
    private static final int REQUEST_BASE = 7000;

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Vencimentos", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Avisos de assinaturas perto de vencer");
        nm.createNotificationChannel(ch);
    }

    private static PendingIntent pendingIntent(Context ctx, long subId, int flags) {
        Intent intent = new Intent(ctx, ReminderReceiver.class);
        intent.putExtra(EXTRA_SUB_ID, subId);
        return PendingIntent.getBroadcast(ctx, REQUEST_BASE + (int) (subId % 100000),
                intent, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Cancela todos os alarmes conhecidos e agenda os atuais. */
    public static void rescheduleAll(Context ctx, List<Sub> subs) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        for (Sub s : subs) {
            PendingIntent pi = pendingIntent(ctx, s.id, PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(pi);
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

    private static String notifiedKey(Sub s) {
        return s.id + "_" + s.nextChargeDay;
    }

    static boolean alreadyNotified(Context ctx, Sub s) {
        return ctx.getSharedPreferences("renova_reminded", Context.MODE_PRIVATE)
                .getBoolean(notifiedKey(s), false);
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
