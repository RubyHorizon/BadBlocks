package net.rubyhorizon.badblocks.fabric.mixin;
import net.rubyhorizon.badblocks.fabric.*;

import net.minecraft.server.level.*;
import net.minecraft.core.*;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ServerPlayerGameMode.class)
abstract class MiningMixin {
    @Unique private BlockPos badblocks$blocked;
    @Shadow @Final protected ServerPlayer player;
    @Inject(method="handleBlockBreakAction",at=@At("HEAD"),cancellable=true)
    private void badblocks$start(BlockPos pos,Action action,Direction face,int limit,int seq,CallbackInfo ci){
        if(BadBlocks.game==null)return;
        if(action==Action.START_DESTROY_BLOCK){
            badblocks$blocked=null;
            if(pos.getY()<=limit&&BadBlocks.game.start(player,pos)){
                badblocks$blocked=pos.immutable();
                ci.cancel();
            }
        }else if(pos.equals(badblocks$blocked)){
            if(action==Action.ABORT_DESTROY_BLOCK){
                BadBlocks.game.cancel(player);
                badblocks$blocked=null;
            }
            ci.cancel();
        }
    }
    @Inject(method="destroyBlock",at=@At("HEAD"),cancellable=true)
    private void badblocks$check(BlockPos pos,CallbackInfoReturnable<Boolean> ci){
        if(BadBlocks.game!=null&&!BadBlocks.game.canMine(player,pos))ci.setReturnValue(false);
    }
    @Inject(method="destroyBlock",at=@At("RETURN"))
    private void badblocks$finish(BlockPos pos,CallbackInfoReturnable<Boolean> ci){
        if(BadBlocks.game!=null&&ci.getReturnValue())BadBlocks.game.forget(new Game.Key(player.level(),pos));
    }
}
