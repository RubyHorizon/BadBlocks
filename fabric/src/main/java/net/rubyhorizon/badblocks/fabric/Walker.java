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
        if(encounter.helper)feet=Vec3.atBottomCenterOf(origin.above());
        else for(Direction dir:Direction.Plane.HORIZONTAL){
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
        for(int i=0;i<4;i++)add(color(switch(encounter.variant){case 0,5->"black";case 1,7->"orange";case 2,8->"lime";case 3->"magenta";case 4->"pink";case 6->"red";default->"yellow";}));
        for(int i=0;i<4;i++)add(color(switch(encounter.variant){case 3,5->"black";case 4->"pink";case 6,9->"red";case 8->"lime";default->"white";}));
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
        int kind=mob.encounter.variant;
        if(kind!=1&&(i==19||i==20||i==14))return;
        if(kind==3&&(i<=4&&i>0||i>=7&&i<=10))return;
        if(kind==7&&i>=5&&i<=6||kind==7&&i>=11&&i<=12)y+=.56;
        if(kind==5&&i>=17&&i<=18){y-=.14;h=.19;roll=0;}
        if(kind==8&&i==15){y+=.48;x=0;h=.24;w=.23;}
        var part=parts.get(i);
        var q=new Quaternionf(facing).rotateZ((float)roll).rotateX((float)swing);
        int variant=mob.encounter.variant;
        double sx=switch(variant){case 1,2,6->1.2;case 4,7->.78;default->1;},sy=switch(variant){case 1,2,6->.82;case 4,7->1.15;default->1;};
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
        double phase=tick*switch(mob.encounter.variant){case 3,6->1.38;case 5,9->.47;default->.88;},beat=Math.sin(phase),lift=Math.abs(beat);
        var face=new Quaternionf().rotateY((float)Math.atan2(delta.x,delta.z));
        switch(mob.encounter.variant){
            case 4 -> face.rotateY(tick*.35f);
            case 6 -> face.rotateY(.45f* (float)beat);
            case 5 -> face.rotateX(.18f);
            case 9 -> face.rotateX(punch>0?.36f:0);
        }
        double lean=beat*(tactic.equals("dance")?.34:walk?.19:.09),hop=.87+lift*(tactic.equals("dance")?.38:walk?.17:.06);
        pose(0,face,lean,hop,0,.91,.91,.91,-lean,0);
        for(int j=0;j<2;j++){
            int i=1+j*6,s=j*2-1;
            double swing=s*beat,reach=punch>0&&(s==1||vicious())?(.38+.04*mob.encounter.variant)*Math.sin(punch*.65):0;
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
        int v=mob.encounter.variant;
        for(int k=0;k<4;k++){
            double s=k%2==0?1:-1,r=k/2;
            switch(v){
                case 0 -> pose(25+k,face,lean+s*.22,hop+.49+r*.09,.27-r*.25,.45,.12,1-r*.3,.1,0);
                case 1 -> pose(25+k,face,lean+s*.64,hop+.26+r*.24,.08,.28,.26,.24,s*.45,beat);
                case 2 -> pose(25+k,face,lean+s*(.64+r*.31),hop+.07+beat*.12,.2,.44,.53,.49,s*beat,.3);
                case 3 -> {
                    for(int t=0;t<2;t++)pose(21+k+t*4,face,s*.68,.39+.1*Math.sin(phase+k+t),r*.52+t*.26-.4,.13,1.1,.12,s*.83,beat*.33);
                }
                case 4 -> pose(25+k,face,s*.28,.51+lift*.1,r*.56-.28,.65,.14,.65,s*.29,0);
                case 5 -> pose(25+k,face,s*(.46+.28*r),.71,.26,.08,1.34,.08,-s*.19,.14*beat);
                case 6 -> pose(25+k,face,s*.93,.81+r*.27,.44,.52,.18,.52,s*.25,beat*.33);
                case 7 -> pose(25+k,face,lean+s*.16,1.36+r*.32,.4,.32,.4,.33,lean,.1);
                case 8 -> pose(25+k,face,s*(.3+r*.38),.53,.1,.13,1.11,.16,s*beat,.5);
                case 9 -> pose(25+k,face,s*.32,.78+r*.51,-.55,.65,.71,.12,0,.2*beat);
            }
            if(v==3)continue;
            int side=k%2==0?1:-1;
            double row=k/2;
            switch(mob.encounter.variant){
                case 4 -> pose(21+k,face,s*.22,.28,.12,.12,.68,.13,s*beat,0);
                case 7 -> pose(21+k,face,lean+s*.14,1.59+r*.1,.71,.32,.1,.45,0,beat*.1);
                case 8 -> pose(21+k,face,s*(.29+r*.11),1.53+r*.25,0,.13,.31,.14,s*.36,beat*.3);
                case 9 -> pose(21+k,face,lean+s*(.12+.22*r),hop+.57,0,.16,.34+r*.23,.18,s*.18,0);
                case 1 -> pose(21+k,face,lean+side*(.56+.18*row),hop+.32+.12*row,0,.14,.48,.14,-side*(.8+beat*.25),0);
                case 2 -> pose(21+k,face,lean+side*.48,hop-.36+row*.36,.3,.16,.18,.65,beat,.5*side*beat);
                case 5 -> pose(21+k,face,lean+side*(.1+.19*row),hop-.12,.56,.25,.12,.08,side*.24,0);
                case 6 -> pose(21+k,face,side*.94,.88+row*.26,.56,.44,.12,.4,side*beat*.32,0);
                default -> pose(21+k,face,lean+side*(.08+.15*row),hop-.07,.55,.18,.07,.07,side*(.25+row*.45),0);
            }
        }
        if(punch>0)punch--;
    }
    boolean vicious(){return switch(mob.encounter.variant){case 2,6,9->true;default->false;};}
    void close(){mob.discard();parts.forEach(Entity::discard);}
}