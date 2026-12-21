package net.rubyhorizon.badblocks.fabric.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.*;
import static net.rubyhorizon.badblocks.fabric.client.Streamer.*;

public final class Menu extends Screen {
    final Screen parent;
    final int page;
    int y;
    static final String[] pages={"BadBlocks","voice","speech","stream","visual","ai","general"};
    static final List<String> langs=List.of("game","auto","ru","en","uk","de","fr","es","pl","pt","zh","ja");
    public static void open(Screen parent,int page){Minecraft.getInstance().gui.setScreen(new Menu(parent,page));}
    Menu(Screen parent,int page){super(page==0?Component.literal("BadBlocks"):tr(pages[page]));this.parent=parent;this.page=page;}
    static Component tr(String id){return Component.translatable("bb."+id);}
    public void onClose(){Minecraft.getInstance().gui.setScreen(parent);}
    Button row(String key,String value,Runnable action){
        var b=addRenderableWidget(Button.builder(tr(key).copy().append("  "+value),btn->{
            action.run();save();
            if(Minecraft.getInstance().gui.screen()==this){clearWidgets();init();}
        }).bounds(width/2-127,y,254,19).build());y+=21;return b;
    }
    void toggle(String key,boolean on,Runnable action){row(key,on?"§a✓":"§7✕",action);}
    protected void init(){
        y=height/2-77;
        switch(page){
            case 0 -> {
                for(int i:new int[]{6,1,2,3,5,4}){
                    int j=i;
                    var b=row(pages[i],"",()->{if(j==5)Minecraft.getInstance().gui.setScreen(new Settings());else open(this,j);});
                    if(j==5)b.active=Minecraft.getInstance().getSingleplayerServer()!=null;
                    if(j==1)b.active=Whisper.installed();
                }
            }
            case 1 -> {
                toggle("voice",options.voice,()->{options.voice=!options.voice;Whisper.prepare();});
                row("model",options.base?"Base · 148 MB":"Tiny Q5 · 32 MB",()->{options.base=!options.base;Whisper.prepare();});
                row("language",options.lang.equals("game")?tr("game").getString():options.lang,()->options.lang=langs.get((langs.indexOf(options.lang)+1)%langs.size()));
                row("mic","10 s",()->{Whisper.last="";Whisper.test=System.currentTimeMillis()+10000;}).active=!Whisper.ready.isEmpty();
                toggle("transcript",options.transcript,()->options.transcript=!options.transcript);
            }
            case 2 -> {
                toggle("speech",options.narrate,()->options.narrate=!options.narrate);
                row("speed",""+options.rate,()->options.rate=options.rate>=5?-5:options.rate+1);
                row("volume",options.volume+"%",()->options.volume=(options.volume+10)%110);
                toggle("own",options.own,()->options.own=!options.own);
                row("test","▶",()->BlockNarration.preview(tr("test").getString()));
            }
            case 3 -> {
                toggle("ban",options.banWords,()->{options.banWords=!options.banWords;refresh();});
                toggle("all",options.allProfanity,()->{options.allProfanity=!options.allProfanity;refresh();});
                toggle("mask",options.maskSpeech,()->options.maskSpeech=!options.maskSpeech);
                var edit=addRenderableWidget(new EditBox(font,width/2-125,y+2,250,18,tr("ban")));
                edit.setMaxLength(4096);edit.setValue(String.join(", ",options.banned));y+=25;
                row("save","✓",()->{options.banned=Arrays.stream(edit.getValue().split(",")).map(String::strip).filter(s->!s.isBlank()).toList();refresh();});
            }
            case 4 -> toggle("bubble",options.visual,()->options.visual=!options.visual);
            case 6 -> {toggle("speech",options.narrate,()->options.narrate=!options.narrate);
                toggle("visual",options.visual,()->options.visual=!options.visual);
                row("language",Minecraft.getInstance().getLanguageManager().getSelected(),()->{}).active=false;}
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose()).bounds(width/2-80,height/2+74,160,20).build());
    }
    public void extractRenderState(GuiGraphicsExtractor g){
        super.extractRenderState(g);g.centeredText(font,title,width/2,height/2-96,0xff75eddb);
        if(page==1){
            g.centeredText(font,Whisper.status+(Whisper.test>System.currentTimeMillis()?" ●":""),width/2,y+2,0xff75eddb);
            g.centeredText(font,font.plainSubstrByWidth(Whisper.last,260),width/2,y+16,0xffffffff);
        }
    }
}
