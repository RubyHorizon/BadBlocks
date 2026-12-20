package net.rubyhorizon.badblocks.fabric.mixin;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.rubyhorizon.badblocks.fabric.client.Streamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ChatComponent.class)
abstract class ChatMask {
    @ModifyVariable(method="addServerSystemMessage",at=@At("HEAD"),argsOnly=true)
    private Component badblocks$chat(Component line){return Streamer.filter(line);}
}