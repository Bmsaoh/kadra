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

    public long nextId() {
        long id = prefs.getLong(KEY_NEXT_ID, 1);
        prefs.edit().putLong(KEY_NEXT_ID, id + 1).apply();
        return id;
    }
}
