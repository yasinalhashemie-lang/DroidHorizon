package dev.droidhorizon.mixin;

import dev.droidhorizon.DroidHorizonClient;
import dev.droidhorizon.FakeChunkCache;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.UnloadChunkS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "onUnloadChunk", at = @At("HEAD"), cancellable = true, require = 1)
    private void droidhorizon$retain(UnloadChunkS2CPacket packet, CallbackInfo ci) {
        DroidHorizonClient.hit("ClientPlayNetworkHandler.onUnloadChunk");
        if (FakeChunkCache.tryRetain(packet)) {
            ci.cancel();
        }
    }
}
