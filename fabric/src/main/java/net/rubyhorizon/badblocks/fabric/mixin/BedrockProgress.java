package net.rubyhorizon.badblocks.fabric.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.rubyhorizon.badblocks.fabric.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BedrockProgress {
    @Inject(method="getDestroyProgress",at=@At("HEAD"),cancellable=true)
    private void badblocks$progress(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir){
        if((Object)this!=Blocks.BEDROCK.defaultBlockState()||!Game.hoe(player)||player.isCreative())return;
        if(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer){
            if(BadBlocks.game==null||!BadBlocks.game.canMine(serverPlayer,pos))return;
        }else if(!Game.clientPermit(player,pos))return;
        // A hoe on leaves has the same tier speed as a pickaxe on obsidian.
        float speed=player.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState());
        cir.setReturnValue(speed/Blocks.OBSIDIAN.defaultBlockState().getDestroySpeed(level,pos)/30f);
    }
}
