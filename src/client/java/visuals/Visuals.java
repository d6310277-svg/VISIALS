package visuals;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;

public class Visuals implements ClientModInitializer {
    static final Map<String, Boolean> on = new LinkedHashMap<>();
    static KeyMapping menuKey, macroKey, zoomKey;
    private Integer oldFov;
    private boolean wasAttack, wasGround = true;
    private int ticks;
    private double[] death;
    static final int[] COLORS = {0xFF3C8CFF, 0xFFFF9D2E, 0xFFB45CFF, 0xFFFF4D6D, 0xFF35D07F};
    static int color, corner, sky, shape;
    public static int shaderSky;

    public static int skyColor() {
        if (shaderSky == 1) return 0xFF07162B;
        if (shaderSky == 2) return accent();
        if (shaderSky == 3) return 0xFF12042A;
        return 0;
    }
    public static final int[] handValues = new int[6];
    public static int swingMode;
    static final String[] HAND_NAMES = {"Поворот X", "Поворот Y", "Поворот Z", "Вбік", "Вгору/вниз", "Ближче/далі"};
    static final String[] SWINGS = {"звичайна", "рубка", "боковий", "оберт"};
    static final String[] SHADER_SKIES = {"звичайне", "сяйво", "колір меню", "космос"};
    static final String[] SHAPES = {"квадратики", "сніжинки", "сердечка"};
    static final String[] SKIES = {"звичайне", "день", "захід", "ніч"};
    private static final long[] TIMES = {0, 6000, 12800, 18000};

