package dev.practice.crystal;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

class MenuScreen extends Screen {
    private KeyMapping rebinding;

    MenuScreen() { super(Component.literal("Crystal Practice")); }

    @Override
    protected void init() {
        Config c = CrystalPractice.config;
        int l = width / 2 - 155, r = width / 2 + 5, y = 32;
        button(l, y, () -> "Anchor feature: " + onOff(c.anchorEnabled), () -> c.anchorEnabled = !c.anchorEnabled);
        button(l, y + 22, () -> "Auto charge: " + onOff(c.charge), () -> c.charge = !c.charge);
        button(l, y + 44, () -> "Front glowstone: " + onOff(c.shield), () -> c.shield = !c.shield);
        slider(l, y + 66, "Anchor delay (ticks)", 1, 20, c.anchorDelay, v -> c.anchorDelay = v);
        keyButton(l, y + 88, "Menu", CrystalPractice.menuKey);
        keyButton(l, y + 110, "Anchor", CrystalPractice.anchorKey);
        keyButton(l, y + 132, "Practice", CrystalPractice.practiceKey);

        button(r, y, () -> "Scenario: " + c.scenario, () ->
                c.scenario = Config.Scenario.values()[(c.scenario.ordinal() + 1) % 3]);
        slider(r, y + 22, "Positions", 1, 8, c.count, v -> c.count = v);
        slider(r, y + 44, "Radius", 2, 4, c.radius, v -> c.radius = v);
        slider(r, y + 66, "Spawn interval (ticks)", 1, 40, c.interval, v -> c.interval = v);
        slider(r, y + 88, "Respawn delay (ticks)", 1, 100, c.respawn, v -> c.respawn = v);
        button(r, y + 110, () -> "Start / stop practice", () -> {
            if (CrystalPractice.allowed(minecraft)) {
                CrystalPractice.togglePractice(minecraft);
                onClose();
            }
        });
        button(r, y + 132, () -> "Save and close", this::onClose);
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private void button(int x, int y, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(x, y, 150, 20).build());
    }

    private void keyButton(int x, int y, String name, KeyMapping key) {
        button(x, y, () -> name + " key: " + (rebinding == key ? "press..." : key.getTranslatedKeyMessage().getString()),
                () -> rebinding = key);
    }

    private void slider(int x, int y, String name, int min, int max, int now, IntConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x, y, 150, 20,
                Component.literal(name + ": " + now), (now - min) / (double) (max - min)) {
            private int get() { return min + (int) Math.round(value * (max - min)); }
            @Override protected void updateMessage() { setMessage(Component.literal(name + ": " + get())); }
            @Override protected void applyValue() { set.accept(get()); }
        });
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (rebinding != null) {
            if (!event.isEscape()) {
                rebinding.setKey(InputConstants.getKey(event));
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            rebinding = null;
            rebuildWidgets();
            return true;
        }
        if (CrystalPractice.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(width / 2 - 165, 8, width / 2 + 165, 192, 0xC0101018);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFB080FF);
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        CrystalPractice.config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
