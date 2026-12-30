package saki.autofisht;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AutoFishTConfigScreen extends Screen {
    private final Screen parent;
    private final AutoFishTConfig cfg = AutoFishTConfig.get();

    public AutoFishTConfigScreen(Screen parent) {
        super(Component.literal("AutoFishT Config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 200;
        int h = 20;
        int x = width / 2 - w / 2;
        int y = height / 2 - 40;

        addRenderableWidget(Button.builder(label("Jump", cfg.jumpEnabled), b -> {
            cfg.jumpEnabled = !cfg.jumpEnabled;
            b.setMessage(label("Jump", cfg.jumpEnabled));
        }).bounds(x, y, w, h).build());

        addRenderableWidget(Button.builder(label("Spin 360", cfg.spin360Enabled), b -> {
            cfg.spin360Enabled = !cfg.spin360Enabled;
            b.setMessage(label("Spin 360", cfg.spin360Enabled));
        }).bounds(x, y + 25, w, h).build());

        addRenderableWidget(Button.builder(label("No Look", cfg.noLookEnabled), b -> {
            cfg.noLookEnabled = !cfg.noLookEnabled;
            b.setMessage(label("No Look", cfg.noLookEnabled));
        }).bounds(x, y + 50, w, h).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 85, w, h).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, title, width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        cfg.save();
        Minecraft.getInstance().setScreenAndShow(parent);
    }
}
