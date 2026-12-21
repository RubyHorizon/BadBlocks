package net.rubyhorizon.badblocks.core;

import java.util.*;

public final class DialogueLanguage {
    private static final Map<String,List<String>> LINES=Map.of(
        "pl",List.of("Po co ci jestem?","Wyjaśnij mi to.","Zgoda!"),
        "pt",List.of("Por que precisa de mim?","Explique primeiro.","Combinado!"),
        "en",List.of("Hey! What are you building?","Please explain first.","Deal. Take me!"),
        "de",List.of("Hey! Was baust du denn?","Erklär es mir zuerst.","Abgemacht. Nimm mich!"),
        "es",List.of("¡Eh! ¿Qué estás construyendo?","Explícamelo primero.","¡Trato hecho!"),
        "fr",List.of("Hé ! Que construis-tu ?","Explique-moi d’abord.","D’accord, emporte-moi !"),
        "uk",List.of("Гей! Що ти будуєш?","Спочатку поясни.","Домовилися!"),
        "zh",List.of("喂！你要建什么？","先解释一下。","好吧，成交！"),
        "ja",List.of("おい！何を建てるんだ？","まず説明して。","よし、約束だ！")
    );
    public static String line(String locale,int index,String russian){
        if(locale==null||locale.toLowerCase(Locale.ROOT).startsWith("ru"))return russian;
        String lang=locale.toLowerCase(Locale.ROOT).split("[_-]",2)[0];
        return LINES.getOrDefault(lang,LINES.get("en")).get(index);
    }
    private DialogueLanguage(){}
}
