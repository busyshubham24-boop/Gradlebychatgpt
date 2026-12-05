package com.skyforge.skylinerush;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public final class GameRenderer implements GLSurfaceView.Renderer {
    public interface Listener {
        void onGameOver(int score, int crystals);
    }

    public static final int MENU = 0;
    public static final int RUNNING = 1;
    public static final int PAUSED = 2;
    public static final int GAME_OVER = 3;

    private static final float LANE_GAP = 1.72f;
    private static final float JUMP_DURATION = 0.78f;
    private static final float SLIDE_DURATION = 0.68f;

    private static final float[] WHITE = {0.92f, 0.97f, 1f, 1f};
    private static final float[] CYAN = {0.08f, 0.88f, 0.98f, 1f};
    private static final float[] TEAL = {0.04f, 0.54f, 0.62f, 1f};
    private static final float[] DEEP_TEAL = {0.025f, 0.22f, 0.30f, 1f};
    private static final float[] CORAL = {1f, 0.30f, 0.25f, 1f};
    private static final float[] GOLD = {1f, 0.72f, 0.16f, 1f};
    private static final float[] DARK = {0.035f, 0.075f, 0.13f, 1f};
    private static final float[] CONCRETE = {0.12f, 0.19f, 0.29f, 1f};
    private static final float[] PURPLE = {0.40f, 0.28f, 0.82f, 1f};
    private static final float[] SKY_BLUE = {0.12f, 0.43f, 0.69f, 1f};

    private final Listener listener;
    private final int startingBest;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] viewProjection = new float[16];
    private float[] model = new float[16];
    private final ArrayDeque<float[]> matrixStack = new ArrayDeque<>();

    private int program;
    private int positionHandle;
    private int normalHandle;
    private int mvpHandle;
    private int modelHandle;
    private int colorHandle;
    private Mesh cube;
    private Mesh sphere;
    private Mesh shard;

    private volatile int mode = MENU;
    private volatile int score = 0;
    private volatile int crystals = 0;
    private volatile float distance = 0f;
    private volatile float speed = 12f;
    private volatile int lane = 1;
    private volatile int bestScore;

    private final ArrayList<Hazard> hazards = new ArrayList<>();
    private final ArrayList<Pickup> pickups = new ArrayList<>();
    private final Random random = new Random(90817L);

    private float playerX;
    private float jumpElapsed = -1f;
    private float slideRemaining;
    private float worldTime;
    private float cameraX;
    private float lastFrame;
    private float nextSpawn;
    private int rowNumber;
    private boolean collisionSent;

    public GameRenderer(Listener listener, int bestScore) {
        this.listener = listener;
        this.startingBest = bestScore;
        this.bestScore = bestScore;
    }

    public int getMode() { return mode; }
    public int getScore() { return score; }
    public int getCrystals() { return crystals; }
    public int getBestScore() { return bestScore; }
    public float getSpeed() { return speed; }
    public float getDistance() { return distance; }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.018f, 0.035f, 0.085f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal");
        mvpHandle = GLES20.glGetUniformLocation(program, "uMVP");
        modelHandle = GLES20.glGetUniformLocation(program, "uModel");
        colorHandle = GLES20.glGetUniformLocation(program, "uColor");
        cube = makeCube();
        sphere = makeSphere(14, 18);
        shard = makeOctahedron();
        Matrix.setIdentityM(model, 0);
        lastFrame = 0f;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float aspect = Math.max(0.55f, (float) width / Math.max(1, height));
        Matrix.perspectiveM(projection, 0, 57f, aspect, 0.1f, 180f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        float now = System.nanoTime() * 1.0e-9f;
        float dt = lastFrame == 0f ? 0.016f : Math.min(0.05f, Math.max(0f, now - lastFrame));
        lastFrame = now;
        worldTime += dt;
        if (mode == RUNNING) updateGame(dt);

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        float targetCamera = playerX * 0.20f;
        cameraX += (targetCamera - cameraX) * Math.min(1f, dt * 5f);
        Matrix.setLookAtM(view, 0,
                cameraX, 5.05f, 9.0f,
                cameraX * 0.24f, 1.05f, -7.8f,
                0f, 1f, 0f);
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);

        GLES20.glUseProgram(program);
        drawWorld();
        if (mode == MENU || mode == RUNNING || mode == PAUSED || mode == GAME_OVER) {
            drawRunner();
        }
    }

    public void startGame() {
        mode = RUNNING;
        score = 0;
        crystals = 0;
        distance = 0f;
        speed = 12f;
        lane = 1;
        playerX = 0f;
        jumpElapsed = -1f;
        slideRemaining = 0f;
        worldTime = 0f;
        rowNumber = 0;
        nextSpawn = 10f;
        collisionSent = false;
        hazards.clear();
        pickups.clear();
        random.setSeed(System.nanoTime());
        while (nextSpawn < 84f) {
            spawnRow(nextSpawn);
            nextSpawn += 13f;
        }
    }

    public void moveLane(int direction) {
        if (mode != RUNNING) return;
        lane = Math.max(0, Math.min(2, lane + (direction < 0 ? -1 : 1)));
    }

    public void jump() {
        if (mode == RUNNING && jumpElapsed < 0f && slideRemaining <= 0f) {
            jumpElapsed = 0f;
        }
    }

    public void slide() {
        if (mode == RUNNING && slideRemaining <= 0f && jumpElapsed < 0f) {
            slideRemaining = SLIDE_DURATION;
        }
    }

    public void togglePause() {
        if (mode == RUNNING) mode = PAUSED;
        else if (mode == PAUSED) mode = RUNNING;
    }

    private void updateGame(float dt) {
        distance += speed * dt;
        speed = Math.min(21.5f, 12f + distance * 0.0125f);
        score = (int) (distance * 10f) + crystals * 45;
        if (jumpElapsed >= 0f) {
            jumpElapsed += dt;
            if (jumpElapsed >= JUMP_DURATION) jumpElapsed = -1f;
        }
        if (slideRemaining > 0f) slideRemaining = Math.max(0f, slideRemaining - dt);

        float targetX = (lane - 1) * LANE_GAP;
        playerX += (targetX - playerX) * Math.min(1f, dt * 13f);

        while (nextSpawn < distance + 88f) {
            spawnRow(nextSpawn);
            nextSpawn += Math.max(10.5f, 13f - distance * 0.002f);
        }

        Iterator<Pickup> pickupIterator = pickups.iterator();
        while (pickupIterator.hasNext()) {
            Pickup pickup = pickupIterator.next();
            float delta = pickup.distance - distance;
            if (delta < -1.5f) {
                pickupIterator.remove();
            } else if (Math.abs(delta) < 0.78f && pickup.lane == lane && Math.abs(playerX - (pickup.lane - 1) * LANE_GAP) < 0.9f) {
                crystals++;
                score += 45;
                pickupIterator.remove();
            }
        }

        Iterator<Hazard> hazardIterator = hazards.iterator();
        while (hazardIterator.hasNext()) {
            Hazard hazard = hazardIterator.next();
            float delta = hazard.distance - distance;
            if (delta < -2.2f) {
                hazardIterator.remove();
                continue;
            }
            if (Math.abs(delta) < 0.68f && hazard.lane == lane
                    && Math.abs(playerX - (hazard.lane - 1) * LANE_GAP) < 0.93f) {
                boolean cleared = (hazard.type == 1 && jumpElapsed > 0.20f && jumpElapsed < 0.67f)
                        || (hazard.type == 2 && slideRemaining > 0.12f);
                if (!cleared) {
                    finishRun();
                    return;
                }
            }
        }
    }

    private void spawnRow(float atDistance) {
        rowNumber++;
        int blocked = random.nextInt(3);
        int type = rowNumber % 5 == 0 ? 2 : (rowNumber % 3 == 0 ? 1 : 0);
        hazards.add(new Hazard(atDistance, blocked, type));

        if (rowNumber % 4 == 0 && random.nextBoolean()) {
            int second = (blocked + (random.nextBoolean() ? 1 : 2)) % 3;
            int secondType = random.nextBoolean() ? 0 : 1;
            hazards.add(new Hazard(atDistance + 1.1f, second, secondType));
        }

        int safeLane = (blocked + 1 + random.nextInt(2)) % 3;
        float pickupStart = atDistance + 3.0f;
        for (int i = 0; i < 3; i++) {
            pickups.add(new Pickup(pickupStart + i * 1.6f, safeLane));
        }
    }

    private void finishRun() {
        if (mode != RUNNING || collisionSent) return;
        mode = GAME_OVER;
        score = (int) (distance * 10f) + crystals * 45;
        bestScore = Math.max(bestScore, score);
        collisionSent = true;
        if (listener != null) listener.onGameOver(score, crystals);
    }

    private void drawWorld() {
        // Endless elevated runway.
        drawBox(0f, -0.43f, -40f, 6.5f, 0.55f, 52f, 0f, CONCRETE);
        drawBox(0f, -0.12f, -40f, 5.95f, 0.10f, 52f, 0f, new float[]{0.075f, 0.13f, 0.22f, 1f});
        drawBox(-3.08f, 0.02f, -40f, 0.10f, 0.22f, 52f, 0f, CYAN);
        drawBox(3.08f, 0.02f, -40f, 0.10f, 0.22f, 52f, 0f, CYAN);

        float scroll = distance % 8f;
        for (int i = -1; i < 13; i++) {
            float z = 3.5f - (i * 8f - scroll);
            for (int divider = 0; divider < 2; divider++) {
                float x = divider == 0 ? -0.86f : 0.86f;
                drawBox(x, -0.045f, z, 0.045f, 0.022f, 2.25f, 0f,
                        new float[]{0.14f, 0.36f, 0.45f, 1f});
            }
            drawBox(0f, -0.035f, z - 3.1f, 0.12f, 0.018f, 0.60f, 0f,
                    new float[]{0.10f, 0.24f, 0.34f, 1f});
        }

        drawSkyline();
        drawSideStructures();
        drawWorldObjects();
    }

    private void drawSkyline() {
        // Distant towers give the floating route a readable sense of height and scale.
        for (int i = 0; i < 11; i++) {
            float z = -8f - i * 13.5f;
            float offset = (distance * 0.14f) % 13.5f;
            z += offset;
            float h1 = 5.5f + (i % 4) * 1.7f;
            float h2 = 7.0f + (i % 3) * 2.0f;
            drawBox(-10.0f - (i % 3) * 1.1f, h1 * 0.5f - 0.2f, z,
                    2.1f, h1, 2.6f, 0f, i % 2 == 0 ? SKY_BLUE : PURPLE);
            drawBox(10.5f + (i % 2) * 1.3f, h2 * 0.5f - 0.2f, z - 5.5f,
                    2.5f, h2, 2.8f, 0f, i % 2 == 0 ? PURPLE : SKY_BLUE);
        }
        // A warm horizon beacon.
        drawSphere(-1.5f, 12.0f, -92f, 2.5f, 2.5f, 2.5f, new float[]{0.98f, 0.56f, 0.24f, 1f});
    }

    private void drawSideStructures() {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 8; i++) {
                float z = 2f - (i * 12f - (distance % 12f));
                float x = side * (4.7f + (i % 2) * 0.85f);
                float height = 1.0f + (i % 3) * 0.35f;
                drawBox(x, height * 0.5f - 0.22f, z,
                        1.25f, height, 2.8f, 0f, i % 2 == 0 ? DEEP_TEAL : DARK);
                drawBox(x, height * 0.68f, z - 0.1f,
                        1.05f, 0.055f, 2.45f, 0f, i % 2 == 0 ? CYAN : CORAL);
                drawBox(x, -0.01f, z - 0.10f,
                        1.30f, 0.09f, 0.10f, 0f, GOLD);
            }
        }
    }

    private void drawWorldObjects() {
        for (Hazard hazard : hazards) {
            float dz = hazard.distance - distance;
            if (dz < -2f || dz > 78f) continue;
            float z = -dz;
            float x = (hazard.lane - 1) * LANE_GAP;
            drawHazard(x, z, hazard.type);
        }
        for (Pickup pickup : pickups) {
            float dz = pickup.distance - distance;
            if (dz < -1.5f || dz > 78f) continue;
            float z = -dz;
            float x = (pickup.lane - 1) * LANE_GAP;
            float bob = (float) Math.sin(worldTime * 5.0f + pickup.distance) * 0.10f;
            push();
            Matrix.translateM(model, 0, x, 0.95f + bob, z);
            Matrix.rotateM(model, 0, worldTime * 110f, 0f, 1f, 0f);
            Matrix.rotateM(model, 0, 12f, 0f, 0f, 1f);
            Matrix.scaleM(model, 0, 0.34f, 0.43f, 0.19f);
            drawMesh(shard, CYAN);
            pop();
            drawBox(x, 0.95f + bob, z, 0.09f, 0.09f, 0.09f, worldTime * 90f, WHITE);
        }
    }

    private void drawHazard(float x, float z, int type) {
        if (type == 0) {
            drawBox(x, 0.82f, z, 1.22f, 1.62f, 0.95f, 0f, DEEP_TEAL);
            drawBox(x, 1.28f, z - 0.49f, 0.88f, 0.10f, 0.035f, 0f, CORAL);
            drawBox(x, 0.42f, z - 0.49f, 0.88f, 0.08f, 0.035f, 0f, GOLD);
            drawBox(x, 1.68f, z, 0.95f, 0.10f, 0.72f, 0f, TEAL);
        } else if (type == 1) {
            drawBox(x - 0.55f, 0.39f, z, 0.13f, 0.78f, 0.35f, 0f, GOLD);
            drawBox(x + 0.55f, 0.39f, z, 0.13f, 0.78f, 0.35f, 0f, GOLD);
            drawBox(x, 0.68f, z, 1.30f, 0.30f, 0.42f, 0f, CORAL);
            drawBox(x, 0.68f, z - 0.23f, 1.14f, 0.08f, 0.035f, 0f, GOLD);
        } else {
            drawBox(x - 0.59f, 1.08f, z, 0.12f, 2.16f, 0.34f, 0f, TEAL);
            drawBox(x + 0.59f, 1.08f, z, 0.12f, 2.16f, 0.34f, 0f, TEAL);
            drawBox(x, 2.04f, z, 1.38f, 0.22f, 0.60f, 0f, PURPLE);
            drawBox(x, 1.91f, z - 0.32f, 1.16f, 0.055f, 0.035f, 0f, CORAL);
        }
    }

    private void drawRunner() {
        float jumpY = 0f;
        if (jumpElapsed >= 0f) {
            float t = Math.min(1f, jumpElapsed / JUMP_DURATION);
            jumpY = (float) Math.sin(t * Math.PI) * 1.42f;
        }
        boolean sliding = slideRemaining > 0f;
        float run = worldTime * (7.0f + speed * 0.25f);
        float swing = (float) Math.sin(run) * 34f;
        float bob = sliding ? 0f : Math.abs((float) Math.sin(run * 2f)) * 0.07f;

        push();
        Matrix.translateM(model, 0, playerX, 0.08f + jumpY + bob, 0.15f);
        if (sliding) {
            Matrix.rotateM(model, 0, -8f, 0f, 0f, 1f);
            drawBoxLocal(0f, 0.62f, 0f, 0.80f, 0.43f, 0.96f, 0f, TEAL);
            drawSphereLocal(0f, 0.82f, -0.49f, 0.34f, 0.33f, 0.34f, new float[]{0.78f, 0.58f, 0.43f, 1f});
            drawSphereLocal(0f, 0.98f, -0.48f, 0.37f, 0.16f, 0.37f, CORAL);
            drawBoxLocal(-0.34f, 0.34f, 0.44f, 0.28f, 0.18f, 0.66f, -12f, GOLD);
            drawBoxLocal(0.34f, 0.34f, 0.44f, 0.28f, 0.18f, 0.66f, 12f, GOLD);
            drawBoxLocal(-0.43f, 0.55f, -0.18f, 0.18f, 0.14f, 0.56f, -14f, CORAL);
            drawBoxLocal(0.43f, 0.55f, -0.18f, 0.18f, 0.14f, 0.56f, 14f, CORAL);
        } else {
            drawBoxLocal(0f, 1.18f, 0f, 0.73f, 0.78f, 0.43f, 0f, TEAL);
            drawBoxLocal(0f, 1.16f, 0.235f, 0.48f, 0.40f, 0.06f, 0f, DEEP_TEAL);
            drawBoxLocal(0f, 1.31f, 0.31f, 0.24f, 0.08f, 0.055f, 0f, CYAN);
            drawBoxLocal(0f, 1.16f, 0.42f, 0.44f, 0.54f, 0.20f, 0f, PURPLE);
            drawBoxLocal(0f, 1.31f, 0.535f, 0.29f, 0.09f, 0.035f, 0f, GOLD);
            drawSphereLocal(0f, 1.97f, 0f, 0.34f, 0.37f, 0.34f, new float[]{0.80f, 0.61f, 0.47f, 1f});
            drawSphereLocal(0f, 2.17f, 0.02f, 0.38f, 0.22f, 0.38f, CORAL);
            drawBoxLocal(0f, 2.18f, 0.355f, 0.35f, 0.11f, 0.09f, 0f, DARK);
            drawBoxLocal(-0.25f, 2.19f, 0.15f, 0.08f, 0.10f, 0.31f, -8f, GOLD);
            drawLimb(-0.43f, 1.47f, 0f, 0.58f, 0.23f, 0.25f, -swing, CORAL);
            drawLimb(0.43f, 1.47f, 0f, 0.58f, 0.23f, 0.25f, swing, CORAL);
            drawLimb(-0.20f, 0.83f, 0f, 0.66f, 0.29f, 0.30f, swing, new float[]{0.82f, 0.84f, 0.92f, 1f});
            drawLimb(0.20f, 0.83f, 0f, 0.66f, 0.29f, 0.30f, -swing, new float[]{0.82f, 0.84f, 0.92f, 1f});
            drawBoxLocal(-0.20f, 0.43f, -0.17f, 0.31f, 0.15f, 0.50f, 0f, CORAL);
            drawBoxLocal(0.20f, 0.43f, -0.17f, 0.31f, 0.15f, 0.50f, 0f, CORAL);
        }
        pop();
    }

    private void drawLimb(float x, float y, float z, float length, float width, float depth, float angle, float[] color) {
        push();
        Matrix.translateM(model, 0, x, y, z);
        Matrix.rotateM(model, 0, angle, 1f, 0f, 0f);
        Matrix.translateM(model, 0, 0f, -length * 0.48f, 0f);
        Matrix.scaleM(model, 0, width, length, depth);
        drawMesh(cube, color);
        pop();
    }

    private void drawBox(float x, float y, float z, float sx, float sy, float sz, float angle, float[] color) {
        push();
        Matrix.translateM(model, 0, x, y, z);
        if (angle != 0f) Matrix.rotateM(model, 0, angle, 0f, 1f, 0f);
        Matrix.scaleM(model, 0, sx, sy, sz);
        drawMesh(cube, color);
        pop();
    }

    private void drawSphere(float x, float y, float z, float sx, float sy, float sz, float[] color) {
        push();
        Matrix.translateM(model, 0, x, y, z);
        Matrix.scaleM(model, 0, sx, sy, sz);
        drawMesh(sphere, color);
        pop();
    }

    private void drawBoxLocal(float x, float y, float z, float sx, float sy, float sz, float angle, float[] color) {
        push();
        Matrix.translateM(model, 0, x, y, z);
        if (angle != 0f) Matrix.rotateM(model, 0, angle, 0f, 0f, 1f);
        Matrix.scaleM(model, 0, sx, sy, sz);
        drawMesh(cube, color);
        pop();
    }

    private void drawSphereLocal(float x, float y, float z, float sx, float sy, float sz, float[] color) {
        push();
        Matrix.translateM(model, 0, x, y, z);
        Matrix.scaleM(model, 0, sx, sy, sz);
        drawMesh(sphere, color);
        pop();
    }

    private void drawMesh(Mesh mesh, float[] color) {
        float[] mvp = new float[16];
        Matrix.multiplyMM(mvp, 0, viewProjection, 0, model, 0);
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0);
        GLES20.glUniform4fv(colorHandle, 1, color, 0);
        mesh.positions.position(0);
        mesh.normals.position(0);
        GLES20.glEnableVertexAttribArray(positionHandle);
        GLES20.glEnableVertexAttribArray(normalHandle);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, mesh.positions);
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, 0, mesh.normals);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.count);
    }

    private void push() {
        matrixStack.push(model.clone());
    }

    private void pop() {
        model = matrixStack.pop();
    }

    private static Mesh makeCube() {
        float[] p = {
                // front
                -1,-1,1, 1,-1,1, 1,1,1,  -1,-1,1, 1,1,1, -1,1,1,
                // back
                1,-1,-1, -1,-1,-1, -1,1,-1,  1,-1,-1, -1,1,-1, 1,1,-1,
                // left
                -1,-1,-1, -1,-1,1, -1,1,1,  -1,-1,-1, -1,1,1, -1,1,-1,
                // right
                1,-1,1, 1,-1,-1, 1,1,-1,  1,-1,1, 1,1,-1, 1,1,1,
                // top
                -1,1,1, 1,1,1, 1,1,-1,  -1,1,1, 1,1,-1, -1,1,-1,
                // bottom
                -1,-1,-1, 1,-1,-1, 1,-1,1,  -1,-1,-1, 1,-1,1, -1,-1,1
        };
        float[] n = new float[108];
        float[][] normals = {{0,0,1},{0,0,-1},{-1,0,0},{1,0,0},{0,1,0},{0,-1,0}};
        for (int face = 0; face < 6; face++) {
            for (int v = 0; v < 6; v++) {
                int at = (face * 6 + v) * 3;
                n[at] = normals[face][0];
                n[at + 1] = normals[face][1];
                n[at + 2] = normals[face][2];
            }
        }
        return mesh(p, n);
    }

    private static Mesh makeSphere(int stacks, int slices) {
        ArrayList<Float> positions = new ArrayList<>();
        ArrayList<Float> normals = new ArrayList<>();
        for (int i = 0; i < stacks; i++) {
            float lat0 = (float) (-Math.PI / 2 + Math.PI * i / stacks);
            float lat1 = (float) (-Math.PI / 2 + Math.PI * (i + 1) / stacks);
            for (int j = 0; j < slices; j++) {
                float lon0 = (float) (2 * Math.PI * j / slices);
                float lon1 = (float) (2 * Math.PI * (j + 1) / slices);
                float[] a = point(lat0, lon0), b = point(lat1, lon0);
                float[] c = point(lat1, lon1), d = point(lat0, lon1);
                addVertex(positions, normals, a);
                addVertex(positions, normals, b);
                addVertex(positions, normals, c);
                addVertex(positions, normals, a);
                addVertex(positions, normals, c);
                addVertex(positions, normals, d);
            }
        }
        return mesh(toArray(positions), toArray(normals));
    }

    private static float[] point(float latitude, float longitude) {
        float x = (float) (Math.cos(latitude) * Math.cos(longitude));
        float y = (float) Math.sin(latitude);
        float z = (float) (Math.cos(latitude) * Math.sin(longitude));
        return new float[]{x, y, z};
    }

    private static Mesh makeOctahedron() {
        float[] v = {
                0,1,0, 1,0,0, 0,0,1,
                0,1,0, 0,0,1, -1,0,0,
                0,1,0, -1,0,0, 0,0,-1,
                0,1,0, 0,0,-1, 1,0,0,
                0,-1,0, 0,0,1, 1,0,0,
                0,-1,0, -1,0,0, 0,0,1,
                0,-1,0, 0,0,-1, -1,0,0,
                0,-1,0, 1,0,0, 0,0,-1
        };
        float[] n = new float[v.length];
        for (int i = 0; i < v.length; i += 3) {
            float x = v[i], y = v[i + 1], z = v[i + 2];
            float length = (float) Math.sqrt(x*x + y*y + z*z);
            n[i] = x / length; n[i+1] = y / length; n[i+2] = z / length;
        }
        return mesh(v, n);
    }

    private static void addVertex(ArrayList<Float> p, ArrayList<Float> n, float[] v) {
        for (float value : v) { p.add(value); n.add(value); }
    }

    private static float[] toArray(ArrayList<Float> values) {
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) result[i] = values.get(i);
        return result;
    }

    private static Mesh mesh(float[] positions, float[] normals) {
        FloatBuffer p = ByteBuffer.allocateDirect(positions.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        p.put(positions).position(0);
        FloatBuffer n = ByteBuffer.allocateDirect(normals.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        n.put(normals).position(0);
        return new Mesh(p, n, positions.length / 3);
    }

    private static int createProgram(String vertex, String fragment) {
        int vs = loadShader(GLES20.GL_VERTEX_SHADER, vertex);
        int fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fragment);
        int result = GLES20.glCreateProgram();
        GLES20.glAttachShader(result, vs);
        GLES20.glAttachShader(result, fs);
        GLES20.glBindAttribLocation(result, 0, "aPosition");
        GLES20.glBindAttribLocation(result, 1, "aNormal");
        GLES20.glLinkProgram(result);
        int[] status = new int[1];
        GLES20.glGetProgramiv(result, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            String error = GLES20.glGetProgramInfoLog(result);
            GLES20.glDeleteProgram(result);
            throw new RuntimeException("OpenGL program link failed: " + error);
        }
        GLES20.glDeleteShader(vs);
        GLES20.glDeleteShader(fs);
        return result;
    }

    private static int loadShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String error = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new RuntimeException("OpenGL shader compile failed: " + error);
        }
        return shader;
    }

    private static final class Mesh {
        final FloatBuffer positions, normals;
        final int count;
        Mesh(FloatBuffer positions, FloatBuffer normals, int count) {
            this.positions = positions; this.normals = normals; this.count = count;
        }
    }

    private static final class Hazard {
        final float distance;
        final int lane;
        final int type; // 0 = solid block, 1 = jump barrier, 2 = slide beam
        Hazard(float distance, int lane, int type) {
            this.distance = distance; this.lane = lane; this.type = type;
        }
    }

    private static final class Pickup {
        final float distance;
        final int lane;
        Pickup(float distance, int lane) { this.distance = distance; this.lane = lane; }
    }

    private static final String VERTEX_SHADER =
            "uniform mat4 uMVP;\n" +
            "uniform mat4 uModel;\n" +
            "attribute vec3 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vNormal;\n" +
            "void main(){\n" +
            "  gl_Position = uMVP * vec4(aPosition, 1.0);\n" +
            "  vNormal = normalize(mat3(uModel) * aNormal);\n" +
            "}";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "uniform vec4 uColor;\n" +
            "varying vec3 vNormal;\n" +
            "void main(){\n" +
            "  vec3 lightDir = normalize(vec3(-0.42, 0.82, 0.38));\n" +
            "  float diffuse = max(dot(normalize(vNormal), lightDir), 0.0);\n" +
            "  float lighting = 0.42 + diffuse * 0.70;\n" +
            "  gl_FragColor = vec4(uColor.rgb * lighting, uColor.a);\n" +
            "}";
}
