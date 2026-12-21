package net.rubyhorizon.badblocks.fabric;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;

/** A vanilla pathfinding mob. Dialogue controls its target, goals control movement. */
final class BlockMob extends Zombie {
    final Encounter encounter;
    BlockMob(ServerLevel level,Encounter encounter){
        super(EntityTypes.ZOMBIE,level);
        this.encounter=encounter;
        setBaby(false);setInvisible(true);setSilent(true);setPersistenceRequired();
        setCanPickUpLoot(false);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.25);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(encounter.cfg.attackDamage);
        setHealth(20);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.15,false));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,net.minecraft.world.entity.player.Player.class,8));
        goalSelector.addGoal(3,new RandomLookAroundGoal(this));
    }
    @Override protected void updateInvisibilityStatus(){setInvisible(true);}
    @Override protected boolean isSunSensitive(){return false;}
    @Override public boolean shouldBeSaved(){return false;}
    @Override public boolean hurtServer(ServerLevel level,DamageSource source,float amount){
        if(encounter==null)return false;
        if(source.getEntity() instanceof ServerPlayer p){
            var state=encounter.original;
            boolean needsTool=state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                ||state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE)
                ||state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL)
                ||state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_HOE);
            if(!level.mayInteract(p,encounter.pos)||!p.hasCorrectToolForDrops(state)
                    ||(needsTool&&p.getMainHandItem().getDestroySpeed(state)<=1)){
                encounter.speak("Подбери подходящий инструмент!",level.getServer().getTickCount());return false;
            }
            encounter.last=level.getServer().getTickCount();
        }
        // Vanilla damage handling supplies hurt animation, knockback and death.
        boolean hit=super.hurtServer(level,source,amount);
        if(hit){
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,getX(),getY()+.8,getZ(),12,.35,.4,.35,.12);
            level.playSound(null,blockPosition(),net.minecraft.sounds.SoundEvents.PLAYER_HURT,
                net.minecraft.sounds.SoundSource.HOSTILE,1f,1f);
        }
        return hit;
    }
    @Override protected boolean shouldDropLoot(ServerLevel level){return false;}
    @Override public void die(DamageSource source){
        if(!isDeadOrDying()||!encounter.defeated){
            encounter.defeated=true;
            var level=(ServerLevel)level();
            var attacker=source.getEntity();
            var tool=attacker instanceof ServerPlayer p?p.getMainHandItem():net.minecraft.world.item.ItemStack.EMPTY;
            if(Boolean.getBoolean("badblocks.audit"))BadBlocks.LOG.info("Living block defeated: {}",encounter.id);
            net.minecraft.world.level.block.Block.dropResources(encounter.original,level,blockPosition(),null,attacker,tool);
        }
        super.die(source);
    }
}
