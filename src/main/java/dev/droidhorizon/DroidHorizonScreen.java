package dev.droidhorizon;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

public class DroidHorizonScreen extends Screen {
    private final Screen parent;
    private final DroidHorizonConfig cfg = DroidHorizonConfig.get();
    private final boolean oldEnabled = cfg.enabled;
    private final int oldDistance = cfg.maxFakeRenderDistance;
    private final boolean oldFog = cfg.disableHorizonFog;

    public DroidHorizonScreen(Screen parent) {
        super(Text.literal("DroidHorizon"));
        this.parent = parent;
    }

    private static Text onOff(String name, boolean value) {
        return Text.literal(name + ": " + (value ? "ON" : "OFF"));
    }

    @Override
    protected void init() {
        int w = 220;
        int x = this.width / 2 - w / 2;
        int y = Math.max(40, this.height / 4 - 10);

        addDrawableChild(ButtonWidget.builder(onOff("Enabled", cfg.enabled), b -> {
            cfg.enabled = !cfg.enabled;
            b.setMessage(onOff("Enabled", cfg.enabled));
        }).dimensions(x, y, w, 20).build());

        addDrawableChild(ButtonWidget.builder(onOff("Remove horizon fog", cfg.disableHorizonFog), b -> {
            cfg.disableHorizonFog = !cfg.disableHorizonFog;
            b.setMessage(onOff("Remove horizon fog", cfg.disableHorizonFog));
        }).dimensions(x, y + 24, w, 20).build());

        addDrawableChild(ButtonWidget.builder(onOff("Status line (debug)", cfg.debugHud), b -> {
            cfg.debugHud = !cfg.debugHud;
            b.setMessage(onOff("Status line (debug)", cfg.debugHud));
        }).dimensions(x, y + 48, w, 20).build());

        addDrawableChild(new IntSlider(x, y + 72, w, 20, "Max fake distance (chunks)", 2, 64, 1,
                cfg.maxFakeRenderDistance, v -> cfg.maxFakeRenderDistance = v));

        addDrawableChild(new IntSlider(x, y + 96, w, 20, "Max cached chunks", 64, 16384, 64,
                cfg.maxCachedChunks, v -> cfg.maxCachedChunks = v));

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x, y + 128, w, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Rejoin the world after raising the distance"), this.width / 2, this.height - 24, 0xAAAAAA);
    }

    @Override
    public void close() {
        cfg.save();
        if (cfg.enabled != oldEnabled || cfg.maxFakeRenderDistance != oldDistance || cfg.disableHorizonFog != oldFog) {
            DroidHorizonClient.applyChanges(this.client);
        }
        this.client.setScreen(parent);
    }

    private static final class IntSlider extends SliderWidget {
        private final String label;
        private final int min, max, step;
        private final IntConsumer setter;

        IntSlider(int x, int y, int w, int h, String label, int min, int max, int step, int value, IntConsumer setter) {
            super(x, y, w, h, Text.empty(), (value - min) / (double) (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.setter = setter;
            updateMessage();
        }

        private int current() {
            double raw = min + this.value * (max - min);
            int v = (int) (Math.round(raw / step) * step);
            return Math.max(min, Math.min(max, v));
        }

        @Override
        protected void updateMessage() {
            if (label == null) return;
            setMessage(Text.literal(label + ": " + current()));
        }

        @Override
        protected void applyValue() {
            setter.accept(current());
        }
    }
}
