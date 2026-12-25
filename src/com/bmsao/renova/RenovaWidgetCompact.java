package com.bmsao.renova;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/**
 * Widget compacto: so a proxima cobranca e o total por mes.
 * Atualiza junto com o widget maior (RenovaWidget.updateAll).
 */
public class RenovaWidgetCompact extends AppWidgetProvider {
    @Override
    public void onUpdate(Context ctx, AppWidgetManager manager, int[] ids) {
        for (int id : ids) RenovaWidget.updateCompactOne(ctx, manager, id);
    }
}