    static int accent() {
        return COLORS[Math.floorMod(color, COLORS.length)];
    }
    private final long start = System.currentTimeMillis();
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
                "Зум (C)", "Броня", "Пінг і час", "Напрямок", "Авто-спринт", "CPS",
                "Ефекти", "Швидкість", "Таймер сесії", "Таргет HUD", "Мало HP", "Хітмаркер",
                "Китайський капелюх", "Німб", "Шлейф", "Кола стрибка", "Частинки удару", "Напис", "Частинки світу",
                "Точка смерті", "Кулдауни", "Лічильник предметів", "Мало міцності", "Панель клавіш"})
            on.put(s, !s.equals("Fullbright") && !s.equals("Частинки світу"));
        load();
        installShader();
        Badge.start();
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
                if (on.get("Частинки удару")) {
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6;
                        world.addParticle(ParticleTypes.END_ROD, entity.getX(), entity.getY() + entity.getBbHeight() / 2,
                                entity.getZ(), Math.cos(a) * 0.12, 0.02, Math.sin(a) * 0.12);
                    }
                }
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
            cosmetics(mc);
            if (shaderSky == 1 && mc.level != null && !mc.isPaused()) {
                // aurora: two waving green ribbons above the player
                double time = System.currentTimeMillis() / 1500.0;
                for (int i = 0; i < 6; i++) {
                    double dx = mc.player.getRandom().nextDouble() * 40 - 20;
                    int band = i % 2;
                    mc.level.addParticle(new DustParticleOptions(band == 0 ? 0x30FF90 : 0x30C0FF, 3.0f),
                            mc.player.getX() + dx, mc.player.getY() + 18 + band * 3 + Math.sin(dx / 5 + time) * 2,
                            mc.player.getZ() - 14 + band * 28 + Math.cos(dx / 7 + time) * 3, 0, 0, 0);
                }
            }
            if (mc.player.isDeadOrDying()) death = new double[]{mc.player.getX(), mc.player.getZ()};
            if (sky > 0 && mc.level != null) mc.level.setTimeFromServer(mc.level.getGameTime(), TIMES[sky], false);
            if (on.get("Частинки світу") && mc.level != null && !mc.isPaused()) {
                var random = mc.player.getRandom();
                int count = shape == 0 ? 3 : ticks % 3 == 0 ? (shape == 1 ? 6 : 1) : 0;
                for (int i = 0; i < count; i++) {
                    double px = mc.player.getX() + random.nextDouble() * 20 - 10;
                    double py = mc.player.getY() + 0.5 + random.nextDouble() * 7;
                    double pz = mc.player.getZ() + random.nextDouble() * 20 - 10;
                    if (shape == 1) mc.level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, 0, -0.03, 0);
                    else if (shape == 2) mc.level.addParticle(ParticleTypes.HEART, px, py, pz, 0, 0, 0);
                    else mc.level.addParticle(new DustParticleOptions(accent() & 0xFFFFFF, 1.2f), px, py, pz, 0, 0, 0);
                }
            }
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
            int off = 0;
            if (on.get("Напис")) {
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
                String t = "RotxVisuals  •  " + mc.getFps() + " FPS  •  " + (info == null ? 0 : info.getLatency()) + " ms";
                int w = mc.font.width(t) + 28;
                int wx = corner % 2 == 0 ? 4 : g.guiWidth() - w - 4;
                int wy = corner < 2 ? 4 : g.guiHeight() - 20;
                Menu.round(g, wx, wy, w, 16, 0xE0121216);
                g.drawString(mc.font, "RV", wx + 5, wy + 4, accent(), true);
                g.drawString(mc.font, t, wx + 22, wy + 4, 0xFFFFFFFF, false);
                if (corner == 0) off = 20;
            }
            if (on.get("FPS і XYZ")) {
                String info = String.format("FPS: %d | XYZ: %.0f %.0f %.0f",
                        mc.getFps(), mc.player.getX(), mc.player.getY(), mc.player.getZ());
                g.fill(4, 4 + off, 10 + mc.font.width(info), 18 + off, 0x90000000);
                g.drawString(mc.font, info, 7, 7 + off, accent(), true);
            }
            if (on.get("Клавіші")) {
                key(g, mc, mc.options.keyUp, "W", 26, 24 + off);
                key(g, mc, mc.options.keyLeft, "A", 4, 46 + off);
                key(g, mc, mc.options.keyDown, "S", 26, 46 + off);
                key(g, mc, mc.options.keyRight, "D", 48, 46 + off);
            }
            if (on.get("Лічильник ударів") && System.currentTimeMillis() - lastHit < 3000) {
                g.drawString(mc.font, String.format("Удари: %d | %.1f бл.", hits, distance), 4, 72 + off, 0xFFFFFFFF, true);
            }
            int ry = on.get("Напис") && corner == 1 ? 24 : 4;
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
            if (on.get("Швидкість")) {
                double speed = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20;
                ry = right(g, mc, String.format("%.1f бл/с", speed), ry);
            }
            if (on.get("Таймер сесії")) {
                long sec = (System.currentTimeMillis() - start) / 1000;
                ry = right(g, mc, String.format("%02d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60), ry);
            }
            if (on.get("Таргет HUD") && mc.crosshairPickEntity instanceof LivingEntity t) {
                int tx = g.guiWidth() / 2 + 12, ty = g.guiHeight() / 2 + 12;
                float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
                g.fill(tx, ty, tx + 110, ty + 28, 0xD0151518);
                g.drawString(mc.font, t.getName(), tx + 5, ty + 5, 0xFFFFFFFF, true);
                g.fill(tx + 5, ty + 19, tx + 105, ty + 23, 0xFF404048);
                g.fill(tx + 5, ty + 19, tx + 5 + (int) (100 * part), ty + 23, accent());
            }
            if (on.get("Мало HP") && mc.player.getHealth() <= 8) {
                int w = g.guiWidth(), h = g.guiHeight();
                g.fill(0, 0, w, 3, 0x90FF2020);
                g.fill(0, h - 3, w, h, 0x90FF2020);
                g.fill(0, 3, 3, h - 3, 0x90FF2020);
                g.fill(w - 3, 3, w, h - 3, 0x90FF2020);
            }
            if (on.get("Хітмаркер") && System.currentTimeMillis() - lastHit < 200) {
                int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
                for (int i = 3; i < 7; i++)
                    for (int dx : new int[]{-i, i})
                        for (int dy : new int[]{-i, i}) g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, 0xFFFFFFFF);
            }
            if (on.get("Ефекти")) {
                List<String[]> rows = new ArrayList<>();
                for (var e : mc.player.getActiveEffects()) {
                    if (!e.isVisible()) continue;
                    int sec = e.getDuration() / 20;
                    rows.add(new String[]{e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1),
                            e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60)});
                }
                panel(g, mc, g.guiWidth() - 134, g.guiHeight() - 48 - rows.size() * 12, "Potions", rows);
            }
            int py = 90 + off;
            if (on.get("Кулдауни")) {
                List<String[]> rows = new ArrayList<>();
                float pearl = mc.player.getCooldowns().getCooldownPercent(new ItemStack(Items.ENDER_PEARL), 0);
                if (pearl > 0) rows.add(new String[]{"Pearl", (int) (pearl * 100) + "%"});
                long combat = 15000 - (System.currentTimeMillis() - lastHit);
                if (combat > 0) rows.add(new String[]{"Combat", "0:" + String.format("%02d", combat / 1000)});
                py = panel(g, mc, 4, py, "Cooldowns", rows);
            }
            if (on.get("Лічильник предметів")) {
                List<String[]> rows = new ArrayList<>();
                rows.add(new String[]{"Totem", count(mc, Items.TOTEM_OF_UNDYING)});
                rows.add(new String[]{"Pearl", count(mc, Items.ENDER_PEARL)});
                rows.add(new String[]{"Gapple", count(mc, Items.GOLDEN_APPLE)});
                py = panel(g, mc, 4, py, "Items", rows);
            }
            if (on.get("Панель клавіш")) {
                List<String[]> rows = new ArrayList<>();
                rows.add(new String[]{"Меню", menuKey.getTranslatedKeyMessage().getString()});
                rows.add(new String[]{"Зум", zoomKey.getTranslatedKeyMessage().getString()});
                rows.add(new String[]{"Макрос", macroKey.getTranslatedKeyMessage().getString()});
                panel(g, mc, 4, py, "Keys", rows);
            }
            if (on.get("Точка смерті") && death != null) {
                double dx = death[0] - mc.player.getX(), dz = death[1] - mc.player.getZ();
                double turn = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
                int side = Math.floorMod((int) Math.round(turn / 45), 8);
                String t = "Смерть " + (int) Math.hypot(dx, dz) + "m " + new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[side];
                int w = mc.font.width(t) + 12;
                Menu.round(g, g.guiWidth() / 2 - w / 2, 24, w, 16, 0xE0121216);
                g.drawCenteredString(mc.font, t, g.guiWidth() / 2, 28, accent());
            }
            if (on.get("Мало міцності")) {
                var held = mc.player.getMainHandItem();
                if (held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() < held.getMaxDamage() / 10)
                    g.drawCenteredString(mc.font, "Інструмент скоро зламається!", g.guiWidth() / 2, g.guiHeight() - 62, 0xFFFF5555);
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
                g.fill(x - 1, y - 1, x + 1, y + 1, accent());
            }
        });
    }

    private void cosmetics(Minecraft mc) {
        var p = mc.player;
        ticks++;
        boolean third = !mc.options.getCameraType().isFirstPerson();
        double x = p.getX(), y = p.getY(), z = p.getZ(), head = y + p.getBbHeight();
        if (third && ticks % 3 == 0 && on.get("Китайський капелюх")) {
            for (int i = 0; i < 4; i++) ring(mc, x, head + i * 0.09, z, 0.6 - i * 0.17, 24 - i * 5, accent() & 0xFFFFFF);
        }
        if (third && ticks % 3 == 0 && on.get("Німб")) ring(mc, x, head + 0.35, z, 0.3, 16, 0xFFE55C);
        double moved = Math.hypot(x - p.xo, z - p.zo);
        if (on.get("Шлейф") && moved > 0.05) dust(mc, x, y + 0.1, z, accent() & 0xFFFFFF);
        boolean ground = p.onGround();
        if (on.get("Кола стрибка") && wasGround && !ground && p.getDeltaMovement().y > 0) {
            ring(mc, x, p.yo + 0.05, z, 0.8, 40, accent() & 0xFFFFFF);
        }
        wasGround = ground;
    }

    private void ring(Minecraft mc, double x, double y, double z, double radius, int points, int color) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            dust(mc, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, color);
        }
    }

    private void dust(Minecraft mc, double x, double y, double z, int color) {
        mc.level.addParticle(new DustParticleOptions(color, 0.5f), x, y, z, 0, 0, 0);
    }

    private int panel(GuiGraphics g, Minecraft mc, int x, int y, String title, List<String[]> rows) {
        if (rows.isEmpty()) return y;
        int h = 18 + rows.size() * 12;
        Menu.round(g, x, y, 130, h, 0xE0121216);
        g.drawString(mc.font, title, x + 7, y + 5, accent(), false);
        for (int i = 0; i < rows.size(); i++) {
            int ry = y + 17 + i * 12;
            g.drawString(mc.font, rows.get(i)[0], x + 7, ry, 0xFFFFFFFF, false);
            g.drawString(mc.font, rows.get(i)[1], x + 123 - mc.font.width(rows.get(i)[1]), ry, 0xFFB0B0B8, false);
        }
        return y + h + 4;
    }

    private String count(Minecraft mc, Item item) {
        var inventory = mc.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).is(item)) total += inventory.getItem(i).getCount();
        return "x" + total;
    }

    private int right(GuiGraphics g, Minecraft mc, String text, int y) {
        g.drawString(mc.font, text, g.guiWidth() - mc.font.width(text) - 5, y, accent(), true);
        return y + 12;
    }

    private void key(GuiGraphics g, Minecraft mc, KeyMapping k, String name, int x, int y) {
        g.fill(x, y, x + 20, y + 20, k.isDown() ? accent() & 0xC0FFFFFF : 0x90000000);
        g.drawString(mc.font, name, x + 7, y + 6, 0xFFFFFFFF, true);
    }

    private static void installShader() {
        Path dir = FabricLoader.getInstance().getGameDir().resolve("shaderpacks").resolve("RotxVisuals").resolve("shaders");
        try (InputStream in = Visuals.class.getResourceAsStream("/RotxVisuals.zip")) {
            if (in == null) return;
            Files.createDirectories(dir);
            ZipInputStream zip = new ZipInputStream(in);
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.isDirectory()) continue;
                String code = new String(zip.readAllBytes(), StandardCharsets.UTF_8)
                        .replace("#define SKY 0", "#define SKY " + shaderSky)
                        .replace("#define TINT 0", "#define TINT " + Math.floorMod(color, COLORS.length));
                Files.writeString(dir.resolve(Path.of(e.getName()).getFileName().toString()), code);
            }
        } catch (IOException ignored) {
        }
    }

    // Iris is optional, so it is reached by reflection
    private static Object irisConfig() throws ReflectiveOperationException {
        Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
        Object iris = api.getMethod("getInstance").invoke(null);
        return api.getMethod("getConfig").invoke(iris);
    }

    static String shaderState() {
        try {
            Object c = irisConfig();
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
            return (Boolean) type.getMethod("areShadersEnabled").invoke(c) ? "увімк" : "вимк";
        } catch (ReflectiveOperationException e) {
            return "нема Iris";
        }
    }

    static void toggleShaders() {
        try {
            Object c = irisConfig();
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
            boolean enabled = (Boolean) type.getMethod("areShadersEnabled").invoke(c);
            type.getMethod("setShadersEnabledAndApply", boolean.class).invoke(c, !enabled);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    static void writeShaderOptions() {
        boolean enabled = shaderState().equals("увімк");
        if (enabled) toggleShaders();
        installShader();
        if (enabled) toggleShaders();
    }

    static void save() {
        Properties p = new Properties();
        on.forEach((k, v) -> p.setProperty(k, v.toString()));
        p.setProperty("macroText", macro);
        p.setProperty("color", String.valueOf(color));
        p.setProperty("corner", String.valueOf(corner));
        p.setProperty("sky", String.valueOf(sky));
        p.setProperty("shape", String.valueOf(shape));
        p.setProperty("swing", String.valueOf(swingMode));
        for (int i = 0; i < 6; i++) p.setProperty("hand" + i, String.valueOf(handValues[i]));
        p.setProperty("shaderSky", String.valueOf(shaderSky));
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
        try {
            color = Integer.parseInt(p.getProperty("color", "0"));
            corner = Math.floorMod(Integer.parseInt(p.getProperty("corner", "0")), 4);
            sky = Math.floorMod(Integer.parseInt(p.getProperty("sky", "0")), 4);
            shape = Math.floorMod(Integer.parseInt(p.getProperty("shape", "0")), 3);
            swingMode = Math.floorMod(Integer.parseInt(p.getProperty("swing", "0")), 4);
            for (int i = 0; i < 6; i++) handValues[i] = Integer.parseInt(p.getProperty("hand" + i, "0"));
            shaderSky = Math.floorMod(Integer.parseInt(p.getProperty("shaderSky", "0")), 4);
        } catch (NumberFormatException ignored) {
        }
    }
}
