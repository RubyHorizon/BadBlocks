package net.rubyhorizon.badblocks.fabric;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.*;
public final class VoicePlugin implements VoicechatPlugin {
    public String getPluginId(){return "badblocks";}
    public void registerEvents(EventRegistration events){
        if(net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType()==net.fabricmc.api.EnvType.CLIENT)
            events.registerEvent(ClientSoundEvent.class,event->{
                if(!event.isWhispering()&&!event.isCancelled())
                    net.rubyhorizon.badblocks.fabric.client.Whisper.capture(event.getRawAudio());
            });
    }
}
