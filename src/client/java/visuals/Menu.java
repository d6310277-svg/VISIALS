package visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    private static final String[] TITLES = {"Візуал", "HUD", "Утиліти"};
    private static final String[][] ITEMS = {
            {"Fullbright", "Приціл", "Зум (C)"},
            {"FPS і XYZ", "Клавіші", "Лічильник ударів", "Броня", "Пінг і час", "Напрямок"},
            {"Макрос", "Авто-спринт", "CPS"}};

    public Menu() {
        super(Component.literal("Visuals"));
    }

    @Override
    protected void init() {
        EditBox box = new EditBox(font, width / 2 - 75, height / 2 + 100, 150, 18, Component.literal("Макрос"));
        box.setMaxLength(256);
        box.setValue(Visuals.macro);
        box.setResponder(text -> Visuals.macro = text);
        addRenderableWidget(box);
    }

    private int left(int column) {
        return width / 2 - 158 + column * 108;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int top = height / 2 - 70;
        for (int c = 0; c < 3; c++) {
            int x = left(c);
            g.fill(x, top, x + 100, top + 160, 0xE0121218);
            g.fill(x, top, x + 100, top + 2, 0xFFFF9D2E);
            g.drawCenteredString(font, TITLES[c], x + 50, top + 8, 0xFFFFFFFF);
            for (int i = 0; i < ITEMS[c].length; i++) {
                int y = top + 24 + i * 22;
                boolean active = Visuals.on.get(ITEMS[c][i]);
                g.fill(x + 3, y, x + 97, y + 19, active ? 0xC0FF9D2E : 0x60404048);
                g.drawCenteredString(font, ITEMS[c][i], x + 50, y + 6, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int top = height / 2 - 70;
        for (int c = 0; c < 3; c++) {
            for (int i = 0; i < ITEMS[c].length; i++) {
                int x = left(c) + 3, y = top + 24 + i * 22;
                if (event.x() >= x && event.x() < x + 94 && event.y() >= y && event.y() < y + 19) {
                    Visuals.on.put(ITEMS[c][i], !Visuals.on.get(ITEMS[c][i]));
                    return true;
                }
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
