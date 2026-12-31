package studio.yinian.muyu;

import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Run with java -ea; independent of a display, audio device and third-party test libraries. */
public final class StateTest {
    private static int checks;
    private static void check(boolean condition,String name){checks++;if(!condition)throw new AssertionError(name);}
    public static void main(String[] args)throws Exception{
        Path base=Path.of(System.getProperty("muyu.testDir","work/state-tests"));Files.createDirectories(base);
        LocalDateTime noon=LocalDateTime.of(2026,12,30,12,0);
        MuyuState s=new MuyuState(base.resolve("roundtrip"));
        check(Catalog.SKINS.size()==10&&Catalog.BADGES.size()==24&&Catalog.QUOTES.size()==80,"catalog sizes");
        check(new HashSet<>(Catalog.QUOTES).size()==80,"unique quotes");
        check(Catalog.BADGES.stream().map(Catalog.Badge::id).distinct().count()==24,"unique badges");
        check(!s.selectSkin("lotus"),"locked skin rejected");
        check(s.selectSkin("jade")&&s.selectSkin("sakura"),"starter skins");
        MuyuState.Hit first=s.hit(noon,1,true,false);
        check(s.total==1&&s.today==1&&s.session==1,"first hit accounting");
        check(first.unlocked().stream().anyMatch(b->b.id().equals("first")),"first badge");
        check(s.badges.contains("skins"),"three skin badge");
        for(int i=2;i<=800;i++){
            MuyuState.Hit h=s.hit(noon,i,true,false);
            if(i%10==0)check(h.quote()!=null,"quote every ten");
            else check(h.quote()==null,"quote interval");
            if(i==42)check(h.surprise()!=null,"42 easter egg");
            if(i==49)check(!s.selectSkin("bamboo"),"boundary before 50");
            if(i==50)check(s.selectSkin("bamboo"),"boundary at 50");
            if(i==108)check(s.selectSkin("lotus")&&s.badges.contains("n108"),"108 unlock");
            if(i==404)check(h.surprise().contains("烦恼未找到"),"404 surprise");
        }
        check(s.quotes.size()==80,"all quotes without repeats");
        check(s.badges.containsAll(List.of("quotes10","quotesAll","combo10","combo30","combo50")),"collection and combo badges");
        check(s.bestCombo==800,"best combo");
        s.hit(noon,9999,false,false);check(s.bestCombo==800,"automated hits do not count as combos");
        s.wish="愿我今天也开心";s.hit(noon,1,true,true);check(s.badges.containsAll(List.of("wish","idle")),"wish and rest");
        long total=s.total;s.hit(noon.plusDays(1),1,true,false);check(s.total==total+1&&s.today==1,"day rollover");
        s.hit(noon.plusDays(2).withHour(6),1,true,false);check(s.badges.containsAll(List.of("days3","early")),"three days and morning");
        s.hit(noon.plusDays(3).withHour(23),1,true,false);check(s.badges.contains("night"),"night");
        s.favorites.addAll(List.of(0,79));s.muted=true;s.opacity=.7;s.volume=.3;s.autoSeconds=2.5;s.compact=true;s.sizePercent=150;s.discoveries.add("duet");s.introduced=true;
        check(s.save(),"atomic save");MuyuState loaded=new MuyuState(base.resolve("roundtrip"));loaded.load();
        check(loaded.total==s.total&&loaded.quotes.equals(s.quotes)&&loaded.favorites.equals(s.favorites),"progress roundtrip");
        check(loaded.badges.equals(s.badges)&&loaded.days.equals(s.days)&&loaded.usedSkins.equals(s.usedSkins),"sets roundtrip");
        check(loaded.skin.equals(s.skin)&&loaded.wish.equals(s.wish),"unicode and skin roundtrip");
        check(loaded.muted&&loaded.compact&&loaded.opacity==.7&&loaded.volume==.3&&loaded.autoSeconds==2.5,"settings roundtrip");
        check(loaded.sizePercent==150&&loaded.discoveries.contains("duet")&&loaded.introduced,"pet preferences roundtrip");
        check(loaded.session==0,"session resets on launch");
        check(s.fortune(noon.toLocalDate()).equals(s.fortune(noon.toLocalDate())),"fortune stable by day");
        check(s.fortune(noon.toLocalDate()).split("\\|").length==3,"fortune fields");
        MuyuState journey=new MuyuState(base.resolve("journey"));Set<String> awarded=new HashSet<>();
        for(int i=1;i<=10000;i++){MuyuState.Hit h=journey.hit(noon,1,true,false);for(Catalog.Badge b:h.unlocked())check(awarded.add(b.id()),"badges awarded only once");}
        check(Catalog.SKINS.stream().allMatch(k->journey.selectSkin(k.id())),"all skins unlocked at 10000");
        check(journey.badges.containsAll(List.of("n1000","n2026","n10000")),"late milestones");
        Path bad=base.resolve("corrupt");Files.createDirectories(bad);
        Files.writeString(bad.resolve("progress.properties"),"total=-9\ntoday=999\nvolume=NaN\nopacity=0\nautoSeconds=Infinity\nskin=cyber\nquotes=0,79,80,nope,-1\nfavorites=79,2\nbestCombo=9999999999999\n");
        MuyuState corrupt=new MuyuState(bad);corrupt.load();
        check(corrupt.total==0&&corrupt.today==0,"invalid counters bounded");
        check(corrupt.volume==.65&&corrupt.opacity==.55&&corrupt.autoSeconds==1.5,"settings clamped");
        check(corrupt.skin.equals("walnut"),"locked saved skin rejected");
        check(corrupt.quotes.equals(Set.of(0,79))&&corrupt.favorites.equals(Set.of(79)),"invalid quote ids rejected");
        check(corrupt.bestCombo==Integer.MAX_VALUE,"large combo bounded");
        Path blocked=base.resolve("not-a-directory");Files.writeString(blocked,"test");MuyuState failed=new MuyuState(blocked);
        check(!failed.save()&&!failed.saveError.isEmpty(),"save failure reported");
        MuyuState zero=new MuyuState(base.resolve("zero"));zero.rollDay(noon.toLocalDate());check(zero.today==0,"empty day");
        Path old=base.resolve("legacy");Files.createDirectories(old);
        Files.writeString(old.resolve("progress.properties"),"petScale=1.4\ntotal=520\nskin=lotus\nquotes=3,5\n");
        MuyuState migrated=new MuyuState(old);migrated.load();
        check(migrated.sizePercent==100&&migrated.renderScale()==.55&&migrated.total==520&&migrated.skin.equals("lotus")&&migrated.quotes.size()==2,"legacy progress and new size");
        Secrets gestures=new Secrets();
        check("wink".equals(gestures.tap(0,280,112,"walnut",false)),"eye");
        for(int i=1;i<4;i++)gestures.tap(i*400,i%2==0?230:120,140,"walnut",false);
        check("duet".equals(gestures.tap(1600,230,140,"walnut",false)),"left right");
        for(int i=0;i<4;i++)gestures.tap(2000+i*490,180,140,"jade",false);
        check("steady".equals(gestures.tap(4000,180,140,"jade",false)),"rhythm");
        for(int i=0;i<5;i++)gestures.tap(5000+i*160,180,140,"jade",false);
        check("rush".equals(gestures.tap(5800,180,140,"jade",false)),"fast");
        for(int t:new int[]{8000,8200,9100})gestures.tap(t,180,140,"jade",false);
        check("echo".equals(gestures.tap(9300,180,140,"jade",false)),"echo");
        check("trio".equals(gestures.tap(10000,180,140,"lotus",false)),"three skins");
        check("wake".equals(gestures.tap(60000,180,140,"lotus",true)),"waking");
        check(gestures.hold(1000,700)==null&&"purr".equals(gestures.hold(3000,880))&&"moon".equals(gestures.hold(6000,2300)),"hold gestures");
        for(int i:new int[]{1,1,3,2})check(gestures.move(i)==null,"unique corners");
        check("tour".equals(gestures.move(0)),"all corners");
        System.out.println("STATE_TEST_OK checks="+checks);
    }
}
