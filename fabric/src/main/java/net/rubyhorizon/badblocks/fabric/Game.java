package net.rubyhorizon.badblocks.fabric;

import net.rubyhorizon.badblocks.core.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import java.nio.file.*;
import java.util.concurrent.*;

public final class Game {
    public record Key(ServerLevel world,BlockPos pos){}
    record Mining(Encounter e,long start){}
    final Map<Key,Encounter> active=new LinkedHashMap<>();
    final Map<UUID,Encounter> sessions=new HashMap<>();
    final Map<UUID,Mining> mining=new HashMap<>();
    final Map<UUID,Long> nextReply=new HashMap<>();
    final List<Reputation.Event> reputation=new ArrayList<>();
    final Path reputationFile,dialogueFile;
    final LinkedHashMap<String,Bond> bonds=new LinkedHashMap<>();
    Bond bond(Encounter e,UUID id){
        String k=key(e)+"|"+id;
        var b=bonds.computeIfAbsent(k,x->new Bond());
        while(bonds.size()>4096)bonds.remove(bonds.keySet().iterator().next());
        return b;
    }
    final Brain brain=new Brain();
    final MinecraftServer server;
    final Config cfg;
    final Path file;
    final LinkedHashMap<String,Integer> memory=new LinkedHashMap<>();
    final ExecutorService io=Executors.newSingleThreadExecutor();
    Game(MinecraftServer server,Config cfg) throws Exception {
        this.server=server;this.cfg=cfg;
        file=server.getWorldPath(LevelResource.ROOT).resolve("data/badblocks-v2.json");
        reputationFile=server.getWorldPath(LevelResource.ROOT).resolve("data/badblocks-reputation.json");
        dialogueFile=file.resolveSibling("badblocks-dialogues.json");
        if(cfg.persist&&Files.exists(dialogueFile)){
            var type=new com.google.gson.reflect.TypeToken<LinkedHashMap<String,Bond>>(){}.getType();
            LinkedHashMap<String,Bond> saved=Config.JSON.fromJson(Files.readString(dialogueFile),type);
            if(saved!=null)bonds.putAll(saved);
        }
        if(cfg.persist&&Files.exists(reputationFile)){
            var type=new com.google.gson.reflect.TypeToken<List<Reputation.Event>>(){}.getType();
            List<Reputation.Event> loaded=Config.JSON.fromJson(Files.readString(reputationFile),type);
            if(loaded!=null)reputation.addAll(loaded);
        }
        if(cfg.persist&&Files.exists(file)){
            var obj=com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            obj.entrySet().stream().limit(10000).forEach(e->memory.put(e.getKey(),e.getValue().getAsInt()));
        }
    }
    long now(){return server.getTickCount();}
    String key(Encounter e){return e.world.dimension().identifier()+"|"+e.pos.asLong()+"|"+e.id;}
    void stash(Encounter e){
        if(!cfg.persist)return;
        if(!e.exists()&&e.world.isLoaded(e.pos)||e.mind.anger==0)memory.remove(key(e));
        else memory.put(key(e),e.mind.anger);
        while(memory.size()>10000)memory.remove(memory.keySet().iterator().next());
    }
    void save(){
        if(!cfg.persist)return;
        active.values().forEach(this::stash);
        var snapshot=new LinkedHashMap<>(memory);
        String dialogues=Config.JSON.toJson(bonds);
        var repSnapshot=List.copyOf(reputation);
        io.submit(()->{
            try{
                Files.createDirectories(file.getParent());
                Path tmp=Files.createTempFile(file.getParent(),"badblocks",".tmp");
                Files.writeString(tmp,Config.JSON.toJson(snapshot));
                Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
                Path chat=Files.createTempFile(file.getParent(),"dialogues",".tmp");
                Files.writeString(chat,dialogues);
                Files.move(chat,dialogueFile,StandardCopyOption.REPLACE_EXISTING);
                Files.writeString(reputationFile,Config.JSON.toJson(repSnapshot));
            }catch(Exception ex){BadBlocks.LOG.warn("Cannot save anger",ex);}
        });
    }
    public void forget(Key k){
        Encounter e=active.remove(k);
        if(e==null)return;
        stash(e);e.close();
        sessions.entrySet().removeIf(entry->{
            if(entry.getValue()!=e)return false;
            until.remove(entry.getKey());return true;
        });
        mining.values().removeIf(m->m.e==e);
    }
    boolean applies(ServerPlayer p,BlockPos pos){
        var w=p.level();
        return !p.isCreative()&&!p.isSpectator()&&w.isLoaded(pos)&&!w.getBlockState(pos).isAir()&&
            cfg.applies(w.dimension().identifier().toString(),Encounter.name(w.getBlockState(pos)));
    }
    final Map<UUID,Long> cooldown=new HashMap<>();
    double trust(ServerPlayer p,BlockPos pos,String type){
        return Math.clamp(5*Reputation.score(reputation,p.getUUID(),p.level().dimension().identifier().toString(),type,pos.getX(),pos.getY(),pos.getZ()),-100,100);
    }
    void recruit(Encounter leader,ServerPlayer p,long now){
        if(cooldown.getOrDefault(p.getUUID(),0L)>now)return;
        double score=trust(p,leader.pos,leader.id);
        int n=score<=-90?6:score<=-70?3+p.getRandom().nextInt(3):score<=-50?1+p.getRandom().nextInt(2):0;
        if(n==0)return;
        int available=24;
        for(var a:active.values())available-=a.friends.size()+(a.walker!=null?1:0);
        n=Math.min(n,available);
        if(n<=0)return;
        cooldown.put(p.getUUID(),now+600);
        var w=p.level();
        for(var at:BlockPos.withinManhattan(leader.pos,5)){
            if(leader.friends.size()>=n)break;
            if(at.equals(leader.pos)||!w.isLoaded(at)||!w.mayInteract(p,at)||server.isUnderSpawnProtection(w,at,p))continue;
            var state=w.getBlockState(at);
            if(state.is(net.minecraft.world.level.block.Blocks.BEDROCK)||!state.isSolidRender()||state.hasBlockEntity()||!cfg.applies(w.dimension().identifier().toString(),Encounter.name(state)))continue;
            var spawn=net.minecraft.world.phys.Vec3.atBottomCenterOf(at.above());
            if(!w.noCollision(new AABB(spawn.x-.46,spawn.y,spawn.z-.46,spawn.x+.46,spawn.y+1.51,spawn.z+.46)))continue;
            var ally=new Encounter(w,at,cfg);
            ally.helper=true;ally.target=p.getUUID();ally.mind.change(100);
            ally.walker=new Walker(w,at,p,ally);
            if(ally.walker.spawned)leader.friends.add(ally);else ally.close();
        }
    }
    void notifyReputation(ServerPlayer p,Encounter e,int delta){
        p.sendSystemMessage(Component.translatable("bb.rep",e.original.getBlock().getName(),delta>0?"+"+delta:""+delta)
            .withStyle(delta>0?net.minecraft.ChatFormatting.GREEN:net.minecraft.ChatFormatting.RED));
    }
    void forced(ServerPlayer p,Encounter e){
        notifyReputation(p,e,-2);
        reputation.add(new Reputation.Event(p.getUUID().toString(),e.world.dimension().identifier().toString(),
            e.id,e.pos.getX(),e.pos.getY(),e.pos.getZ(),-2));
        while(reputation.size()>10000)reputation.removeFirst();
    }
    public void broken(ServerPlayer p,BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
        if(p.isCreative()||p.isSpectator()||!cfg.applies(p.level().dimension().identifier().toString(),Encounter.name(state)))return;
        var e=active.get(new Key(p.level(),pos));
        int change=e!=null&&e.allowed(p,now())?1:0;
        if(change==0)return;
        if(e.bedrock){
            if(!state.equals(e.original)||p.level().getBlockState(pos).is(state.getBlock()))return;
            net.minecraft.world.level.block.Block.popResource(p.level(),pos,
                new net.minecraft.world.item.ItemStack(state.getBlock().asItem()));
            var challenge=server.getAdvancements().get(net.minecraft.resources.Identifier.parse("badblocks:hoe_phd"));
            if(challenge!=null)p.getAdvancements().award(challenge,"thesis");
        }
        notifyReputation(p,e,change);
        reputation.add(new Reputation.Event(p.getUUID().toString(),p.level().dimension().identifier().toString(),
            Encounter.name(state),pos.getX(),pos.getY(),pos.getZ(),change));
        while(reputation.size()>10000)reputation.removeFirst();
    }
    boolean access(ServerPlayer p,BlockPos pos){
        var w=p.level();
        return p.isAlive()&&p.isWithinBlockInteractionRange(pos,1)&&w.mayInteract(p,pos)
            &&!server.isUnderSpawnProtection(w,pos,p)&&!p.blockActionRestricted(w,pos,p.gameMode());
    }
    public boolean canMine(ServerPlayer p,BlockPos pos){
        if(!applies(p,pos))return true;
        var e=active.get(new Key(p.level(),pos));
        return e!=null&&e.exists()&&e.allowed(p,now())&&access(p,pos)&&(e.bedrock?hoe(p):p.hasCorrectToolForDrops(e.state()));
    }
    public void cancel(ServerPlayer p){
        var m=mining.remove(p.getUUID());
        if(m!=null)m.e.world.destroyBlockProgress(p.getId(),m.e.pos,-1);
    }
    private static java.lang.ref.WeakReference<net.minecraft.world.entity.player.Player> clientOwner=new java.lang.ref.WeakReference<>(null);
    private static long clientPos,clientExpiry;
    public static void permit(net.minecraft.world.entity.player.Player player,String data){
        try{
            var fields=data.split(":");
            clientPos=Long.parseLong(fields[2]);
            clientExpiry=player.tickCount+20L*Integer.parseInt(fields[3]);
            clientOwner=new java.lang.ref.WeakReference<>(player);
        }catch(RuntimeException ignored){}
    }
    public static boolean clientPermit(net.minecraft.world.entity.player.Player player,BlockPos pos){
        return clientOwner.get()==player&&clientPos==pos.asLong()&&player.tickCount<clientExpiry;
    }
    public static boolean hoe(net.minecraft.world.entity.player.Player p){
        var id=BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString();
        return id.equals("minecraft:diamond_hoe")||id.equals("minecraft:netherite_hoe");
    }
    public boolean tap(ServerPlayer p,BlockPos pos){
        if(!applies(p,pos)||!access(p,pos)||!Encounter.name(p.level().getBlockState(pos)).equals("minecraft:bedrock"))return false;
        var e=active.get(new Key(p.level(),pos));
        if(e!=null&&e.bedrock&&e.allowed(p,now())&&hoe(p))return false;
        else start(p,pos);
        p.connection.send(new ClientboundBlockUpdatePacket(pos,p.level().getBlockState(pos)));
        return true;
    }
    public boolean start(ServerPlayer p,BlockPos pos){
        cancel(p);
        if(!applies(p,pos)||!access(p,pos))return false;
        String type=Encounter.name(p.level().getBlockState(pos));
        double trust=trust(p,pos,type);
        if(!active.containsKey(new Key(p.level(),pos))&&!bonds.containsKey(p.level().dimension().identifier()+"|"+pos.asLong()+"|"+type+"|"+p.getUUID())&&!type.equals("minecraft:bedrock")&&(trust>=75||trust>=30&&p.getRandom().nextFloat()<.6f)&&p.hasCorrectToolForDrops(p.level().getBlockState(pos)))return false;
        var k=new Key(p.level(),pos.immutable());
        var e=active.get(k);
        if(e!=null&&!e.exists()){forget(k);e=null;}
        if(e==null){
            if(active.size()>=cfg.maxActiveBlocks)forget(active.keySet().iterator().next());
            e=new Encounter(p.level(),pos,cfg);active.put(k,e);
            if(!e.bedrock)e.mind.change(memory.getOrDefault(key(e),0));
            e.language=p.clientInformation().language();
            if(!e.bedrock)e.mind.change(trust<=-50?81:trust<=-30?35:0);
        }
        UUID id=p.getUUID();
        var previous=sessions.put(id,e);
        if(!e.allowed(p,now())){
            if(previous!=e||until.getOrDefault(id,0L)<=now())
                p.sendSystemMessage(Component.translatable(cfg.ai.enabled?"bb.beginai":"bb.begin")
                    .withStyle(style->style.withInsertion("bb:start:"+active.get(k).token)));
            until.put(id,now()+cfg.conversationSeconds*20L);
        }
        if(previous!=null&&previous!=e)previous.permits.remove(id);
        e.last=now();e.target=id;e.language=p.clientInformation().language();
        if(e.bedrock){
            e.mind.calm();
            var talk=e.talks.computeIfAbsent(id,x->new Philosophy());
            if(e.allowed(p,now())){
                if(hoe(p))return false;
                p.sendOverlayMessage(Component.literal(talk.line(e.language,3)));return true;
            }
            if(cfg.ai.enabled){
                e.highlight(now());
                if(previous!=e||!e.turns.containsKey(id)||e.pending==null&&e.awaiting!=e.revision&&now()>=e.thinkAt&&bond(e,id).history.isEmpty()){
                    e.turns.putIfAbsent(id,0);
                    ask(e,p,"Initial contact",null,true);
                }
                return true;
            }
            if(talk.progress()==3){talk=new Philosophy();e.talks.put(id,talk);}
            e.highlight(now());
            if(now()>=e.hitAt){e.hitAt=now()+30;e.speak(talk.line(e.language,talk.progress()),now());}
            return true;
        }
        if(e.allowed(p,now())&&p.hasCorrectToolForDrops(e.state()))return false;
        e.highlight(now());
        if(canMine(p,pos)){
            if(e.state().getDestroySpeed(e.world,pos)>=0||p.isCreative())return false;
            mining.put(id,new Mining(e,now()));
        }else if(e.allowed(p,now())){
            p.sendOverlayMessage(Component.literal("⛏ ✗"));
        }else if(e.mind.hostile()){e.hitAt=now()+8;}
        else if(now()>=e.hitAt){
            e.hitAt=now()+8;
            boolean first=!e.turns.containsKey(id);
            e.turns.putIfAbsent(id,0);
            e.mind.change(first?4:13);
            if((first||now()>=e.thinkAt||e.mind.hostile())&&e.pending==null&&e.awaiting!=e.revision){
                String line=DialogueLanguage.line(e.language,0,(cfg.nsfw||!e.personality.coarse()?e.personality.opening()+" ":"")+e.voice.hello());
                ask(e,p,first?"Первый удар":"Меня снова ударили",new Rules.Answer(line,0,"talk",false),true);
            }
        }
        p.connection.send(new ClientboundBlockUpdatePacket(pos,e.state()));
        return true;
    }
    final Map<UUID,Long> until=new HashMap<>();
    boolean route(ServerPlayer p,String text){
        UUID id=p.getUUID();
        Encounter e=sessions.get(id);
        if(e==null||until.getOrDefault(id,0L)<=now()||!e.near(p,cfg.maxDistance)||!e.exists()||e.allowed(p,now()))return false;
        if(text.strip().equals("!")){
            until.remove(id);sessions.remove(id);
            p.sendSystemMessage(Component.translatable("bb.exit").withStyle(s->s.withInsertion("bb:end")));
        }else say(p,text);
        return true;
    }
    void spoken(ServerPlayer p,String input){
        var e=sessions.get(p.getUUID());
        if(e!=null&&until.getOrDefault(p.getUUID(),0L)>now()&&!e.allowed(p,now())&&input.startsWith(e.token+" "))
            say(p,input.substring(e.token.length()+1));
    }
    void say(ServerPlayer p,String input){
        var e=sessions.get(p.getUUID());
        String s=input.replaceAll("[\\p{Cntrl}§]"," ").strip();
        if(e==null||e.allowed(p,now())||!e.exists()||!e.near(p,cfg.maxDistance)||now()-e.last>cfg.conversationSeconds*20L){
            p.sendSystemMessage(Component.translatable("bb.none"));return;
        }
        if(s.isEmpty()||s.length()>200){p.sendSystemMessage(Component.literal("1–200"));return;}
        if(nextReply.getOrDefault(p.getUUID(),0L)>now()){p.sendSystemMessage(Component.literal("⏱ 0.5 s"));return;}
        until.put(p.getUUID(),now()+cfg.conversationSeconds*20L);
        nextReply.put(p.getUUID(),now()+10);
        e.target=p.getUUID();e.last=now();e.language=p.clientInformation().language();e.highlight(now());
        e.chat(Component.literal("◇ "+p.getName().getString()+"  "+s));
        var bond=bond(e,p.getUUID());
        bond.remember("Player: "+s,cfg.maxHistory);
        int turn=e.turns.merge(p.getUUID(),1,Integer::sum);
        if(cfg.ai.enabled){ask(e,p,s,null,false);return;}
        if(e.bedrock){
            var talk=e.talks.computeIfAbsent(p.getUUID(),x->new Philosophy());
            boolean advanced=!Bond.abusive(s)&&talk.answer(s);
            var tone=advanced?"insight":"neutral";
            boolean ready=advanced&&talk.progress()==3;
            var reply=new Rules.Answer(talk.line(e.language,advanced?talk.progress():4),0,"talk",ready,tone);
            if(ready)e.talks.remove(p.getUUID());
            respond(e,p,s,reply,false);return;
        }
        var reply=Rules.reply(e.voice,s,turn);
        boolean abuse=Bond.abusive(s)||reply.intent().equals("warn");
        boolean pressure=e.path()==Bond.Path.PRESSURE&&abuse;
        boolean offer=s.toLowerCase(Locale.ROOT).contains(e.voice.hint())||s.matches("(?iu).*(взамен|дам тебе|предлагаю|offer|trade|обмен|сделк).*");
        boolean allow=pressure||!abuse&&(reply.allow_break()||offer);
        String line=DialogueLanguage.line(e.language,allow?2:1,allow?"Договорились!":reply.message());
        respond(e,p,s,new Rules.Answer(line,abuse?18:reply.anger_delta(),allow?"surrender":"talk",allow,
            abuse?"abuse":offer?"offer":allow?"kind":"neutral"),false);
    }
    void ask(Encounter e,ServerPlayer p,String input,Rules.Answer local,boolean event){
        long rev=++e.revision;
        e.thinkAt=now()+100;
        e.pending=null;
        if(cfg.ai.enabled&&brain.cooling(p.getUUID())){
            e.pending=()->{
                if(e.revision==rev&&sessions.get(p.getUUID())==e&&e.near(p,cfg.maxDistance))ask(e,p,input,local,event);
            };
            return;
        }
        if(!cfg.ai.enabled){respond(e,p,input,local,event);return;}
        var context=new HashMap<String,Object>();
        context.put("reputation",Reputation.score(reputation,p.getUUID(),e.world.dimension().identifier().toString(),e.id,e.pos.getX(),e.pos.getY(),e.pos.getZ()));
        context.put("language",e.language);
        context.put("event",event);context.put("relationship",bond(e,p.getUUID()).context(e.path()));context.put("maneuver",e.mind.hostile()?e.tactic:"idle");
        context.put("hp",e.mind.hp);context.put("distance",p.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(e.pos)) > 9?"далеко":"рядом");
        context.put("nsfw",cfg.nsfw&&e.personality.coarse());context.put("manner",e.personality.manner());context.put("input",input);context.put("voice",e.voice.trait());context.put("block",e.id);
        context.put("anger",e.mind.anger);context.put("history",List.copyOf(bond(e,p.getUUID()).history));
        var w=e.world;var pos=e.pos;var hand=p.getMainHandItem();
        context.put("tool",BuiltInRegistries.ITEM.getKey(hand.getItem()).toString());
        context.put("durability",hand.getMaxDamage()-hand.getDamageValue());
        context.put("enchantments",hand.getEnchantments().toString());
        context.put("time",w.getDefaultClockTime()%24000);context.put("rain",w.isRaining());
        context.put("blockLight",w.getBrightness(LightLayer.BLOCK,pos));context.put("skyLight",w.getBrightness(LightLayer.SKY,pos));
        context.put("world",w.dimension().identifier().toString());
        context.put("biome",w.getBiome(pos).unwrapKey().map(x->x.identifier().toString()).orElse("?"));
        context.put("neighbors",Arrays.stream(Direction.values()).map(pos::relative).filter(w::isLoaded)
            .map(n->Encounter.name(w.getBlockState(n))).toList());
        context.put("nearby",w.getEntitiesOfClass(LivingEntity.class,new AABB(pos).inflate(5),x->x!=p)
            .stream().limit(8).map(x->BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).toString()).toList());
        e.awaiting=rev;
        brain.ask(cfg.ai,p.getUUID(),context,null).thenAccept(reply->server.execute(()->{
            if(e.awaiting==rev)e.awaiting=-1;
            if(e.revision==rev&&sessions.get(p.getUUID())==e&&e.near(p,cfg.maxDistance)&&e.exists()
                    &&until.getOrDefault(p.getUUID(),0L)>now())respond(e,p,input,reply,event);
        }));
    }
    void respond(Encounter e,ServerPlayer p,String input,Rules.Answer a,boolean event){
        if(a==null){p.sendSystemMessage(Component.translatable("bb.unavailable"));return;}
        var bond=bond(e,p.getUUID());
        boolean accepted=!event&&bond.accept(e.path(),input,a);
        if(accepted){e.yieldTo(p,now(),a.message());return;}
        if(!e.bedrock)e.mind.change(!event&&(Bond.abusive(input)||a.tone().equals("abuse"))?Math.max(12,a.anger_delta()):a.anger_delta());
        String line=a.message();
        if(a.allow_break())line=!a.refusal().isBlank()?a.refusal():DialogueLanguage.line(e.language,1,"Пока нет. Объясни, почему я должен тебе верить.");
        e.speak(line,now());
    }
    void tick(){
        for(var entry:List.copyOf(mining.entrySet())){
            var p=server.getPlayerList().getPlayer(entry.getKey());
            var m=entry.getValue();var e=m.e;
            if(p==null){mining.remove(entry.getKey());continue;}
            if(p.isCreative()||p.level()!=e.world||!e.exists()||!canMine(p,e.pos)){cancel(p);continue;}
            int elapsed=(int)(now()-m.start);
            if(elapsed>=100){cancel(p);p.gameMode.destroyBlock(e.pos);}
            else if(elapsed%10==0)e.world.destroyBlockProgress(p.getId(),e.pos,elapsed/10);
        }
        for(var k:List.copyOf(active.keySet())){
            var e=active.get(k);
            if(e==null)continue;
            if(!e.exists()||now()-e.last>6000){forget(k);continue;}
            if(e.pending!=null&&!brain.cooling(e.target)){
                var action=e.pending;e.pending=null;action.run();
            }
            if(e.outline!=null&&!sessions.containsValue(e))e.clearOutline();
            e.tick(now());
        }
        if(now()%10==0)for(var player:server.getPlayerList().getPlayers()){
            var e=sessions.get(player.getUUID());
            if(e!=null&&(!e.near(player,cfg.maxDistance)||until.getOrDefault(player.getUUID(),0L)<=now())){
                sessions.remove(player.getUUID());until.remove(player.getUUID());continue;
            }
            if(e!=null&&e.near(player,12)&&now()-e.last<cfg.conversationSeconds*20L)status(player);
        }
        if(now()%1200==0){until.values().removeIf(t->t<=now());nextReply.values().removeIf(t->t<=now());save();}
    }
    void status(ServerPlayer p){
        var e=sessions.get(p.getUUID());
        if(e==null){p.sendOverlayMessage(Component.translatable("bb.none"));return;}
        int n=e.mind.anger/10;
        p.sendOverlayMessage(Component.literal(e.allowed(p,now())?"§a✓":
            "§6⚡ §c"+"■".repeat(n)+"§8"+"■".repeat(10-n)+" §f"+e.mind.anger+"%"+(e.mind.hostile()?" §c♥ "+e.mind.hp:"")));
    }
    void close(){

        save();brain.close();io.close();active.values().forEach(Encounter::close);sessions.clear();
    }
}

