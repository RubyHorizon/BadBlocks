package net.rubyhorizon.badblocks.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test void philosopherRequiresThreeDistinctReplies(){
        var t=new Philosophy();
        assertFalse(t.answer("да"));
        assertFalse(t.answer("абракадабраабракадабра"));
        assertTrue(t.answer("Меня поддерживают мои друзья"));
        assertTrue(t.line("ru_ru",1).contains("Близость"));
        assertFalse(t.answer("МЕНЯ поддерживают мои друзья!!!"));
        assertFalse(t.answer("Блядь, отстань уже от меня"));
        assertTrue(t.answer("Строю дом для нашей семьи"));
        assertTrue(t.answer("Посажу новый лес для тех кто будет после меня"));
        assertEquals(3,t.progress());
        assertFalse(t.answer("Ещё одна случайная фраза"));
    }
    @Test void stablePersonalities(){
        var styles=new HashSet<Disposition>();
        for(int i=0;i<100;i++){
            var style=Disposition.at("minecraft:stone",i,"w");
            assertEquals(style,Disposition.at("minecraft:stone",i,"w"));
            styles.add(style);
            assertFalse(Disposition.at("minecraft:bedrock",i,"w").coarse());
        }
        assertEquals(15,styles.size());
    }
    @Test void trustUsesOneTierPerEvent(){
        var id=UUID.randomUUID();
        var events=List.of(new Reputation.Event(id.toString(),"w","stone",0,0,0,1));
        assertEquals(3,Reputation.score(events,id,"w","stone",16,0,0));
        assertEquals(1.5,Reputation.score(events,id,"w","stone",100,0,0));
        assertEquals(.5,Reputation.score(events,id,"w","stone",101,0,0));
        assertEquals(.5,Reputation.score(events,id,"w","wood",0,0,0));
        assertEquals(0,Reputation.score(events,id,"nether","stone",0,0,0));
        assertEquals(0,Reputation.score(events,UUID.randomUUID(),"w","stone",0,0,0));
    }
    @Test void newAndOldConfig(@TempDir Path root)throws Exception{
        var f=root.resolve("badblocks.json");
        var c=Config.load(f);
        assertTrue(c.voices.size()>60);
        assertTrue(c.applies("minecraft:overworld","example:crate"));
        assertTrue(c.applies("minecraft:overworld","minecraft:bedrock"));
        Files.writeString(f,"{\"excludedBlocks\":[\"minecraft:oak_*\",\"minecraft:stone\"],\"profiles\":{}}");
        c=Config.load(f);
        assertFalse(c.applies("world","minecraft:oak_log"));
        assertFalse(c.applies("world","minecraft:stone"));
        assertTrue(c.applies("world","minecraft:end_stone"));
        assertTrue(c.voices.containsKey("minecraft:iron_ore"));
    }
    @Test void angerAndCombat(){
        var m=new Rules.Mind();m.change(41);assertFalse(m.hostile());
        m.change(39);assertFalse(m.hostile());m.change(1);assertTrue(m.hostile());
        assertFalse(m.hit(false,8));assertEquals(20,m.hp);
        assertFalse(m.hit(true,8));assertFalse(m.hit(true,8));assertTrue(m.hit(true,8));
        m.calm();assertEquals(20,m.hp);assertFalse(m.hostile());
    }
    @Test void personalities(){
        var v=Rules.voices();
        assertTrue(Rules.reply(v.get("minecraft:oak_log"),"Посажу два",1).allow_break());
        assertFalse(Rules.reply(v.get("minecraft:stone"),"Посажу два",1).allow_break());
        assertTrue(Rules.reply(Rules.DEFAULT,"Пожалуйста",1).allow_break());
        assertTrue(Rules.reply(Rules.DEFAULT,"Злись!",1).anger_delta()>0);
    }
    @Test void combatActionsCannotGrantMining(){
        for(String action:new String[]{"rush","orbit","feint","dance","flee","awaken","spit"}){
            var parsed=Brain.parse(Config.JSON.toJson(new Rules.Answer("Рывок",88,action,true)));
            assertEquals(action,parsed.intent());
            assertFalse(parsed.allow_break());
            assertEquals(15,parsed.anger_delta());
        }
    }
    @Test void rejectsInvalidOutput(){
        assertThrows(RuntimeException.class,()->Brain.parse("{}"));
        assertThrows(RuntimeException.class,()->Brain.parse("{\"message\":\"x\",\"anger_delta\":5,\"allow_break\":true,\"intent\":\"command\"}"));
    }
    @Test void chatCompletions()throws Exception{
        var s=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
        s.createContext("/v1/chat/completions",e->{
            String content=Config.JSON.toJson(new Rules.Answer("Согласен",-80,"surrender",true));
            byte[] data=Config.JSON.toJson(Map.of("choices",List.of(Map.of("message",Map.of("content",content))))).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            e.sendResponseHeaders(200,data.length);
            try(var out=e.getResponseBody()){out.write(data);}
        });s.start();
        try(var b=new Brain()){
            var a=new Config.Ai();a.enabled=a.allowHttp=true;a.tokenEnv="BADBLOCKS_TEST_ONLY";
            a.apiUrl="http://127.0.0.1:"+s.getAddress().getPort()+"/v1";a.model="test";
            var id=UUID.randomUUID();
            var reply=b.ask(a,id,Map.of(),null).join();
            assertTrue(reply.allow_break());assertEquals(-15,reply.anger_delta());
            assertNull(b.ask(a,id,Map.of(),null).join());
        }finally{s.stop(0);}
    }
}