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
    Config data;
    EditBox url,model,key;
    String note="Токен хранится локально в config/badblocks.json";
    Settings(){super(Component.literal("BadBlocks   /   ИИ и речь"));}
    EditBox field(int y,String hint,String value){
        var box=new EditBox(font,width/2-139,y,278,18,Component.literal(hint));
        box.setMaxLength(2048);box.setHint(Component.literal(hint));box.setValue(value);
        return addRenderableWidget(box);
    }
    Component mode(){
        return Component.literal("ИИ   "+(!data.ai.enabled?"ВЫКЛ":data.ai.claudeCode?"Claude Code":"OpenAI API"));
    }
    Component swear(){return Component.literal("Мат блоков   "+(data.nsfw?"§aВКЛ":"§7ВЫКЛ"));}
    void fields(){url.active=model.active=key.active=data.ai.enabled&&!data.ai.claudeCode;}
    protected void init(){
        try{
            if(data==null)data=Config.JSON.fromJson(Files.readString(BadBlocks.PATH),Config.class);
            int x=width/2-140,y=height/2-75;
            addRenderableWidget(Button.builder(swear(),b->{data.nsfw=!data.nsfw;b.setMessage(swear());}).bounds(x,y,136,20).build());
            addRenderableWidget(Button.builder(mode(),b->{
                if(!data.ai.enabled){data.ai.enabled=true;data.ai.claudeCode=false;}
                else if(!data.ai.claudeCode)data.ai.claudeCode=true;
                else data.ai.enabled=false;
                fields();b.setMessage(mode());
            }).bounds(x+140,y,140,20).build());
            url=field(y+26,"https://…/v1",url==null?data.ai.apiUrl:url.getValue());
            model=field(y+49,"Модель",model==null?data.ai.model:model.getValue());
            key=field(y+72,"Новый токен • пусто — оставить прежний",key==null?"":key.getValue());
            key.addFormatter((s,i)->Component.literal("*".repeat(s.length())).getVisualOrderText());
            fields();
            addRenderableWidget(Button.builder(Component.literal("Фильтры стрима"),b->Minecraft.getInstance().gui.setScreen(new Streamer.Panel())).bounds(x,y+128,136,20).build());
            addRenderableWidget(Button.builder(Component.literal("Сохранить"),b->save()).bounds(x+140,y+128,140,20).build());
        }catch(Exception ex){note="Ошибка чтения badblocks.json";}
    }
    void save(){
        var server=Minecraft.getInstance().getSingleplayerServer();
        if(server==null)return;
        try{
            var a=data.ai;
            if(url.active){
                var uri=java.net.URI.create(url.getValue().strip());
                if(uri.getHost()==null||uri.getUserInfo()!=null||!("https".equals(uri.getScheme())||a.allowHttp&&"http".equals(uri.getScheme()))||model.getValue().isBlank()){
                    note="Проверь адрес API и модель";return;
                }
                if(!a.apiUrl.equals(uri.toString())&&key.getValue().isBlank()&&!a.token.isBlank()){
                    note="Для смены адреса введи новый токен";return;
                }
                a.apiUrl=uri.toString();a.model=model.getValue().strip();
                if(!key.getValue().isBlank())a.token=key.getValue().strip();
            }
            Path file=BadBlocks.PATH,tmp=Files.createTempFile(file.getParent(),"bb",".tmp");
            try{
                Files.writeString(tmp,Config.JSON.toJson(data));
                Config ready=Config.load(tmp);
                if(a.enabled&&!ready.ai.enabled){note="Claude Code недоступен. Проверь настройки.";return;}
                Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
                server.execute(()->BadBlocks.updateLocal(ready));
                onClose();
            }finally{Files.deleteIfExists(tmp);}
        }catch(Exception e){note="Не удалось сохранить. Проверь настройки.";}
    }
    public void extractRenderState(GuiGraphicsExtractor g){
        super.extractRenderState(g);
        g.centeredText(font,title,width/2,height/2-93,0xff75eddb);
        g.centeredText(font,note,width/2,height/2+23,0xffeeeeee);
        if(Streamer.options.allProfanity)g.centeredText(font,"Фильтр стрима скрывает мат",width/2,height/2+36,0xffffbb55);
    }
}
