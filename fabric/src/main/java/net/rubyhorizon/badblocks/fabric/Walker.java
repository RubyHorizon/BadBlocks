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
    final BlockMob mob;
    final boolean spawned;
    final List<Display.BlockDisplay> parts=new ArrayList<>();
    Vec3 feet;
    int tick,punch;
    Walker(ServerLevel world,BlockPos origin,ServerPlayer target,Encounter encounter){
        level=world;
        mob=new BlockMob(BlockEntities.LIVING_BLOCK,world);
        mob.initialize(encounter);
        feet=Vec3.atBottomCenterOf(origin);
        for(Direction dir:Direction.Plane.HORIZONTAL){
            Vec3 v=Vec3.atBottomCenterOf(origin.relative(dir));
            if(free(v)){feet=v;break;}
        }
        mob.setPos(feet);mob.setTarget(target);
        spawned=world.addFreshEntity(mob);
        add(encounter.original);
        for(int i=0;i<2;i++){
            add(color("black")); add(color("white")); // arm and glove
            add(color("black")); add(color("red"));   // leg and shoe
            add(color("white")); add(color("black")); // eye and pupil
        }
        add(color("black"));
        for(String tint:List.of("pink","white","white","black","black","yellow","red"))add(color(tint));
        for(int i=0;i<4;i++)add(color(switch(encounter.variant){case 1->"orange";case 2->"lime";case 3->"magenta";default->"yellow";}));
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
        int variant=mob.encounter.variant;
        double sx=new double[]{1,1.22,.78,1.08}[variant],sy=new double[]{1,.84,1.22,.93}[variant];
        x*=sx;y*=sy;w*=sx;h*=sy;
        if(variant==2&&i==12)x+=.07;
        if(variant==3&&i==14){y+=.12;z+=.12;}
        var size=new Vector3f((float)w,(float)h,(float)d);
        var offset=facing.transform(new Vector3f((float)x,(float)y,(float)z))
            .sub(q.transform(new Vector3f(size).mul(.5f)));
        part.setPos(feet);
        part.setTransformation(new Transformation(offset,q,size,new Quaternionf()));
        part.setTransformationInterpolationDelay(0);
        if(tick==1)level.addFreshEntity(part);
    }
    void move(ServerPlayer target,String tactic){
        tick++;
        parts.getFirst().setBlockState(mob.hurtTime>0 && (mob.hurtTime%4!=0)
            ? color("red") : mob.encounter.original);
        feet=mob.position();
        Vec3 delta=target.position().subtract(feet).multiply(1,0,1);
        boolean walk=mob.getDeltaMovement().horizontalDistanceSqr()>.0001;
        double phase=tick*.88,beat=Math.sin(phase),lift=Math.abs(beat);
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
        for(int k=0;k<4;k++){
            int side=k%2==0?1:-1;
            double row=k/2;
            switch(mob.encounter.variant){
                case 1 -> pose(21+k,face,lean+side*(.56+.18*row),hop+.32+.12*row,0,.14,.48,.14,-side*(.8+beat*.25),0);
                case 2 -> pose(21+k,face,lean+side*.48,hop-.36+row*.36,.3,.16,.18,.65,beat,.5*side*beat);
                case 3 -> pose(21+k,face,lean+side*(.12+.22*row),hop+.57,0,.16,.34+row*.23,.18,side*.18,0);
                default -> pose(21+k,face,lean+side*(.08+.15*row),hop-.07,.55,.18,.07,.07,side*(.25+row*.45),0);
            }
        }
        if(punch>0)punch--;
    }
    void close(){mob.discard();parts.forEach(Entity::discard);}
}