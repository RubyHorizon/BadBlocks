package net.rubyhorizon.badblocks.fabric.mixin;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.rubyhorizon.badblocks.fabric.client.Streamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ChatComponent.class)
abstract class ChatMask {
    @ModifyVariable(method="addMessageToDisplayQueue",at=@At("HEAD"),argsOnly=true)
    private net.minecraft.client.multiplayer.chat.GuiMessage badblocks$history(net.minecraft.client.multiplayer.chat.GuiMessage m){
        if(m.signature()!=null)return m;
        var line=Streamer.filter(m.content());
        return line==m.content()?m:new net.minecraft.client.multiplayer.chat.GuiMessage(m.addedTime(),line,m.signature(),m.source(),m.tag());
    }
    @ModifyVariable(method="addServerSystemMessage",at=@At("HEAD"),argsOnly=true)
    private Component badblocks$chat(Component line){
        net.rubyhorizon.badblocks.fabric.client.BlockNarration.speak(line);
        return Streamer.filter(line);
    }
}