package com.lirxowo.supercube.client.screen;

import com.lirxowo.supercube.client.paint.PaintClient;
import com.lirxowo.supercube.client.paint.PaintMesh;
import com.lirxowo.supercube.client.paint.PaintStrokeBuilder;
import com.lirxowo.supercube.client.paint.PaintTarget;
import com.lirxowo.supercube.config.BrushClientConfig;
import com.lirxowo.supercube.config.BrushConfig;
import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.registry.SuperCubeContent;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public class BrushScreen extends Screen {
    private static final int CURSOR_SAMPLE_PIXELS = 4;
    private static final int MAX_CURSOR_SAMPLES = 128;
    private static final int COMMIT_INTERVAL_TICKS = 4;
    private static final float WIDTH_STEP = 0.02F;
    private static final int STATUS_DURATION_TICKS = 60;
    private static final int SCREEN_MARGIN = 8;
    private static final int CONTROL_GAP = 4;
    private static final int TOOL_BUTTON_WIDTH = 44;
    private static final int WIDTH_SLIDER_WIDTH = 86;
    private static final int HELP_TEXT_WIDTH = 220;
    private static final int TEXT_LINE_SPACING = 2;
    private final PaintStrokeBuilder stroke = new PaintStrokeBuilder(paint -> PaintClient.submit(paint, false));
    private final Matrix4f viewProjection = new Matrix4f();
    private final Matrix4f previousViewProjection = new Matrix4f();
    private final ClientLevel paintLevel;
    private final CameraType previousCameraType;
    private final float yaw;
    private final float pitch;
    private Camera.@Nullable NearPlane nearPlane;
    private Vec3 cameraPosition = Vec3.ZERO;
    private @Nullable PaintTarget target;
    private @Nullable PaintMesh cursor;
    private @Nullable BlockPos lastErasedPos;
    private @Nullable Direction lastErasedFace;
    private List<FormattedCharSequence> helpLines = List.of();
    private List<FormattedCharSequence> statusLines = List.of();
    private Button brushButton;
    private Button eraserButton;
    private WidthSlider widthSlider;
    private @Nullable Component status;
    private int toolbarY;
    private int toolbarRight;
    private int helpTop;
    private int helpWidth;
    private int statusTicks;
    private float brushWidth;
    private double cursorX;
    private double cursorY;
    private int ticks;
    private boolean drawing;
    private boolean erasing;
    private boolean helpVisible;

    public BrushScreen() {
        super(Component.translatable("screen.supercube.brush.title"));
        paintLevel = minecraft.level;
        previousCameraType = minecraft.options.getCameraType();
        yaw = minecraft.player.getYRot();
        pitch = minecraft.player.getXRot();
        brushWidth = BrushClientConfig.WIDTH.get().floatValue();
    }

    @Override
    public void added() {
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        minecraft.player.setSprinting(false);
    }

    @Override
    protected void init() {
        finishDrawing();
        nearPlane = null;
        cursorX = width * 0.5;
        cursorY = height * 0.5;
        toolbarY = height - Button.DEFAULT_HEIGHT - SCREEN_MARGIN;
        int x = SCREEN_MARGIN;
        brushButton = addRenderableWidget(Button.builder(Component.translatable("screen.supercube.brush.paint"),
                        button -> setErasing(false))
                .bounds(x, toolbarY, TOOL_BUTTON_WIDTH, Button.DEFAULT_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("screen.supercube.brush.paint.tooltip"))).build());
        x += TOOL_BUTTON_WIDTH + CONTROL_GAP;
        eraserButton = addRenderableWidget(Button.builder(Component.translatable("screen.supercube.brush.erase"),
                        button -> setErasing(true))
                .bounds(x, toolbarY, TOOL_BUTTON_WIDTH, Button.DEFAULT_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("screen.supercube.brush.erase.tooltip"))).build());
        x += TOOL_BUTTON_WIDTH + CONTROL_GAP;
        widthSlider = addRenderableWidget(new WidthSlider(x, toolbarY));
        x += WIDTH_SLIDER_WIDTH + CONTROL_GAP;
        addRenderableWidget(Button.builder(Component.translatable("screen.supercube.brush.help.symbol"),
                        button -> helpVisible = !helpVisible)
                .bounds(x, toolbarY, Button.DEFAULT_HEIGHT, Button.DEFAULT_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("screen.supercube.brush.help.tooltip"))).build());
        x += Button.DEFAULT_HEIGHT + CONTROL_GAP;
        Button done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, toolbarY, TOOL_BUTTON_WIDTH, Button.DEFAULT_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("screen.supercube.brush.exit.tooltip"))).build());
        toolbarRight = done.getX() + done.getWidth();
        helpLines = font.split(Component.translatable("screen.supercube.brush.controls"),
                Math.max(1, Math.min(HELP_TEXT_WIDTH, width - SCREEN_MARGIN * 3)));
        helpWidth = 0;
        for (FormattedCharSequence line : helpLines) helpWidth = Math.max(helpWidth, font.width(line));
        helpTop = Math.max(SCREEN_MARGIN,
                toolbarY - helpLines.size() * (font.lineHeight + TEXT_LINE_SPACING) - SCREEN_MARGIN - CONTROL_GAP);
        if (status != null) statusLines = font.split(status, Math.max(1, width - SCREEN_MARGIN * 2));
    }

    public void updateCamera(Camera camera) {
        camera.getViewRotationProjectionMatrix(viewProjection);
        if (nearPlane != null && viewProjection.equals(previousViewProjection) && camera.position().equals(cameraPosition)) return;
        previousViewProjection.set(viewProjection);
        cameraPosition = camera.position();
        nearPlane = camera.getNearPlane(camera.getFov());
        updatePointer(cursorX, cursorY);
    }

    @Override
    public void tick() {
        if (minecraft.level != paintLevel || minecraft.player == null || !minecraft.player.isAlive()
                || minecraft.player.isSpectator() || minecraft.player.isSleeping()
                || !minecraft.player.isHolding(SuperCubeContent.PLASMA_BRUSH.get())) {
            onClose();
            return;
        }
        if (++ticks % COMMIT_INTERVAL_TICKS == 0 && drawing && !erasing) stroke.commit();
        if (statusTicks > 0 && --statusTicks == 0) {
            status = null;
            statusLines = List.of();
        }
    }

    @Override
    public void mouseMoved(double x, double y) {
        updatePointer(x, y);
    }

    private void updatePointer(double x, double y) {
        int samples = drawing ? Math.clamp((int) Math.ceil(Math.hypot(x - cursorX, y - cursorY) / CURSOR_SAMPLE_PIXELS), 1, MAX_CURSOR_SAMPLES) : 1;
        double startX = cursorX;
        double startY = cursorY;
        cursorX = x;
        cursorY = y;
        for (int sample = 1; sample <= samples; sample++) {
            double fraction = (double) sample / samples;
            PaintTarget hit = trace(startX + (x - startX) * fraction, startY + (y - startY) * fraction);
            if (drawing) {
                if (hit == null) stroke.finish();
                else if (erasing) erase(hit);
                else stroke.append(hit, paintLevel, cameraPosition);
            }
            if (sample == samples && !Objects.equals(target, hit)) {
                target = hit;
                updateCursor();
            }
        }
    }

    private @Nullable PaintTarget trace(double x, double y) {
        if (nearPlane == null || minecraft.level != paintLevel || x < 0.0 || y < 0.0 || x >= width || y >= height || isOverUi(x, y)) return null;
        Vec3 direction = nearPlane.getPointOnPlane((float) (x / width * 2.0 - 1.0), (float) (1.0 - y / height * 2.0)).normalize();
        BlockHitResult hit = paintLevel.clip(new ClipContext(cameraPosition, cameraPosition.add(direction.scale(BrushConfig.REACH.get())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, minecraft.player));
        return hit.getType() == HitResult.Type.BLOCK ? PaintTarget.fromHit(paintLevel, hit) : null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            onClose();
            return true;
        }
        if (isOverUi(event.x(), event.y())) {
            finishDrawing();
            super.mouseClicked(event, doubleClick);
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            drawing = true;
            lastErasedPos = null;
            stroke.begin(brushWidth);
            cursorX = event.x();
            cursorY = event.y();
            updatePointer(event.x(), event.y());
        } else if (event.button() == InputConstants.MOUSE_BUTTON_MIDDLE && target != null) {
            stroke.finish();
            erase(target);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && drawing) {
            updatePointer(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && drawing) {
            updatePointer(event.x(), event.y());
            finishDrawing();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        widthSlider.setWidth(brushWidth + (float) scrollY * WIDTH_STEP);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) onClose();
        else if (event.key() == InputConstants.KEY_E) setErasing(!erasing);
        else if (event.key() == InputConstants.KEY_H) helpVisible = !helpVisible;
        else super.keyPressed(event);
        return true;
    }

    private void finishDrawing() {
        drawing = false;
        stroke.finish();
        lastErasedPos = null;
    }

    private void setErasing(boolean erasing) {
        if (this.erasing == erasing) return;
        finishDrawing();
        this.erasing = erasing;
        updateCursor();
    }

    private void setBrushWidth(float width) {
        width = Math.clamp(width, PaintStroke.MIN_WIDTH, PaintStroke.MAX_WIDTH);
        if (brushWidth == width) return;
        brushWidth = width;
        stroke.begin(brushWidth);
        BrushClientConfig.WIDTH.set((double) brushWidth);
        updateCursor();
    }

    private boolean isOverUi(double x, double y) {
        if (x >= SCREEN_MARGIN && x <= toolbarRight && y >= toolbarY && y <= toolbarY + Button.DEFAULT_HEIGHT) return true;
        return helpVisible && x >= SCREEN_MARGIN && x <= SCREEN_MARGIN * 2 + helpWidth
                && y >= helpTop && y <= toolbarY - CONTROL_GAP;
    }

    private void erase(PaintTarget target) {
        if (target.pos().equals(lastErasedPos) && target.face() == lastErasedFace) return;
        PaintClient.submit(target.dot(brushWidth), true);
        lastErasedPos = target.pos();
        lastErasedFace = target.face();
    }

    private void updateCursor() {
        cursor = target == null ? null : PaintMesh.create(target.dot(brushWidth), paintLevel, erasing ? 0xFFFF6070 : 0xFF80CFFF);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (helpVisible) graphics.fill(SCREEN_MARGIN, helpTop, SCREEN_MARGIN * 2 + helpWidth,
                toolbarY - CONTROL_GAP, 0xB0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        Button selected = erasing ? eraserButton : brushButton;
        graphics.outline(selected.getX() - 1, toolbarY - 1, selected.getWidth() + 2, Button.DEFAULT_HEIGHT + 2, 0xFFB0B0B0);
        int lineHeight = font.lineHeight + TEXT_LINE_SPACING;
        if (helpVisible) {
            int y = helpTop + SCREEN_MARGIN / 2;
            for (FormattedCharSequence line : helpLines) {
                graphics.text(font, line, SCREEN_MARGIN + SCREEN_MARGIN / 2, y, 0xFFFFFFFF);
                y += lineHeight;
            }
        }
        int statusY = (helpVisible ? helpTop : toolbarY) - statusLines.size() * lineHeight - CONTROL_GAP;
        for (FormattedCharSequence line : statusLines) {
            graphics.text(font, line, SCREEN_MARGIN, statusY, 0xFFFFFFFF);
            statusY += lineHeight;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(null);
    }

    @Override
    public void removed() {
        drawing = false;
        if (minecraft.level == paintLevel && minecraft.player != null && minecraft.player.isHolding(SuperCubeContent.PLASMA_BRUSH.get())) stroke.finish();
        else stroke.discard();
        minecraft.options.setCameraType(previousCameraType);
        if (BrushClientConfig.SPEC.isLoaded()) BrushClientConfig.SPEC.save();
    }

    public float lockedYaw() {
        return yaw;
    }

    public float lockedPitch() {
        return pitch;
    }

    public @Nullable PaintMesh preview() {
        return minecraft.level == paintLevel ? stroke.preview(paintLevel) : null;
    }

    public @Nullable PaintMesh cursor() {
        if (minecraft.level != paintLevel) return null;
        if (cursor != null) cursor = cursor.refresh(paintLevel);
        return cursor;
    }

    public void showStatus(Component status) {
        this.status = status;
        statusLines = font.split(status, Math.max(1, width - SCREEN_MARGIN * 2));
        statusTicks = STATUS_DURATION_TICKS;
    }

    private class WidthSlider extends AbstractSliderButton {
        private static final float WIDTH_RANGE = PaintStroke.MAX_WIDTH - PaintStroke.MIN_WIDTH;
        private static final int STEPS = Math.round(WIDTH_RANGE / WIDTH_STEP);

        private WidthSlider(int x, int y) {
            super(x, y, WIDTH_SLIDER_WIDTH, DEFAULT_HEIGHT, CommonComponents.EMPTY,
                    (brushWidth - PaintStroke.MIN_WIDTH) / WIDTH_RANGE);
            setTooltip(Tooltip.create(Component.translatable("screen.supercube.brush.width.tooltip")));
            updateMessage();
        }

        private void setWidth(float width) {
            setValue((Math.clamp(width, PaintStroke.MIN_WIDTH, PaintStroke.MAX_WIDTH) - PaintStroke.MIN_WIDTH) / WIDTH_RANGE);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("screen.supercube.brush.width", Math.round(brushWidth * 100.0F) / 100.0F));
        }

        @Override
        protected void applyValue() {
            setBrushWidth(PaintStroke.MIN_WIDTH + Math.round(value * STEPS) * WIDTH_STEP);
            value = (brushWidth - PaintStroke.MIN_WIDTH) / WIDTH_RANGE;
        }
    }
}
