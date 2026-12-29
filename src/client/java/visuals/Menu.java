package visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    private static final String[] TABS = {"Visuals", "HUD", "Utilities"};
    private static final String[][] ITEMS = {
            {"Fullbright", "Приціл", "Зум (C)", "Хітмаркер", "Мало HP",
                    "Китайський капелюх", "Німб", "Шлейф", "Кола стрибка", "Частинки удару"},
            {"FPS і XYZ", "Клавіші", "Лічильник ударів", "Броня", "Пінг і час", "Напрямок", "CPS",
                    "Ефекти", "Швидкість", "Таймер сесії", "Таргет HUD"},
            {"Макрос", "Авто-спринт"}};
    private static int tab;
    private EditBox box;

    public Menu() {
        super(Component.literal("Visuals"));
    }

    @Override
    protected void init() {
        box = new EditBox(font, width / 2 - 142, height / 2 + 30, 284, 18, Component.literal("Макрос"));
        box.setMaxLength(256);
        box.setValue(Visuals.macro);
        box.setResponder(text -> Visuals.macro = text);
        box.visible = tab == 2;
        addRenderableWidget(box);
    }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 150, y = height / 2 - 100;
        round(g, x, y, 300, 200, 0xF0161618);
        round(g, x + 8, y + 8, 5, 5, 0xFFFF5F57);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 66 + i * 58;
            if (i == tab) round(g, tx, y + 6, 54, 16, 0xFF38383E);
            g.drawCenteredString(font, TABS[i], tx + 27, y + 10, i == tab ? 0xFFFFFFFF : 0xFF909098);
        }
        for (int i = 0; i < ITEMS[tab].length; i++) {
            int rx = x + 8 + i % 2 * 144, ry = y + 30 + i / 2 * 27;
            boolean active = Visuals.on.get(ITEMS[tab][i]);
            round(g, rx, ry, 140, 23, 0xFF242428);
            g.drawString(font, ITEMS[tab][i], rx + 7, ry + 8, 0xFFFFFFFF, false);
            round(g, rx + 112, ry + 6, 22, 11, active ? 0xFF3C8CFF : 0xFF4A4A52);
            round(g, rx + (active ? 124 : 113), ry + 7, 9, 9, 0xFFFFFFFF);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int x = width / 2 - 150, y = height / 2 - 100;
        double mx = event.x(), my = event.y();
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 66 + i * 58;
            if (mx >= tx && mx < tx + 54 && my >= y + 6 && my < y + 22) {
                tab = i;
                box.visible = tab == 2;
                return true;
            }
        }
        for (int i = 0; i < ITEMS[tab].length; i++) {
            int rx = x + 8 + i % 2 * 144, ry = y + 30 + i / 2 * 27;
            if (mx >= rx && mx < rx + 140 && my >= ry && my < ry + 23) {
                Visuals.on.put(ITEMS[tab][i], !Visuals.on.get(ITEMS[tab][i]));
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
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
