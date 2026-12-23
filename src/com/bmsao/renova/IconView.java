package com.bmsao.renova;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.Base64;
import android.view.View;

/**
 * Icone da assinatura: letra inicial, simbolo pre-definido desenhado
 * ou foto personalizada escolhida pelo usuario. Sem emojis.
 */
public class IconView extends View {

    public static final int KIND_LETTER = 0;
    public static final int KIND_PRESET = 1;
    public static final int KIND_PHOTO = 2;

    public static final String[] PRESET_NAMES = {
            "Play", "Música", "Jogo", "Filme", "Nuvem", "Coração",
            "Livro", "Carrinho", "Raio", "Estrela", "TV", "Esporte",
            "Casa", "Carro", "Comida", "Saúde", "Viagem", "Trabalho",
            "Pet", "Café"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int bgColor = Color.parseColor("#8B5CF6");
    private int kind = KIND_LETTER;
    private int preset = 0;
    private String letter = "?";
    private Bitmap photo;

    public IconView(Context ctx) {
        super(ctx);
    }

    public void setIcon(int bgColor, int kind, int preset,
                        String letter, String photoBase64) {
        this.bgColor = bgColor;
        this.kind = kind;
        this.preset = preset;
        this.letter = letter == null || letter.isEmpty() ? "?" : letter;
        this.photo = decode(photoBase64);
        invalidate();
    }

    public static Bitmap decode(String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float r = Math.min(w, h) * 0.30f;
        RectF box = new RectF(0, 0, w, h);
        if (kind == KIND_PHOTO && photo != null) {
            canvas.save();
            Path clip = new Path();
            clip.addRoundRect(box, r, r, Path.Direction.CW);
            canvas.clipPath(clip);
            float scale = Math.max(w / photo.getWidth(), h / photo.getHeight());
            float dw = photo.getWidth() * scale, dh = photo.getHeight() * scale;
            canvas.drawBitmap(photo, null,
                    new RectF((w - dw) / 2, (h - dh) / 2,
                            (w + dw) / 2, (h + dh) / 2), paint);
            canvas.restore();
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRoundRect(box, r, r, paint);
        paint.setColor(Color.WHITE);
        if (kind == KIND_PRESET) {
            drawPreset(canvas, w, h);
        } else {
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            paint.setTextSize(Math.min(w, h) * 0.46f);
            Paint.FontMetrics fm = paint.getFontMetrics();
            canvas.drawText(letter, w / 2,
                    h / 2 - (fm.ascent + fm.descent) / 2, paint);
        }
    }

    private void drawPreset(Canvas c, float w, float h) {
        float u = Math.min(w, h) / 100f;
        float cx = w / 2, cy = h / 2;
        paint.setStyle(Paint.Style.FILL);
        Path p = new Path();
        switch (preset) {
            case 0: // play
                p.moveTo(cx - 14 * u, cy - 20 * u);
                p.lineTo(cx + 20 * u, cy);
                p.lineTo(cx - 14 * u, cy + 20 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 1: // nota musical
                c.drawCircle(cx - 12 * u, cy + 16 * u, 10 * u, paint);
                c.drawRect(cx - 4 * u, cy - 22 * u, cx + 2 * u, cy + 16 * u, paint);
                p.moveTo(cx + 2 * u, cy - 22 * u);
                p.lineTo(cx + 20 * u, cy - 14 * u);
                p.lineTo(cx + 20 * u, cy - 2 * u);
                p.lineTo(cx + 2 * u, cy - 10 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 2: // controle
                RectF pad = new RectF(cx - 26 * u, cy - 14 * u,
                        cx + 26 * u, cy + 16 * u);
                c.drawRoundRect(pad, 14 * u, 14 * u, paint);
                paint.setColor(bgColor);
                c.drawRect(cx - 18 * u, cy - 2 * u, cx - 6 * u, cy + 2 * u, paint);
                c.drawRect(cx - 14 * u, cy - 6 * u, cx - 10 * u, cy + 6 * u, paint);
                c.drawCircle(cx + 12 * u, cy - 4 * u, 3.5f * u, paint);
                c.drawCircle(cx + 19 * u, cy + 3 * u, 3.5f * u, paint);
                break;
            case 3: // filme
                RectF film = new RectF(cx - 22 * u, cy - 18 * u,
                        cx + 22 * u, cy + 18 * u);
                c.drawRoundRect(film, 5 * u, 5 * u, paint);
                paint.setColor(bgColor);
                for (int i = -1; i <= 1; i++) {
                    c.drawRect(cx - 18 * u, cy + i * 12 * u - 3 * u,
                            cx - 12 * u, cy + i * 12 * u + 3 * u, paint);
                    c.drawRect(cx + 12 * u, cy + i * 12 * u - 3 * u,
                            cx + 18 * u, cy + i * 12 * u + 3 * u, paint);
                }
                break;
            case 4: // nuvem
                c.drawCircle(cx - 12 * u, cy + 6 * u, 13 * u, paint);
                c.drawCircle(cx + 4 * u, cy - 4 * u, 17 * u, paint);
                c.drawCircle(cx + 16 * u, cy + 8 * u, 11 * u, paint);
                c.drawRect(cx - 24 * u, cy + 4 * u, cx + 26 * u, cy + 18 * u, paint);
                break;
            case 5: // coracao
                p.moveTo(cx, cy + 22 * u);
                p.cubicTo(cx - 30 * u, cy + 2 * u, cx - 22 * u, cy - 22 * u,
                        cx, cy - 8 * u);
                p.cubicTo(cx + 22 * u, cy - 22 * u, cx + 30 * u, cy + 2 * u,
                        cx, cy + 22 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 6: // livro
                p.moveTo(cx, cy - 16 * u);
                p.cubicTo(cx - 10 * u, cy - 22 * u, cx - 20 * u, cy - 22 * u,
                        cx - 24 * u, cy - 20 * u);
                p.lineTo(cx - 24 * u, cy + 18 * u);
                p.cubicTo(cx - 16 * u, cy + 14 * u, cx - 8 * u, cy + 14 * u,
                        cx, cy + 18 * u);
                p.cubicTo(cx + 8 * u, cy + 14 * u, cx + 16 * u, cy + 14 * u,
                        cx + 24 * u, cy + 18 * u);
                p.lineTo(cx + 24 * u, cy - 20 * u);
                p.cubicTo(cx + 20 * u, cy - 22 * u, cx + 10 * u, cy - 22 * u,
                        cx, cy - 16 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 7: // carrinho
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(6 * u);
                paint.setStrokeCap(Paint.Cap.ROUND);
                p.moveTo(cx - 24 * u, cy - 18 * u);
                p.lineTo(cx - 16 * u, cy - 18 * u);
                p.lineTo(cx - 10 * u, cy + 10 * u);
                p.lineTo(cx + 20 * u, cy + 10 * u);
                p.lineTo(cx + 24 * u, cy - 10 * u);
                p.lineTo(cx - 14 * u, cy - 10 * u);
                c.drawPath(p, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - 8 * u, cy + 20 * u, 5 * u, paint);
                c.drawCircle(cx + 16 * u, cy + 20 * u, 5 * u, paint);
                break;
            case 8: // raio
                p.moveTo(cx + 6 * u, cy - 26 * u);
                p.lineTo(cx - 16 * u, cy + 4 * u);
                p.lineTo(cx - 2 * u, cy + 4 * u);
                p.lineTo(cx - 8 * u, cy + 26 * u);
                p.lineTo(cx + 18 * u, cy - 6 * u);
                p.lineTo(cx + 3 * u, cy - 6 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 9: // estrela
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float rad = (i % 2 == 0 ? 24 : 10) * u;
                    float x = cx + (float) Math.cos(ang) * rad;
                    float y = cy + (float) Math.sin(ang) * rad;
                    if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                p.close();
                c.drawPath(p, paint);
                break;
            case 10: // tv
                RectF tv = new RectF(cx - 24 * u, cy - 12 * u,
                        cx + 24 * u, cy + 18 * u);
                c.drawRoundRect(tv, 5 * u, 5 * u, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(5 * u);
                paint.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx, cy - 12 * u, cx - 14 * u, cy - 24 * u, paint);
                c.drawLine(cx, cy - 12 * u, cx + 14 * u, cy - 24 * u, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(bgColor);
                p.moveTo(cx - 6 * u, cy - 4 * u);
                p.lineTo(cx + 10 * u, cy + 3 * u);
                p.lineTo(cx - 6 * u, cy + 10 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 12: // casa
                p.moveTo(cx, cy - 26 * u);
                p.lineTo(cx + 26 * u, cy - 2 * u);
                p.lineTo(cx + 18 * u, cy - 2 * u);
                p.lineTo(cx + 18 * u, cy + 24 * u);
                p.lineTo(cx - 18 * u, cy + 24 * u);
                p.lineTo(cx - 18 * u, cy - 2 * u);
                p.lineTo(cx - 26 * u, cy - 2 * u);
                p.close();
                c.drawPath(p, paint);
                paint.setColor(bgColor);
                c.drawRect(cx - 6 * u, cy + 4 * u, cx + 6 * u,
                        cy + 24 * u, paint);
                break;
            case 13: // carro
                c.drawRoundRect(new RectF(cx - 26 * u, cy - 2 * u,
                        cx + 26 * u, cy + 14 * u), 6 * u, 6 * u, paint);
                p.moveTo(cx - 16 * u, cy - 2 * u);
                p.lineTo(cx - 8 * u, cy - 16 * u);
                p.lineTo(cx + 10 * u, cy - 16 * u);
                p.lineTo(cx + 18 * u, cy - 2 * u);
                p.close();
                c.drawPath(p, paint);
                paint.setColor(bgColor);
                c.drawCircle(cx - 15 * u, cy + 14 * u, 6 * u, paint);
                c.drawCircle(cx + 15 * u, cy + 14 * u, 6 * u, paint);
                break;
            case 14: // comida (talheres)
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(6 * u);
                paint.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx - 12 * u, cy - 24 * u, cx - 12 * u,
                        cy - 6 * u, paint);
                c.drawLine(cx - 20 * u, cy - 24 * u, cx - 20 * u,
                        cy - 10 * u, paint);
                c.drawLine(cx - 4 * u, cy - 24 * u, cx - 4 * u,
                        cy - 10 * u, paint);
                c.drawLine(cx - 12 * u, cy - 6 * u, cx - 12 * u,
                        cy + 24 * u, paint);
                c.drawLine(cx + 14 * u, cy - 24 * u, cx + 14 * u,
                        cy + 24 * u, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawOval(new RectF(cx + 6 * u, cy - 26 * u,
                        cx + 22 * u, cy - 2 * u), paint);
                break;
            case 15: // saude (cruz)
                c.drawRoundRect(new RectF(cx - 8 * u, cy - 24 * u,
                        cx + 8 * u, cy + 24 * u), 4 * u, 4 * u, paint);
                c.drawRoundRect(new RectF(cx - 24 * u, cy - 8 * u,
                        cx + 24 * u, cy + 8 * u), 4 * u, 4 * u, paint);
                break;
            case 16: // viagem (aviao)
                p.moveTo(cx + 26 * u, cy - 4 * u);
                p.lineTo(cx - 4 * u, cy + 2 * u);
                p.lineTo(cx - 14 * u, cy + 20 * u);
                p.lineTo(cx - 20 * u, cy + 20 * u);
                p.lineTo(cx - 16 * u, cy + 2 * u);
                p.lineTo(cx - 26 * u, cy - 2 * u);
                p.lineTo(cx - 26 * u, cy - 10 * u);
                p.lineTo(cx - 14 * u, cy - 8 * u);
                p.lineTo(cx - 6 * u, cy - 22 * u);
                p.lineTo(cx + 2 * u, cy - 22 * u);
                p.lineTo(cx + 8 * u, cy - 8 * u);
                p.lineTo(cx + 26 * u, cy - 12 * u);
                p.close();
                c.drawPath(p, paint);
                break;
            case 17: // trabalho (maleta)
                c.drawRoundRect(new RectF(cx - 26 * u, cy - 8 * u,
                        cx + 26 * u, cy + 22 * u), 6 * u, 6 * u, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(6 * u);
                c.drawRoundRect(new RectF(cx - 10 * u, cy - 22 * u,
                        cx + 10 * u, cy - 6 * u), 5 * u, 5 * u, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(bgColor);
                c.drawRect(cx - 26 * u, cy + 2 * u, cx + 26 * u,
                        cy + 7 * u, paint);
                break;
            case 18: // pet (pata)
                c.drawOval(new RectF(cx - 14 * u, cy - 2 * u,
                        cx + 14 * u, cy + 22 * u), paint);
                c.drawCircle(cx - 20 * u, cy - 8 * u, 7 * u, paint);
                c.drawCircle(cx - 7 * u, cy - 16 * u, 7 * u, paint);
                c.drawCircle(cx + 7 * u, cy - 16 * u, 7 * u, paint);
                c.drawCircle(cx + 20 * u, cy - 8 * u, 7 * u, paint);
                break;
            case 19: // cafe (xicara)
                p.moveTo(cx - 22 * u, cy - 10 * u);
                p.lineTo(cx + 14 * u, cy - 10 * u);
                p.lineTo(cx + 10 * u, cy + 18 * u);
                p.lineTo(cx - 18 * u, cy + 18 * u);
                p.close();
                c.drawPath(p, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(6 * u);
                paint.setStrokeCap(Paint.Cap.ROUND);
                c.drawArc(new RectF(cx + 8 * u, cy - 8 * u,
                        cx + 28 * u, cy + 12 * u), -70, 150, false, paint);
                c.drawLine(cx - 12 * u, cy - 24 * u, cx - 12 * u,
                        cy - 16 * u, paint);
                c.drawLine(cx + 2 * u, cy - 24 * u, cx + 2 * u,
                        cy - 16 * u, paint);
                break;
            default: // esporte (haltere)
                c.drawRect(cx - 8 * u, cy - 4 * u, cx + 8 * u, cy + 4 * u, paint);
                c.drawRoundRect(new RectF(cx - 24 * u, cy - 14 * u,
                        cx - 14 * u, cy + 14 * u), 4 * u, 4 * u, paint);
                c.drawRoundRect(new RectF(cx + 14 * u, cy - 14 * u,
                        cx + 24 * u, cy + 14 * u), 4 * u, 4 * u, paint);
                break;
        }
    }
}
