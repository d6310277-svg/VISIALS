package visuals;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.*;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;

public class Visuals implements ClientModInitializer {
    static final Map<String, Boolean> on = new LinkedHashMap<>();
    static KeyMapping menuKey, macroKey, zoomKey;
    private Integer oldFov;
    private boolean wasAttack;
    private final Deque<Long> clicks = new ArrayDeque<>();
    static String macro = "/spawn";
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visuals.properties");
    private int hits;
    private double distance;
    private long lastHit;
    private boolean bright;

    @Override
    public void onInitializeClient() {
        for (String s : new String[]{"Fullbright", "Приціл", "FPS і XYZ", "Клавіші", "Лічильник ударів", "Макрос",
                "Зум (C)", "Броня", "Пінг і час", "Напрямок", "Авто-спринт", "CPS"})
            on.put(s, !s.equals("Fullbright"));
        load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Меню Visuals",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        macroKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Макрос",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category.MISC));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Зум",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, KeyMapping.Category.MISC));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide()) {
                long now = System.currentTimeMillis();
                hits = now - lastHit > 3000 ? 1 : hits + 1;
                lastHit = now;
                distance = player.distanceTo(entity);
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) if (mc.screen == null) mc.setScreen(new Menu());
            while (macroKey.consumeClick()) {
                if (mc.player == null || !on.get("Макрос") || macro.isBlank()) continue;
                if (macro.startsWith("/")) mc.player.connection.sendCommand(macro.substring(1));
                else mc.player.connection.sendChat(macro);
            }
            if (mc.player == null) return;
            boolean zoom = on.get("Зум (C)") && zoomKey.isDown() && mc.screen == null;
            if (zoom && oldFov == null) {
                oldFov = mc.options.fov().get();
                mc.options.fov().set(30);
            } else if (!zoom && oldFov != null) {
                mc.options.fov().set(oldFov);
                oldFov = null;
            }
            if (on.get("Авто-спринт") && mc.screen == null) mc.options.keySprint.setDown(mc.options.keyUp.isDown());
            boolean attack = mc.options.keyAttack.isDown();
            if (attack && !wasAttack) clicks.add(System.currentTimeMillis());
            wasAttack = attack;
            if (on.get("Fullbright")) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1000, 0, false, false));
                bright = true;
            } else if (bright) {
                mc.player.removeEffect(MobEffects.NIGHT_VISION);
                bright = false;
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("visuals", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            if (on.get("FPS і XYZ")) {
                String info = String.format("FPS: %d | XYZ: %.0f %.0f %.0f",
                        mc.getFps(), mc.player.getX(), mc.player.getY(), mc.player.getZ());
                g.fill(4, 4, 10 + mc.font.width(info), 18, 0x90000000);
                g.drawString(mc.font, info, 7, 7, 0xFFFF9D2E, true);
            }
            if (on.get("Клавіші")) {
                key(g, mc, mc.options.keyUp, "W", 26, 24);
                key(g, mc, mc.options.keyLeft, "A", 4, 46);
                key(g, mc, mc.options.keyDown, "S", 26, 46);
                key(g, mc, mc.options.keyRight, "D", 48, 46);
            }
            if (on.get("Лічильник ударів") && System.currentTimeMillis() - lastHit < 3000) {
                g.drawString(mc.font, String.format("Удари: %d | %.1f бл.", hits, distance), 4, 72, 0xFFFFFFFF, true);
            }
            int ry = 4;
            if (on.get("Пінг і час")) {
                var entry = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
                String t = (entry == null ? 0 : entry.getLatency()) + " ms | "
                        + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                ry = right(g, mc, t, ry);
            }
            if (on.get("Напрямок")) ry = right(g, mc, mc.player.getDirection().getName().toUpperCase(), ry);
            if (on.get("CPS")) {
                while (!clicks.isEmpty() && System.currentTimeMillis() - clicks.peek() > 1000) clicks.poll();
                ry = right(g, mc, "CPS: " + clicks.size(), ry);
            }
            if (on.get("Броня")) {
                int ax = g.guiWidth() / 2 + 100, ay = g.guiHeight() - 20;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    var stack = mc.player.getItemBySlot(slot);
                    if (stack.isEmpty()) continue;
                    g.renderItem(stack, ax, ay);
                    g.renderItemDecorations(mc.font, stack, ax, ay);
                    ax += 18;
                }
            }
            if (on.get("Приціл") && mc.options.getCameraType().isFirstPerson()) {
                int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
                g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFF9D2E);
            }
        });
    }

    private int right(GuiGraphics g, Minecraft mc, String text, int y) {
        g.drawString(mc.font, text, g.guiWidth() - mc.font.width(text) - 5, y, 0xFFFF9D2E, true);
        return y + 12;
    }

    private void key(GuiGraphics g, Minecraft mc, KeyMapping k, String name, int x, int y) {
        g.fill(x, y, x + 20, y + 20, k.isDown() ? 0xC0FF9D2E : 0x90000000);
        g.drawString(mc.font, name, x + 7, y + 6, 0xFFFFFFFF, true);
    }

    static void save() {
        Properties p = new Properties();
        on.forEach((k, v) -> p.setProperty(k, v.toString()));
        p.setProperty("macroText", macro);
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Visuals");
        } catch (IOException ignored) {
        }
    }

    private static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        on.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, v.toString())));
        macro = p.getProperty("macroText", macro);
    }
}
