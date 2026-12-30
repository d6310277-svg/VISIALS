package visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    private static final String[] TABS = {"Visuals", "HUD", "Utils", "Hand"};
    private static final String[][] ITEMS = {
            {"Fullbright", "Приціл", "Зум (C)", "Хітмаркер", "Мало HP",
                    "Китайський капелюх", "Німб", "Шлейф", "Кола стрибка", "Частинки удару", "Частинки світу", "Небо", "Форма", "Шейдери", "Шейдер-небо"},
            {"FPS і XYZ", "Клавіші", "Лічильник ударів", "Броня", "Пінг і час", "Напрямок", "CPS",
                    "Ефекти", "Швидкість", "Таймер сесії", "Таргет HUD", "Напис"},
            {"Макрос", "Авто-спринт", "Точка смерті", "Кулдауни", "Лічильник предметів",
                    "Мало міцності", "Панель клавіш"},
            {}};
    private static int tab;
    private static int moveX, moveY;
    private boolean dragging;
    private double dragX, dragY;
    private EditBox box;

    public Menu() {
        super(Component.literal("RotxVisuals"));
    }

    @Override
    protected void init() {
        box = new EditBox(font, width / 2 - 142 + moveX, height / 2 + 80 + moveY, 284, 18, Component.literal("Макрос"));
        box.setMaxLength(256);
        box.setValue(Visuals.macro);
        box.setResponder(text -> Visuals.macro = text);
        box.visible = tab == 2;
        addRenderableWidget(box);
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 150 + moveX, y = height / 2 - 100 + moveY;
        round(g, x, y, 300, 260, 0xF0161618);
        round(g, x + 8, y + 8, 5, 5, 0xFFFF5F57);
        round(g, x + 246, y + 8, 12, 12, Visuals.accent());
        round(g, x + 264, y + 6, 30, 16, 0xFF38383E);
        g.drawCenteredString(font, "Кут", x + 279, y + 10, 0xFFFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 66 + i * 44;
            if (i == tab) round(g, tx, y + 6, 42, 16, 0xFF38383E);
            g.drawCenteredString(font, TABS[i], tx + 21, y + 10, i == tab ? 0xFFFFFFFF : 0xFF909098);
        }
        for (int i = 0; i < ITEMS[tab].length; i++) {
            int rx = x + 8 + i % 2 * 144, ry = y + 30 + i / 2 * 27;
            round(g, rx, ry, 140, 23, 0xFF242428);
            if (ITEMS[tab][i].equals("Небо")) {
                g.drawString(font, "Небо: " + Visuals.SKIES[Visuals.sky], rx + 7, ry + 8, Visuals.accent(), false);
                continue;
            }
            if (ITEMS[tab][i].equals("Форма")) {
                g.drawString(font, Visuals.SHAPES[Visuals.shape], rx + 7, ry + 8, Visuals.accent(), false);
                continue;
            }
            if (ITEMS[tab][i].equals("Шейдери")) {
                g.drawString(font, "Шейдери: " + Visuals.shaderState(), rx + 7, ry + 8, Visuals.accent(), false);
                continue;
            }
            if (ITEMS[tab][i].equals("Шейдер-небо")) {
                g.drawString(font, "Небо+: " + Visuals.SHADER_SKIES[Visuals.shaderSky], rx + 7, ry + 8, Visuals.accent(), false);
                continue;
            }
            boolean active = Visuals.on.get(ITEMS[tab][i]);
            g.drawString(font, ITEMS[tab][i], rx + 7, ry + 8, 0xFFFFFFFF, false);
            round(g, rx + 112, ry + 6, 22, 11, active ? Visuals.accent() : 0xFF4A4A52);
            round(g, rx + (active ? 124 : 113), ry + 7, 9, 9, 0xFFFFFFFF);
        }
        if (tab == 3) {
            for (int i = 0; i < 8; i++) {
                int ry = y + 30 + i * 27;
                round(g, x + 8, ry, 284, 23, 0xFF242428);
                if (i < 6) {
                    g.drawString(font, "<", x + 18, ry + 8, Visuals.accent(), false);
                    g.drawString(font, ">", x + 278, ry + 8, Visuals.accent(), false);
                    int value = Visuals.handValues[i] * (i < 3 ? 15 : 5);
                    g.drawCenteredString(font, Visuals.HAND_NAMES[i] + ": " + value, x + 150, ry + 8, 0xFFFFFFFF);
                } else {
                    String t = i == 6 ? "Анімація удару: " + Visuals.SWINGS[Visuals.swingMode] : "Скинути руку";
                    g.drawCenteredString(font, t, x + 150, ry + 8, 0xFFFFFFFF);
                }
            }
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int x = width / 2 - 150 + moveX, y = height / 2 - 100 + moveY;
        double mx = event.x(), my = event.y();
        if (my >= y + 6 && my < y + 24 && mx >= x + 244 && mx < x + 260) {
            Visuals.color = (Visuals.color + 1) % Visuals.COLORS.length;
            if (Visuals.shaderSky == 2) Visuals.writeShaderOptions();
            return true;
        }
        if (my >= y + 6 && my < y + 22 && mx >= x + 264 && mx < x + 294) {
            Visuals.corner = (Visuals.corner + 1) % 4;
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 66 + i * 44;
            if (mx >= tx && mx < tx + 42 && my >= y + 6 && my < y + 22) {
                tab = i;
                box.visible = tab == 2;
                return true;
            }
        }
        if (tab == 3 && mx >= x + 8 && mx < x + 292) {
            for (int i = 0; i < 8; i++) {
                int ry = y + 30 + i * 27;
                if (my < ry || my >= ry + 23) continue;
                if (i < 6) {
                    int step = mx < x + 150 ? -1 : 1;
                    int limit = i < 3 ? 12 : 10;
                    Visuals.handValues[i] = Math.max(-limit, Math.min(limit, Visuals.handValues[i] + step));
                } else if (i == 6) {
                    Visuals.swingMode = (Visuals.swingMode + 1) % Visuals.SWINGS.length;
                } else {
                    java.util.Arrays.fill(Visuals.handValues, 0);
                    Visuals.swingMode = 0;
                }
                return true;
            }
        }
        for (int i = 0; i < ITEMS[tab].length; i++) {
            int rx = x + 8 + i % 2 * 144, ry = y + 30 + i / 2 * 27;
            if (mx >= rx && mx < rx + 140 && my >= ry && my < ry + 23) {
                if (ITEMS[tab][i].equals("Небо")) Visuals.sky = (Visuals.sky + 1) % Visuals.SKIES.length;
                else if (ITEMS[tab][i].equals("Форма")) Visuals.shape = (Visuals.shape + 1) % Visuals.SHAPES.length;
                else if (ITEMS[tab][i].equals("Шейдери")) Visuals.toggleShaders();
                else if (ITEMS[tab][i].equals("Шейдер-небо")) {
                    Visuals.shaderSky = (Visuals.shaderSky + 1) % Visuals.SHADER_SKIES.length;
                    Visuals.writeShaderOptions();
                }
                else Visuals.on.put(ITEMS[tab][i], !Visuals.on.get(ITEMS[tab][i]));
                return true;
            }
        }
        if (mx >= x && mx < x + 300 && my >= y && my < y + 28) {
            dragging = true;
            dragX = mx - moveX;
            dragY = my - moveY;
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        moveX = (int) (event.x() - dragX);
        moveY = (int) (event.y() - dragY);
        box.setX(width / 2 - 142 + moveX);
        box.setY(height / 2 + 80 + moveY);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Visuals.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        Visuals.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
