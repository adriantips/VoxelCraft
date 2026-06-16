package com.minecraft.gui;

import com.minecraft.render.FontTexture;
import com.minecraft.render.HudRenderer;
import com.minecraft.texture.generated.PlayerSkin;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Pixel-art skin editor reached from the title screen. The left panel shows a
 * live, rotating 3D preview of the player model (rendered by the master renderer
 * into a sub-viewport); the right panel is a 64x64 paint canvas with pencil,
 * eraser, flood-fill and eyedropper tools, an X-mirror toggle, an HSV color
 * picker with recent swatches, and 32-deep undo/redo.
 *
 * <p>The editor mutates the shared skin array in place (so the same {@code int[]}
 * the game uses updates live) and bumps {@link #version()} on every change so the
 * renderer re-uploads the GL texture. File and network side effects (save,
 * import, export) are surfaced to the controller as action strings.</p>
 */
public final class SkinEditorScreen {

    /** Actions the controller (Game) must handle. */
    public static final String BACK = "skin.back";
    public static final String SAVE = "skin.save";
    public static final String IMPORT = "skin.import";
    public static final String EXPORT = "skin.export";

    private static final int SIZE = PlayerSkin.SIZE; // 64
    private static final int UNDO_CAP = 32;
    private static final float AUTO_SPIN = (float) Math.toRadians(0.5); // per tick

    private enum Tool { PENCIL, ERASER, FILL, EYEDROPPER }

    private enum Drag { NONE, PAINT, ORBIT, SV, HUE, SLIDER_R, SLIDER_G, SLIDER_B, SLIDER_A }

    /** Labeled rectangle for a body-part region (used for outlines and mirror). */
    private record Region(String label, int x, int y, int w, int h) {
    }

    /** A texture face rectangle, for the mirror-within-face stroke. */
    private record FaceRect(int x, int y, int w, int h) {
    }

    private int[] pixels = PlayerSkin.defaultPixels();
    private boolean slim;
    private String username = "player";
    private int version;

    private Tool tool = Tool.PENCIL;
    private Tool revertTool = Tool.PENCIL;
    private boolean mirrorX;

    // Color state stored as HSV + alpha; the painted ARGB is derived from it.
    private float hue;
    private float sat = 0.7f;
    private float val = 0.8f;
    private int alpha = 255;
    private final int[] recent = new int[16];
    private int recentCount;
    private boolean pickerOpen;

    private final Deque<int[]> undo = new ArrayDeque<>();
    private final Deque<int[]> redo = new ArrayDeque<>();
    private int[] strokeSnapshot;

    // 3D preview orbit/zoom state.
    private float autoYaw;
    private float dragYaw;
    private float dragPitch;
    private float zoom = 4f;

    private Drag drag = Drag.NONE;
    private double lastMx;
    private double lastMy;

    private int savedTimer;       // ticks left to show the "Saved!" toast
    private String message = "";  // transient error / info line
    private int messageTimer;
    private boolean confirmReset;

    private final FaceRect[] faceRects;
    private static final Region[] REGIONS = {
            new Region("Head", 0, 0, 32, 16),
            new Region("Hat", 32, 0, 32, 16),
            new Region("Body", 16, 16, 24, 16),
            new Region("R.Arm", 40, 16, 16, 16),
            new Region("R.Leg", 0, 16, 16, 16),
            new Region("L.Arm", 32, 48, 16, 16),
            new Region("L.Leg", 16, 48, 16, 16),
    };

    public SkinEditorScreen() {
        faceRects = buildFaceRects();
    }

    // ---- lifecycle ------------------------------------------------------

    /** Binds the editor to the shared skin array for editing. */
    public void open(int[] sharedPixels, boolean slimModel, String name, int baseVersion) {
        this.pixels = sharedPixels;
        this.slim = slimModel;
        this.username = name == null ? "player" : name;
        this.version = baseVersion;
        undo.clear();
        redo.clear();
        drag = Drag.NONE;
        pickerOpen = false;
        confirmReset = false;
        savedTimer = 0;
        messageTimer = 0;
        dragYaw = 0;
        dragPitch = 0;
        autoYaw = 0;
        zoom = 4f;
        tool = Tool.PENCIL;
    }

    public int[] pixels() {
        return pixels;
    }

    public boolean slim() {
        return slim;
    }

    public int version() {
        return version;
    }

    public String username() {
        return username;
    }

    public float previewYaw() {
        return autoYaw + dragYaw;
    }

    public float previewPitch() {
        return dragPitch;
    }

    public float zoom() {
        return zoom;
    }

    /** Per-frame: spins the model and counts down the toast timers. */
    public void tick() {
        autoYaw += AUTO_SPIN;
        if (savedTimer > 0) {
            savedTimer--;
        }
        if (messageTimer > 0 && --messageTimer == 0) {
            message = "";
        }
    }

    /** Sub-viewport {x,y,w,h} (top-left coords) the 3D preview renders into. */
    public int[] previewViewport(int width, int height) {
        Layout l = layout(width, height);
        return new int[]{6, 24, l.previewW - 12, l.mainH - 44};
    }

    /** Replaces the skin with imported pixels (undoable) and refreshes preview. */
    public void replacePixels(int[] newPixels) {
        if (newPixels == null || newPixels.length != pixels.length) {
            return;
        }
        pushUndo();
        System.arraycopy(newPixels, 0, pixels, 0, pixels.length);
        version++;
    }

    public void flashSaved() {
        savedTimer = 40; // ~2 s at 20 fps menu ticks
    }

    public void showError(String text) {
        message = text;
        messageTimer = 120;
    }

    public void showInfo(String text) {
        message = text;
        messageTimer = 60;
    }

    // ---- layout ---------------------------------------------------------

    private static final class Layout {
        int width;
        int height;
        int mainH;
        int bottomBarY;
        int previewW;
        float canvasX;
        float canvasY;
        float canvasSize;
        final float[][] tools = new float[5][]; // pencil, eraser, fill, eye, mirror
        float[] swatch;
        final float[][] recents = new float[16][];
        final float[][] bottom = new float[6][];
        // Color picker popup.
        float[] sv;
        float[] hueBar;
        final float[][] sliders = new float[4][];
    }

    private Layout layout(int width, int height) {
        Layout l = new Layout();
        l.width = width;
        l.height = height;
        int bottomH = 40;
        l.bottomBarY = height - bottomH;
        l.mainH = l.bottomBarY;
        l.previewW = (int) (width * 0.40f);

        int rightX = l.previewW;
        int toolX = rightX + 10;
        int toolW = 40;
        int toolH = 30;
        for (int i = 0; i < 5; i++) {
            l.tools[i] = new float[]{toolX, 16 + i * (toolH + 6), toolW, toolH};
        }

        int canvasX = toolX + toolW + 14;
        int canvasMaxW = width - canvasX - 16;
        int canvasMaxH = l.mainH - 96;
        float canvasSize = Math.min(512, Math.min(canvasMaxW, canvasMaxH));
        canvasSize = Math.max(64, canvasSize);
        l.canvasX = canvasX;
        l.canvasY = 16;
        l.canvasSize = canvasSize;

        // Swatch + recent colors below the canvas.
        float belowY = l.canvasY + canvasSize + 10;
        l.swatch = new float[]{canvasX, belowY, 30, 30};
        for (int i = 0; i < 16; i++) {
            l.recents[i] = new float[]{canvasX + 40 + i * 18, belowY + 2, 16, 16};
        }

        // Color picker popup, centred over the canvas when open.
        float pickW = 140 + 30 + 4;
        float pickH = 140 + 4 * 22 + 8;
        float pickX = canvasX + (canvasSize - pickW) / 2f;
        float pickY = l.canvasY + (canvasSize - pickH) / 2f;
        l.sv = new float[]{pickX + 8, pickY + 8, 140, 140};
        l.hueBar = new float[]{pickX + 8 + 140 + 6, pickY + 8, 22, 140};
        for (int i = 0; i < 4; i++) {
            l.sliders[i] = new float[]{pickX + 8, pickY + 8 + 140 + 6 + i * 22, 160, 16};
        }

        // Bottom bar buttons.
        int gap = 8;
        float bw = (width - gap * 7f) / 6f;
        for (int i = 0; i < 6; i++) {
            l.bottom[i] = new float[]{gap + i * (bw + gap), l.bottomBarY + 6, bw, 28};
        }
        return l;
    }

    // ---- render ---------------------------------------------------------

    public void render(HudRenderer hud, int width, int height, double mx, double my, int skinTex) {
        Layout l = layout(width, height);
        int s = Math.max(1, HudRenderer.guiScale(width, height) - 1);

        // Preview panel frame + caption (the 3D model is drawn underneath).
        drawBorder(hud, 4, 22, l.previewW - 8, l.mainH - 40, 0.45f);
        hud.text("Skin Preview", 10, 6, s, 0.9f, 0.9f, 0.9f, 1f);
        hud.text("drag = rotate  scroll = zoom", 10, l.mainH - 16, 1, 0.7f, 0.7f, 0.7f, 1f);

        drawCanvas(hud, l, skinTex, s);
        drawTools(hud, l, mx, my, s);
        drawColors(hud, l, mx, my, s);
        drawBottomBar(hud, l, mx, my, s);

        if (savedTimer > 0) {
            float a = Math.min(1f, savedTimer / 20f);
            hud.text("Saved!", l.canvasX, l.bottomBarY - 22, s + 1, 0.4f, 1f, 0.4f, a);
        }
        if (messageTimer > 0 && !message.isEmpty()) {
            hud.text(message, l.canvasX, l.bottomBarY - 22 - (s + 1) * 9, s, 1f, 0.5f, 0.4f, 1f);
        }
        if (confirmReset) {
            drawConfirm(hud, width, height, s);
        }
    }

    private void drawCanvas(HudRenderer hud, Layout l, int skinTex, int s) {
        float cx = l.canvasX;
        float cy = l.canvasY;
        float size = l.canvasSize;
        float cell = size / SIZE;

        // Checkerboard so transparent pixels read clearly.
        for (int gy = 0; gy < SIZE; gy++) {
            for (int gx = 0; gx < SIZE; gx++) {
                boolean dark = ((gx >> 1) + (gy >> 1)) % 2 == 0;
                float c = dark ? 0.40f : 0.52f;
                hud.colorQuad(cx + gx * cell, cy + gy * cell, cell + 1, cell + 1, c, c, c, 1f);
            }
        }
        // Live skin texture (NEAREST, so it scales crisply).
        hud.texQuadExternal(skinTex, cx, cy, size, size);

        // Region outlines + labels.
        for (Region r : REGIONS) {
            float rx = cx + r.x() * cell;
            float ry = cy + r.y() * cell;
            drawBorder(hud, rx, ry, r.w() * cell, r.h() * cell, 0.0f, 0.85f, 1f, 0.35f);
            hud.text(r.label(), rx + 1, ry + 1, 1, 0.85f, 0.95f, 1f, 0.7f);
        }
        // Faint per-pixel grid.
        for (int i = 0; i <= SIZE; i++) {
            hud.colorQuad(cx + i * cell, cy, 1, size, 1f, 1f, 1f, 0.20f);
            hud.colorQuad(cx, cy + i * cell, size, 1, 1f, 1f, 1f, 0.20f);
        }
        drawBorder(hud, cx, cy, size, size, 0.9f);
    }

    private void drawTools(HudRenderer hud, Layout l, double mx, double my, int s) {
        String[] labels = {"Pen", "Ers", "Fill", "Eye", "Mir"};
        Tool[] map = {Tool.PENCIL, Tool.ERASER, Tool.FILL, Tool.EYEDROPPER, null};
        for (int i = 0; i < 5; i++) {
            float[] r = l.tools[i];
            boolean active = (i < 4 && tool == map[i]) || (i == 4 && mirrorX);
            button(hud, r, labels[i], inRect(mx, my, r), active, s);
        }
    }

    private void drawColors(HudRenderer hud, Layout l, double mx, double my, int s) {
        int color = selectedColor();
        // Current-color swatch (alpha shown over a checker).
        float[] sw = l.swatch;
        hud.colorQuad(sw[0], sw[1], sw[2], sw[3], 0.4f, 0.4f, 0.4f, 1f);
        fillArgb(hud, sw[0], sw[1], sw[2], sw[3], color);
        drawBorder(hud, sw[0], sw[1], sw[2], sw[3], inRect(mx, my, sw) ? 1f : 0.7f);

        // Recent swatches.
        for (int i = 0; i < recentCount; i++) {
            float[] r = l.recents[i];
            hud.colorQuad(r[0], r[1], r[2], r[3], 0.4f, 0.4f, 0.4f, 1f);
            fillArgb(hud, r[0], r[1], r[2], r[3], recent[i]);
            drawBorder(hud, r[0], r[1], r[2], r[3], inRect(mx, my, r) ? 1f : 0.5f);
        }

        if (pickerOpen) {
            drawPicker(hud, l, s);
        }
    }

    private void drawPicker(HudRenderer hud, Layout l, int s) {
        // Backing panel.
        float[] sv = l.sv;
        float[] hb = l.hueBar;
        float panelX = sv[0] - 8;
        float panelY = sv[1] - 8;
        float panelW = (hb[0] + hb[2]) - panelX + 8;
        float panelH = (l.sliders[3][1] + l.sliders[3][3]) - panelY + 8;
        hud.colorQuad(panelX, panelY, panelW, panelH, 0.12f, 0.12f, 0.15f, 0.97f);
        drawBorder(hud, panelX, panelY, panelW, panelH, 0.8f);

        // Saturation/Value square for the current hue.
        int n = 20;
        float cw = sv[2] / n;
        float ch = sv[3] / n;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float sat0 = i / (float) (n - 1);
                float val0 = 1f - j / (float) (n - 1);
                int rgb = hsvToRgb(hue, sat0, val0);
                hud.colorQuad(sv[0] + i * cw, sv[1] + j * ch, cw + 1, ch + 1,
                        ((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f,
                        (rgb & 0xFF) / 255f, 1f);
            }
        }
        // SV cursor.
        float curX = sv[0] + sat * sv[2];
        float curY = sv[1] + (1f - val) * sv[3];
        hud.colorQuad(curX - 2, curY - 2, 4, 4, 1f, 1f, 1f, 1f);
        drawBorder(hud, sv[0], sv[1], sv[2], sv[3], 0.8f);

        // Hue strip.
        int m = 24;
        float hh = hb[3] / m;
        for (int j = 0; j < m; j++) {
            int rgb = hsvToRgb(j / (float) (m - 1), 1f, 1f);
            hud.colorQuad(hb[0], hb[1] + j * hh, hb[2], hh + 1,
                    ((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f,
                    (rgb & 0xFF) / 255f, 1f);
        }
        hud.colorQuad(hb[0] - 1, hb[1] + hue * hb[3] - 1, hb[2] + 2, 2, 1f, 1f, 1f, 1f);
        drawBorder(hud, hb[0], hb[1], hb[2], hb[3], 0.8f);

        // R/G/B/A sliders.
        int color = selectedColor();
        int[] channel = {(color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF, alpha};
        String[] names = {"R", "G", "B", "A"};
        for (int i = 0; i < 4; i++) {
            float[] r = l.sliders[i];
            hud.colorQuad(r[0], r[1], r[2], r[3], 0.2f, 0.2f, 0.24f, 1f);
            float frac = channel[i] / 255f;
            hud.colorQuad(r[0], r[1], r[2] * frac, r[3], 0.55f, 0.55f, 0.62f, 1f);
            hud.colorQuad(r[0] + r[2] * frac - 1, r[1] - 1, 2, r[3] + 2, 1f, 1f, 1f, 1f);
            hud.text(names[i] + " " + channel[i], r[0] + r[2] + 6, r[1] + 4, 1, 1f, 1f, 1f, 1f);
        }
    }

    private void drawBottomBar(HudRenderer hud, Layout l, double mx, double my, int s) {
        hud.colorQuad(0, l.bottomBarY, l.width, l.height - l.bottomBarY, 0.08f, 0.08f, 0.10f, 0.97f);
        String[] labels = {"Back", "Reset", "Slim: " + (slim ? "On" : "Off"),
                "Import", "Save", "Export"};
        for (int i = 0; i < 6; i++) {
            float[] r = l.bottom[i];
            button(hud, r, labels[i], inRect(mx, my, r), i == 2 && slim, s);
        }
    }

    private void drawConfirm(HudRenderer hud, int width, int height, int s) {
        hud.colorQuad(0, 0, width, height, 0f, 0f, 0f, 0.6f);
        String q = "Reset skin to default? (Y / N)";
        float tw = FontTexture.textWidth(q) * (s + 1);
        hud.text(q, (width - tw) / 2f, height / 2f, s + 1, 1f, 1f, 1f, 1f);
    }

    private void button(HudRenderer hud, float[] r, String label, boolean hover, boolean active, int s) {
        float b = active ? 0.40f : (hover ? 0.30f : 0.18f);
        hud.colorQuad(r[0], r[1], r[2], r[3], b, b, b + 0.05f, 0.96f);
        drawBorder(hud, r[0], r[1], r[2], r[3], 0.6f);
        float tw = FontTexture.textWidth(label) * s;
        float tx = r[0] + Math.max(2, (r[2] - tw) / 2f);
        float ty = r[1] + (r[3] - FontTexture.GLYPH_HEIGHT * s) / 2f;
        hud.text(label, tx, ty, s, 1f, 1f, 1f, 1f);
    }

    private void drawBorder(HudRenderer hud, float x, float y, float w, float h, float bright) {
        drawBorder(hud, x, y, w, h, bright, bright, bright, 0.9f);
    }

    private void drawBorder(HudRenderer hud, float x, float y, float w, float h,
                            float r, float g, float b, float a) {
        hud.colorQuad(x, y, w, 1, r, g, b, a);
        hud.colorQuad(x, y + h - 1, w, 1, r, g, b, a);
        hud.colorQuad(x, y, 1, h, r, g, b, a);
        hud.colorQuad(x + w - 1, y, 1, h, r, g, b, a);
    }

    /** Paints an ARGB color (honoring alpha) into a screen rect. */
    private void fillArgb(HudRenderer hud, float x, float y, float w, float h, int argb) {
        float a = ((argb >> 24) & 0xFF) / 255f;
        if (a <= 0f) {
            return;
        }
        hud.colorQuad(x, y, w, h, ((argb >> 16) & 0xFF) / 255f,
                ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, a);
    }

    // ---- input ----------------------------------------------------------

    /**
     * Handles a mouse press. Returns a controller action ({@link #BACK} etc.) or
     * null when the editor consumed it. {@code ctrl} unused here but reserved.
     */
    public String onMousePress(int button, double mx, double my, int width, int height) {
        lastMx = mx;
        lastMy = my;
        if (confirmReset) {
            return null; // handled by Y/N keys
        }
        Layout l = layout(width, height);

        // Color picker has priority while open.
        if (pickerOpen && handlePickerPress(l, button, mx, my)) {
            return null;
        }

        // Bottom bar.
        for (int i = 0; i < 6; i++) {
            if (inRect(mx, my, l.bottom[i])) {
                return bottomAction(i);
            }
        }
        // Tool strip.
        for (int i = 0; i < 5; i++) {
            if (inRect(mx, my, l.tools[i])) {
                selectTool(i);
                return null;
            }
        }
        // Swatch toggles the picker.
        if (inRect(mx, my, l.swatch)) {
            pickerOpen = !pickerOpen;
            return null;
        }
        // Recent swatches.
        for (int i = 0; i < recentCount; i++) {
            if (inRect(mx, my, l.recents[i])) {
                setColorFromArgb(recent[i]);
                return null;
            }
        }
        // Canvas paint / sample.
        int[] px = canvasPixel(l, mx, my);
        if (px != null) {
            beginCanvasStroke(button, px[0], px[1]);
            return null;
        }
        // Otherwise treat a drag in the preview panel as an orbit.
        if (mx < l.previewW) {
            drag = Drag.ORBIT;
        }
        return null;
    }

    public void onMouseDrag(double mx, double my, int width, int height) {
        Layout l = layout(width, height);
        switch (drag) {
            case ORBIT -> {
                dragYaw += (float) ((mx - lastMx) * 0.01);
                dragPitch += (float) ((my - lastMy) * 0.01);
                dragPitch = clamp(dragPitch, (float) -Math.PI / 2, (float) Math.PI / 2);
            }
            case PAINT -> {
                int[] px = canvasPixel(l, mx, my);
                if (px != null) {
                    applyTool(px[0], px[1]);
                }
            }
            case SV -> updateSv(l, mx, my);
            case HUE -> updateHue(l, my);
            case SLIDER_R, SLIDER_G, SLIDER_B, SLIDER_A -> updateSlider(l, mx);
            default -> {
            }
        }
        lastMx = mx;
        lastMy = my;
    }

    public void onMouseRelease() {
        if (drag == Drag.PAINT) {
            commitStroke();
        }
        drag = Drag.NONE;
    }

    public void onScroll(int amount, double mx, double my, int width, int height) {
        Layout l = layout(width, height);
        if (mx < l.previewW) {
            zoom = clamp(zoom - amount * 0.5f, 2f, 6f);
        }
    }

    /** Y/N confirmation for the reset prompt. Returns true if it consumed the key. */
    public boolean onConfirmKey(boolean yes) {
        if (!confirmReset) {
            return false;
        }
        confirmReset = false;
        if (yes) {
            pushUndo();
            int[] def = PlayerSkin.defaultPixels();
            System.arraycopy(def, 0, pixels, 0, pixels.length);
            slim = false;
            version++;
        }
        return true;
    }

    public boolean isConfirmingReset() {
        return confirmReset;
    }

    // ---- undo / redo ----------------------------------------------------

    public void undo() {
        if (undo.isEmpty()) {
            return;
        }
        redo.push(pixels.clone());
        if (redo.size() > UNDO_CAP) {
            redo.removeLast();
        }
        System.arraycopy(undo.pop(), 0, pixels, 0, pixels.length);
        version++;
    }

    public void redo() {
        if (redo.isEmpty()) {
            return;
        }
        undo.push(pixels.clone());
        if (undo.size() > UNDO_CAP) {
            undo.removeLast();
        }
        System.arraycopy(redo.pop(), 0, pixels, 0, pixels.length);
        version++;
    }

    private void pushUndo() {
        undo.push(pixels.clone());
        if (undo.size() > UNDO_CAP) {
            undo.removeLast();
        }
        redo.clear();
    }

    // ---- tools ----------------------------------------------------------

    private void selectTool(int index) {
        switch (index) {
            case 0 -> tool = revertTool = Tool.PENCIL;
            case 1 -> tool = revertTool = Tool.ERASER;
            case 2 -> tool = revertTool = Tool.FILL;
            case 3 -> tool = Tool.EYEDROPPER; // reverts to revertTool after a pick
            case 4 -> mirrorX = !mirrorX;
            default -> {
            }
        }
    }

    private String bottomAction(int index) {
        return switch (index) {
            case 0 -> BACK;
            case 1 -> {
                confirmReset = true;
                yield null;
            }
            case 2 -> {
                slim = !slim;
                yield null;
            }
            case 3 -> IMPORT;
            case 4 -> SAVE;
            case 5 -> EXPORT;
            default -> null;
        };
    }

    /** Starts a canvas interaction: sample, fill (one-shot), or a paint stroke. */
    private void beginCanvasStroke(int button, int px, int py) {
        // Right-click always samples (eyedropper), like vanilla.
        if (button == 1 || tool == Tool.EYEDROPPER) {
            sample(px, py);
            if (tool == Tool.EYEDROPPER) {
                tool = revertTool; // auto-revert after a pick
            }
            return;
        }
        if (tool == Tool.FILL) {
            pushUndo();
            floodFill(px, py);
            registerColorUse();
            version++;
            return;
        }
        // Pencil / eraser: snapshot, paint, and keep the stroke open for drags.
        strokeSnapshot = pixels.clone();
        drag = Drag.PAINT;
        applyTool(px, py);
    }

    private void applyTool(int px, int py) {
        int color = tool == Tool.ERASER ? 0 : selectedColor();
        setPixel(px, py, color);
        if (mirrorX) {
            int[] m = mirrorPixel(px, py);
            if (m != null) {
                setPixel(m[0], m[1], color);
            }
        }
        version++;
    }

    private void commitStroke() {
        if (strokeSnapshot != null) {
            undo.push(strokeSnapshot);
            if (undo.size() > UNDO_CAP) {
                undo.removeLast();
            }
            redo.clear();
            strokeSnapshot = null;
        }
        if (tool == Tool.PENCIL) {
            registerColorUse();
        }
    }

    private void sample(int px, int py) {
        setColorFromArgb(pixels[py * SIZE + px]);
    }

    private void setPixel(int px, int py, int color) {
        if (px >= 0 && px < SIZE && py >= 0 && py < SIZE) {
            pixels[py * SIZE + px] = color;
        }
    }

    /** 4-connected flood fill replacing the clicked color within the sheet. */
    private void floodFill(int px, int py) {
        int target = pixels[py * SIZE + px];
        int replacement = selectedColor();
        if (target == replacement) {
            return;
        }
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{px, py});
        while (!stack.isEmpty()) {
            int[] p = stack.pop();
            int x = p[0];
            int y = p[1];
            if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) {
                continue;
            }
            if (pixels[y * SIZE + x] != target) {
                continue;
            }
            pixels[y * SIZE + x] = replacement;
            stack.push(new int[]{x + 1, y});
            stack.push(new int[]{x - 1, y});
            stack.push(new int[]{x, y + 1});
            stack.push(new int[]{x, y - 1});
        }
    }

    /** Mirrors a pixel within its containing face rectangle (symmetric designs). */
    private int[] mirrorPixel(int px, int py) {
        for (FaceRect f : faceRects) {
            if (px >= f.x() && px < f.x() + f.w() && py >= f.y() && py < f.y() + f.h()) {
                int mx = f.x() + (f.x() + f.w() - 1 - px);
                return new int[]{mx, py};
            }
        }
        return null;
    }

    private int[] canvasPixel(Layout l, double mx, double my) {
        if (mx < l.canvasX || my < l.canvasY
                || mx >= l.canvasX + l.canvasSize || my >= l.canvasY + l.canvasSize) {
            return null;
        }
        float cell = l.canvasSize / SIZE;
        int px = (int) ((mx - l.canvasX) / cell);
        int py = (int) ((my - l.canvasY) / cell);
        if (px < 0 || px >= SIZE || py < 0 || py >= SIZE) {
            return null;
        }
        return new int[]{px, py};
    }

    // ---- color ----------------------------------------------------------

    private boolean handlePickerPress(Layout l, int button, double mx, double my) {
        if (inRect(mx, my, l.sv)) {
            drag = Drag.SV;
            updateSv(l, mx, my);
            return true;
        }
        if (inRect(mx, my, l.hueBar)) {
            drag = Drag.HUE;
            updateHue(l, my);
            return true;
        }
        for (int i = 0; i < 4; i++) {
            if (inRect(mx, my, l.sliders[i])) {
                drag = Drag.values()[Drag.SLIDER_R.ordinal() + i];
                updateSlider(l, mx);
                return true;
            }
        }
        // A click anywhere else inside the picker panel keeps it open but is eaten.
        float[] sv = l.sv;
        float[] last = l.sliders[3];
        float px = sv[0] - 8;
        float py = sv[1] - 8;
        float pw = (l.hueBar[0] + l.hueBar[2]) - px + 8;
        float ph = (last[1] + last[3]) - py + 8;
        return mx >= px && mx <= px + pw && my >= py && my <= py + ph;
    }

    private void updateSv(Layout l, double mx, double my) {
        sat = clamp((float) ((mx - l.sv[0]) / l.sv[2]), 0f, 1f);
        val = clamp(1f - (float) ((my - l.sv[1]) / l.sv[3]), 0f, 1f);
    }

    private void updateHue(Layout l, double my) {
        hue = clamp((float) ((my - l.hueBar[1]) / l.hueBar[3]), 0f, 1f);
    }

    private void updateSlider(Layout l, double mx) {
        int i = drag.ordinal() - Drag.SLIDER_R.ordinal();
        float[] r = l.sliders[i];
        int value = Math.round(clamp((float) ((mx - r[0]) / r[2]), 0f, 1f) * 255);
        int color = selectedColor();
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        switch (i) {
            case 0 -> red = value;
            case 1 -> green = value;
            case 2 -> blue = value;
            case 3 -> {
                alpha = value;
                return;
            }
            default -> {
            }
        }
        setColorFromRgb((red << 16) | (green << 8) | blue);
    }

    private int selectedColor() {
        return (alpha << 24) | hsvToRgb(hue, sat, val);
    }

    private void setColorFromArgb(int argb) {
        alpha = (argb >> 24) & 0xFF;
        setColorFromRgb(argb & 0xFFFFFF);
    }

    private void setColorFromRgb(int rgb) {
        float[] hsv = rgbToHsv(rgb);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    /** Adds the current color to the recent ring (front, deduped). */
    private void registerColorUse() {
        int color = selectedColor();
        for (int i = 0; i < recentCount; i++) {
            if (recent[i] == color) {
                System.arraycopy(recent, 0, recent, 1, i);
                recent[0] = color;
                return;
            }
        }
        int count = Math.min(recentCount + 1, recent.length);
        System.arraycopy(recent, 0, recent, 1, count - 1);
        recent[0] = color;
        recentCount = count;
    }

    private static int hsvToRgb(float h, float s, float v) {
        float r;
        float g;
        float b;
        float i = (float) Math.floor(h * 6);
        float f = h * 6 - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        switch ((int) i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        int ri = Math.round(r * 255);
        int gi = Math.round(g * 255);
        int bi = Math.round(b * 255);
        return (ri << 16) | (gi << 8) | bi;
    }

    private static float[] rgbToHsv(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float h = 0;
        if (delta > 1e-6f) {
            if (max == r) {
                h = ((g - b) / delta) % 6;
            } else if (max == g) {
                h = (b - r) / delta + 2;
            } else {
                h = (r - g) / delta + 4;
            }
            h /= 6f;
            if (h < 0) {
                h += 1f;
            }
        }
        float s = max <= 1e-6f ? 0 : delta / max;
        return new float[]{h, s, max};
    }

    // ---- helpers --------------------------------------------------------

    private static boolean inRect(double mx, double my, float[] r) {
        return r != null && mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    /** Six face rects per part, in the standard box unwrap, for mirror-in-face. */
    private static FaceRect[] buildFaceRects() {
        int[][] parts = {
                {0, 0, 8, 8, 8},     // head
                {32, 0, 8, 8, 8},    // hat
                {16, 16, 8, 12, 4},  // body
                {40, 16, 4, 12, 4},  // right arm
                {32, 48, 4, 12, 4},  // left arm
                {0, 16, 4, 12, 4},   // right leg
                {16, 48, 4, 12, 4},  // left leg
        };
        java.util.List<FaceRect> rects = new java.util.ArrayList<>();
        for (int[] p : parts) {
            int u = p[0];
            int v = p[1];
            int w = p[2];
            int h = p[3];
            int d = p[4];
            rects.add(new FaceRect(u + d, v, w, d));             // top
            rects.add(new FaceRect(u + d + w, v, w, d));         // bottom
            rects.add(new FaceRect(u, v + d, d, h));             // right
            rects.add(new FaceRect(u + d, v + d, w, h));         // front
            rects.add(new FaceRect(u + d + w, v + d, d, h));     // left
            rects.add(new FaceRect(u + d + w + d, v + d, w, h)); // back
        }
        return rects.toArray(new FaceRect[0]);
    }
}
