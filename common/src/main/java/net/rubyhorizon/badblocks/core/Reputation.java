package net.rubyhorizon.badblocks.core;

import java.util.*;

/** Per-player encounters, shared by block type and dimension. */
public final class Reputation {
    public record Event(String player,String world,String block,int x,int y,int z,int change) {}
    public static double score(List<Event> events,UUID player,String world,String block,int x,int y,int z){
        double score=0;
        for(var e:events){
            if(!e.player().equals(player.toString()))continue;
            double d=(double)(e.x()-x)*(e.x()-x)+(double)(e.y()-y)*(e.y()-y)+(double)(e.z()-z)*(e.z()-z);
            boolean sameWorld=e.world().equals(world),sameType=e.block().equals(block);
            if(!sameWorld)continue;
            score+=e.change()*(sameWorld&&sameType&&d<=16*16?3:sameWorld&&sameType&&d<=100*100?1.5:.5);
        }
        return score;
    }
    private Reputation(){}
}
