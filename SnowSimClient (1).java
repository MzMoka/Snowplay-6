package com.example.snowsim;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class SnowSimClient implements ClientModInitializer {
    private static long backpackSnow = 0, backpackCapacity = 500, balance = 0, totalSnow = 0;
    private static int digLvl = 0, cdLvl = 0, yieldLvl = 0;
    private static SnowFestPackets.CutsceneKind activeKind = null;
    private static String cutsceneTitle = null;
    private static String[] cutsceneLines = new String[0];
    private static int cutsceneTicksLeft = 0, cutsceneTotalTicks = 220;
    private static KeyBinding upgradesKey;

    @Override
    public void onInitializeClient() {
        upgradesKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.snowsim.upgrades", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.snowsim.main")
        );

        ClientPlayNetworking.registerGlobalReceiver(SnowSimMod.BackpackSyncPayload.ID, (payload, ctx) ->
                ctx.client().execute(() -> {
                    backpackSnow = payload.backpackSnow();
                    backpackCapacity = payload.backpackCapacity();
                    balance = payload.balance();
                    totalSnow = payload.totalSnow();
                    digLvl = payload.digLvl();
                    cdLvl = payload.cdLvl();
                    yieldLvl = payload.yieldLvl();
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(SnowFestPackets.TriggerCutscenePayload.ID, (payload, ctx) ->
                ctx.client().execute(() -> {
                    activeKind = payload.kind();
                    cutsceneTitle = payload.title();
                    cutsceneLines = payload.lines();
                    cutsceneTotalTicks = Math.max(20, payload.durationTicks());
                    cutsceneTicksLeft = cutsceneTotalTicks;
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (upgradesKey != null) {
                while (upgradesKey.wasPressed()) {
                    if (client.player != null) {
                        client.setScreen(new UpgradesHudScreen(balance, digLvl, cdLvl, yieldLvl));
                    }
                }
            }
            if (cutsceneTicksLeft > 0) {
                if (client.options.jumpKey.wasPressed()) {
                    cutsceneTicksLeft = 0;
                } else {
                    cutsceneTicksLeft--;
                }
            }
        });

        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        int x = 6, y = 6;
        context.fill(x, y, x + 76, y + 18, 0xCC2B1600);
        context.drawBorder(x, y, 76, 18, 0xFFFF9800);
        float fill = MathHelper.clamp(backpackSnow / (float) Math.max(1L, backpackCapacity), 0f, 1f);
        context.fill(x + 2, y + 2, x + 2 + Math.round(72 * fill), y + 16, 0xFFFFA726);
        context.drawTextWithShadow(client.textRenderer, backpackSnow + "/" + backpackCapacity, x + 4, y + 5, 0xFFFFFFFF);
        String money = balance + "$";
        int mw = Math.max(44, client.textRenderer.getWidth(money) + 12);
        context.fill(x + 82, y, x + 82 + mw, y + 18, 0xCC1E1B08);
        context.drawBorder(x + 82, y, mw, 18, 0xFFFFCA28);
        context.drawTextWithShadow(client.textRenderer, money, x + 88, y + 5, 0xFFFFEE58);
        int sw = client.getWindow().getScaledWidth();
        context.drawTextWithShadow(client.textRenderer, totalSnow + " / 10M", sw - 96, 10, 0xFFE1F5FE);
        if (cutsceneTicksLeft > 0 && cutsceneTitle != null) {
            int sh = client.getWindow().getScaledHeight();
            int elapsed = cutsceneTotalTicks - cutsceneTicksLeft;
            float alpha = Math.min(MathHelper.clamp(elapsed / 25.0f, 0f, 1f), MathHelper.clamp(cutsceneTicksLeft / 30.0f, 0f, 1f));
            context.fill(0, 0, sw, sh, (Math.round(alpha * 0xD8) << 24) | 0x07111A);
            int accent = (activeKind == SnowFestPackets.CutsceneKind.OUTRO) ? 0xFFD54F : 0x4FC3F7;
            context.drawBorder(12, 12, sw - 24, sh - 24, (Math.round(alpha * 0xFF) << 24) | accent);
            context.drawCenteredTextWithShadow(client.textRenderer, cutsceneTitle, sw / 2, sh / 2 - 20, 0xFFFFF8E1);
            float t = MathHelper.clamp(elapsed / (float) Math.max(1, cutsceneTotalTicks), 0f, 1f);
            int baseY = (sh - 28) - Math.round(t * (cutsceneLines.length * 18 + 36));
            for (int i = 0; i < cutsceneLines.length; i++) {
                int ly = baseY + i * 18;
                if (ly >= sh / 2 && ly <= sh - 18) {
                    context.drawCenteredTextWithShadow(client.textRenderer, cutsceneLines[i], sw / 2, ly, 0xFFE1F5FE);
                }
            }
            context.drawCenteredTextWithShadow(client.textRenderer, "SPACE — пропустить", sw / 2, sh - 18, 0xFFB0BEC5);
        }
    }
}
