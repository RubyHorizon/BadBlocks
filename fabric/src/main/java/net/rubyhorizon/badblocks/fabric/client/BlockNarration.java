package net.rubyhorizon.badblocks.fabric.client;

import com.mojang.text2speech.Narrator;
import net.minecraft.network.chat.Component;

public final class BlockNarration {
    private static Narrator narrator;
    public static void speak(Component message){
        if(!Streamer.options.narrate||!"badblocks:narrate".equals(message.getStyle().getInsertion()))return;
        try{
            if(narrator==null)narrator=Narrator.getNarrator();
            if(narrator.active()){
                String text=Streamer.filter(message).getString().replace("◆","").strip();
                narrator.say(text,false,1f);
            }
        }catch(Throwable ignored){}
    }
    private BlockNarration(){}
}
