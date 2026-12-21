package net.rubyhorizon.badblocks.fabric.client;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.security.*;
import javax.sound.sampled.*;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;

public final class Whisper {
    static final Path dir=FabricLoader.getInstance().getGameDir().resolve("whisper").toAbsolutePath();
    static final ExecutorService worker=Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory());
    static volatile String status="—",last="",session="",ready="";
    static volatile long until,test;
    static final ByteArrayOutputStream audio=new ByteArrayOutputStream();
    static long stamp;
    static boolean installed(){return FabricLoader.getInstance().isModLoaded("voicechat");}
    static String model(){return Streamer.options.base?"base":"tiny-q5_1";}
    static boolean valid(Path path,String hash)throws Exception{
        if(!Files.exists(path))return false;
        var md=MessageDigest.getInstance("SHA-256");
        try(var in=new DigestInputStream(Files.newInputStream(path),md)){in.transferTo(OutputStream.nullOutputStream());}
        return HexFormat.of().formatHex(md.digest()).equals(hash);
    }
    static Path fetch(String name,String url,String hash)throws Exception{
        Path path=dir.resolve(name);
        if(valid(path,hash))return path;
        Path tmp=Files.createTempFile(dir,"download",".tmp");
        try(var http=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()){
            var req=HttpRequest.newBuilder(URI.create(url)).timeout(java.time.Duration.ofMinutes(10)).build();
            var res=http.send(req,HttpResponse.BodyHandlers.ofFile(tmp));
            if(res.statusCode()!=200||!valid(tmp,hash))throw new IOException(name);
            Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
        return path;
    }
    static void prepare(){
        ready="";
        if(!installed()||!Streamer.options.voice)return;
        String m=model();status="↓ "+m;
        worker.execute(()->{
            try{
                if(!System.getProperty("os.name").startsWith("Windows")||!System.getProperty("os.arch").equals("amd64")){
                    status="Windows x64";return;
                }
                Files.createDirectories(dir);
                Path zip=fetch("engine.zip","https://github.com/ggml-org/whisper.cpp/releases/download/b5907/whisper-bin-x64.zip","ecca07b277d943e9b9f4712856a144b857271a6b333104e511e1988e80db582b");
                try(var in=new ZipInputStream(Files.newInputStream(zip))){
                    for(ZipEntry e;(e=in.getNextEntry())!=null;){
                        String name=Path.of(e.getName()).getFileName().toString();
                        if(name.equals("whisper-cli.exe")||name.endsWith(".dll"))Files.copy(in,dir.resolve(name),StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                fetch(m+".bin","https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-"+m+".bin",m.equals("base")?"60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe":"818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7");
                if(m.equals(model())&&Streamer.options.voice){ready=m;status="✓ "+m;}
            }catch(Exception ex){status="⚠ "+ex.getClass().getSimpleName();}
        });
    }
    static String recognize(byte[] pcm,String m,String lang)throws Exception{
        Path wav=Files.createTempFile(dir,"speech",".wav"),txt=Path.of(wav+".txt");
        try{
            try(var in=new AudioInputStream(new ByteArrayInputStream(pcm),new AudioFormat(16000,16,1,true,false),pcm.length/2)){
                AudioSystem.write(in,AudioFileFormat.Type.WAVE,wav.toFile());
            }
            var p=new ProcessBuilder(dir.resolve("whisper-cli.exe").toString(),"-m",dir.resolve(m+".bin").toString(),"-l",lang,"-f",wav.toString(),"-nt","-otxt","-t","4")
                .directory(dir.toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            p.getOutputStream().close();
            if(!p.waitFor(45,TimeUnit.SECONDS)){p.destroyForcibly();throw new IOException();}
            return Files.readString(txt).strip().replaceAll("[\\r\\n]+"," ");
        }finally{Files.deleteIfExists(wav);Files.deleteIfExists(txt);}
    }
    public static synchronized void capture(short[] samples){
        long now=System.currentTimeMillis();
        if(!Streamer.options.voice||ready.isEmpty()||now>Math.max(test,until))return;
        if(audio.size()==0){testing=test>now;target=session;}
        for(int i=2;i<samples.length&&audio.size()<256000;i+=3){
            int v=(samples[i]+samples[i-1]+samples[i-2])/3;audio.write(v);audio.write(v>>8);
        }
        stamp=now;
    }
    static boolean testing;
    static String target;
    public static synchronized void tick(Minecraft mc){
        long now=System.currentTimeMillis();
        if(mc.player==null){session="";until=0;}
        if(audio.size()==0||now-stamp<550&&audio.size()<256000)return;
        byte[] pcm=audio.toByteArray();audio.reset();
        String id=target,m=ready;
        boolean preview=testing;
        if(pcm.length<6400||m.isEmpty()||!Streamer.options.voice)return;
        String locale=Streamer.options.lang.equals("game")?mc.getLanguageManager().getSelected().split("_")[0]:Streamer.options.lang;
        worker.execute(()->{
            try{
                String text=recognize(pcm,m,locale);
                mc.execute(()->{
                    last=text;
                    if(!preview&&Streamer.options.transcript&&mc.player!=null)mc.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(text));
                    if(!preview&&Streamer.options.voice&&mc.getConnection()!=null&&id.equals(session)&&System.currentTimeMillis()<until&&!text.isBlank()&&text.length()<=200)
                        mc.getConnection().sendCommand("badblocks spoken "+id+" "+text);
                });
            }catch(Exception e){last="⚠ "+e.getClass().getSimpleName();}
        });
    }
}
