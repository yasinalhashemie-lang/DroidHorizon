package dev.droidhorizon.mixin;

import dev.droidhorizon.DroidHorizonClient;
import dev.droidhorizon.DroidHorizonConfig;
import net.minecraft.client.world.ClientChunkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientChunkManager.class)
public abstract class ClientChunkManagerMixin {
    @Inject(method = "getChunkMapRadius", at = @At("RETURN"), cancellable = true, require = 1)
    private static void droidhorizon$biggerMap(int loadDistance, CallbackInfoReturnable<Integer> cir) {
        DroidHorizonClient.hit("ClientChunkManager.getChunkMapRadius");
        DroidHorizonConfig cfg = DroidHorizonConfig.get();
        if (cfg.enabled) {
            cir.setReturnValue(Math.max(cir.getReturnValue(), cfg.maxFakeRenderDistance + 3));
        }
    }
}
