package studio.yinian.muyu;

import java.util.*;
import java.util.stream.Collectors;

/** A manual gesture can reveal a keepsake. Automatic taps never enter this detector. */
final class Secrets {
    record Find(String id,String name,String hint,String line,String motion) {}
    static final List<Find> BOOK = List.of(
        new Find("wink","独眼暗号","轻点一下木鱼的眼睛","嘘，咱俩对上暗号了。","wink"),
        new Find("duet","双鱼游","左右两边交替敲四下","一条鱼敲出了两条鱼。","koi"),
        new Find("steady","一圈涟漪","匀速敲五下，每下约半秒","听见了，水面也在跟拍。","pond"),
        new Find("rush","小旋风","一秒内手动连敲六下","木屑都快飞起来了！","wind"),
        new Find("echo","山谷来信","轻敲两下，稍等一秒，再敲两下","咚咚。山那边也有人。","boat"),
        new Find("purr","呼噜开关","十秒内摸鱼两次，每次约一秒","咕噜咕噜……这边也揉揉。","paw"),
        new Find("moon","捞月亮","长按两秒再松手","借你一轮月亮，天亮再还。","moon"),
        new Find("bloom","种出一朵花","看到小芽后，点它三次","这朵是你亲手种的。","flower"),
        new Find("star","捡到星星","接住偶尔落在右边的星星","捡到一颗还热乎的星星。","spark"),
        new Find("wake","梦里开船","让它打盹，再轻敲一下","刚划到一半，你就来了。","boat"),
        new Find("tour","四处看风景","把木鱼拖到屏幕的四个角落","四个角都看过啦，还是这里好。","wind"),
        new Find("trio","三色花火","一次打开期间，手动敲响三种皮肤","三个颜色，凑一场烟花。","spark")
    );
    static Set<String> ids(){return BOOK.stream().map(Find::id).collect(Collectors.toSet());}
    static Find find(String id){return BOOK.stream().filter(f->f.id.equals(id)).findFirst().orElseThrow();}
    private final Set<String> skins = new HashSet<>();
    private final Deque<Long> times = new ArrayDeque<>();
    private long lastPet = Long.MIN_VALUE;
    private int side,changes,corners;

    String hold(long now,long duration){
        if(duration>=2000){lastPet=Long.MIN_VALUE;return "moon";}
        if(lastPet!=Long.MIN_VALUE && now-lastPet<=10000){lastPet=Long.MIN_VALUE;return "purr";}
        lastPet=now;
        return null;
    }
    String move(int corner){
        if(corner<0)return null;
        corners|=1<<corner;
        if(corners!=15)return null;
        corners=0;
        return "tour";
    }
    String tap(long now,double x,double y,String skin,boolean asleep){
        if(!times.isEmpty()&&now-times.getLast()>1400){times.clear();side=changes=0;}
        times.addLast(now);
        if(times.size()>6)times.removeFirst();
        boolean trio=skins.add(skin)&&skins.size()==3;
        boolean eye=Math.hypot(x-280,y-112)<=23;
        int next=x<165?1:x>215?-1:0;
        changes=next!=0 && side==-next?changes+1:0;
        side=next;
        Long[] t=times.toArray(Long[]::new);
        int n=t.length;
        String found=null;
        if(asleep)found="wake";
        else if(trio)found="trio";
        else if(changes>=3)found="duet";
        else if(eye)found="wink";
        else if(n>=4 && now-t[n-2]<350 && t[n-3]-t[n-4]<350 && t[n-2]-t[n-3]>=650)found="echo";
        else if(n==6&&now-t[0]<=1000)found="rush";
        else if(n>=5){
            long min=Long.MAX_VALUE,max=0;
            for(int i=n-4;i<n;i++){
                long gap=t[i]-t[i-1];
                min=Math.min(min,gap);max=Math.max(max,gap);
            }
            if(min>=330&&max<=850&&max-min<=180)found="steady";
        }
        if(found!=null){times.clear();side=changes=0;}
        return found;
    }
}
