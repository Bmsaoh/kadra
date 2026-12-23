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
 * desenho se monta: barras sobem, o + aparece, o sino balanca
 * e o escudo se fecha com o visto.
 */
public class TourArtView extends View {

    private static final int SURFACE = Color.parseColor("#151A24");
    private static final int SURFACE2 = Color.parseColor("#1C2330");
    private static final int BORDER = Color.parseColor("#2A3446");
    private static final int TEXT = Color.parseColor("#F2F5F9");
    private static final int MUTED = Color.parseColor("#9AA6B5");
    private static final int ACCENT = Color.parseColor("#8B5CF6");
    private static final int MINT = Color.parseColor("#34E6AA");
    private static final int AMBER = Color.parseColor("#F59E0B");
    private static final int[] BARS = {
            Color.parseColor("#8B5CF6"), Color.parseColor("#38BDF8"),
            Color.parseColor("#EC4899"), Color.parseColor("#34E6AA")};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int step = 0;
    private float progress = 1f;
    private ValueAnimator animator;

    public TourArtView(Context ctx) {
        super(ctx);
        setContentDescription("Ilustração do tour");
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
            case 2: drawBell(cx, cy); break;
            default: drawShield(cx, cy); break;
        }
    }

    /** Passo 1: cartao com total e barras por categoria subindo. */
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

        // barras de categoria
        float base = t + cardH - dp(24);
        float maxBar = dp(52);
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
        String[][] chips = {{"N", "#E50914"}, {"S", "#1DB954"}, {"G", "#38BDF8"}};
        float[][] pos = {{-118, -64}, {118, -64}, {0, 104}};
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
            canvas.drawText(chips[i][0], x, y + dp(6), paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
        }
    }

    /** Passo 3: sino balancando e visto de pago. */
    private void drawBell(float cx, float cy) {
        float swing = (float) Math.sin(seg(0f, 1f) * Math.PI * 3)
                * 14f * (1f - seg(0.55f, 1f));
        canvas.save();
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
            paint.setColor(Color.parseColor("#0B0E14"));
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

    /** Passo 4: escudo de privacidade com visto. */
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
    }
}
