package dev.droidhorizon.mixin;

import dev.droidhorizon.FakeChunkCache;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No block entity rendering (chests, signs, banners...) beyond the real render distance. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private void droidhorizon$skipFar(BlockEntity blockEntity, float tickDelta, MatrixStack matrices,
                                      VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (FakeChunkCache.isBeyondReal(blockEntity.getPos())) {
            ci.cancel();
        }
    }
}
