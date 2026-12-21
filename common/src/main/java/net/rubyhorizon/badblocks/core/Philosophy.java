package net.rubyhorizon.badblocks.core;
import java.util.*;

public final class Philosophy {
    private final Set<String> answers=new HashSet<>();
    private String reflection="";
    public int progress(){return answers.size();}
    public boolean answer(String input){
        String s=input.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}]","");
        int min=s.matches(".*[一-龯ぁ-ヿ].*")?4:12;
        if(min==12&&input.strip().split("[^\\p{L}]+").length<3)return false;
        if(s.length()<min||s.chars().distinct().count()<4||!Language.mask(input,true,List.of()).equals(input))return false;
        for(String previous:answers)if(previous.contains(s)||s.contains(previous))return false;
        if(answers.size()>=3||!answers.add(s))return false;
        reflection=s.matches(".*(друз|друг|семь|любим|родител).*")?"Близость измеряют не шагами, а тем, кто остаётся рядом в трудный час. ":
            s.matches(".*(дом|жиль|убежищ).*")?"Стены укрывают от дождя. Домом их делает тот, кто ждёт внутри. ":
            s.matches(".*(один|страш|страх|боюсь).*")?"Признаться в страхе бывает труднее, чем шагнуть в темноту. ":"";
        return true;
    }
    private static final Map<String,String[]> lines=Map.of(
        "ru",new String[]{"Я держу этот мир с его первого рассвета. А что держит тебя, когда всё рушится?","Даже камень держится на соседях. Расскажи, ради кого ты строишь.","У каждого прохода есть цена. Что ты оставишь миру взамен?","Я верю тебе. Открой путь алмазной или незеритовой мотыгой.","Не спеши. Расскажи своими словами, почему это важно для тебя."},
        "en",new String[]{"I hold up the world. What holds you up when all else falls?","Even stone leans on others. Who do you build for?","What will you give the world in return?","I trust you. Use a diamond or netherite hoe.","Take your time. Why does it matter to you?"},
        "uk",new String[]{"Я тримаю світ. Що тримає тебе?","Для кого ти будуєш?","Що ти залишиш світу натомість?","Вірю тобі. Візьми алмазну або незеритову мотику.","Чому це важливо для тебе?"},
        "de",new String[]{"Ich trage die Welt. Was trägt dich?","Für wen baust du?","Was gibst du der Welt zurück?","Ich vertraue dir. Nimm eine Diamant- oder Netherithacke.","Warum ist es dir wichtig?"},
        "fr",new String[]{"Je soutiens le monde. Qui te soutient ?","Pour qui bâtis-tu ?","Que donneras-tu au monde en retour ?","Prends une houe en diamant ou en netherite.","Pourquoi cela compte-t-il pour toi ?"},
        "es",new String[]{"Sostengo el mundo. ¿Qué te sostiene?","¿Para quién construyes?","¿Qué darás al mundo a cambio?","Usa una azada de diamante o netherita.","¿Por qué te importa?"},
        "pl",new String[]{"Podtrzymuję świat. Co daje ci siłę?","Dla kogo budujesz?","Co dasz światu w zamian?","Użyj diamentowej lub netherytowej motyki.","Dlaczego to ważne?"},
        "pt",new String[]{"Sustento o mundo. O que te sustenta?","Para quem você constrói?","O que dará ao mundo em troca?","Use uma enxada de diamante ou netherita.","Por que isso importa?"},
        "zh",new String[]{"我支撑着世界。什么支撑着你？","你为谁建造？","你将如何回报世界？","请使用钻石锄或下界合金锄。","为什么这对你很重要？"},
        "ja",new String[]{"私は世界を支える。君を支えるものは？","誰のために建てる？","世界に何を返す？","ダイヤかネザライトのクワを使って。","なぜ大切なのか聞かせて。"});
    public String line(String locale,int index){
        String line=lines.getOrDefault(locale.split("_")[0],lines.get("en"))[index];
        if(!locale.startsWith("ru")||reflection.isEmpty()||index==0||index>=3)return line;
        return reflection+(index==1?"Ради кого ты строишь?":"Что ты оставишь миру взамен?");
    }
}
