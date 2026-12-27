package com.healthingarmorhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class HealthingArmorHudClient implements ClientModInitializer {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(this::onHudRender);
    }

    private void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;

        if (player == null || client.options.hudHidden) {
            return;
        }

        int x = 10;
        int y = 10;

        float health = player.getHealth();
        float absorption = player.getAbsorptionAmount();
        float maxHealth = player.getMaxHealth();

        String healthText = String.format("Can: %.1f / %.0f", health + absorption, maxHealth);
        int healthColor = (health <= 6.0f) ? 0xFFFF5555 : 0xFF55FF55;
        context.drawTextWithShadow(client.textRenderer, healthText, x, y, healthColor);

        y += 14;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                context.drawItem(stack, x, y);

                if (stack.isDamageable()) {
                    int maxDamage = stack.getMaxDamage();
                    int currentDamage = stack.getDamage();
                    int remaining = maxDamage - currentDamage;
                    int percent = Math.max(0, Math.round((remaining * 100.0f) / maxDamage));

                    int color;
                    if (percent > 50) {
                        color = 0xFF55FF55;
                    } else if (percent > 20) {
                        color = 0xFFFFFF55;
                    } else {
                        color = 0xFFFF5555;
                    }

                    context.drawTextWithShadow(client.textRenderer, "%" + percent, x + 20, y + 4, color);
                } else {
                    context.drawTextWithShadow(client.textRenderer, "Kırılmaz", x + 20, y + 4, 0xFF55FFFF);
                }

                y += 18;
            }
        }
    }
}
