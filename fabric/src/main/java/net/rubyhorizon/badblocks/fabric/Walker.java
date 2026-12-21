package net.rubyhorizon.badblocks.fabric;

import net.minecraft.world.entity.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.*;
import com.mojang.math.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import java.util.function.Consumer;

/** Server-side puppet. Keep the real block and its inventory in place. */
final class Walker {
    final ServerLevel level;
    final Interaction box;
    final List<Display.BlockDisplay> parts=new ArrayList<>();
    Vec3 feet;
    int tick,punch;
    Walker(ServerLevel world,BlockPos origin,ServerPlayer target,Consumer<ServerPlayer> hit){
        level=world;
        feet=Vec3.atBottomCenterOf(origin.above());
        for(Direction dir:Direction.Plane.HORIZONTAL){
            Vec3 v=Vec3.atBottomCenterOf(origin.relative(dir));
            if(free(v)&&(!free(feet)||v.distanceToSqr(target.position())<feet.distanceToSqr(target.position())))feet=v;
        }
        box=new Interaction(EntityTypes.INTERACTION,world){
            public boolean shouldBeSaved(){return false;}
            public boolean skipAttackInteraction(Entity attacker){
                if(attacker instanceof ServerPlayer player)hit.accept(player);
                return true;
            }
        };
        box.setWidth(1.05f);box.setHeight(1.45f);box.setPos(feet);world.addFreshEntity(box);
        add(world.getBlockState(origin));
        for(int i=0;i<2;i++){
            add(color("black")); add(color("white")); // arm and glove
            add(color("black")); add(color("red"));   // leg and shoe
            add(color("white")); add(color("black")); // eye and pupil
        }
        add(color("black"));
        for(String tint:List.of("pink","white","white","black","black","yellow","red"))add(color(tint));
        move(target,"rush");
    }
    static BlockState color(String c){
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:"+c+"_concrete")).defaultBlockState();
    }
    boolean free(Vec3 v){
        return level.isLoaded(BlockPos.containing(v))&&level.noCollision(new AABB(v.x-.37,v.y+.01,v.z-.37,v.x+.37,v.y+1.43,v.z+.37));
    }
    void add(BlockState state){
        var part=new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY,level){
            public boolean shouldBeSaved(){return false;}
        };
        part.setBlockState(state);part.setPos(feet);part.setPosRotInterpolationDuration(2);
        part.setTransformationInterpolationDuration(2);parts.add(part);
    }
    void pose(int i,Quaternionf facing,double x,double y,double z,double w,double h,double d,double roll,double swing){
        var part=parts.get(i);
        var q=new Quaternionf(facing).rotateZ((float)roll).rotateX((float)swing);
        var size=new Vector3f((float)w,(float)h,(float)d);
        var offset=facing.transform(new Vector3f((float)x,(float)y,(float)z))
            .sub(q.transform(new Vector3f(size).mul(.5f)));
        part.setPos(feet);
        part.setTransformation(new Transformation(offset,q,size,new Quaternionf()));
        part.setTransformationInterpolationDelay(0);
        if(tick==1)level.addFreshEntity(part);
    }
    Vec3 grounded(Vec3 at){
        for(int i=0;i<5&&free(at.add(0,-.2,0));i++)at=at.add(0,-.2,0);
        return free(at.add(0,-.21,0))?null:at;
    }
    void move(ServerPlayer target,String tactic){
        tick++;
        Vec3 delta=target.position().subtract(feet).multiply(1,0,1);
        double distance=delta.length();
        double phase=tick*.88,beat=Math.sin(phase),lift=Math.abs(beat);
        double forward=distance>1.85?.25:distance<1.35?-.18:0,side=0;
        switch(tactic){
            case "rush" -> forward*=1.5;
            case "orbit" -> {side=.23;forward=(distance-2)*.12;}
            case "feint" -> forward=tick%16<6?-.18:distance>1.35?.39:0;
            case "dance" -> side=.29*Math.sin(tick*.5);
            case "flee" -> forward=distance<4?-.24:0;
        }
        Vec3 step=delta.normalize().scale(Math.clamp(forward,-.3,.4)).add(delta.normalize().yRot(1.5708f).scale(side));
        boolean walk=step.lengthSqr()>.001;
        if(walk)for(float turn:new float[]{0,.8f,-.8f,1.48f,-1.48f}){
            Vec3 next=feet.add(step.yRot(turn));
            if(!free(next)){
                if(!free(feet.add(0,1,0))||!free(next.add(0,1,0)))continue;
                next=next.add(0,1,0);
            }
            Vec3 ground=grounded(next);
            if(ground!=null){feet=ground;break;}
        }
        box.setPos(feet);
        var face=new Quaternionf().rotateY((float)Math.atan2(delta.x,delta.z));
        double lean=beat*(tactic.equals("dance")?.34:walk?.19:.09),hop=.87+lift*(tactic.equals("dance")?.38:walk?.17:.06);
        pose(0,face,lean,hop,0,.91,.91,.91,-lean,0);
        for(int j=0;j<2;j++){
            int i=1+j*6,s=j*2-1;
            double swing=s*beat,reach=punch>0&&s==1?.68:0;
            pose(i,face,lean+s*.58,hop,.14+swing*.15+reach*.5,.135,.48,.14,s*.6,swing+reach);
            pose(i+1,face,lean+s*.73,hop-.16+swing*.18,.18+swing*.28+reach,.29,.29,.29,-lean,0);
            double knee=Math.max(0,swing)*.24;
            pose(i+2,face,s*.24,.32+knee*.5,swing*.10,.14,.43,.14,s*.14,-swing*.65);
            pose(i+3,face,s*.27,.10+knee,.10+swing*.22,.31,.20,.43,s*.12,-knee);
            pose(i+4,face,lean+s*.185,hop+.09-s*lean*.18,.466,.32,j==0?.44:.23,.06,-lean,0);
            pose(i+5,face,lean+s*.12+s*.04*beat,hop+.07-s*lean*.18+s*.055*beat,.51,.108,.14,.04,-lean,0);
        }
        pose(13,face,lean,hop-.21,.47,.46,punch>0?.28:.16,.05,lean,0);
        pose(14,face,lean+.11*beat,hop-.36,.58,.16,.28,.09,.55*beat,-.48);
        for(int j=0;j<2;j++){
            int s=2*j-1;
            pose(15+j,face,lean+s*.085,hop-.18,.52,.116,j==0?.145:.09,.06,.18*s,0);
            pose(17+j,face,lean+s*.21,hop+.31-s*.05,.51,.34,.067,.06,s*.44-lean,0);
        }
        pose(19,face,lean,hop+.55,0,.065,.25,.065,-lean,0);
        pose(20,new Quaternionf(face).rotateY(tick*1.14f),lean,hop+.7,0,.83,.07,.13,.17*beat,0);
        if(punch>0)punch--;
    }
    void close(){box.discard();parts.forEach(Entity::discard);}
}