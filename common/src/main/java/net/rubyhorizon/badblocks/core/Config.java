package net.rubyhorizon.badblocks.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;

public final class Config {
    public static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public boolean nsfw=true;
    public boolean enabled=true, visuals=true, persist=true;
    public int chatRadius=30;
    public boolean narrator=true;
    public List<String> excludedBlocks=new ArrayList<>(),excludedWorlds=new ArrayList<>();
    public int permissionSeconds=30,conversationSeconds=60,maxDistance=6,maxActiveBlocks=256,maxHistory=6;
    public int attackCooldownTicks=36,spitCooldownTicks=55,angerDecaySeconds=5,angerDecayAmount=2;
    public float spitDamage=1,attackDamage=3;
    public Map<String,Rules.Voice> voices=Rules.voices();
    public Ai ai=new Ai();
    public VoiceInput voiceInput=new VoiceInput();
    public static final class VoiceInput {
        public boolean enabled=false,allowHttp=false;
        public String apiUrl="",model="whisper-1",tokenEnv="BADBLOCKS_STT_TOKEN";
    }
    public static final class Ai {
        public String apiUrl="",model="",token="",tokenEnv="BADBLOCKS_API_TOKEN";
        transient String localSecret;
        public boolean enabled=false,allowHttp=false;
        public boolean claudeCode=false;
        transient boolean messages;
        void connectLocal(){
            if(!enabled||!claudeCode)return;
            enabled=false;
            Path home=Path.of(System.getProperty("user.home"));
            if(!Files.isRegularFile(home.resolve(".claude/badblocks-opt-in")))return;
            try{
                var env=com.google.gson.JsonParser.parseString(Files.readString(home.resolve(".claude/settings.json")))
                    .getAsJsonObject().getAsJsonObject("env");
                String base=env.get("ANTHROPIC_BASE_URL").getAsString();
                String selected=env.get("ANTHROPIC_MODEL").getAsString();
                String secret=env.get("ANTHROPIC_AUTH_TOKEN").getAsString();
                if(!base.startsWith("https://")||selected.isBlank()||secret.isBlank())return;
                apiUrl=base;model=selected;localSecret=secret;messages=true;enabled=true;
            }catch(Exception ignored){enabled=false;}
        }
        public int timeoutSeconds=10,intervalSeconds=3,dailyLimit=1000,concurrency=4;
    }
    public static Config load(Path path) throws Exception {
        Files.createDirectories(path.getParent());
        if(Files.notExists(path)){
            var fresh=new Config();
            Files.writeString(path,JSON.toJson(fresh));
        }
        Config c=JSON.fromJson(Files.readString(path),Config.class);
        Objects.requireNonNull(c.ai);Objects.requireNonNull(c.voiceInput);
        c.excludedBlocks=List.copyOf(c.excludedBlocks);
        c.excludedWorlds=List.copyOf(c.excludedWorlds);
        var merged=Rules.voices();merged.putAll(c.voices);c.voices=Map.copyOf(merged);
        for(var v:c.voices.values()) List.of(v.trait(),v.hello(),v.hint());
        if(c.maxHistory<0||c.maxHistory>20||c.maxActiveBlocks<1||c.maxActiveBlocks>2048||
           c.angerDecaySeconds<1||c.angerDecayAmount<0||c.chatRadius<1||c.maxDistance<1||
           c.attackCooldownTicks<1||c.spitCooldownTicks<1||c.permissionSeconds<1||c.conversationSeconds<1)
            throw new IllegalArgumentException("Invalid limits");
        c.ai.connectLocal();
        return c;
    }
    public boolean applies(String world,String id){
        return enabled&&!excludedWorlds.contains(world)&&excludedBlocks.stream().noneMatch(x->
            x.endsWith("*")?id.startsWith(x.substring(0,x.length()-1)):x.equals(id));
    }
}