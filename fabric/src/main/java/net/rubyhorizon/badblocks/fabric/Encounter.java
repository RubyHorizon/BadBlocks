package net.rubyhorizon.badblocks.fabric;

import net.rubyhorizon.badblocks.core.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.*;
import java.util.*;
import net.minecraft.tags.BlockTags;

final class Encounter {
    final ServerLevel world;
    final BlockPos pos;
    final String id;
    final BlockState original;
    boolean defeated,helper;
    final List<Encounter> friends=new ArrayList<>();
    String language="en_us";
    final int variant=java.util.concurrent.ThreadLocalRandom.current().nextInt(10);
    final Config cfg;
    final Rules.Voice voice;
    final Rules.Mind mind=new Rules.Mind();
    final List<String> history=new ArrayList<>();
    final Map<UUID,Long> permits=new HashMap<>();
    final Map<UUID,Integer> turns=new HashMap<>();
    final String token=UUID.randomUUID().toString();
    UUID target;
    Walker walker;
    Display.TextDisplay bubble;
    List<Display.BlockDisplay> outline;
    long outlineUntil;
    void highlight(long now){
        outlineUntil=now+20L*cfg.conversationSeconds;
        if(!cfg.visuals||walker!=null)return;
        if(outline!=null)return;
        outline=new ArrayList<>();
        for(int axis=0;axis<3;axis++)for(int a=0;a<2;a++)for(int b=0;b<2;b++){
            var edge=new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY,world){
                public boolean shouldBeSaved(){return false;}
            };
            var offset=new org.joml.Vector3f(-.009f);
            offset.setComponent((axis+1)%3,a-.009f);
            offset.setComponent((axis+2)%3,b-.009f);
            var size=new org.joml.Vector3f(.018f).setComponent(axis,1.018f);
            edge.setBlockState(Walker.color("white"));
            edge.setPos(pos.getX(),pos.getY(),pos.getZ());
            edge.setTransformation(new com.mojang.math.Transformation(offset,null,size,null));
            edge.setGlowingTag(true);world.addFreshEntity(edge);outline.add(edge);
        }
    }
    void clearOutline(){if(outline!=null){outline.forEach(Entity::discard);outline=null;}}
    long last,expire,hitAt,attackAt,revision;
    Vec3 spit,aim;
    boolean forceSpit;
    int flight;
    String tactic="rush";
    long tacticEnd,thinkAt;
    Runnable pending;
    long awaiting=-1;
    final String chaos=List.of("суд над инструментом","панический торг","рэп-баттл","культ соседнего блока","театр абсурда","дуэль чести","шантаж погодой","пророчество о дропе").get(java.util.concurrent.ThreadLocalRandom.current().nextInt(8));
    Encounter(ServerLevel w,BlockPos p,Config config){
        world=w;pos=p.immutable();cfg=config;original=w.getBlockState(pos);id=name(original);
        voice=cfg.voices.getOrDefault(id,Rules.DEFAULT);
    }
    static String name(BlockState s){return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();}
    BlockState state(){return original;}
    boolean exists(){return !defeated&&world.isLoaded(pos)&&(walker!=null?walker.mob.isAlive():world.getBlockState(pos).equals(original));}
    boolean near(ServerPlayer p,int radius){
        return p!=null&&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&p.level()==world&&
            p.position().distanceToSqr(Vec3.atCenterOf(pos))<=radius*(double)radius;
    }
    boolean allowed(ServerPlayer p,long now){return permits.getOrDefault(p.getUUID(),-1L)>now;}
    void remember(String line){
        history.add(line);
        while(history.size()>cfg.maxHistory)history.removeFirst();
    }
    void chat(Component line){
        for(ServerPlayer p:world.players())if(p.position().distanceToSqr(Vec3.atCenterOf(pos))<=30.0*30.0||p.getUUID().equals(target))p.sendSystemMessage(line);
    }
    void speak(String line,long now){
        if(!cfg.nsfw)line=Language.mask(line,true,List.of());
        remember("Блок: "+line);
        var color=mind.anger>=81?ChatFormatting.RED:mind.anger>=41?ChatFormatting.GOLD:ChatFormatting.AQUA;
        chat((cfg.narrator?Component.literal("◆ ").withStyle(s->s.withInsertion("badblocks:narrate:"+token)):Component.literal("◆ ")).append(state().getBlock().getName()).withStyle(color)
            .append(Component.literal("  "+line).withStyle(ChatFormatting.WHITE)));
        if(!cfg.visuals)return;
        if(bubble==null||bubble.isRemoved()){
            bubble=new Display.TextDisplay(EntityTypes.TEXT_DISPLAY,world){
                public boolean shouldBeSaved(){return false;}
            };
            bubble.setBillboardConstraints(Display.BillboardConstraints.CENTER);
            bubble.setTransformation(new com.mojang.math.Transformation(null,null,new org.joml.Vector3f(.52f),null));
            bubble.setLineWidth(165);bubble.setBackgroundColor(0xB8201B30);
            bubble.setFlags(Display.TextDisplay.FLAG_SHADOW);bubble.setViewRange(30f/64f);
            bubble.setPos(Vec3.atCenterOf(pos).add(0,.72,0));world.addFreshEntity(bubble);
        }
        bubble.setText(Component.literal("▸ "+line).withStyle(color));
        expire=now+90+line.length();
        world.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.38f,1.5f-mind.anger*.009f);
    }
    void yieldTo(ServerPlayer p,long now,String line){
        clearOutline();revision++;mind.calm();stopFight();permits.put(p.getUUID(),now+cfg.permissionSeconds*20L);
        speak(line,now);
        p.sendSystemMessage(Component.translatable("bb.granted").withStyle(s->s.withInsertion("bb:end")).withStyle(ChatFormatting.GREEN));
    }
    void strike(ServerPlayer p,long now){
        if(now<hitAt||!exists()||!near(p,14)||!mind.hostile()||!world.mayInteract(p,pos))return;
        hitAt=now+8;last=now;target=p.getUUID();
        var state=state();
        boolean suitable=p.isCreative()||p.hasCorrectToolForDrops(state)&&
            (p.getMainHandItem().getDestroySpeed(state)>1||!(state.is(BlockTags.MINEABLE_WITH_PICKAXE)||state.is(BlockTags.MINEABLE_WITH_AXE)||state.is(BlockTags.MINEABLE_WITH_SHOVEL)||state.is(BlockTags.MINEABLE_WITH_HOE)));
        if(!suitable){mind.hp=Math.max(0,mind.hp-1);return;}
        if(mind.hit(true,(int)p.getMainHandItem().getDestroySpeed(state)))yieldTo(p,now,"Ладно, победил! Я складываю лапки.");
        else speak("Ой! Ещё держусь. ♥ "+mind.hp,now);
    }
    boolean clear(Vec3 start,Vec3 end,ServerPlayer p){
        return world.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    void tick(long now){
        if(outline!=null&&(now>=outlineUntil||walker!=null))clearOutline();
        if(bubble!=null&&now>=expire){bubble.discard();bubble=null;}
        permits.entrySet().removeIf(e->e.getValue()<=now||!near(world.getServer().getPlayerList().getPlayer(e.getKey()),cfg.maxDistance));
        var p=target==null?null:world.getServer().getPlayerList().getPlayer(target);
        if(!near(p,12)||now-last>20L*cfg.conversationSeconds){
            stopFight();
            if(now%(20L*cfg.angerDecaySeconds)==0)mind.change(-cfg.angerDecayAmount);
            return;
        }
        if(!mind.hostile()&&walker!=null)stopFight();
        if(mind.hostile()&&walker==null&&!helper){
            // Preserve inventories and other block entity data in place.
            if(original.hasBlockEntity()||!world.mayInteract(p,pos)||!world.getBlockState(pos).equals(original)){
                mind.calm();return;
            }
            Walker created=new Walker(world,pos,p,this);
            if(created.spawned){
                walker=created;
                BadBlocks.game.recruit(this,p,now);
                world.removeBlock(pos,false);
                world.levelEvent(2001,pos,net.minecraft.world.level.block.Block.getId(original));
            }else created.close();
        }
        if(mind.hostile()&&walker!=null){
            for(var it=friends.iterator();it.hasNext();){
                var ally=it.next();
                if(!ally.exists()||ally.walker==null||!ally.near(p,14)){ally.close();it.remove();}
                else {ally.walker.mob.setTarget(p);if(now%2==0)ally.walker.move(p,"rush");}
            }
            mind.hp=(int)Math.ceil(walker.mob.getHealth());
            if(now>=tacticEnd){
                tactic=List.of("rush","orbit","feint","dance","rush").get(world.getRandom().nextInt(5));
                tacticEnd=now+38;
            }
            walker.mob.setTarget(p);
            if(now%2==0)walker.move(p,tactic);
            if(bubble!=null)bubble.setPos(walker.feet.add(0,2.18,0));
        }
        Vec3 from=walker==null?Vec3.atCenterOf(pos).add(0,.58,0):walker.feet.add(0,.8,0);
        Vec3 to=p.position().add(0,.95,0);
        if(walker==null&&mind.anger>=21&&cfg.visuals&&now%12==0)
            world.sendParticles(ParticleTypes.ANGRY_VILLAGER,from.x,from.y+.35,from.z,2,.19,.1,.19,0);
        if(spit!=null){
            Vec3 next=spit.lerp(aim,1.0/flight);
            if(!clear(spit,next,p)){spit=null;return;}
            spit=next;
            if(cfg.visuals)world.sendParticles(ParticleTypes.SPIT,next.x,next.y,next.z,3,.04,.04,.04,0);
            if(--flight==0){
                if(!p.isCreative()&&to.distanceToSqr(aim)<1)p.hurtServer(world,world.damageSources().generic(),cfg.spitDamage);
                spit=null;
            }
        }
        if(now<attackAt||mind.anger<41||!clear(from,to,p))return;
        if(walker!=null&&from.distanceToSqr(to)<6.25)return;
        {
            world.playSound(null,from.x,from.y,from.z,SoundEvents.LAVA_POP,SoundSource.BLOCKS,1f,.72f);
            forceSpit=false;spit=from;aim=to;flight=9;attackAt=now+Math.max(10,cfg.spitCooldownTicks);
        }

    }
    void stopFight(){
        for(var ally:friends)ally.close();
        friends.clear();
        forceSpit=false;
        if(walker!=null){
            walker.close();
            if(!helper&&!defeated&&world.isLoaded(pos)&&world.getBlockState(pos).isAir())
                world.setBlock(pos,original,3);
            walker=null;
        }
        if(bubble!=null)bubble.setPos(Vec3.atCenterOf(pos).add(0,.72,0));
        spit=null;
    }
    void close(){clearOutline();revision++;stopFight();if(bubble!=null)bubble.discard();}
}

