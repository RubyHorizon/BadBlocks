package net.rubyhorizon.badblocks.core;

import java.util.*;
import java.util.regex.*;

public final class Language {
    private static final Pattern WORD=Pattern.compile("[\\p{L}\\p{M}\\p{N}_]+");
    private static final Pattern SWEAR=Pattern.compile("(?iu)(?:.*(?:ху[йеяиюё]|пизд|пезд|бля[дт]|fuck|ебан|ебат|ебну|ебут|ебал|ебуч|ебись|ебок|ебло|ебаш|ебен|ебли|уеб|заеб|выеб|долбоеб|наеб|охуе|охре|нахер|мудак|мудил|мраз|гандон|говн|жоп|залуп|сука|суки|сучк|дерьм|шлюх|сран|хрен|пидор|пидар|педик|пидр|долбаеб|бляд|ебл|сучар|суку|ебеш|залуп|fuck|shit|scheiß|scheiss|fotze|fick|merde|putain|bordel|mierda|joder|carajo|porra|caralho|foda|kurw|pierdol|jeban|хуй|їбан|пизд|操你|他妈的|くそ|クソ|ちくしょう|bitch|asshole|cunt).*|бля+|еб|ебу|ебет|сук|хер.*|блин)");
    public static String mask(String line,boolean all,Collection<String> bans){
        for(String phrase:bans)if(phrase!=null&&phrase.contains(" ")&&!phrase.isBlank())
            line=Pattern.compile(Pattern.quote(phrase),Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(line).replaceAll("░▓▓▓░");
        return WORD.matcher(line).replaceAll(m->{
            String word=m.group().toLowerCase(Locale.ROOT).replace('ё','е');
            boolean hide=all&&SWEAR.matcher(word).matches();
            for(String b:bans)if(b!=null&&!b.isBlank()&&word.contains(b.toLowerCase(Locale.ROOT).replace('ё','е')))hide=true;
            return hide?"░"+"▓".repeat(Math.min(12,Math.max(1,word.length()-2)))+"░":Matcher.quoteReplacement(m.group());
        });
    }
}