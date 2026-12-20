package net.rubyhorizon.badblocks.fabric.mixin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.rubyhorizon.badblocks.fabric.client.Streamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Display.TextDisplay.class)
abstract class BubbleMask {
    @Inject(method="getText",at=@At("RETURN"),cancellable=true)
    private void badblocks$mask(CallbackInfoReturnable<Component> result){
        if(((Display.TextDisplay)(Object)this).level().isClientSide())
            result.setReturnValue(Streamer.filter(result.getReturnValue()));
    }
}