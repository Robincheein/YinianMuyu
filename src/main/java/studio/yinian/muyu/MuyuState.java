package studio.yinian.muyu;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

final class MuyuState {
    long total, today, session;
    int bestCombo;
    String date = LocalDate.now().toString(), skin = "walnut", wish = "";
    boolean muted, pinned = true, reducedMotion, compact;
    double volume = .65, opacity = 1, autoSeconds = 1.5;
    double windowX = Double.NaN, windowY = Double.NaN;
    // The former minimum is the permanent 100% baseline, including for legacy saves.
    static final double BASE_SCALE = .55;
    int sizePercent = 100;
    double renderScale() { return BASE_SCALE * sizePercent / 100; }
    final Set<String> discoveries = new LinkedHashSet<>();
    boolean introduced;
    final Set<String> badges = new LinkedHashSet<>(), days = new LinkedHashSet<>(), usedSkins = new LinkedHashSet<>();
    final Set<Integer> quotes = new LinkedHashSet<>(), favorites = new LinkedHashSet<>();
    private final Path file;
    String saveError = "";

    MuyuState(Path directory) { file = directory.resolve("progress.properties"); usedSkins.add("walnut"); }
    static Path defaultDirectory() {
        String override = System.getProperty("muyu.dataDir");
        if (override != null) return Path.of(override);
        String local = System.getenv("LOCALAPPDATA");
        return Path.of(local == null ? System.getProperty("user.home") : local, "YinianMuyu");
    }
    void load() {
        if (!Files.exists(file)) return;
        try (Reader in = Files.newBufferedReader(file)) {
            Properties p = new Properties(); p.load(in);
            total = number(p, "total", 0); today = Math.min(total, number(p, "today", 0));
            bestCombo = (int)Math.min(Integer.MAX_VALUE, number(p,"bestCombo",0));
            date = p.getProperty("date", date); skin = Catalog.skin(p.getProperty("skin", "walnut")).id();
            if (total < Catalog.skin(skin).threshold()) skin = "walnut";
            wish = p.getProperty("wish", ""); if (wish.length() > 60) wish = wish.substring(0,60);
            muted = Boolean.parseBoolean(p.getProperty("muted", "false"));
            pinned = Boolean.parseBoolean(p.getProperty("pinned", "true"));
            reducedMotion = Boolean.parseBoolean(p.getProperty("reducedMotion", "false"));
            compact = Boolean.parseBoolean(p.getProperty("compact", "false"));
            volume = decimal(p,"volume",.65,0,1); opacity = decimal(p,"opacity",1,.55,1);
            autoSeconds = decimal(p,"autoSeconds",1.5,.5,5);
            sizePercent = (int)Math.clamp(number(p,"sizePercent",100),100,255);
            readSet(p,"discoveries",discoveries);
            discoveries.retainAll(Secrets.ids());
            introduced = Boolean.parseBoolean(p.getProperty("introduced","false"));
            windowX = coordinate(p,"windowX"); windowY = coordinate(p,"windowY");
            readSet(p,"badges",badges); readSet(p,"days",days); readSet(p,"usedSkins",usedSkins);
            for (String id : p.getProperty("quotes", "").split(",")) addQuote(id, quotes);
            for (String id : p.getProperty("favorites", "").split(",")) addQuote(id, favorites);
            favorites.retainAll(quotes);
            rollDay(LocalDate.now());
        } catch (IOException | IllegalArgumentException e) {
            try { Files.copy(file,file.resolveSibling("progress-unreadable-"+System.currentTimeMillis()+".properties"));saveError="存档异常，已保留原文件备份。"; }
            catch(IOException backupFailed) { saveError="存档暂时无法读取，请检查目录权限。"; }
        }
    }
    private static long number(Properties p,String key,long fallback) { try { return Math.max(0,Long.parseLong(p.getProperty(key))); } catch(Exception e) { return fallback; } }
    private static double decimal(Properties p,String key,double fallback,double min,double max) { try { double d = Double.parseDouble(p.getProperty(key)); return Double.isFinite(d) ? Math.clamp(d,min,max) : fallback; } catch(Exception e) { return fallback; } }
    private static double coordinate(Properties p,String key) { try { double d=Double.parseDouble(p.getProperty(key)); return Double.isFinite(d)?d:Double.NaN; } catch(Exception e) { return Double.NaN; } }
    private static void readSet(Properties p,String key,Set<String> set) { for(String s:p.getProperty(key, "").split(",")) if(!s.isBlank()) set.add(s); }
    private static void addQuote(String text,Set<Integer> set) { try { int n=Integer.parseInt(text); if(n>=0&&n<Catalog.QUOTES.size())set.add(n); } catch(NumberFormatException ignored) {} }
    void rollDay(LocalDate now) { if (!date.equals(now.toString())) { date = now.toString(); today = 0; } }
    record Hit(List<Catalog.Badge> unlocked, Integer quote, String surprise) {}
    Hit hit(LocalDateTime now, int combo, boolean manual, boolean rested) {
        rollDay(now.toLocalDate());
        if(total < Long.MAX_VALUE) total++;
        if(today < Long.MAX_VALUE) today++;
        session++; days.add(date);
        if (manual) bestCombo = Math.max(bestCombo,combo);
        Integer quote = null;
        if(total % 10 == 0) {
            quote = nextQuote(); quotes.add(quote);
        }
        List<Catalog.Badge> unlocked = new ArrayList<>();
        for (Catalog.Badge b : Catalog.BADGES) {
            boolean eligible = b.threshold() > 0 && total >= b.threshold();
            eligible |= switch (b.id()) {
                case "combo10" -> manual && combo >= 10; case "combo30" -> manual && combo >= 30; case "combo50" -> manual && combo >= 50;
                case "early" -> now.getHour() >= 5 && now.getHour() < 9;
                case "night" -> now.getHour() >= 23 || now.getHour() < 4;
                case "days3" -> days.size() >= 3; case "days7" -> days.size() >= 7;
                case "quotes10" -> quotes.size() >= 10; case "quotesAll" -> quotes.size() >= Catalog.QUOTES.size();
                case "skins" -> usedSkins.size() >= 3; case "wish" -> !wish.isBlank();
                case "idle" -> rested; default -> false;
            };
            if(eligible && badges.add(b.id())) unlocked.add(b);
        }
        String surprise = switch((int)(total % 10000)) {
            case 42 -> "宇宙悄悄回答你：先开心，再想答案。";
            case 66 -> "顺顺利利！今日烦恼已被风吹走。";
            case 99 -> "快乐久久，给自己一个小小的拥抱。";
            case 111 -> "许愿时刻 · 三个 1，送你三分勇气。";
            case 233 -> "哈哈哈！木鱼也没忍住笑了一下。";
            case 404 -> "404 · 烦恼未找到。请继续保持。";
            case 520 -> "木鱼替你说：记得好好爱自己。";
            case 666 -> "喵！一只猫路过，顺手拍走了烦恼。";
            case 777 -> "幸运列车到站，今天的好运归你。";
            case 888 -> "收到来自星河的八百八十八次眨眼。";
            case 999 -> "圆满前一刻，也值得好好庆祝。";
            case 1024 -> "程序员彩蛋：你的快乐缓存已扩容。";
            case 1314 -> "把温柔设为默认值，长期有效。";
            case 2026 -> "未来已连接 · 心静，信号满格。";
            case 9999 -> "再敲一下，迎接一万次小小坚持。";
            default -> null;
        };
        return new Hit(unlocked, quote, surprise);
    }
    private int nextQuote() {
        List<Integer> available = new ArrayList<>();
        for(int i=0;i<Catalog.QUOTES.size();i++) if(!quotes.contains(i))available.add(i);
        if(available.isEmpty()) return (int)((total/10)%Catalog.QUOTES.size());
        return available.get(new Random(total * 31 + 17).nextInt(available.size()));
    }
    boolean selectSkin(String id) { Catalog.Skin s=Catalog.skin(id); if(total<s.threshold())return false; skin=s.id(); usedSkins.add(skin); return true; }
    boolean save() {
        Properties p = new Properties();
        p.setProperty("total", ""+total); p.setProperty("today", ""+today); p.setProperty("date", date);
        p.setProperty("bestCombo", ""+bestCombo); p.setProperty("skin",skin); p.setProperty("wish",wish);
        p.setProperty("muted",""+muted); p.setProperty("pinned",""+pinned); p.setProperty("reducedMotion",""+reducedMotion);
        p.setProperty("compact",""+compact); p.setProperty("volume",""+volume); p.setProperty("opacity",""+opacity);
        p.setProperty("autoSeconds",""+autoSeconds); p.setProperty("windowX",""+windowX); p.setProperty("windowY",""+windowY);
        p.setProperty("sizePercent",""+sizePercent);
        p.setProperty("discoveries",String.join(",",discoveries));
        p.setProperty("introduced",""+introduced);
        p.setProperty("badges",String.join(",",badges)); p.setProperty("days",String.join(",",days));
        p.setProperty("usedSkins",String.join(",",usedSkins));
        p.setProperty("quotes",join(quotes)); p.setProperty("favorites",join(favorites));
        Path temp = file.resolveSibling("progress.properties.tmp");
        try {
            Files.createDirectories(file.getParent());
            try(Writer out=Files.newBufferedWriter(temp)) { p.store(out,"Yinian Muyu — local progress"); }
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException e) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
            saveError=""; return true;
        } catch(IOException e) { saveError="保存失败，请检查存档目录是否可写。"; return false; }
    }
    private static String join(Set<Integer> set) { return String.join(",",set.stream().map(String::valueOf).toList()); }
    String fortune(LocalDate day) { return Catalog.FORTUNES.get(Math.floorMod(day.toEpochDay()*31+7,Catalog.FORTUNES.size())); }
}
