package dev.droidhorizon.mixin;

import dev.droidhorizon.DroidHorizonClient;
import dev.droidhorizon.DroidHorizonConfig;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Pushes the terrain fog ramp past the last rendered chunk by changing the INPUT of
 * vanilla's fog maths, so Sodium / Iris (which read the result) see the same values.
 */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @ModifyVariable(method = "applyFog", at = @At("HEAD"), argsOnly = true, index = 2, require = 1)
    private static float droidhorizon$pushFogOut(float viewDistance, Camera camera,
            BackgroundRenderer.FogType fogType, float unusedViewDistance,
            boolean thickFog, float tickDelta) {
        DroidHorizonClient.hit("BackgroundRenderer.applyFog");
        DroidHorizonConfig cfg = DroidHorizonConfig.get();
        boolean terrain = fogType == BackgroundRenderer.FogType.FOG_TERRAIN;
        boolean push = cfg.enabled && cfg.disableHorizonFog && terrain && !thickFog
                && camera.getSubmersionType() == CameraSubmersionType.NONE;
        if (push) {
            Entity e = camera.getFocusedEntity();
            if (e instanceof LivingEntity le
                    && (le.hasStatusEffect(StatusEffects.BLINDNESS) || le.hasStatusEffect(StatusEffects.DARKNESS))) {
                push = false;
            }
        }
        if (terrain) DroidHorizonClient.fogPushed = push;
        // vanilla: fogEnd = d, fogStart = d - clamp(d/10, 4, 64). With d = R + 96, start >= R.
        return push ? viewDistance + 96.0F : viewDistance;
    }
}
