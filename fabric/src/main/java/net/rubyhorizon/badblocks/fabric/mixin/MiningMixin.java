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
    @Shadow @Final protected ServerPlayer player;
    @Inject(method="handleBlockBreakAction",at=@At("HEAD"),cancellable=true)
    private void badblocks$bedrock(BlockPos pos,Action action,Direction face,int limit,int seq,CallbackInfo ci){
        if(action==Action.START_DESTROY_BLOCK&&pos.getY()<=limit&&BadBlocks.game!=null&&BadBlocks.game.tap(player,pos))ci.cancel();
    }
    @Unique private net.minecraft.world.level.block.state.BlockState badblocks$state;
    @Inject(method="destroyBlock",at=@At("HEAD"),cancellable=true)
    private void badblocks$check(BlockPos pos,CallbackInfoReturnable<Boolean> ci){
        badblocks$state=player.level().getBlockState(pos);
        if(BadBlocks.game!=null&&BadBlocks.game.start(player,pos))ci.setReturnValue(false);
    }
    @Inject(method="destroyBlock",at=@At("RETURN"))
    private void badblocks$finish(BlockPos pos,CallbackInfoReturnable<Boolean> ci){
        if(BadBlocks.game!=null&&ci.getReturnValue()&&badblocks$state!=null){
            BadBlocks.game.broken(player,pos,badblocks$state);
            BadBlocks.game.forget(new Game.Key(player.level(),pos));
        }
    }
}
