package studio.yinian.muyu;

import javax.sound.sampled.*;
import java.util.*;
import java.util.concurrent.*;

/** A short, original percussive effect, synthesized locally; no music or external assets. */
final class KnockSound implements AutoCloseable {
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"muyu-audio");t.setDaemon(true);return t;});
    private final List<Clip> clips=new ArrayList<>();
    private volatile boolean available=true, closed;
    private int cursor;
    KnockSound(){worker.execute(()->{
        try {
            AudioFormat format=new AudioFormat(44100,16,1,true,false);
            byte[] data=new byte[17640];Random r=new Random(12);
            for(int i=0;i<data.length/2;i++) {
                double t=i/44100.0;
                double v=.48*Math.sin(2*Math.PI*690*t)*Math.exp(-29*t)+.27*Math.sin(2*Math.PI*1120*t)*Math.exp(-43*t)+.15*Math.sin(2*Math.PI*1820*t)*Math.exp(-65*t)+.20*(r.nextDouble()*2-1)*Math.exp(-260*t);
                v*=Math.min(1,t/.0008);short s=(short)(Math.clamp(v,-1,1)*25000);data[i*2]=(byte)s;data[i*2+1]=(byte)(s>>8);
            }
            for(int i=0;i<8;i++){Clip c=AudioSystem.getClip();c.open(format,data,0,data.length);clips.add(c);}
        }catch(Exception e){available=false;clips.forEach(Clip::close);clips.clear();}
    });}
    boolean isAvailable(){return available;}
    void play(double volume){
        if(closed||volume<=0)return;
        worker.execute(()->{if(clips.isEmpty())return;try{Clip c=clips.get(cursor++%clips.size());c.stop();c.setFramePosition(0);
            if(c.isControlSupported(FloatControl.Type.MASTER_GAIN)){FloatControl gain=(FloatControl)c.getControl(FloatControl.Type.MASTER_GAIN);gain.setValue((float)Math.clamp(20*Math.log10(volume),gain.getMinimum(),gain.getMaximum()));}c.start();
        }catch(Exception e){available=false;}});
    }
    @Override public void close(){closed=true;worker.execute(()->clips.forEach(Clip::close));worker.shutdown();}
}
