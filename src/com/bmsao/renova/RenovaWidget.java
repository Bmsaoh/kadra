package com.bmsao.renova;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

/**
 * Widget da tela inicial: proximas tres cobrancas + total por mes.
 * Tocar numa cobranca abre os detalhes dela; tocar no resto abre o app.
 * Atualiza a cada 30 min, ao salvar/pagar/cancelar e ao ligar o celular.
 */
public class RenovaWidget extends AppWidgetProvider {
    private static final int[] ROWS = {
            R.id.widget_row1, R.id.widget_row2, R.id.widget_row3};
    private static final int[] TITLES = {
            R.id.widget_row1_title, R.id.widget_row2_title,
            R.id.widget_row3_title};
    private static final int[] DETAILS = {
            R.id.widget_row1_detail, R.id.widget_row2_detail,
            R.id.widget_row3_detail};

    @Override
    public void onUpdate(Context ctx, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(ctx, manager, id);
    }

    public static void updateAll(Context ctx) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        int[] ids = manager.getAppWidgetIds(
                new ComponentName(ctx, RenovaWidget.class));
        for (int id : ids) updateOne(ctx, manager, id);
        int[] compactIds = manager.getAppWidgetIds(
                new ComponentName(ctx, RenovaWidgetCompact.class));
        for (int id : compactIds) updateCompactOne(ctx, manager, id);
    }

    /** Widget compacto: proxima cobranca + total por mes. */
    static void updateCompactOne(Context ctx, AppWidgetManager manager,
                                 int id) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        long today = Sub.today();
        Sub next = Sub.nextDue(subs, today);
        RemoteViews views = new RemoteViews(ctx.getPackageName(),
                R.layout.widget_renova_compact);
        views.setOnClickPendingIntent(R.id.widget_compact_root,
                openIntent(ctx, next == null ? -1 : next.id));
        String[] lines = Sub.widgetCompactLines(subs, today);
        views.setTextViewText(R.id.widget_compact_title, lines[0]);
        views.setTextViewText(R.id.widget_compact_value, lines[1]);
        views.setViewVisibility(R.id.widget_compact_value,
                lines[1].isEmpty() ? View.GONE : View.VISIBLE);
        views.setTextViewText(R.id.widget_compact_detail, lines[2]);
        views.setTextViewText(R.id.widget_compact_footer, lines[3]);
        if (next != null) {
            long d = next.daysUntil(today);
            views.setTextColor(R.id.widget_compact_detail,
                    d < 0 ? Color.parseColor("#EF4444")
                    : d <= 3 ? Color.parseColor("#F59E0B")
                    : Color.parseColor("#9AA6B5"));
        }
        manager.updateAppWidget(id, views);
    }

    private static PendingIntent openIntent(Context ctx, long subId) {
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (subId >= 0) {
            open.setData(Uri.parse("renova://sub/" + subId));
            open.putExtra(Reminders.EXTRA_OPEN_SUB_ID, subId);
        }
        return PendingIntent.getActivity(ctx,
                subId >= 0 ? 7400 + (int) (subId % 100000) : 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void updateOne(Context ctx, AppWidgetManager manager, int id) {
        Store.applyLanguage(ctx);
        List<Sub> subs = new Store(ctx).load();
        long today = Sub.today();
        List<Sub> upcoming = Sub.upcomingSubs(subs, 3);

        RemoteViews views = new RemoteViews(ctx.getPackageName(),
                R.layout.widget_renova);
        views.setOnClickPendingIntent(R.id.widget_root, openIntent(ctx, -1));

        if (upcoming.isEmpty()) {
            views.setTextViewText(TITLES[0], I18n.t("Nenhuma assinatura ativa", "No active subscriptions"));
            views.setTextViewText(DETAILS[0], I18n.t(
                    "Toque para cadastrar a primeira",
                    "Tap to add your first one"));
            views.setTextColor(DETAILS[0], Color.parseColor("#9AA6B5"));
            views.setOnClickPendingIntent(ROWS[0], openIntent(ctx, -1));
            views.setViewVisibility(ROWS[1], View.GONE);
            views.setViewVisibility(ROWS[2], View.GONE);
            views.setTextViewText(R.id.widget_footer, "Renova");
        } else {
            for (int i = 0; i < ROWS.length; i++) {
                if (i >= upcoming.size()) {
                    views.setViewVisibility(ROWS[i], View.GONE);
                    continue;
                }
                Sub sub = upcoming.get(i);
                String[] row = Sub.widgetRow(sub, today);
                views.setViewVisibility(ROWS[i], View.VISIBLE);
                views.setTextViewText(TITLES[i], row[0]);
                views.setTextViewText(DETAILS[i], row[1]);
                long d = sub.daysUntil(today);
                int color = d < 0 ? Color.parseColor("#EF4444")
                        : d <= 3 ? Color.parseColor("#F59E0B")
                        : Color.parseColor("#9AA6B5");
                views.setTextColor(DETAILS[i], color);
                views.setOnClickPendingIntent(ROWS[i],
                        openIntent(ctx, sub.id));
            }
            views.setTextViewText(R.id.widget_footer,
                    I18n.t("Total por mês: ", "Total per month: ")
                    + Sub.moneyRounded(
                            Sub.totalMonthlyCents(subs, Sub.ACTIVE)));
        }
        manager.updateAppWidget(id, views);
    }
}
