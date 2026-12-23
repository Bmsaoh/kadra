package com.bmsao.renova;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.RemoteViews;

import java.util.List;

/**
 * Widget da tela inicial: proxima cobranca + total por mes.
 * Atualiza a cada 30 min (para virar o dia), ao salvar/pagar/cancelar
 * no app (MainActivity.persist chama updateAll) e ao ligar o celular.
 * Toque abre o Renova.
 */
public class RenovaWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(ctx, manager, id);
    }

    public static void updateAll(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(ctx, RenovaWidget.class));
        for (int id : ids) updateOne(ctx, manager, id);
    }

    private static void updateOne(Context ctx, AppWidgetManager manager, int id) {
        List<Sub> subs = new Store(ctx).load();
        long today = Sub.today();
        String[] lines = Sub.widgetLines(subs, today);

        RemoteViews views = new RemoteViews(ctx.getPackageName(),
                R.layout.widget_renova);
        views.setTextViewText(R.id.widget_title, lines[0]);
        views.setTextViewText(R.id.widget_detail, lines[1]);
        views.setTextViewText(R.id.widget_footer, lines[2]);

        Sub next = Sub.nextDue(subs, today);
        int detailColor = Color.parseColor("#9AA6B5");
        if (next != null) {
            long d = next.daysUntil(today);
            if (d < 0) detailColor = Color.parseColor("#EF4444");
            else if (d <= 3) detailColor = Color.parseColor("#F59E0B");
        }
        views.setTextColor(R.id.widget_detail, detailColor);

        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pi);

        manager.updateAppWidget(id, views);
    }
}
