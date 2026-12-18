package dev.droidhorizon;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class DroidHorizonClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("DroidHorizon");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    /** Set by the fog mixin: true while the terrain fog is being pushed out. */
    public static volatile boolean fogPushed;

    private static KeyBinding openKey;
    private static KeyBinding toggleKey;

    /** Logs once per hook, so latest.log proves a mixin really ran. */
    public static void hit(String name) {
        if (!SEEN.contains(name) && SEEN.add(name)) {
            LOGGER.info("mixin hook active: {}", name);
        }
    }

    @Override
    public void onInitializeClient() {
        DroidHorizonConfig c = DroidHorizonConfig.get();
        LOGGER.info("DroidHorizon loaded: enabled={}, maxFakeRenderDistance={}, maxCachedChunks={}, disableHorizonFog={}",
                c.enabled, c.maxFakeRenderDistance, c.maxCachedChunks, c.disableHorizonFog);

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.droidhorizon.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.droidhorizon"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.droidhorizon.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.droidhorizon"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                mc.setScreen(new DroidHorizonScreen(mc.currentScreen));
            }
            while (toggleKey.wasPressed()) {
                DroidHorizonConfig cfg = DroidHorizonConfig.get();
                cfg.enabled = !cfg.enabled;
                cfg.save();
                applyChanges(mc);
                if (mc.player != null) {
                    mc.player.sendMessage(Text.literal("DroidHorizon: " + (cfg.enabled ? "ON" : "OFF")), true);
                }
            }
        });

        HudRenderCallback.EVENT.register(DroidHorizonClient::renderHud);
    }

    /** Make the renderer pick up new distance / fog settings. */
    public static void applyChanges(MinecraftClient mc) {
        if (mc.world != null && mc.worldRenderer != null) {
            mc.worldRenderer.reload();
        }
    }

    private static void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        DroidHorizonConfig c = DroidHorizonConfig.get();
        if (!c.debugHud) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.options.hudHidden) return;
        String line = "DH " + (c.enabled ? "ON" : "OFF")
                + " | real " + FakeChunkCache.realDistance()
                + " | draw " + mc.options.getClampedViewDistance()
                + " | cached " + FakeChunkCache.cachedCount() + "/" + c.maxCachedChunks
                + " | fog " + (fogPushed ? "pushed" : "vanilla");
        ctx.drawTextWithShadow(mc.textRenderer, line, 4, 4, 0xFFFFFF);
    }
}
