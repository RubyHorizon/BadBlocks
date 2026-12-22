package net.rubyhorizon.badblocks.fabric.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Keep all dialogue on stdin, separate from executable arguments. */
final class SystemSpeech {
    static boolean speak(String text,String language,int rate,int volume){
        String speed=Integer.toString(175+rate*20);
        if(System.getProperty("os.name").startsWith("Mac")){
            // Prevent speech markup in incoming chat from overriding client options.
            String plain=text.replace('[',' ').replace(']',' ');
            return run("[[volm "+volume/100.0+"]] "+plain,"/usr/bin/say","-r",speed,"-f","-");
        }
        String voice=switch(language){case "zh" -> "cmn"; case "pt" -> "pt-br"; default -> language;};
        for(String program:new String[]{"espeak-ng","espeak"}){
            if(run(text,program,"-v",voice,"-s",speed,"-a",Integer.toString(volume),"-b","1","--stdin"))return true;
        }
        return false;
    }
    private static boolean run(String text,String... args){
        try{
            var p=new ProcessBuilder(args).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try{
                try(var out=p.outputWriter(StandardCharsets.UTF_8)){out.write(text);out.newLine();}
                return p.waitFor(45,TimeUnit.SECONDS)&&p.exitValue()==0;
            }finally{if(p.isAlive())p.destroyForcibly();}
        }catch(InterruptedException ex){Thread.currentThread().interrupt();return false;}
        catch(IOException ex){return false;}
    }
    private SystemSpeech(){}
}
