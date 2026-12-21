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
                "$v=New-Object -ComObject SAPI.SpVoice;$v.Rate="+Math.clamp(rate,-5,5)+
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
        if(!Streamer.options.narrate||!"badblocks:narrate".equals(message.getStyle().getInsertion()))return;
        try{
            String line=Streamer.filter(message).getString();
            int split=line.indexOf("  ");
            if(split<0)return;
            String text=line.substring(split+2).strip();
            if(System.getProperty("os.name").startsWith("Windows")){
                int rate=Streamer.options.rate;speech.execute(()->windows(text,rate));return;
            }
            if(narrator==null)narrator=Narrator.getNarrator();
            if(narrator.active()){

                narrator.say(text,false,1f);
            }
        }catch(Throwable ignored){}
    }
    private BlockNarration(){}
}
