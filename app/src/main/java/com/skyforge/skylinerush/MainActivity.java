package com.skyforge.skylinerush;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

public final class MainActivity extends Activity implements GameRenderer.Listener {
    private static final String PREFS = "skyline_rush";
    private static final String BEST_SCORE = "best_score";

    private GameRenderer renderer;
    private GameSurfaceView gameSurface;
    private GameHudView hud;
    private int bestScore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);

        bestScore = getSharedPreferences(PREFS, MODE_PRIVATE).getInt(BEST_SCORE, 0);
        renderer = new GameRenderer(this, bestScore);
        gameSurface = new GameSurfaceView(this, renderer);
        hud = new GameHudView(this, renderer, gameSurface);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF071326);
        root.addView(gameSurface, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(hud, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    @Override
    public void onGameOver(int score, int crystals) {
        runOnUiThread(() -> {
            if (score > bestScore) {
                bestScore = score;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putInt(BEST_SCORE, bestScore).apply();
            }
            if (hud != null) hud.invalidate();
        });
    }

    @Override
    protected void onPause() {
        if (gameSurface != null) gameSurface.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gameSurface != null) gameSurface.onResume();
        if (hud != null) hud.invalidate();
    }
}
