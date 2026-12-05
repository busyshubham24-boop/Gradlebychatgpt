package com.skyforge.skylinerush;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.content.Intent;
import android.view.View;

public final class GameHudView extends View {
    private final GameRenderer renderer;
    private final GameSurfaceView surface;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private float downX, downY;
    private long downAt;

    public GameHudView(Context context, GameRenderer renderer, GameSurfaceView surface) {
        super(context);
        this.renderer = renderer;
        this.surface = surface;
        density = getResources().getDisplayMetrics().density;
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setClickable(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.scale(density, density);
        float w = getWidth() / density;
        float h = getHeight() / density;
        int state = renderer.getMode();

        if (state == GameRenderer.MENU) {
            drawMenu(canvas, w, h);
        } else if (state == GameRenderer.RUNNING) {
            drawGameHud(canvas, w, h);
        } else if (state == GameRenderer.PAUSED) {
            drawGameHud(canvas, w, h);
            drawPause(canvas, w, h);
        } else if (state == GameRenderer.GAME_OVER) {
            drawGameOver(canvas, w, h);
        }
        canvas.restore();

        if (state == GameRenderer.RUNNING || state == GameRenderer.PAUSED) {
            postInvalidateDelayed(35);
        }
    }

    private void drawMenu(Canvas c, float w, float h) {
        drawText(c, "A SKYBRIDGE RUNNER", 24, h * 0.14f, 10, 0xFF65E8F2, true);
        drawText(c, "SKYLINE", 24, h * 0.245f, 47, 0xFFF4FBFF, true);
        drawText(c, "RUSH", 24, h * 0.315f, 58, 0xFF41E1E9, true);
        drawText(c, "RUN THE ROOFTOPS. OWN THE SKY.", 26, h * 0.36f, 11, 0xFFB8D1E4, true);

        float cardTop = h * 0.69f;
        roundRect(c, 20, cardTop, w - 20, cardTop + 145, 18, 0xDD102B43, 0xFF28647A);
        drawText(c, "TOUCH TO START RUNNING", 0, cardTop + 38, 16, 0xFFFFFFFF, true, w);
        drawText(c, "SWIPE  ← →  TO CHANGE LANES", 0, cardTop + 66, 10, 0xFF9CD9E4, true, w);
        drawText(c, "SWIPE UP TO JUMP  •  DOWN TO SLIDE", 0, cardTop + 87, 10, 0xFF9CD9E4, true, w);
        roundRect(c, 48, cardTop + 101, w - 48, cardTop + 136, 11, 0xFF146D7D, 0xFF41E1E9);
        drawText(c, "PREVIEW 3D CHARACTER", 0, cardTop + 124, 12, 0xFFFFFFFF, true, w);

        drawText(c, "BEST DISTANCE SCORE", 24, h - 48, 9, 0xFF82AFC6, true);
        drawText(c, String.valueOf(renderer.getBestScore()), 24, h - 23, 20, 0xFFFFD36D, true);
        drawText(c, "v1.0  •  ORIGINAL 3D RUNNER", w - 24, h - 25, 8, 0xFF60849C, true, Paint.Align.RIGHT);
    }

    private void drawGameHud(Canvas c, float w, float h) {
        roundRect(c, 16, 17, 152, 76, 14, 0xC910263A, 0x6648C8D8);
        drawText(c, "SCORE", 28, 38, 9, 0xFF94BACA, true);
        drawText(c, String.valueOf(renderer.getScore()), 28, 62, 19, 0xFFFFFFFF, true);

        roundRect(c, 162, 17, 239, 76, 14, 0xC910263A, 0x6648C8D8);
        drawText(c, "✦", 174, 47, 18, 0xFFFFC85B, true);
        drawText(c, String.valueOf(renderer.getCrystals()), 199, 48, 16, 0xFFFFFFFF, true);

        roundRect(c, w - 67, 17, w - 16, 69, 14, 0xD8152D42, 0x9953D9E4);
        drawText(c, "Ⅱ", w - 41, 51, 19, 0xFFFFFFFF, true, Paint.Align.CENTER);

        roundRect(c, 16, h - 51, 155, h - 20, 10, 0x66203448, 0x00334455);
        drawText(c, "SPEED  " + (int) renderer.getSpeed(), 28, h - 30, 10, 0xFF9AD9E5, true);
        drawText(c, "SWIPE TO MOVE", w - 16, h - 30, 9, 0xFF8DB8C9, true, Paint.Align.RIGHT);
    }

    private void drawPause(Canvas c, float w, float h) {
        c.drawColor(0x99040D1B);
        float top = h * 0.37f;
        roundRect(c, 28, top, w - 28, top + 190, 22, 0xF0142D44, 0xFF4ADBE7);
        drawText(c, "RUN PAUSED", 0, top + 53, 25, 0xFFFFFFFF, true, w);
        drawText(c, "TAKE A BREATH.", 0, top + 84, 12, 0xFF9CC8D8, true, w);
        roundRect(c, 56, top + 112, w - 56, top + 164, 14, 0xFF1AA8B7, 0xFF63F1F1);
        drawText(c, "TAP TO RESUME", 0, top + 145, 14, 0xFF071B2B, true, w);
    }

    private void drawGameOver(Canvas c, float w, float h) {
        c.drawColor(0xAA040C18);
        float top = h * 0.30f;
        roundRect(c, 24, top, w - 24, top + 310, 22, 0xF0142A40, 0xFF4AC9D9);
        drawText(c, "RUN COMPLETE", 0, top + 49, 23, 0xFFFFFFFF, true, w);
        drawText(c, "YOUR SKYLINE SCORE", 0, top + 91, 10, 0xFF9FC6D6, true, w);
        drawText(c, String.valueOf(renderer.getScore()), 0, top + 145, 47, 0xFFFFD36D, true, w);
        drawText(c, "✦  " + renderer.getCrystals() + " CRYSTALS", 0, top + 181, 13, 0xFF66E7EE, true, w);
        drawText(c, "BEST  " + renderer.getBestScore(), 0, top + 215, 12, 0xFFD3E3EC, true, w);
        roundRect(c, 48, top + 244, w - 48, top + 291, 13, 0xFF1BB0BC, 0xFF5CF0EE);
        drawText(c, "TAP TO RUN AGAIN", 0, top + 273, 14, 0xFF071B2B, true, w);
    }

    private void roundRect(Canvas c, float left, float top, float right, float bottom,
                           float radius, int fill, int stroke) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        c.drawRoundRect(new RectF(left, top, right, bottom), radius, radius, paint);
        if ((stroke >>> 24) != 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.1f);
            paint.setColor(stroke);
            c.drawRoundRect(new RectF(left, top, right, bottom), radius, radius, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void drawText(Canvas c, String text, float x, float y, float size, int color, boolean bold) {
        drawText(c, text, x, y, size, color, bold, Paint.Align.LEFT);
    }

    private void drawText(Canvas c, String text, float x, float y, float size,
                          int color, boolean bold, Paint.Align align) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif-condensed", bold ? Typeface.BOLD : Typeface.NORMAL));
        paint.setTextSize(size);
        paint.setTextAlign(align);
        paint.setColor(color);
        paint.setShadowLayer(4f, 0f, 2f, 0x99000000);
        c.drawText(text, x, y, paint);
        paint.clearShadowLayer();
    }

    private void drawText(Canvas c, String text, float ignoredX, float y, float size,
                          int color, boolean bold, float width) {
        drawText(c, text, width * 0.5f, y, size, color, bold, Paint.Align.CENTER);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX() / density;
                downY = event.getY() / density;
                downAt = System.currentTimeMillis();
                return true;
            case MotionEvent.ACTION_UP:
                float x = event.getX() / density;
                float y = event.getY() / density;
                float dx = x - downX;
                float dy = y - downY;
                int state = renderer.getMode();

                if (state == GameRenderer.MENU && downY >= (getHeight() / density) * 0.69f + 98f
                        && downY <= (getHeight() / density) * 0.69f + 142f) {
                    getContext().startActivity(new Intent(getContext(), FilamentModelPreviewActivity.class));
                } else if (state == GameRenderer.MENU || state == GameRenderer.GAME_OVER) {
                    surface.queueEvent(renderer::startGame);
                } else if (state == GameRenderer.PAUSED) {
                    surface.queueEvent(renderer::togglePause);
                } else if (Math.abs(dx) < 30f && Math.abs(dy) < 30f
                        && downY < 88f && downX > (getWidth() / density) - 90f) {
                    surface.queueEvent(renderer::togglePause);
                } else if (Math.abs(dx) > Math.max(34f, Math.abs(dy))) {
                    surface.queueEvent(() -> renderer.moveLane(dx < 0f ? -1 : 1));
                } else if (dy < -28f) {
                    surface.queueEvent(renderer::jump);
                } else if (dy > 28f) {
                    surface.queueEvent(renderer::slide);
                } else {
                    surface.queueEvent(renderer::jump);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                return true;
            default:
                return true;
        }
    }
}
