package com.skyforge.skylinerush;

import android.app.Activity;
import android.os.Bundle;
import android.view.Choreographer;
import android.view.SurfaceView;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.WindowManager;

import com.google.android.filament.Engine;
import com.google.android.filament.android.UiHelper;
import com.google.android.filament.utils.ModelViewer;
import com.google.android.filament.utils.Manipulator;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;

public final class FilamentModelPreviewActivity extends Activity
        implements Choreographer.FrameCallback {

    private ModelViewer modelViewer;
    private boolean frameScheduled;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(7, 19, 38));
        SurfaceView surfaceView = new SurfaceView(this);
        root.addView(surfaceView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(15f);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setGravity(Gravity.CENTER);
        status.setPadding(28, 28, 28, 28);
        status.setBackgroundColor(0xB8071326);
        root.addView(status, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        setContentView(root);

        try {
            modelViewer = new ModelViewer(
                    surfaceView,
                    Engine.create(),
                    new UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK),
                    new Manipulator.Builder()
                            .targetPosition(0f, 0f, -4f)
                            .viewport(1, 1)
                            .build(Manipulator.Mode.ORBIT));
            surfaceView.setOnTouchListener(modelViewer);
            byte[] model = readAsset("models/runner.glb");
            if (model == null) {
                status.setText("TRIPO MODEL NOT INSTALLED YET\n\nGenerate runner.glb with the Tripo Assets workflow, then rebuild the APK.");
            } else {
                modelViewer.loadModelGlb(ByteBuffer.wrap(model));
                modelViewer.resetToDefaultState();
                status.setVisibility(TextView.GONE);
            }
        } catch (Exception exception) {
            status.setText("3D preview could not load.\n" + exception.getMessage());
        }
    }

    private byte[] readAsset(String path) {
        try (InputStream input = getAssets().open(path);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            return output.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        scheduleFrame();
    }

    @Override
    protected void onPause() {
        frameScheduled = false;
        Choreographer.getInstance().removeFrameCallback(this);
        super.onPause();
    }

    private void scheduleFrame() {
        if (!frameScheduled && modelViewer != null) {
            frameScheduled = true;
            Choreographer.getInstance().postFrameCallback(this);
        }
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        frameScheduled = false;
        if (modelViewer != null) {
            modelViewer.render(frameTimeNanos);
            scheduleFrame();
        }
    }
}
