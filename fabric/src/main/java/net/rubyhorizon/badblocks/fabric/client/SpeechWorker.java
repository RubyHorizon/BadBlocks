package net.rubyhorizon.badblocks.fabric.client;

import io.github.givimad.whisperjni.*;
import javax.sound.sampled.AudioSystem;
import java.nio.*;
import java.nio.file.*;

/** Separate JVM. Only invoked on clients that enable voice recognition. */
public final class SpeechWorker {
    public static void main(String[] args) throws Exception {
        try{WhisperJNI.loadLibrary();}
        catch(UnsatisfiedLinkError error){
            if(String.valueOf(error.getMessage()).contains("libgomp.so.1"))System.exit(42);
            throw error;
        }
        if(args.length==0)return;
        var engine=new WhisperJNI();
        var params=new WhisperFullParams();
        params.language=args[1];
        params.nThreads=Math.clamp(Runtime.getRuntime().availableProcessors(),1,4);
        params.noTimestamps=true;
        params.printProgress=false;
        params.printRealtime=false;
        try(var stream=AudioSystem.getAudioInputStream(Path.of(args[2]).toFile());
            var context=engine.init(Path.of(args[0]))){
            var samples=ByteBuffer.wrap(stream.readNBytes(256000)).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            float[] data=new float[samples.remaining()];
            for(int i=0;i<data.length;i++)data[i]=samples.get()/32768f;
            if(engine.full(context,params,data,data.length)!=0)throw new IllegalStateException("Transcription failed");
            var result=new StringBuilder();
            for(int i=0;i<engine.fullNSegments(context);i++)result.append(engine.fullGetSegmentText(context,i));
            Files.writeString(Path.of(args[2]+".txt"),result);
        }
    }
}
