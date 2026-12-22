package net.rubyhorizon.badblocks.core;

import java.util.*;

public record Disposition(String manner,String opening,boolean coarse) {
    private static final List<Disposition> styles=List.of(
        new Disposition("Безупречно вежлив, на вы, даже в ярости благодаришь за визит","Прошу простить мою несговорчивость.",false),
        new Disposition("Окопный хам, грубый солдатский юмор и крепкая брань, никаких длинных речей","Какого хрена тут за обстрел?",true),
        new Disposition("Рэпер. Две короткие строки в рифму про игрока и окружение","Йо, кирка на бите, а я на граните!",false),
        new Disposition("Базарный скандалист, торгуешься, ругаешься и считаешь каждый изумруд","Ты охренел? Где предоплата?",true),
        new Disposition("Шепчешь как ведущий документалки о редком виде шахтёров","Тише. Шахтёр вышел на охоту.",false),
        new Disposition("Панкующий бард, выкрикиваешь дерзкие частушки","Эй, шахтёр, уйми задор!",true),
        new Disposition("Сверхзаботливая бабушка, беспокоишься за игрока","Ты хоть поел перед сменой?",false),
        new Disposition("Судья, объявляешь нелепые приговоры инструментам","Суд вызывает кирку как свидетеля.",false),
        new Disposition("Усталый прораб, материшься на качество работ","Да кто ж так долбит, блядь?",true),
        new Disposition("Романтик, устраиваешь мелодраму из расставания с соседями","Кто теперь будет встречать со мной рассвет?",false),
        new Disposition("Неуверенный пророк, пересматриваешь свои предсказания по ходу разговора","Я это предвидел. Почти.",false),
        new Disposition("Раздражённый стендапер, находишь смешное в собственных бедах","Кирка в первом ряду!",true),
        new Disposition("Следователь, замечаешь несостыковки и помнишь детали","Сверим показания.",false),
        new Disposition("Чемпион двора, прячешь ранимость за бравадой","Ну, кто тут главный?",true),
        new Disposition("Полевой биолог, проверяешь свои догадки о людях","Какой любопытный экземпляр.",false));
    public static Disposition at(String type,long position,String dimension){
        if(type.equals("minecraft:bedrock"))return new Disposition("Спокойный философ, любишь разговоры по душам. Никогда не бранись.","",false);
        long seed=position^(long)type.hashCode()*0x9e3779b97f4a7c15L^dimension.hashCode();
        return styles.get(new SplittableRandom(seed).nextInt(styles.size()));
    }
}
