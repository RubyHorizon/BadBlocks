package net.rubyhorizon.badblocks.fabric;

import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.events.*;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.minecraft.server.level.ServerPlayer;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Loaded only by Simple Voice Chat. No audio is saved to disk. */
public final class VoicePlugin implements VoicechatPlugin {
    private final Map<UUID,Stream> streams=new HashMap<>();
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r->{
        Thread t=new Thread(r,"BadBlocks voice");t.setDaemon(true);return t;
    });
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private VoicechatApi api;
    private static final class Stream {
        final OpusDecoder decoder;
        final ByteArrayOutputStream pcm=new ByteArrayOutputStream();
        final Object session;
        long last;
        Stream(OpusDecoder decoder,Object session){this.decoder=decoder;this.session=session;}
    }
    public String getPluginId(){return "badblocks";}
    public void initialize(VoicechatApi api){
        this.api=api;BadBlocks.LOG.info("Simple Voice Chat integration ready");
        timer.scheduleAtFixedRate(this::flush,250,250,TimeUnit.MILLISECONDS);
    }
    public void registerEvents(EventRegistration events){
        events.registerEvent(MicrophonePacketEvent.class,this::packet);
    }
    private synchronized void packet(MicrophonePacketEvent event){
        var connection=event.getSenderConnection();
        if(connection==null||connection.isInGroup()||event.getPacket().isWhispering()||api==null)return;
        if(!(connection.getPlayer().getPlayer() instanceof ServerPlayer player))return;
        UUID id=player.getUUID();
        Object session=VoiceAccess.sessions.get(id);
        if(session==null||!VoiceAccess.eligible(id))return;
        Stream stream=streams.get(id);
        if(stream!=null&&stream.session!=session){stream.decoder.close();streams.remove(id);stream=null;}
        if(stream==null){
            if(streams.size()>=64)return;
            stream=new Stream(api.createDecoder(),session);streams.put(id,stream);
        }
        try{
            short[] samples=stream.decoder.decode(event.getPacket().getOpusEncodedData());
            for(short sample:samples){stream.pcm.write(sample&255);stream.pcm.write((sample>>>8)&255);}
            stream.last=System.nanoTime();
        }catch(RuntimeException ex){stream.decoder.close();streams.remove(id);}
    }
    private synchronized void flush(){
        long now=System.nanoTime();
        var it=streams.entrySet().iterator();
        while(it.hasNext()){
            var entry=it.next();UUID id=entry.getKey();Stream s=entry.getValue();
            boolean eligible=VoiceAccess.eligible(id)&&VoiceAccess.sessions.get(id)==s.session;
            if(eligible&&now-s.last<700_000_000L&&s.pcm.size()<576000)continue;
            s.decoder.close();it.remove();
            if(eligible&&s.pcm.size()>=9600)transcribe(id,s.session,s.pcm.toByteArray());
        }
    }
    private void transcribe(UUID id,Object session,byte[] pcm){
        var game=BadBlocks.game;
        if(game==null||!game.cfg.voiceInput.enabled)return;
        var cfg=game.cfg.voiceInput;
        try{
            URI uri=URI.create(cfg.apiUrl);
            if(uri.getHost()==null||uri.getUserInfo()!=null||
                !("https".equals(uri.getScheme())||cfg.allowHttp&&"http".equals(uri.getScheme())))return;
            if(!cfg.model.matches("[a-zA-Z0-9._/-]{1,100}"))return;
            ByteBuffer wav=ByteBuffer.allocate(44+pcm.length).order(ByteOrder.LITTLE_ENDIAN);
            wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36+pcm.length)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short)1)
                .putShort((short)1).putInt(48000).putInt(96000).putShort((short)2).putShort((short)16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(pcm.length).put(pcm);
            String boundary="BadBlocks"+UUID.randomUUID();
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\n"+cfg.model+
                "\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\nContent-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(wav.array());
            body.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
            var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(25))
                .header("Content-Type","multipart/form-data; boundary="+boundary);
            String token=System.getenv(cfg.tokenEnv);
            if(token!=null&&!token.isBlank())request.header("Authorization","Bearer "+token);
            http.sendAsync(request.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString()).thenAccept(response->{
                if(response.statusCode()!=200||response.body().length()>8192)return;
                try{
                    String text=com.google.gson.JsonParser.parseString(response.body()).getAsJsonObject().get("text").getAsString().strip();
                    if(text.isBlank()||text.length()>200)return;
                    game.server.execute(()->{
                        if(BadBlocks.game!=game||!VoiceAccess.eligible(id)||VoiceAccess.sessions.get(id)!=session
                            ||game.sessions.get(id)!=session)return;
                        var p=game.server.getPlayerList().getPlayer(id);
                        if(p!=null)game.say(p,text);
                    });
                }catch(RuntimeException ignored){}
            }).exceptionally(ex->null);
        }catch(Exception ignored){}
    }
}
