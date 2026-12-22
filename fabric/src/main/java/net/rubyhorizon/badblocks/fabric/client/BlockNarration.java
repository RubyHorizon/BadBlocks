package net.rubyhorizon.badblocks.fabric.client;

import com.mojang.text2speech.Narrator;
import net.minecraft.network.chat.Component;

public final class BlockNarration {
    private static Narrator narrator;
    private static final java.util.concurrent.ExecutorService speech=java.util.concurrent.Executors.newSingleThreadExecutor(
        r->Thread.ofPlatform().daemon().name("BadBlocks speech").unstarted(r));
    private static void windows(String text,int rate){
        try{
            var process=new ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-WindowStyle","Hidden","-Command",
                "$v=New-Object -ComObject SAPI.SpVoice;$v.Volume="+Math.clamp(Streamer.options.volume,0,100)+";$v.Rate="+Math.clamp(rate,-5,5)+
                ";$t=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String([Console]::ReadLine()));$null=$v.Speak($t,16)")
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try(var out=process.outputWriter()){
                out.write(java.util.Base64.getEncoder().encodeToString(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                out.newLine();
            }
            if(!process.waitFor(45,java.util.concurrent.TimeUnit.SECONDS))process.destroy();
        }catch(Exception ex){System.getLogger("BadBlocks").log(System.Logger.Level.WARNING,"Speech unavailable");}
    }
    public static void speak(Component message){
        String tag=message.getStyle().getInsertion();
        if(tag==null)return;
        if(tag.startsWith("bb:start:")){
            Whisper.session=tag.substring(9);Whisper.until=System.currentTimeMillis()+60000;return;
        }
        if(tag.startsWith("bb:hoe:")){
            net.rubyhorizon.badblocks.fabric.Game.permit(net.minecraft.client.Minecraft.getInstance().player,tag);
            tag="bb:end";
        }
        if(tag.equals("bb:end")){Whisper.until=0;Whisper.session="";return;}
        if(!tag.startsWith("badblocks:narrate:"))return;
        boolean mine=tag.equals("badblocks:narrate:"+Whisper.session);
        if(mine)Whisper.until=System.currentTimeMillis()+60000;
        if(!Streamer.options.narrate||Streamer.options.own&&!mine)return;
        try{
            String line=(Streamer.options.maskSpeech?Streamer.filter(message):message).getString();
            int split=line.indexOf("  ");
            if(split<0)return;
            String text=line.substring(split+2).strip();
            preview(text);
        }catch(Exception ignored){}
    }
    static void preview(String text){
        int rate=Math.clamp(Streamer.options.rate,-5,5);
        int volume=Math.clamp(Streamer.options.volume,0,100);
        if(volume==0||text.isBlank())return;
        String locale=net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();
        String lang=locale.split("_",2)[0];
        speech.execute(()->{
            if(Whisper.windows()){windows(text,rate);return;}
            if(SystemSpeech.speak(text,lang,rate,volume))return;
            try{
                if(narrator==null)narrator=Narrator.getNarrator();
                if(narrator.active())narrator.say(text,false,volume/100f);
            }catch(Throwable ignored){}
        });
    }
    private BlockNarration(){}
}
