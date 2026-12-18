package dev.droidhorizon.mixin;

import dev.droidhorizon.DroidHorizonClient;
import dev.droidhorizon.DroidHorizonConfig;
import dev.droidhorizon.FakeChunkCache;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {
    @Inject(method = "getClampedViewDistance", at = @At("RETURN"), cancellable = true, require = 1)
    private void droidhorizon$extend(CallbackInfoReturnable<Integer> cir) {
        DroidHorizonClient.hit("GameOptions.getClampedViewDistance");
        int real = cir.getReturnValue();
        FakeChunkCache.setRealDistance(real);
        DroidHorizonConfig cfg = DroidHorizonConfig.get();
        if (cfg.enabled && cfg.maxFakeRenderDistance > real) {
            cir.setReturnValue(cfg.maxFakeRenderDistance);
        }
    }
}
