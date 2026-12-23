package com.example.snowsim;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class UpgradesHudScreen extends Screen {
    private final long balance;
    private final int digLvl;
    private final int cdLvl;
    private final int yieldLvl;

    public UpgradesHudScreen(long balance, int digLvl, int cdLvl, int yieldLvl) {
        super(Text.literal("Улучшения"));
        this.balance = balance;
        this.digLvl = digLvl;
        this.cdLvl = cdLvl;
        this.yieldLvl = yieldLvl;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2 - 45;
        addRow(cx, cy, "DIG_SPEED", "Скорость копания", digLvl);
        addRow(cx, cy + 32, "COOLDOWN", "Кулдаун", cdLvl);
        addRow(cx, cy + 64, "YIELD", "Добыча с 1 блока", yieldLvl);
    }

    private void addRow(int cx, int y, String type, String label, int lvl) {
        boolean maxed = lvl >= 5;
        long price = maxed ? 0L : ShopService.upgradePrice(type, lvl);
        String text = maxed ? label + " [MAX 5/5]" : String.format("%s %d/5 — %,d$", label, lvl, price);
        ButtonWidget btn = ButtonWidget.builder(Text.literal(text), b -> {
            ClientPlayNetworking.send(new SnowFestPackets.BuyUpgradePayload(type));
            this.close();
        }).dimensions(cx - 120, y, 240, 24).build();
        btn.active = !maxed && balance >= price;
        this.addDrawableChild(btn);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(this.width / 2 - 136, this.height / 2 - 72,
                this.width / 2 + 136, this.height / 2 + 44, 0xE20B241B);
        context.drawBorder(this.width / 2 - 136, this.height / 2 - 72, 272, 116, 0xFFFFCA28);
        context.drawCenteredTextWithShadow(this.textRenderer,
                String.format("Улучшения (U)  |  %,d$", balance),
                this.width / 2, this.height / 2 - 62, 0xFFFFD54F);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
