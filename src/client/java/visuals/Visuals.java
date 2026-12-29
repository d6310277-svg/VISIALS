package visuals;

import net.fabricmc.api.ClientModInitializer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

public class Visuals implements ClientModInitializer {
    static boolean showInfo = true, showKeys = true;
    static KeyMapping menuKey, macroKey;
    static String macro = "/spawn";

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Меню Visuals",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        macroKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Макрос",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (macroKey.consumeClick()) {
                if (client.player == null || macro.isBlank()) continue;
                if (macro.startsWith("/")) client.player.connection.sendCommand(macro.substring(1));
                else client.player.connection.sendChat(macro);
            }
            while (menuKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new Menu());
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("visuals", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;

            String info = String.format("FPS: %d | XYZ: %.0f %.0f %.0f",
                    mc.getFps(), mc.player.getX(), mc.player.getY(), mc.player.getZ());
            if (showInfo) {
            g.fill(4, 4, 10 + mc.font.width(info), 18, 0x90000000);
            g.drawString(mc.font, info, 7, 7, 0xFFFF9D2E, true);
            }
            if (!showKeys) return;

            key(g, mc, mc.options.keyUp, "W", 26, 24);
            key(g, mc, mc.options.keyLeft, "A", 4, 46);
            key(g, mc, mc.options.keyDown, "S", 26, 46);
            key(g, mc, mc.options.keyRight, "D", 48, 46);
        });
    }

    private void key(GuiGraphics g, Minecraft mc, KeyMapping k, String name, int x, int y) {
        g.fill(x, y, x + 20, y + 20, k.isDown() ? 0xC0FF9D2E : 0x90000000);
        g.drawString(mc.font, name, x + 7, y + 6, 0xFFFFFFFF, true);
    }
}
