package oazizz;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Oazizz implements ClientModInitializer {
    static final String[] NAMES = {"Полоски здоровья", "FPS и координаты", "Броня на экране", "Хелпер сервера"};
    static final boolean[] ON = {true, true, true, true};
    static int combat;

    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Меню Oazizz", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new Menu());
            if (mc.player == null) combat = 0;
            else if (mc.player.hurtTime > 0 && server(mc) != null) combat = 600;
            else if (combat > 0 && !mc.isPaused()) combat--;
        });
        HudElementRegistry.addLast(Identifier.of("oazizz", "hud"), (ctx, tick) -> hud(ctx));
    }

    static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (ON[0]) {
            bar(ctx, mc, mc.player, w / 2 - 60, h - 70);
            if (mc.targetedEntity instanceof LivingEntity target) bar(ctx, mc, target, w / 2 - 60, 20);
        }
        if (ON[1]) {
            String info = "FPS " + mc.getCurrentFps() + "   XYZ " + mc.player.getBlockX() + " "
                + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            ctx.drawTextWithShadow(mc.textRenderer, info, 6, 6, 0xFF6FF2B0);
        }
        if (ON[3]) helper(ctx, mc);
        if (ON[2]) {
            int y = h - 80;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS,
                    EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                ctx.drawItem(stack, 6, y);
                ctx.drawStackOverlay(mc.textRenderer, stack, 6, y);
                y -= 18;
            }
        }
    }

    static String server(MinecraftClient mc) {
        if (mc.getCurrentServerEntry() == null) return null;
        String a = mc.getCurrentServerEntry().address.toLowerCase(java.util.Locale.ROOT);
        if (a.contains("funtime")) return "FT хелпер";
        if (a.contains("holyworld")) return "HolyWorld хелпер";
        if (a.contains("reallyworld")) return "ReallyWorld хелпер";
        return null;
    }

    static void helper(DrawContext ctx, MinecraftClient mc) {
        String name = server(mc);
        if (name == null) return;
        int x = ctx.getScaledWindowWidth() - 110, y = 40;
        ctx.drawTextWithShadow(mc.textRenderer, name, x, y, 0xFFFF7AC3);
        if (combat > 0)
            ctx.drawTextWithShadow(mc.textRenderer, "Урон был: " + (combat + 19) / 20 + " с", x, y + 12, 0xFFFF5555);
        y += 26;
        for (Item item : new Item[]{Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE,
                Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.SPLASH_POTION}) {
            int count = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isOf(item)) count += stack.getCount();
            }
            if (count == 0) continue;
            ItemStack icon = new ItemStack(item);
            ctx.drawItem(icon, x, y);
            boolean wait = mc.player.getItemCooldownManager().getCooldownProgress(icon, 0f) > 0;
            ctx.drawTextWithShadow(mc.textRenderer, "x" + count + (wait ? "  перезарядка" : ""), x + 20, y + 4, 0xFFFFFFFF);
            y += 18;
        }
    }

    static void bar(DrawContext ctx, MinecraftClient mc, LivingEntity e, int x, int y) {
        float part = Math.max(0, Math.min(1, e.getHealth() / e.getMaxHealth()));
        ctx.fill(x, y, x + 120, y + 12, 0xAA101418);
        ctx.fill(x, y, x + (int) (120 * part), y + 12, 0xFFFF7AC3);
        ctx.drawCenteredTextWithShadow(mc.textRenderer,
            e.getName().getString() + "  " + (int) Math.ceil(e.getHealth()), x + 60, y + 2, 0xFFFFFFFF);
    }

    static class Menu extends Screen {
        Menu() { super(Text.literal("Oazizz Visuals")); }

        protected void init() {
            int x = width / 2 - 100, y = height / 2 - 70;
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                addDrawableChild(ButtonWidget.builder(label(n), b -> {
                    ON[n] = !ON[n];
                    b.setMessage(label(n));
                }).dimensions(x, y + i * 24, 200, 20).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Оптимизация: ускорить игру"), b -> {
                client.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
                client.options.getEntityShadows().setValue(false);
                client.options.getViewDistance().setValue(8);
                client.options.write();
                b.setMessage(Text.literal("Оптимизация применена"));
            }).dimensions(x, y + 104, 200, 20).build());
        }

        static Text label(int i) { return Text.literal(NAMES[i] + ": " + (ON[i] ? "вкл" : "выкл")); }

        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            super.render(ctx, mouseX, mouseY, delta);
            ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 90, 0xFF6FF2B0);
        }

        public boolean shouldPause() { return false; }
    }
}
