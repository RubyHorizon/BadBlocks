package net.rubyhorizon.badblocks.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.rubyhorizon.badblocks.core.Config;
import com.mojang.brigadier.CommandDispatcher;
import static net.minecraft.commands.Commands.*;

public final class BadBlocks implements ModInitializer {
    static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("BadBlocks");
    public static volatile Game game;
    public static void updateLocal(Config settings){
        if(game==null)return;
        game.cfg.nsfw=settings.nsfw;
        game.cfg.ai=settings.ai;
        for(var e:game.active.values()){e.revision++;e.pending=null;}
    }
    public static final java.nio.file.Path PATH=FabricLoader.getInstance().getConfigDir().resolve("badblocks.json");
    public void onInitialize(){
        BlockEntities.initialize();
        ServerLifecycleEvents.SERVER_STARTED.register(s->{
            try{game=new Game(s,Config.load(PATH));LOG.info("BadBlocks ready");}
            catch(Exception e){LOG.error("Cannot initialize BadBlocks: {}",e.getClass().getSimpleName());}
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{if(game!=null)game.close();game=null;});
        ServerTickEvents.END_SERVER_TICK.register(s->{if(game!=null)game.tick();});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{
            if(game==null)return;
            VoiceAccess.clear(h.player.getUUID());
            game.cancel(h.player);game.until.remove(h.player.getUUID());game.sessions.remove(h.player.getUUID());
            for(var e:game.active.values())e.permits.remove(h.player.getUUID());
        });
        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(
            (message,sender,params)->game==null||!game.route(sender,message.signedContent()));
        CommandRegistrationCallback.EVENT.register((d,r,env)->commands(d));
        if(Boolean.getBoolean("badblocks.audit")){
            var d=new CommandDispatcher<CommandSourceStack>();commands(d);
            if(d.getRoot().getChild("badblocks").getChild("say").getChild("text")==null)throw new AssertionError();
            try{Class.forName("net.minecraft.server.level.ServerPlayerGameMode",false,getClass().getClassLoader());}
            catch(Exception ex){throw new IllegalStateException(ex);}
            try {
                net.minecraft.world.entity.Display.class.getMethod("setTransformation",com.mojang.math.Transformation.class);
                net.minecraft.world.entity.Display.TextDisplay.class.getMethod("setText",Component.class);
                net.minecraft.world.entity.Interaction.class.getMethod("setWidth",float.class);
                for(String name:java.util.List.of("BlockMob","Walker","Encounter$1"))
                    Class.forName(BadBlocks.class.getPackageName()+"."+name,false,getClass().getClassLoader());
                LOG.info("Display and hitbox access OK");
            } catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
            LOG.info("BadBlocks command tree and mixin OK");
        }
    }
    static int mode(CommandSourceStack src,boolean value){
        if(game==null)return 0;
        try{
            var json=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(PATH)).getAsJsonObject();
            json.addProperty("nsfw",value);
            var temp=java.nio.file.Files.createTempFile(PATH.getParent(),"badblocks",".tmp");
            java.nio.file.Files.writeString(temp,Config.JSON.toJson(json));
            java.nio.file.Files.move(temp,PATH,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            game.cfg.nsfw=value;
            src.sendSuccess(()->Component.literal("BadBlocks · NSFW "+(value?"включён":"выключен")),false);
            return 1;
        }catch(Exception e){src.sendFailure(Component.literal("Не удалось сохранить режим"));return 0;}
    }
    static void commands(CommandDispatcher<CommandSourceStack> d){
        var text=argument("text",StringArgument.greedyString()).executes(c->{
            if(game!=null)game.say(c.getSource().getPlayerOrException(),StringArgument.getString(c,"text"));
            return 1;
        });
        d.register(literal("bb").then(text));
        d.register(literal("badblocks").then(literal("say").then(text))
            .then(literal("voice")
                .then(literal("on").executes(c->{
                    var p=c.getSource().getPlayerOrException();
                    if(game==null||!game.cfg.voiceInput.enabled){
                        p.sendSystemMessage(Component.literal("Voice input is disabled by the server."));return 0;
                    }
                    VoiceAccess.consent.add(p.getUUID());
                    p.sendSystemMessage(Component.literal("Voice input enabled. During block dialogue, audio is sent to the server's configured transcription service. /badblocks voice off to stop."));
                    return 1;
                }))
                .then(literal("off").executes(c->{
                    VoiceAccess.clear(c.getSource().getPlayerOrException().getUUID());return 1;
                })))
            .then(literal("personality").executes(c->{
                var p=c.getSource().getPlayerOrException();
                var e=game==null?null:game.sessions.get(p.getUUID());
                p.sendSystemMessage(Component.literal(e==null?"Сначала ударь блок":"◆ Характер — "+e.voice.trait()+" · Злость "+e.mind.anger+"%"));
                return 1;
            }))
            .then(literal("status").executes(c->{if(game!=null)game.status(c.getSource().getPlayerOrException());return 1;}))
            .then(literal("help").executes(c->{c.getSource().sendSuccess(()->Component.literal("/bb <текст> • /badblocks status • /badblocks personality • /bbstream"),false);return 1;}))
            .then(literal("nsfw").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(literal("on").executes(c->mode(c.getSource(),true)))
                .then(literal("off").executes(c->mode(c.getSource(),false))))
            .then(literal("reload").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c->{
                try{
                    Config settings=Config.load(PATH);
                    var next=new Game(c.getSource().getServer(),settings);
                    if(game!=null){game.close();next.memory.putAll(game.memory);next.reputation.clear();next.reputation.addAll(game.reputation);}
                    game=next;c.getSource().sendSuccess(()->Component.literal("BadBlocks обновлён"),true);return 1;
                }catch(Exception e){c.getSource().sendFailure(Component.literal("Проверь config/badblocks.json"));return 0;}
            })));
    }
}


