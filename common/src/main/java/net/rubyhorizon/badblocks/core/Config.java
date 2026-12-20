package net.rubyhorizon.badblocks.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;

public final class Config {
    public static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public boolean nsfw=false;
    public boolean enabled=true, visuals=true, persist=true;
    public List<String> excludedBlocks=new ArrayList<>(),excludedWorlds=new ArrayList<>();
    public int chatRadius=16,permissionSeconds=30,conversationSeconds=60,maxDistance=6,maxActiveBlocks=256,maxHistory=6;
    public int attackCooldownTicks=36,spitCooldownTicks=55,angerDecaySeconds=5,angerDecayAmount=2;
    public float spitDamage=1,attackDamage=3;
    public Map<String,Rules.Voice> voices=Rules.voices();
    public Ai ai=new Ai();
    public static final class Ai {
        public String apiUrl="",model="",token="",tokenEnv="BADBLOCKS_API_TOKEN";
        public boolean enabled=false,allowHttp=false;
        public int timeoutSeconds=10,intervalSeconds=3,dailyLimit=1000,concurrency=4;
    }
    public static Config load(Path path) throws Exception {
        Files.createDirectories(path.getParent());
        if(Files.notExists(path)) Files.writeString(path,JSON.toJson(new Config()));
        Config c=JSON.fromJson(Files.readString(path),Config.class);
        Objects.requireNonNull(c.ai);
        c.excludedBlocks=List.copyOf(c.excludedBlocks);
        c.excludedWorlds=List.copyOf(c.excludedWorlds);
        c.voices=Map.copyOf(c.voices);
        for(var v:c.voices.values()) List.of(v.trait(),v.hello(),v.hint());
        if(c.maxHistory<0||c.maxHistory>20||c.maxActiveBlocks<1||c.maxActiveBlocks>2048||
           c.angerDecaySeconds<1||c.angerDecayAmount<0||c.chatRadius<1||c.maxDistance<1||
           c.attackCooldownTicks<1||c.spitCooldownTicks<1||c.permissionSeconds<1||c.conversationSeconds<1)
            throw new IllegalArgumentException("Invalid limits");
        return c;
    }
    public boolean applies(String world,String id){
        return enabled&&!excludedWorlds.contains(world)&&excludedBlocks.stream().noneMatch(x->
            x.endsWith("*")?id.startsWith(x.substring(0,x.length()-1)):x.equals(id));
    }
}