package net.rubyhorizon.badblocks.core;

import java.util.*;

public final class Rules {
    public record Voice(String trait,String hello,String hint) {}
    public record Answer(String message,int anger_delta,String intent,boolean allow_break,String tone,String refusal) {
        public Answer(String message,int anger,String intent,boolean allow,String tone){
            this(message,anger,intent,allow,tone,"");
        }
        public Answer(String message,int anger,String intent,boolean allow){
            this(message,anger,intent,allow,allow?"kind":"neutral");
        }
    }
    public static final Voice DEFAULT=new Voice("осторожный","Эй! Сначала объясни, зачем я тебе.","объясни");
    public static Map<String,Voice> voices(){
        var map=new TreeMap<String,Voice>();
        for(String row: DATA.strip().split("\\R")){
            String[] v=row.strip().split("\\|");
            for(String name:v[0].split(" ")) map.put("minecraft:"+name,new Voice(v[1],v[2],v[3]));
        }
        return map;
    }
    private static final String DATA="""
        stone cobblestone granite andesite diorite tuff|упрямый|Я тут тысячу лет стою. Что будешь строить?|стро
        deepslate cobbled_deepslate basalt blackstone|ворчливый|Потише! Тут соседи спят.|тих
        dirt grass_block mud clay farmland|обидчивый|Даже не поздороваешься?|привет
        sand red_sand gravel sandstone|паникёр|А если я упаду? Пообещай поймать!|пойма
        oak_log spruce_log birch_log mangrove_log cherry_log pale_oak_log jungle_log dark_oak_log acacia_log|лесник|Посадишь саженец вместо меня?|посаж
        oak_planks spruce_planks birch_planks bricks|мастер|Буду крышей или полом?|дом
        coal_ore deepslate_coal_ore coal_block|заботливый|Тебе холодно там, наверху?|холод
        iron_ore deepslate_iron_ore iron_block|кузнец|На что пойдёт железо?|кирк
        gold_ore deepslate_gold_ore gold_block nether_gold_ore|тщеславный|Скажи, кто здесь ярче всех?|крас
        copper_ore deepslate_copper_ore copper_block|изобретатель|Ты хоть знаешь, что такое молниеотвод?|молни
        diamond_ore deepslate_diamond_ore diamond_block|подозрительный|Дай слово, что не бросишь меня в лаву.|обещ
        emerald_ore deepslate_emerald_ore emerald_block|торговец|А что я получу взамен?|сделк
        redstone_ore deepslate_redstone_ore redstone_block|вспыльчивый|Не замыкай мне контакты!|спокой
        lapis_ore deepslate_lapis_ore lapis_block bookshelf|мудрец|Что хочешь зачаровать?|чар
        obsidian crying_obsidian bedrock ancient_debris|гордый|Сначала прояви уважение.|уваж
        glass glass_pane ice packed_ice blue_ice|хрупкий|Только аккуратно, ладно?|аккурат
        chest barrel furnace crafting_table|хозяйственный|Куда меня переставишь?|дом
        netherrack magma_block glowstone|задира|Слабо меня разозлить?|слабо
        snow snow_block slime_block honey_block|шутник|Давай сначала сыграем в догонялки!|игр
        cactus|колючий охранник|Пароль от пустыни знаешь?|песок
        pumpkin carved_pumpkin jack_o_lantern|режиссёр ужастиков|Сыграешь пугало в моём кино?|сыгра
        melon|арбузный сомелье|По мне стучат только для проверки спелости!|спел
        hay_block|фермер|Это лошади на зиму! А ты кому везёшь?|лошад
        chiseled_bookshelf lectern|библиотекарь|Верни сначала книжку с прошлого лета.|верну
        tnt|взрывной комик|У меня короткий фитиль. Есть шутка покороче?|шут
        jukebox note_block|диджей|Попади киркой в такт, потом поговорим.|ритм
        beacon|диспетчер|Докладывай координаты будущей базы!|баз
        enchanting_table|маг|Скажи заклинание вежливости.|пожалуйста
        amethyst_block budding_amethyst amethyst_cluster|оперная певица|Слышишь, как звенит моя высокая нота?|слышу
        moss_block moss_carpet|соня|Пять минут ещё. Укроешь меня?|укро
        spruce_leaves oak_leaves cherry_leaves birch_leaves|сплетница|Ты уже слышал новости от дуба?|дуб
        sponge wet_sponge|уставший спасатель|Опять океан сушить? Дай отпуск!|отпуск
        bell|городской глашатай|Объявляю начало переговоров! Чего просишь?|прошу
        sculk sculk_sensor sculk_catalyst|параноик|Ни звука. Ты тоже слышал шаги?|тихо
        soul_sand soul_soil|хор призраков|Нас тут много. Уговори всех сразу.|всех
        prismarine dark_prismarine sea_lantern|капитан|На каком судне поплывём, матрос?|кораб
        blue_ice|гонщик|Дорогу для лодок строишь?|лод
        anvil chipped_anvil damaged_anvil|усталый кузнец|Со мной таскаться тяжело. Осилишь?|сил
        dispenser dropper hopper|кладовщик|Покажи накладную на перемещение.|склад
        piston sticky_piston observer|инженер|Кто будет работать за меня?|замен
        red_mushroom_block brown_mushroom_block mushroom_stem|грибной шаман|Дождя давно не было. Наколдуешь?|дожд
        bamboo bamboo_block sugar_cane|акробат|Я ещё выше вырасту! Дай шанс.|шанс
        end_stone purpur_block|загадочный|Конец или начало?|начал
        slime_block|желейный профессор|Сколько раз подпрыгнешь ради науки?|прыг
        honey_block|липкий романтик|Обещай, что не бросишь меня на полпути.|обещ
        quartz_block quartz_pillar|театрал|Произнеси монолог перед моим уходом.|монолог
        terracotta white_terracotta orange_terracotta|гончар|Какой узор мне пойдёт?|узор
        white_wool red_wool blue_wool|овечий бард|Бе-е-емоль или до мажор?|пес
        obsidian|драматический аристократ|Я пережил три извержения. А ты?|уваж
        soul_torch soul_lantern|потусторонний фонарщик|Кто погасил мою душу?|свет
        sea_pickle conduit|подводный диджей|Включи мне океанский бас!|бас
        dried_kelp_block kelp|морской бухгалтер|Где акт приёма водорослей?|акт
        slime_block honey_block|желейный боксёр|Первый раунд ты проиграл ещё до начала!|раунд
        target hay_block|спортсмен|Попади словом прямо в яблочко.|цель
        tnt|нервный пиротехник|Только спокойно. Кто трогал мой фитиль?|спокой
        gravel sand|каскадёр|У меня контракт на эффектное падение!|паден
        copper_block exposed_copper weathered_copper oxidized_copper|стареющий робот|У меня патина или просто понедельник?|патин
        pale_moss_block pale_moss_carpet|ночной детектив|Кто шуршал в лесу вчера?|лес
        bone_block bone_meal|скелет-философ|Существую ли я без скелета?|существ
        respawn_anchor|фаталист, за каждым выбором видишь альтернативную жизнь|Начнём сначала?|жизн
        ender_chest|хранитель чужих тайн, ценишь доверие|Сумеешь сохранить секрет?|секрет
        dragon_egg|наследник без трона, боишься одиночества|Кто будет моей семьёй?|семь
        lightning_rod|азартный ловец бурь, любишь риск|Гроза близко?|гроз
        resin_block|музыкальный критик, ищешь искренность в музыке|Что слушаешь в шахте?|музык
        campfire soul_campfire|походный рассказчик, любишь истории незнакомцев|Расскажи о дороге.|дорог
        composter|убеждённый эколог, превращаешь провал в новый рост|Что вырастим?|раст
        end_rod|театральный осветитель, ищешь героя сцены|Кому светить?|свет
        brewing_stand|рассеянный алхимик, проверяешь гипотезы на себе|Какая у тебя гипотеза?|зель
        cobweb|плетёшь интриги, во всём ищешь связи|Кого знаешь?|зна
        bookshelf|книжный сноб|Назови любимую главу.|глав
        """;
    public static Answer reply(Voice v,String input,int turns){
        String s=input.toLowerCase(Locale.ROOT);
        if(s.matches(".*(дурак|сломаю|заткнись|слабо|злись|идиот|stupid).*"))
            return new Answer("Ах так?! Ну держись!",22,"warn",false);
        if(s.contains(v.hint()) || s.matches(".*(пожалуйста|прошу|прости|извини|please|спасибо|будь ласка|bitte|por favor|proszę|plait|plaît|请|お願い).*"))
            return new Answer("Договорились. Забирай меня!",-15,"surrender",true);
        return new Answer(turns==1 ? v.hello() : "Попроси по-хорошему, и я подумаю.",4,"talk",false);
    }
    public static final class Mind {
        public int anger,hp=20;
        public boolean hostile(){return anger>=81;}
        public void change(int n){anger=Math.clamp((long)anger+n,0,100);}
        public void calm(){anger=0;hp=20;}
        public boolean hit(boolean tool,int damage){
            if(!hostile() || !tool)return false;
            hp-=Math.clamp(damage,3,8);
            return hp<=0;
        }
    }
}