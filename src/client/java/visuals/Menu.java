package visuals;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    public Menu() {
        super(Component.literal("Visuals"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 75, y = height / 2 - 24;
        addRenderableWidget(Button.builder(label("FPS і координати", Visuals.showInfo), b -> {
            Visuals.showInfo = !Visuals.showInfo;
            b.setMessage(label("FPS і координати", Visuals.showInfo));
        }).bounds(x, y, 150, 20).build());
        addRenderableWidget(Button.builder(label("Клавіші", Visuals.showKeys), b -> {
            Visuals.showKeys = !Visuals.showKeys;
            b.setMessage(label("Клавіші", Visuals.showKeys));
        }).bounds(x, y + 24, 150, 20).build());
        EditBox box = new EditBox(font, x, y + 48, 150, 20, Component.literal("Макрос"));
        box.setMaxLength(256);
        box.setValue(Visuals.macro);
        box.setResponder(text -> Visuals.macro = text);
        addRenderableWidget(box);
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + (on ? ": увімк" : ": вимк"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFF9D2E);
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
    public boolean isPauseScreen() {
        return false;
    }
}
