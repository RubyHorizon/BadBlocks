package net.rubyhorizon.badblocks.core;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LanguageTest {
    @Test void switchesAreIndependent(){
        var bans=List.of("запрет");
        String text="Запрет и БЛЯДЬ!";
        assertEquals(text,Language.mask(text,false,List.of()));
        assertEquals("░▓▓▓▓░ и БЛЯДЬ!",Language.mask(text,false,bans));
        assertEquals("Запрет и ░▓▓▓░!",Language.mask(text,true,List.of()));
        assertEquals("░▓▓▓▓░ и ░▓▓▓░!",Language.mask(text,true,bans));
    }
    @Test void namesAndNormalWordsStayReadable(){
        String s="Кирка, ёлка, алмаз и дорогая руда";
        assertEquals(s,Language.mask(s,true,List.of()));
        assertFalse(Language.mask("Ебаный, блять, нахуй!",true,List.of()).matches(".*[А-я].*"));
    }
    @Test void extendedProfiles(){
        assertTrue(Rules.voices().size()>=100);
        assertEquals("диджей",Rules.voices().get("minecraft:jukebox").trait());
    }
}