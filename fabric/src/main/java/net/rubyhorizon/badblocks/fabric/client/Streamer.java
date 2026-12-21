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
        List<String> banned=List.of("пидор","пидар","педик","ниггер","нигга","гомосек","даун","ретард","nigger","faggot","retard");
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
                if(o!=null&&o.banned!=null)options=o;
            }else save();
        }catch(Exception e){options.banWords=options.allProfanity=true;}
        Whisper.prepare();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Whisper::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
            ClientCommands.literal("bbconfig").executes(c->{
                Minecraft mc=Minecraft.getInstance();
                mc.schedule(()->mc.gui.setScreen(mc.getSingleplayerServer()==null?new Panel():new Settings()));
                return 1;
            })));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
            ClientCommands.literal("bbstream").executes(c->{
                Minecraft mc=Minecraft.getInstance();
                mc.schedule(()->mc.gui.setScreen(new Panel()));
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
        String out=Language.mask(s,options.allProfanity,options.banWords?options.banned:List.of());
        return out.equals(s)?original:Component.literal(out).setStyle(original.getStyle());
    }
    public static final class Panel extends Screen {
        public Panel(){super(Component.literal("BadBlocks  ·  Streamer Mode"));}
        Component label(boolean bans){
            boolean on=bans?options.banWords:options.allProfanity;
            return Component.literal((bans?"Бан-слова":"Весь мат")+"    "+(on?"§aВКЛ":"§7ВЫКЛ"));
        }
        protected void init(){
            for(boolean bans:new boolean[]{true,false}){
                addRenderableWidget(Button.builder(label(bans),b->{
                    if(bans)options.banWords=!options.banWords;
                    else options.allProfanity=!options.allProfanity;
                    save();refresh();b.setMessage(label(bans));
                }).bounds(width/2-110,height/2+(bans?-24:1),220,20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Озвучка блоков "+(options.narrate?"ВКЛ":"ВЫКЛ")),b->{
                options.narrate=!options.narrate;save();
                b.setMessage(Component.literal("Озвучка блоков "+(options.narrate?"ВКЛ":"ВЫКЛ")));
            }).bounds(width/2-110,height/2+68,220,20).build());
            addRenderableWidget(Button.builder(Component.literal("Скорость речи SAPI   "+options.rate),b->{
                options.rate=options.rate>=5?-5:options.rate+1;save();
                b.setMessage(Component.literal("Скорость речи SAPI   "+options.rate));
            }).bounds(width/2-110,height/2+90,220,20).build());
            if(Minecraft.getInstance().getSingleplayerServer()!=null)
                addRenderableWidget(Button.builder(Component.literal("ИИ и мат блоков"),b->Minecraft.getInstance().gui.setScreen(new Settings()))
                    .bounds(width/2-110,height/2+24,220,20).build());
            addRenderableWidget(Button.builder(Component.literal("Готово"),b->onClose())
                .bounds(width/2-110,height/2+48,220,20).build());
        }
        public void extractRenderState(GuiGraphicsExtractor g){
            super.extractRenderState(g);
            g.centeredText(font,title,width/2,height/2-56,0xff75eddb);
            g.centeredText(font,"Только на этом клиенте",width/2,height/2-42,0xffdddddd);
        }
    }
}