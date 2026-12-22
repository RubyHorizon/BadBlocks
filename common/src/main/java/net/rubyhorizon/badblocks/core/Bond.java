package net.rubyhorizon.badblocks.core;

import java.util.*;

/** One player's relationship with one block. Mutated only on the server thread. */
public final class Bond {
    public enum Path { KINDNESS, PRESSURE, BARGAIN, REFLECTION }
    public static Path path(String id,long pos,String world){
        if(id.equals("minecraft:bedrock"))return Path.REFLECTION;
        var rng=new SplittableRandom(pos^((long)world.hashCode()<<32)^id.hashCode());
        int roll=rng.nextInt(100);
        int toughness=id.matches(".*(netherrack|basalt|magma_block|blackstone|tnt|anvil)")?76:
            id.matches(".*(glass|leaves|log|wool|ice|flower|bookshelf)")?4:18;
        if(roll<toughness)return Path.PRESSURE;
        if(roll<(id.matches(".*(gold|emerald|chest|hopper|ore).*")?85:toughness+18))return Path.BARGAIN;
        return Path.KINDNESS;
    }
    public final List<String> history=new ArrayList<>();
    private int offenses,grudge,pressure,insight;
    private String last="",lastOffense="";
    public void remember(String line,int limit){
        history.add(line);
        while(history.size()>limit)history.removeFirst();
    }
    public Map<String,Object> context(Path path){
        return Map.of("path",path,"past_abuse",offenses,"last_abuse",lastOffense,"grudge",grudge,
            "pressure",pressure,"insight",insight);
    }
    public static boolean abusive(String s){
        return s.toLowerCase(Locale.ROOT).matches(".*(дурак|идиот|тупиц|тупой|заткнись|сломаю тебя|убью|ничтожество|мразь|пош[её]л на|дебил|stupid|idiot|shut up|kill you|moron|дурень|ідіот|dummkopf|imbécil|imbécile|głupek|傻逼|馬鹿).*");
    }
    public boolean accept(Path path,String text,Rules.Answer reply){
        String normalized=text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");
        if(normalized.isEmpty()||normalized.equals(last))return false;
        last=normalized;
        boolean hostile=abusive(text)||reply.tone().equals("abuse");
        if(hostile){
            offenses++;lastOffense=text;grudge=Math.min(3,grudge+1);pressure=Math.min(3,pressure+1);
            return path==Path.PRESSURE&&pressure>=2&&reply.allow_break();
        }
        pressure=0;
        if(grudge>0){
            if(Set.of("apology","kind","insight").contains(reply.tone()))grudge--;
            return false;
        }
        if(path==Path.REFLECTION&&reply.tone().equals("insight"))insight=Math.min(3,insight+1);
        if(!reply.allow_break()||reply.anger_delta()>0)return false;
        return switch(path){
            case PRESSURE -> false;
            case KINDNESS -> Set.of("kind","apology","offer","insight").contains(reply.tone());
            case BARGAIN -> reply.tone().equals("offer");
            case REFLECTION -> insight>=2&&reply.tone().equals("insight");
        };
    }
}
