package com.example.undertalefight;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class FightScreen extends Screen {
    private static final long SWEEP_MS = 1200;  // время пролёта курсора
    private static final long RESULT_MS = 650;  // показ результата
    private static final long GRACE_MS = 120;   // защита от случайного двойного клика

    private final LivingEntity target;
    private long startedAt = -1;
    private long finishedAt = -1;
    private float position;
    private boolean missed;

    public FightScreen(LivingEntity target) {
        super(Text.literal("FIGHT"));
        this.target = target;
    }

    @Override
    protected void init() {
        // init вызывается и при изменении размера окна, таймер не сбрасываем.
        if (startedAt < 0) {
            startedAt = Util.getMeasuringTimeMs();
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void tick() {
        long now = Util.getMeasuringTimeMs();
        if (finishedAt >= 0) {
            if (now - finishedAt >= RESULT_MS) {
                close();
            }
        } else if (!target.isAlive() || target.isRemoved()) {
            close();
        } else if (now - startedAt >= SWEEP_MS) {
            position = 1f;
            missed = true;
            finishedAt = now;
        }
    }

    private void confirm() {
        long now = Util.getMeasuringTimeMs();
        long elapsed = now - startedAt;
        if (finishedAt >= 0 || elapsed < GRACE_MS) {
            return;
        }
        finishedAt = now;
        if (elapsed >= SWEEP_MS) {
            position = 1f;
            missed = true;
            return;
        }
        position = elapsed / (float) SWEEP_MS;
        ClientPlayNetworking.send(new FightPayload(target.getId(), FightMath.accuracy(position)));
        if (client != null && client.player != null) {
            client.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 1f);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            confirm();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_Z || keyCode == GLFW.GLFW_KEY_SPACE || keyCode == GLFW.GLFW_KEY_ENTER) {
            confirm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers); // Esc закрывает экран
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x66000000); // лёгкое затемнение без размытия
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        long now = Util.getMeasuringTimeMs();
        boolean done = finishedAt >= 0;
        float shown = done ? position : Math.min(1f, (now - startedAt) / (float) SWEEP_MS);

        int w = Math.min(280, width - 32);
        int h = 64;
        int x = (width - w) / 2;
        int y = height / 2 + 20;

        // Заголовок
        context.getMatrices().push();
        context.getMatrices().translate(width / 2f, y - 36f, 0f);
        context.getMatrices().scale(2f, 2f, 1f);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("* FIGHT"), 0, 0, 0xFFFF9020);
        context.getMatrices().pop();

        // Рамка
        context.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFFFFFFFF);
        context.fill(x, y, x + w, y + h, 0xFF000000);

        // Шкала: красные края, жёлтая середина, зелёный центр
        for (int i = 4; i < w - 4; i += 6) {
            float accuracy = FightMath.accuracy((i + 1.5f) / w);
            int color = accuracy > 0.85f ? 0xFF30E050 : accuracy > 0.5f ? 0xFFE8D030 : 0xFFC03030;
            int half = 4 + (int) (accuracy * (h / 2 - 8));
            context.fill(x + i, y + h / 2 - half, x + i + 3, y + h / 2 + half, color);
        }
        context.fill(x + w / 2 - 1, y + 2, x + w / 2 + 1, y + h - 2, 0xFFFFFFFF);

        // Курсор, после удара мигает
        boolean blink = done && (now / 80) % 2 == 0;
        int cx = x + Math.round(shown * (w - 6)) + 3;
        context.fill(cx - 4, y - 8, cx + 4, y + h + 8, blink ? 0xFFFFFFFF : 0xFF000000);
        context.fill(cx - 2, y - 6, cx + 2, y + h + 6, blink ? 0xFF000000 : 0xFFFFFFFF);

        if (!done) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("ЛКМ / Z / Пробел"), width / 2, y + h + 16, 0xFFAAAAAA);
            return;
        }

        if (missed) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("MISS"), width / 2, y + h + 16, 0xFFBBBBBB);
        } else {
            float multiplier = FightMath.multiplier(FightMath.accuracy(position));
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal(String.format("Урон x%.2f", multiplier)), width / 2, y + h + 16, 0xFFFF4040);
            drawSlash(context, (now - finishedAt) / 250f);
        }
    }

    /** Росчерк удара над полоской. */
    private void drawSlash(DrawContext context, float progress) {
        int steps = (int) (Math.min(1f, progress) * 30);
        int startX = width / 2 + 30;
        int startY = height / 2 - 100;
        for (int i = 0; i < steps; i++) {
            int size = 1 + Math.min(i, 30 - i) / 3;
            int px = startX - i * 2;
            int py = startY + i * 2;
            context.fill(px, py, px + size, py + size, 0xFFFF3030);
        }
    }
}
