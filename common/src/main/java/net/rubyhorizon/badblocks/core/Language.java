package net.rubyhorizon.badblocks.core;

import java.util.*;
import java.util.regex.*;

public final class Language {
    private static final Pattern WORD=Pattern.compile("[\\p{L}\\p{M}\\p{N}_]+");
    private static final Pattern SWEAR=Pattern.compile("(?iu)(?:.*(?:ху[йеяиюё]|пизд|пезд|бля[дт]|fuck|ебан|ебат|ебну|ебут|ебал|ебуч|ебись|ебок|ебло|ебаш|ебен|ебли|уеб|заеб|выеб|долбоеб|наеб|охуе|охре|нахер|мудак|мудил|мраз|гандон|говн|жоп|залуп|сука|суки|сучк|дерьм|шлюх|сран|хрен|shit|bitch|asshole|cunt).*|бля+|еб|ебу|ебет|сук|хер.*|блин)");
    public static String mask(String line,boolean all,Collection<String> bans){
        return WORD.matcher(line).replaceAll(m->{
            String word=m.group().toLowerCase(Locale.ROOT).replace('ё','е');
            boolean hide=all&&SWEAR.matcher(word).matches();
            for(String b:bans)if(b!=null&&!b.isBlank()&&word.contains(b.toLowerCase(Locale.ROOT).replace('ё','е')))hide=true;
            return hide?"▓".repeat(Math.min(14,Math.max(3,word.length()))):Matcher.quoteReplacement(m.group());
        });
    }
}