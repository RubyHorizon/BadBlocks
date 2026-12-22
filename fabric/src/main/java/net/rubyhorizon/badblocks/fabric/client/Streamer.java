package net.rubyhorizon.badblocks.fabric.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.rubyhorizon.badblocks.core.*;
import java.util.*;
import java.nio.file.*;

public final class Streamer implements ClientModInitializer {
    static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("badblocks-client.json");
    static final class Options {
        volatile boolean voice=false,base=false;
        String lang="game";
        int volume=100;
        boolean own=false,visual=true,maskSpeech=true;
        int rate=0;
        boolean banWords=false,allProfanity=false,narrate=true;
        int filterVersion=1;
        List<String> banned=List.of("пидорас","пидрила","пидр","педрила","нигер","нигроид","чурка","хачик","хохол","кацап","москаль","жидяра","долбоёб","еблан","мразь","дебил","имбецил","аутист","підарас","підар","довбойоб","дебіл","nigga","n1gger","fagg0t","tranny","kike","chink","spic","wetback","cunt","motherfucker","wanker","schwuchtel","hurensohn","missgeburt","arschloch","connard","enculé","salope","putain","maricón","maricon","gilipollas","pendejo","hijoputa","pedał","debil","skurwysyn","kurwa","viado","arrombado","filho da puta","babaca","傻逼","白痴","去死","混蛋","死ね","くたばれ","クソ野郎","馬鹿野郎","пидор","пидар","педик","ниггер","нигга","гомосек","даун","ретард","nigger","faggot","retard");
    }
    static Options options=new Options();
    static void save(){
        try{Files.writeString(FILE,Config.JSON.toJson(options));}
        catch(Exception e){System.getLogger("BadBlocks").log(System.Logger.Level.WARNING,"Cannot save streamer settings");}
    }
    public void onInitializeClient(){
        try{
            if(Files.exists(FILE)){
                var o=Config.JSON.fromJson(Files.readString(FILE),Options.class);
                if(o!=null&&o.banned!=null){
                    options=o;
                    if(!com.google.gson.JsonParser.parseString(Files.readString(FILE)).getAsJsonObject().has("filterVersion")){
                        var words=new LinkedHashSet<>(o.banned);
                        words.addAll(new Options().banned);
                        options.banned=List.copyOf(words);save();
                    }
                }
            }else save();
        }catch(Exception e){options.banWords=options.allProfanity=true;}
        Whisper.prepare();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Whisper::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
            ClientCommands.literal("bbconfig").executes(c->{
                Minecraft mc=Minecraft.getInstance();
                mc.schedule(()->Menu.open(null,0));
                return 1;
            })));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
            ClientCommands.literal("bbstream").executes(c->{
                Minecraft mc=Minecraft.getInstance();
                mc.schedule(()->Menu.open(null,3));
                return 1;
            })));
    }
    static void refresh(){
        var mc=Minecraft.getInstance();
        mc.gui.hud.getChat().rescaleChat();
        if(mc.level!=null)for(var e:mc.level.entitiesForRendering()){
            if(e instanceof net.minecraft.world.entity.Display.TextDisplay display){
                boolean bans=options.banWords,all=options.allProfanity;
                options.banWords=options.allProfanity=false;
                Component raw;
                try{raw=display.getText();}finally{options.banWords=bans;options.allProfanity=all;}
                if(raw.getString().startsWith("▸ ")){
                    display.setText(Component.empty());
                    display.setText(raw);
                }
            }
        }
    }
    public static Component filter(Component original){
        if(!options.visual&&original.getString().startsWith("▸ "))return Component.empty();
        if(!options.banWords&&!options.allProfanity)return original;
        String s=original.getString();
        if(!s.startsWith("◆ ")&&!s.startsWith("◇ ")&&!s.startsWith("▸ "))return original;
        String out=Language.mask(s,options.allProfanity,(options.allProfanity||options.banWords)?options.banned:List.of());
        return out.equals(s)?original:Component.literal(out).setStyle(original.getStyle());
    }
}
