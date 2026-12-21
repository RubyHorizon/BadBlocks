package net.rubyhorizon.badblocks.fabric.mixin;

import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.WritableRegistry;
import net.rubyhorizon.badblocks.fabric.BlockEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The living block's animated geometry is supplied by its block displays. */
@Mixin(EntityRenderers.class)
abstract class BlockRendererRegistration {
    @Inject(method="bootstrap",at=@At("TAIL"))
    private static void badblocks$register(WritableRegistry<EntityRendererProvider<?>> registry,CallbackInfo ci){
        EntityRenderers.register(registry,BlockEntities.LIVING_BLOCK,NoopRenderer::new);
    }
}
