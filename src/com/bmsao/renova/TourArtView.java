package com.bmsao.renova;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Ilustracao animada de cada passo do tour, desenhada em Canvas
 * (sem imagens, sem emojis). O progresso vai de 0 a 1 e cada
 * desenho se monta: orcamento enche, historico aparece,
 * calendario marca os dias, grafico sobe, a divisao se reparte
 * e o escudo se fecha.
 */
public class TourArtView extends View {

    private static int SURFACE = Color.parseColor("#151A24");
    private static int SURFACE2 = Color.parseColor("#1C2330");
    private static int BORDER = Color.parseColor("#2A3446");
    private static int TEXT = Color.parseColor("#F2F5F9");
    private static int MUTED = Color.parseColor("#9AA6B5");
    private static int ACCENT = Color.parseColor("#8B5CF6");
    private static int MINT = Color.parseColor("#34E6AA");
    private static int AMBER = Color.parseColor("#F59E0B");
    private static int ON_MINT = Color.parseColor("#0B0E14");
    private static final int[] BARS = {
            Color.parseColor("#8B5CF6"), Color.parseColor("#38BDF8"),
            Color.parseColor("#EC4899"), Color.parseColor("#34E6AA")};

    /** Paleta do tour acompanha o tema do app. */
    public static void applyTheme(boolean light) {
        if (light) {
            SURFACE = Color.parseColor("#FFFFFF");
            SURFACE2 = Color.parseColor("#ECEFF5");
            BORDER = Color.parseColor("#DCE2EC");
            TEXT = Color.parseColor("#141A26");
            MUTED = Color.parseColor("#556274");
            ACCENT = Color.parseColor("#7C3AED");
            MINT = Color.parseColor("#0B8A5F");
            AMBER = Color.parseColor("#B45309");
            ON_MINT = Color.WHITE;
            BARS[0] = ACCENT;
            BARS[3] = MINT;
        } else {
            SURFACE = Color.parseColor("#151A24");
            SURFACE2 = Color.parseColor("#1C2330");
            BORDER = Color.parseColor("#2A3446");
            TEXT = Color.parseColor("#F2F5F9");
            MUTED = Color.parseColor("#9AA6B5");
            ACCENT = Color.parseColor("#8B5CF6");
            MINT = Color.parseColor("#34E6AA");
            AMBER = Color.parseColor("#F59E0B");
            ON_MINT = Color.parseColor("#0B0E14");
            BARS[0] = ACCENT;
            BARS[3] = MINT;
        }
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int step = 0;
    private float progress = 1f;
    private ValueAnimator animator;

    public TourArtView(Context ctx) {
        super(ctx);
        setContentDescription(I18n.tr("Ilustração do tour"));
    }

    /** Mostra o passo; animado, ou direto no estado final. */
    public void showStep(int newStep, boolean animate) {
        step = Tour.clamp(newStep);
        if (animator != null) animator.cancel();
        if (!animate) {
            progress = 1f;
            invalidate();
            return;
        }
        progress = 0f;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator(1.4f));
        animator.addUpdateListener(a -> {
            progress = (Float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    /** Trecho do progresso: 0 antes de start, 1 depois de end. */
    private float seg(float start, float end) {
        if (progress <= start) return 0f;
        if (progress >= end) return 1f;
        return (progress - start) / (end - start);
    }

    private void roundRect(float l, float t, float r, float b,
                           float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawRoundRect(new RectF(l, t, r, b), radius, radius, paint);
    }

    private Canvas canvas;

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        canvas = c;
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;

        // halo suave atras da ilustracao
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ACCENT);
        paint.setAlpha(26);
        c.drawCircle(cx, cy, dp(105) * (0.7f + 0.3f * seg(0f, 0.5f)), paint);
        paint.setAlpha(255);

        switch (step) {
            case 0: drawTotals(cx, cy); break;
            case 1: drawAdd(cx, cy); break;
            case 2: drawCalendar(cx, cy); break;
            case 3: drawInsights(cx, cy); break;
            case 4: drawYourWay(cx, cy); break;
            default: drawShield(cx, cy); break;
        }
    }

    /** Passo 1: total, barra de orcamento e categorias. */
    private void drawTotals(float cx, float cy) {
        float cardW = dp(240), cardH = dp(170);
        float l = cx - cardW / 2, t = cy - cardH / 2;
        float in = seg(0f, 0.35f);
        canvas.save();
        canvas.translate(0, dp(26) * (1f - in));
        paint.setAlpha((int) (255 * in));
        roundRect(l, t, l + cardW, t + cardH, dp(22), SURFACE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(BORDER);
        canvas.drawRoundRect(new RectF(l, t, l + cardW, t + cardH),
                dp(22), dp(22), paint);
        paint.setAlpha(255);

        // rotulo + total contando (largura da barra acompanha)
        roundRect(l + dp(22), t + dp(22), l + dp(96), t + dp(32), dp(5), MUTED);
        float totalW = dp(128) * seg(0.15f, 0.8f);
        roundRect(l + dp(22), t + dp(44), l + dp(22) + totalW,
                t + dp(68), dp(8), TEXT);

        // orcamento enchendo
        float budget = seg(0.35f, 0.9f);
        roundRect(l + dp(22), t + dp(80), l + cardW - dp(22),
                t + dp(90), dp(5), SURFACE2);
        roundRect(l + dp(22), t + dp(80),
                l + dp(22) + (cardW - dp(44)) * 0.9f * budget,
                t + dp(90), dp(5), AMBER);
        roundRect(l + dp(22), t + dp(100), l + dp(112),
                t + dp(108), dp(4), MUTED);

        // barras de categoria
        float base = t + cardH - dp(18);
        float maxBar = dp(30);
        for (int i = 0; i < BARS.length; i++) {
            float grow = seg(0.3f + i * 0.12f, 0.75f + i * 0.12f);
            float bh = maxBar * (0.45f + 0.18f * i) * grow;
            float bl = l + dp(24) + i * dp(52);
            roundRect(bl, base - bh, bl + dp(34), base, dp(8), BARS[i]);
        }
        canvas.restore();
    }

    /** Passo 2: botao + grande com sugestoes surgindo ao redor. */
    private void drawAdd(float cx, float cy) {
        float pop = seg(0f, 0.45f);
        float r = dp(52) * (0.6f + 0.4f * pop);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ACCENT);
        canvas.drawCircle(cx, cy, r, paint);
        // sinal de +
        paint.setColor(Color.WHITE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(9));
        float arm = dp(24) * pop;
        canvas.drawLine(cx - arm, cy, cx + arm, cy, paint);
        canvas.drawLine(cx, cy - arm, cx, cy + arm, paint);

        // cartoes de sugestao deslizando
        String[][] chips = {{"N", "#E50914"}, {"S", "#1DB954"}};
        float[][] pos = {{-118, -64}, {118, -64}};
        for (int i = 0; i < chips.length; i++) {
            float in = seg(0.3f + i * 0.15f, 0.7f + i * 0.15f);
            if (in <= 0f) continue;
            float x = cx + dp(pos[i][0]) * in;
            float y = cy + dp(pos[i][1]) * in;
            paint.setAlpha((int) (255 * in));
            roundRect(x - dp(30), y - dp(30), x + dp(30), y + dp(30),
                    dp(16), SURFACE2);
            paint.setColor(Color.parseColor(chips[i][1]));
            canvas.drawCircle(x, y, dp(17), paint);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(17));
            paint.setFakeBoldText(true);
            canvas.drawText(I18n.tr(chips[i][0]), x, y + dp(6), paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
        }

        // historico de pagamentos surgindo em linhas
        float history = seg(0.45f, 0.95f);
        if (history > 0f) {
            float cardW = dp(220), cardH = dp(62);
            float l = cx - cardW / 2;
            float t = cy + dp(78) + dp(18) * (1f - history);
            paint.setAlpha((int) (255 * history));
            roundRect(l, t, l + cardW, t + cardH, dp(16), SURFACE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(BORDER);
            canvas.drawRoundRect(new RectF(l, t, l + cardW, t + cardH),
                    dp(16), dp(16), paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) {
                float rowIn = seg(0.5f + i * 0.13f, 0.85f + i * 0.13f);
                if (rowIn <= 0f) continue;
                float y = t + dp(14) + i * dp(17);
                paint.setColor(MINT);
                canvas.drawCircle(l + dp(20), y + dp(4), dp(4), paint);
                roundRect(l + dp(34), y, l + dp(34)
                        + dp(96 - i * 18) * rowIn, y + dp(8), dp(4), MUTED);
                roundRect(l + cardW - dp(58), y, l + cardW - dp(20),
                        y + dp(8), dp(4), TEXT);
            }
            paint.setAlpha(255);
        }
    }

    /** Passo 3: calendario de vencimentos com sino. */
    private void drawCalendar(float cx, float cy) {
        float in = seg(0f, 0.35f);
        float cardW = dp(238), cardH = dp(190);
        float l = cx - cardW / 2;
        float t = cy - cardH / 2 + dp(24) * (1f - in);
        paint.setAlpha((int) (255 * in));
        roundRect(l, t, l + cardW, t + cardH, dp(22), SURFACE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(BORDER);
        canvas.drawRoundRect(new RectF(l, t, l + cardW, t + cardH),
                dp(22), dp(22), paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        roundRect(l + dp(20), t + dp(20), l + dp(128), t + dp(32),
                dp(6), TEXT);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(13));
        paint.setFakeBoldText(true);
        for (int day = 1; day <= 28; day++) {
            int col = (day - 1) % 7;
            int row = (day - 1) / 7;
            float x = l + dp(28) + col * dp(31);
            float y = t + dp(62) + row * dp(31);
            float dayIn = seg(0.2f + day * 0.012f, 0.55f + day * 0.012f);
            if (dayIn <= 0f) continue;
            paint.setAlpha((int) (255 * dayIn));
            if (day == 22) {
                paint.setColor(ACCENT);
                canvas.drawCircle(x, y - dp(4), dp(14), paint);
            }
            paint.setColor(day == 22 ? Color.WHITE : MUTED);
            canvas.drawText(String.valueOf(day), x, y, paint);
            if (day == 5 || day == 12 || day == 22) {
                paint.setColor(day == 22 ? Color.WHITE : MINT);
                canvas.drawCircle(x, y + dp(8), dp(3), paint);
            }
        }
        paint.setFakeBoldText(false);
        paint.setAlpha(255);
        drawBellBadge(cx + dp(104), cy - dp(92));
    }

    /** Sino pequeno no canto do calendario. */
    private void drawBellBadge(float cx, float cy) {
        float swing = (float) Math.sin(seg(0f, 1f) * Math.PI * 3)
                * 14f * (1f - seg(0.55f, 1f));
        canvas.save();
        canvas.scale(0.52f, 0.52f, cx, cy);
        canvas.rotate(swing, cx, cy - dp(58));
        // corpo do sino
        Path bell = new Path();
        bell.moveTo(cx - dp(46), cy + dp(34));
        bell.cubicTo(cx - dp(40), cy - dp(6), cx - dp(34), cy - dp(38),
                cx, cy - dp(52));
        bell.cubicTo(cx + dp(34), cy - dp(38), cx + dp(40), cy - dp(6),
                cx + dp(46), cy + dp(34));
        bell.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(AMBER);
        canvas.drawPath(bell, paint);
        roundRect(cx - dp(54), cy + dp(34), cx + dp(54), cy + dp(46),
                dp(6), AMBER);
        canvas.drawCircle(cx, cy + dp(60), dp(11), paint);
        canvas.drawCircle(cx, cy - dp(58), dp(9), paint);
        canvas.restore();

        // visto verde surgindo no canto
        float check = seg(0.5f, 0.95f);
        if (check > 0f) {
            float x = cx + dp(62), y = cy + dp(52);
            paint.setColor(MINT);
            canvas.drawCircle(x, y, dp(28) * (0.6f + 0.4f * check), paint);
            paint.setColor(ON_MINT);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(dp(6));
            Path tick = new Path();
            tick.moveTo(x - dp(13), y);
            tick.lineTo(x - dp(4), y + dp(9));
            tick.lineTo(x - dp(4) + dp(17) * check, y + dp(9) - dp(19) * check);
            canvas.drawPath(tick, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    /** Passo 4: grafico de 12 meses e previsao. */
    private void drawInsights(float cx, float cy) {
        float in = seg(0f, 0.35f);
        float cardW = dp(250), cardH = dp(170);
        float l = cx - cardW / 2;
        float t = cy - dp(118) + dp(24) * (1f - in);
        paint.setAlpha((int) (255 * in));
        roundRect(l, t, l + cardW, t + cardH, dp(22), SURFACE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.5f));
        paint.setColor(BORDER);
        canvas.drawRoundRect(new RectF(l, t, l + cardW, t + cardH),
                dp(22), dp(22), paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        roundRect(l + dp(20), t + dp(20), l + dp(128), t + dp(32),
                dp(6), TEXT);
        float[] values = {0.42f, 0.48f, 0.45f, 0.54f, 0.60f, 0.57f,
                0.66f, 0.70f, 0.76f, 0.82f, 0.90f, 1f};
        float base = t + cardH - dp(24);
        for (int i = 0; i < values.length; i++) {
            float grow = seg(0.25f + i * 0.035f, 0.7f + i * 0.035f);
            float h = dp(92) * values[i] * grow;
            float x = l + dp(20) + i * dp(18);
            roundRect(x, base - h, x + dp(12), base, dp(5),
                    i == values.length - 1 ? MINT : ACCENT);
        }
        String[] periods = {"30 dias", "60 dias", "90 dias"};
        for (int i = 0; i < periods.length; i++) {
            float chipIn = seg(0.55f + i * 0.12f, 0.9f + i * 0.12f);
            if (chipIn <= 0f) continue;
            float x = cx - dp(126) + i * dp(88);
            float y = cy + dp(72) + dp(16) * (1f - chipIn);
            paint.setAlpha((int) (255 * chipIn));
            roundRect(x, y, x + dp(76), y + dp(38), dp(13), SURFACE2);
            paint.setColor(TEXT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(13));
            paint.setFakeBoldText(true);
            canvas.drawText(I18n.tr(periods[i]), x + dp(38), y + dp(24), paint);
        }
        paint.setFakeBoldText(false);
        paint.setAlpha(255);
    }

    /** Passo 5: divisao entre pessoas, pausa e CSV. */
    private void drawYourWay(float cx, float cy) {
        // tres pessoas dividindo: circulos com inicial generica
        int[] colors = {ACCENT, BARS[1], MINT};
        for (int i = 0; i < 3; i++) {
            float in = seg(0.1f + i * 0.15f, 0.55f + i * 0.15f);
            if (in <= 0f) continue;
            float x = cx + dp((i - 1) * 74);
            float y = cy - dp(52) + dp(20) * (1f - in);
            paint.setAlpha((int) (255 * in));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colors[i]);
            canvas.drawCircle(x, y, dp(30) * (0.7f + 0.3f * in), paint);
            // cabeca e ombros simples, sem emoji
            paint.setColor(Color.WHITE);
            canvas.drawCircle(x, y - dp(8), dp(9), paint);
            canvas.drawArc(new RectF(x - dp(15), y + dp(2),
                    x + dp(15), y + dp(26)), 180, 180, true, paint);
            paint.setAlpha(255);
        }
        // barra do valor repartida em tres partes iguais
        float split = seg(0.4f, 0.85f);
        if (split > 0f) {
            float barW = dp(222) * split;
            float l = cx - dp(111);
            float t = cy + dp(2);
            for (int i = 0; i < 3; i++) {
                float segW = barW / 3f;
                roundRect(l + i * segW + dp(2), t,
                        l + (i + 1) * segW - dp(2), t + dp(16),
                        dp(8), colors[i]);
            }
        }
        // pausa e CSV em cartoes abaixo
        float cards = seg(0.55f, 0.95f);
        if (cards > 0f) {
            paint.setAlpha((int) (255 * cards));
            float y = cy + dp(44) + dp(14) * (1f - cards);
            roundRect(cx - dp(111), y, cx - dp(8), y + dp(56),
                    dp(16), SURFACE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(BORDER);
            canvas.drawRoundRect(new RectF(cx - dp(111), y,
                    cx - dp(8), y + dp(56)), dp(16), dp(16), paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(AMBER);
            roundRect(cx - dp(76), y + dp(15), cx - dp(64),
                    y + dp(41), dp(4), AMBER);
            roundRect(cx - dp(54), y + dp(15), cx - dp(42),
                    y + dp(41), dp(4), AMBER);
            roundRect(cx + dp(8), y, cx + dp(111), y + dp(56),
                    dp(16), SURFACE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(BORDER);
            canvas.drawRoundRect(new RectF(cx + dp(8), y,
                    cx + dp(111), y + dp(56)), dp(16), dp(16), paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(MINT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(16));
            paint.setFakeBoldText(true);
            canvas.drawText("CSV", cx + dp(59), y + dp(35), paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
        }
    }

    /** Passo 6: escudo de privacidade com backup. */
    private void drawShield(float cx, float cy) {
        float in = seg(0f, 0.5f);
        canvas.save();
        canvas.translate(0, dp(20) * (1f - in));
        Path shield = new Path();
        shield.moveTo(cx, cy - dp(78));
        shield.lineTo(cx + dp(58), cy - dp(56));
        shield.cubicTo(cx + dp(58), cy + dp(16), cx + dp(36), cy + dp(56),
                cx, cy + dp(82));
        shield.cubicTo(cx - dp(36), cy + dp(56), cx - dp(58), cy + dp(16),
                cx - dp(58), cy - dp(56));
        shield.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(SURFACE2);
        paint.setAlpha((int) (255 * in));
        canvas.drawPath(shield, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        paint.setColor(MINT);
        canvas.drawPath(shield, paint);
        paint.setAlpha(255);

        float check = seg(0.4f, 0.9f);
        if (check > 0f) {
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(dp(9));
            Path tick = new Path();
            tick.moveTo(cx - dp(26), cy - dp(2));
            tick.lineTo(cx - dp(8), cy + dp(18));
            tick.lineTo(cx - dp(8) + dp(36) * check,
                    cy + dp(18) - dp(40) * check);
            canvas.drawPath(tick, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();

        float badge = seg(0.55f, 0.95f);
        if (badge > 0f) {
            float x = cx + dp(58);
            float y = cy + dp(48) + dp(14) * (1f - badge);
            paint.setAlpha((int) (255 * badge));
            roundRect(x, y, x + dp(72), y + dp(64), dp(16), SURFACE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(BORDER);
            canvas.drawRoundRect(new RectF(x, y, x + dp(72), y + dp(64)),
                    dp(16), dp(16), paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(MINT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(13));
            paint.setFakeBoldText(true);
            canvas.drawText("JSON", x + dp(36), y + dp(26), paint);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(4));
            canvas.drawLine(x + dp(36), y + dp(36), x + dp(36),
                    y + dp(52), paint);
            canvas.drawLine(x + dp(27), y + dp(44), x + dp(36),
                    y + dp(53), paint);
            canvas.drawLine(x + dp(45), y + dp(44), x + dp(36),
                    y + dp(53), paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
        }
    }
}
