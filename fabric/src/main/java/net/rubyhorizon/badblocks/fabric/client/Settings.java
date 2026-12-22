package net.rubyhorizon.badblocks.fabric.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.rubyhorizon.badblocks.core.Config;
import net.rubyhorizon.badblocks.fabric.BadBlocks;
import java.nio.file.*;

final class Settings extends Screen {
    final Path file;
    Config data;
    EditBox url,model,key;
    String note="config/badblocks.json";
    final Screen parent;
    Settings(Screen parent){this(parent,BadBlocks.PATH);}
    Settings(Screen parent,Path file){super(Menu.tr("ai"));this.parent=parent;this.file=file;}
    public void onClose(){Minecraft.getInstance().gui.setScreen(parent);}
    static boolean available(){
        var s=Minecraft.getInstance().getSingleplayerServer();
        return s!=null&&!s.isPublished();
    }
    EditBox field(int y,String hint,String value){
        var box=new EditBox(font,width/2-139,y,278,18,Component.literal(hint));
        box.setMaxLength(2048);box.setHint(Component.literal(hint));box.setValue(value);
        return addRenderableWidget(box);
    }
    Component mode(){
        return Component.literal(!data.ai.enabled?"AI ✕":data.ai.claudeCode?"Claude Code":"OpenAI API");
    }
    Component swear(){return Component.literal("NSFW").append(data.nsfw?" §a✓":" §7✕");}
    void fields(){url.active=model.active=key.active=data.ai.enabled&&!data.ai.claudeCode;}
    protected void init(){
        try{
            if(!available()){note=Menu.tr("single").getString();return;}
            if(data==null)data=Config.JSON.fromJson(Files.readString(file),Config.class);
            int x=width/2-140,y=height/2-75;
            addRenderableWidget(Button.builder(swear(),b->{data.nsfw=!data.nsfw;b.setMessage(swear());}).bounds(x,y,136,20).build());
            addRenderableWidget(Button.builder(mode(),b->{
                if(!data.ai.enabled){data.ai.enabled=true;data.ai.claudeCode=false;}
                else if(!data.ai.claudeCode)data.ai.claudeCode=true;
                else data.ai.enabled=false;
                fields();b.setMessage(mode());
            }).bounds(x+140,y,140,20).build());
            url=field(y+26,"https://…/v1",url==null?data.ai.apiUrl:url.getValue());
            model=field(y+49,Menu.tr("model").getString(),model==null?data.ai.model:model.getValue());
            key=field(y+72,"API token •••",key==null?"":key.getValue());
            key.addFormatter((s,i)->Component.literal("*".repeat(s.length())).getVisualOrderText());
            fields();
            addRenderableWidget(Button.builder(Menu.tr("stream"),b->Menu.open(this,3)).bounds(x,y+128,136,20).build());
            addRenderableWidget(Button.builder(Menu.tr("save"),b->save()).bounds(x+140,y+128,140,20).build());
        }catch(Exception ex){note="⚠ badblocks.json";}
    }
    void save(){
        var server=Minecraft.getInstance().getSingleplayerServer();
        if(!available()||server==null)return;
        try{
            var a=data.ai;
            if(url.active){
                var uri=java.net.URI.create(url.getValue().strip());
                if(uri.getHost()==null||uri.getUserInfo()!=null||!("https".equals(uri.getScheme())||a.allowHttp&&"http".equals(uri.getScheme()))||model.getValue().isBlank()){
                    note="⚠ API / Model";return;
                }
                if(!a.apiUrl.equals(uri.toString())&&key.getValue().isBlank()&&(!a.token.isBlank()||!a.tokenEnv.isBlank()&&System.getenv(a.tokenEnv)!=null)){
                    note="⚠ URL → API token";return;
                }
                a.apiUrl=uri.toString();a.model=model.getValue().strip();
                if(!key.getValue().isBlank()){a.token=key.getValue().strip();a.tokenEnv="";}
                a.claudeCode=false;
            }
            Path tmp=Files.createTempFile(file.getParent(),"bb",".tmp");
            try{
                Files.writeString(tmp,Config.JSON.toJson(data));
                Config ready=Config.load(tmp);
                if(a.enabled&&!ready.ai.enabled){note="⚠ Claude Code";return;}
                Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
                server.execute(()->{if(!server.isPublished())BadBlocks.updateLocal(ready);});
                onClose();
            }finally{Files.deleteIfExists(tmp);}
        }catch(Exception e){note="⚠ config/badblocks.json";}
    }
    public void extractRenderState(GuiGraphicsExtractor g){
        super.extractRenderState(g);
        g.centeredText(font,title,width/2,height/2-93,0xff75eddb);
        g.centeredText(font,note,width/2,height/2+23,0xffeeeeee);
        if(Streamer.options.allProfanity)g.centeredText(font,"⚠ "+Menu.tr("all").getString(),width/2,height/2+36,0xffffbb55);
    }
}
