package net.rubyhorizon.badblocks.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static net.rubyhorizon.badblocks.core.Bond.Path.*;

class BondTest {
    private Rules.Answer yes(String tone){return new Rules.Answer("yes",-5,"surrender",true,tone);}
    @Test void noImplicitConsent(){
        assertFalse(Rules.reply(Rules.DEFAULT,"ok",300).allow_break());
        assertFalse(new Bond().accept(KINDNESS,"hello",yes("neutral")));
        assertFalse(new Bond().accept(BARGAIN,"please",yes("kind")));
        assertTrue(new Bond().accept(BARGAIN,"an emerald",yes("offer")));
    }
    @Test void persistenceAndRepair(){
        var b=new Bond();
        assertFalse(b.accept(KINDNESS,"ты идиот",yes("kind")));
        b.remember("bad day",4);
        var saved=Config.JSON.fromJson(Config.JSON.toJson(b),Bond.class);
        assertEquals("bad day",saved.history.getFirst());
        assertFalse(saved.accept(KINDNESS,"sorry",yes("apology")));
        assertTrue(saved.accept(KINDNESS,"please",yes("kind")));
        assertEquals(1,saved.context(KINDNESS).get("past_abuse"));
    }
    @Test void pressureAndReflection(){
        var b=new Bond();
        assertFalse(b.accept(PRESSURE,"go away",yes("abuse")));
        assertFalse(b.accept(PRESSURE,"GO AWAY!",yes("abuse")));
        assertTrue(b.accept(PRESSURE,"or else",yes("abuse")));
        var rock=new Bond();
        assertFalse(rock.accept(REFLECTION,"Life is short",yes("insight")));
        assertFalse(rock.accept(REFLECTION,"Life is short!",yes("insight")));
        assertTrue(rock.accept(REFLECTION,"That makes it precious",yes("insight")));
        assertFalse(rock.accept(REFLECTION,"stupid",yes("insight")));
    }
}
