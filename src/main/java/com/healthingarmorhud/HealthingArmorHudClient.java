package com.healthingarmorhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class HealthingArmorHudClient implements ClientModInitializer {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    public static int hudX = 10;
    public static int hudY = 10;
    public static boolean hudVisible = true;

    private static KeyBinding configKey;
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("healthingarmorhud.properties");

    @Override
    public void onInitializeClient() {
        loadConfig();

        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.healthingarmorhud.config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new HudConfigScreen());
                }
            }
        });

        HudRenderCallback.EVENT.register(this::onHudRender);
    }

    private void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;

        if (player == null || client.options.hudHidden || !hudVisible) {
            return;
        }
        if (client.currentScreen instanceof HudConfigScreen) {
            return;
        }

        renderHudElements(context, client, player, hudX, hudY);
    }

    public static void renderHudElements(DrawContext context, MinecraftClient client, PlayerEntity player, int x, int y) {
        float health = player.getHealth();
        float absorption = player.getAbsorptionAmount();
        float maxHealth = player.getMaxHealth();

        String healthText = String.format("HP: %.1f / %.0f", health + absorption, maxHealth);
        int healthColor = (health <= 6.0f) ? 0xFFFF5555 : 0xFF55FF55;
        context.drawTextWithShadow(client.textRenderer, healthText, x, y, healthColor);

        int currentY = y + 14;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) {
                context.drawItem(stack, x, currentY);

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

                    context.drawTextWithShadow(client.textRenderer, "%" + percent, x + 20, currentY + 4, color);
                } else {
                    context.drawTextWithShadow(client.textRenderer, "Unbreakable", x + 20, currentY + 4, 0xFF55FFFF);
                }

                currentY += 18;
            }
        }
    }

    public static void saveConfig() {
        try {
            Files.writeString(CONFIG_PATH,
                    "hudX=" + hudX + "\n" +
                    "hudY=" + hudY + "\n" +
                    "hudVisible=" + hudVisible + "\n");
        } catch (IOException ignored) {
        }
    }

    public static void loadConfig() {
        if (!Files.exists(CONFIG_PATH)) {
            return;
        }
        try {
            Properties props = new Properties();
            props.load(Files.newInputStream(CONFIG_PATH));
            hudX = Integer.parseInt(props.getProperty("hudX", "10"));
            hudY = Integer.parseInt(props.getProperty("hudY", "10"));
            hudVisible = Boolean.parseBoolean(props.getProperty("hudVisible", "true"));
        } catch (Exception ignored) {
        }
    }

    public static class HudConfigScreen extends Screen {
        private boolean dragging = false;
        private int dragOffsetX = 0;
        private int dragOffsetY = 0;

        private TextFieldWidget xField;
        private TextFieldWidget yField;
        private boolean updatingFields = false;

        public HudConfigScreen() {
            super(Text.literal("HealthingArmorHUD Position"));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int panelY = this.height - 58;

            // X Koordinat Kutusu
            this.xField = new TextFieldWidget(this.textRenderer, centerX - 115, panelY, 55, 20, Text.literal("X"));
            this.xField.setText(String.valueOf(hudX));
            this.xField.setChangedListener(text -> {
                if (updatingFields) return;
                try {
                    int val = Integer.parseInt(text.trim());
                    hudX = Math.max(0, Math.min(this.width - 60, val));
                } catch (NumberFormatException ignored) {
                }
            });
            this.addDrawableChild(this.xField);

            // Y Koordinat Kutusu
            this.yField = new TextFieldWidget(this.textRenderer, centerX - 30, panelY, 55, 20, Text.literal("Y"));
            this.yField.setText(String.valueOf(hudY));
            this.yField.setChangedListener(text -> {
                if (updatingFields) return;
                try {
                    int val = Integer.parseInt(text.trim());
                    hudY = Math.max(0, Math.min(this.height - 60, val));
                } catch (NumberFormatException ignored) {
                }
            });
            this.addDrawableChild(this.yField);

            // Aç / Kapa Butonu
            this.addDrawableChild(ButtonWidget.builder(Text.literal(hudVisible ? "HUD: ON" : "HUD: OFF"), b -> {
                hudVisible = !hudVisible;
                b.setMessage(Text.literal(hudVisible ? "HUD: ON" : "HUD: OFF"));
            }).dimensions(centerX + 35, panelY, 85, 20).build());

            // Kaydet ve Kapat Butonu
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Save & Close"), b -> {
                saveConfig();
                if (this.client != null) {
                    this.client.setScreen(null);
                }
            }).dimensions(centerX - 60, panelY + 26, 120, 20).build());
        }

        private void syncFieldsFromHud() {
            updatingFields = true;
            if (this.xField != null) this.xField.setText(String.valueOf(hudX));
            if (this.yField != null) this.yField.setText(String.valueOf(hudY));
            updatingFields = false;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            this.renderBackground(context, mouseX, mouseY, delta);
            super.render(context, mouseX, mouseY, delta);

            int centerX = this.width / 2;
            int panelY = this.height - 58;

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    "Drag HUD with mouse or enter X / Y coordinates below",
                    centerX,
                    14,
                    0xFFFFFFFF
            );

            // X: ve Y: Etiketleri
            context.drawTextWithShadow(this.textRenderer, "X:", centerX - 128, panelY + 6, 0xFF55FF55);
            context.drawTextWithShadow(this.textRenderer, "Y:", centerX - 43, panelY + 6, 0xFF55FF55);

            // Sürüklenebilir Seçim Kutusu
            context.fill(hudX - 4, hudY - 4, hudX + 82, hudY + 88, 0x5500FF88);

            if (this.client != null && this.client.player != null) {
                renderHudElements(context, this.client, this.client.player, hudX, hudY);
            }
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            double mouseX = click.x();
            double mouseY = click.y();
            if (click.button() == 0 && mouseX >= hudX - 10 && mouseX <= hudX + 90 && mouseY >= hudY - 10 && mouseY <= hudY + 95) {
                dragging = true;
                dragOffsetX = (int) mouseX - hudX;
                dragOffsetY = (int) mouseY - hudY;
                return true;
            }
            return super.mouseClicked(click, doubled);
        }

        @Override
        public boolean mouseDragged(Click click, double deltaX, double deltaY) {
            if (dragging) {
                hudX = Math.max(0, Math.min(this.width - 60, (int) click.x() - dragOffsetX));
                hudY = Math.max(0, Math.min(this.height - 60, (int) click.y() - dragOffsetY));
                syncFieldsFromHud();
                return true;
            }
            return super.mouseDragged(click, deltaX, deltaY);
        }

        @Override
        public boolean mouseReleased(Click click) {
            dragging = false;
            return super.mouseReleased(click);
        }
    }
}

