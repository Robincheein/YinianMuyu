package studio.yinian.muyu;

import javafx.animation.*;
import javafx.application.*;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.*;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;

/** The primary window is only the wooden fish. Everything else is transient or explicitly opened. */
public final class MuyuApp extends Application {
    private final MuyuState state=new MuyuState(MuyuState.defaultDirectory());
    private Stage stage,drawer;
    private Pane root;
    private final Secrets secrets=new Secrets();
    private double pressLocalX,pressLocalY;
    private long eyeTime;
    private int manualHits;
    private boolean pressed;
    private Group scaled;
    private MuyuView fish;
    private PetEffects effects;
    private KnockSound audio;
    private Tooltip statsTip;
    private Label drawerStats;
    private TabPane drawerTabs;
    private final PauseTransition saveDelay=new PauseTransition(Duration.millis(700));
    private Timeline heartbeat,autoTimeline;
    private boolean autoRunning,closing,smoke,dragging,held,dozing;
    private int combo;
    private long lastManual,lastActivity=System.nanoTime(),lastSaved=System.nanoTime(),pressTime;
    private double pressX,pressY,originX,originY;
    private Integer quoteId;
    private java.nio.channels.FileChannel instanceChannel;
    private java.nio.channels.FileLock instanceLock;
    private java.awt.TrayIcon trayIcon;
    private Animation reaction;
    private Stage nativeProbe;
    private int probeClicks;
    private long nativeBaseline;
    private javafx.scene.robot.Robot testRobot;
    private Point2D pointerBeforeTest;
    private WindowsHitTest nativeHit;
    private AnimationTimer hitTimer;
    private boolean nativeTestAvailable=true;
    private boolean restoringPosition=true;

    @Override public void start(Stage primary){
        stage=primary;smoke=getParameters().getRaw().contains("--smoke-test");
        try{
            Files.createDirectories(MuyuState.defaultDirectory());
            instanceChannel=java.nio.channels.FileChannel.open(MuyuState.defaultDirectory().resolve("instance.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
            instanceLock=instanceChannel.tryLock();
            if(instanceLock==null){closing=true;new Alert(Alert.AlertType.INFORMATION,"木鱼已经打开了，可以从任务栏或托盘图标找回。",ButtonType.OK).showAndWait();Platform.exit();return;}
        }catch(java.io.IOException e){state.saveError="存档目录无法写入，本次进度可能无法保存。";}
        state.load();
        if(!state.quotes.isEmpty())quoteId=state.quotes.stream().reduce((a,b)->b).orElse(null);
        audio=new KnockSound();stage.initStyle(StageStyle.TRANSPARENT);String nativeTitle="YinianMuyu-"+ProcessHandle.current().pid();stage.setTitle(nativeTitle);stage.setResizable(false);
        for(int px:new int[]{16,20,24,32,40,48,64,96,128,256}){
            var resource=Objects.requireNonNull(getClass().getResource("/icons/wood-"+px+".png"));
            stage.getIcons().add(new javafx.scene.image.Image(resource.toExternalForm()));
        }
        root=new Pane();root.setPickOnBounds(false);root.setStyle("-fx-background-color: transparent;");
        fish=new MuyuView(Catalog.skin(state.skin),false);fish.setPetMode();fish.resize(340,244);
        scaled=new Group(fish);scaled.setManaged(false);
        effects=new PetEffects();effects.quiet(state.reducedMotion);
        root.getChildren().addAll(scaled,effects);
        Scene scene=new Scene(root,268,226,Color.TRANSPARENT);stage.setScene(scene);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/pet.css")).toExternalForm());
        stage.setAlwaysOnTop(state.pinned);stage.setOpacity(state.opacity);setSize(state.sizePercent);
        statsTip=new Tooltip();statsTip.setShowDelay(Duration.seconds(.9));statsTip.setShowDuration(Duration.seconds(3));Tooltip.install(fish,statsTip);
        wireInput();saveDelay.setOnFinished(e->save());
        stage.setOnCloseRequest(e->{e.consume();quit();});stage.focusedProperty().addListener((o,a,b)->{if(!b)held=false;});
        stage.xProperty().addListener((o,a,b)->{if(stage.isShowing()&&!restoringPosition){state.windowX=b.doubleValue();scheduleSave();}});
        stage.yProperty().addListener((o,a,b)->{if(stage.isShowing()&&!restoringPosition){state.windowY=b.doubleValue();scheduleSave();}});
        stage.show();nativeHit=WindowsHitTest.attach(nativeTitle);stage.setTitle("木鱼");restorePosition();restoringPosition=false;refreshStats();
        if(nativeHit!=null){
            javafx.scene.robot.Robot pointer=new javafx.scene.robot.Robot();
            hitTimer=new AnimationTimer(){@Override public void handle(long now){Point2D screen=new Point2D(pointer.getMouseX(),pointer.getMouseY());Point2D local=fish.screenToLocal(screen);Point2D effectLocal=effects.screenToLocal(screen);boolean inside=fish.contains(local)||effects.interactiveAt(effectLocal)||pressed;nativeHit.passThrough(!inside);}};hitTimer.start();
        }
        heartbeat=new Timeline(new KeyFrame(Duration.millis(400),e->{
            if(combo>0&&System.nanoTime()-lastManual>1_400_000_000L){combo=0;refreshStats();}
            String date=state.date;state.rollDay(LocalDate.now());if(!date.equals(state.date)){refreshStats();scheduleSave();}
            if(System.nanoTime()-lastActivity>45_000_000_000L&&!autoRunning&&!dozing){dozing=true;effects.sleep(true);}
            if(System.nanoTime()-lastSaved>10_000_000_000L)save();
        }));heartbeat.setCycleCount(Animation.INDEFINITE);heartbeat.play();
        if(!smoke)installTray();
        if(!state.saveError.isEmpty())effects.say(state.saveError,5,6);
        else if(!state.introduced&&!smoke){effects.say("轻敲 · 拖动 · 右键打开菜单",1,5);state.introduced=true;scheduleSave();}
        if(smoke)runSmoke();
    }
    private void wireInput(){
        fish.setOnMousePressed(e->{if(e.getButton()!=MouseButton.PRIMARY)return;pressed=true;pressLocalX=e.getX();pressLocalY=e.getY();pressX=e.getScreenX();pressY=e.getScreenY();originX=stage.getX();originY=stage.getY();pressTime=System.nanoTime();dragging=false;fish.setCursor(Cursor.CLOSED_HAND);e.consume();});
        fish.setOnMouseDragged(e->{if(!e.isPrimaryButtonDown())return;double dx=e.getScreenX()-pressX,dy=e.getScreenY()-pressY;if(Math.hypot(dx,dy)>5)dragging=true;if(dragging){stage.setX(originX+dx);stage.setY(originY+dy);}e.consume();});
        fish.setOnMouseReleased(e->{
            if(e.getButton()!=MouseButton.PRIMARY)return;fish.setCursor(Cursor.HAND);
            pressed=false;
            if(dragging){
                keepOnScreen();
                String secret=secrets.move(corner());
                if(secret!=null)discover(secret);
                else effects.say("搬到这里，也挺好。",1,2.2);
                scheduleSave();
            }else if(System.nanoTime()-pressTime>650_000_000L){
                wake();
                long now=System.nanoTime();
                String secret=secrets.hold(now/1_000_000,(now-pressTime)/1_000_000);
                if(secret!=null)discover(secret);
                else{
                    effects.say("摸摸鱼，歇一会儿。",2,2.5);
                    if(!state.reducedMotion){effects.burst("heart");react("tilt");}
                }
            }else knock(true,pressLocalX,pressLocalY);
            dragging=false;e.consume();
        });
        fish.setOnContextMenuRequested(e->{contextMenu().show(fish,e.getScreenX(),e.getScreenY());e.consume();});
        fish.setOnScroll(e->{if(e.isControlDown()){setSize(state.sizePercent+(e.getDeltaY()>0?10:-10));keepOnScreen();scheduleSave();e.consume();}});
        stage.getScene().addEventFilter(KeyEvent.KEY_PRESSED,e->{if(e.getCode()==KeyCode.SPACE){if(!held){held=true;knock(true);}e.consume();}});
        stage.getScene().addEventFilter(KeyEvent.KEY_RELEASED,e->{if(e.getCode()==KeyCode.SPACE){held=false;e.consume();}});
    }
    private void wake(){dozing=false;effects.sleep(false);lastActivity=System.nanoTime();}
    private void knock(boolean manual){knock(manual,190,140);}
    private void knock(boolean manual,double localX,double localY){
        long now=System.nanoTime();if(manual){if(state.session>0&&now-lastManual<30_000_000L)return;combo=now-lastManual<1_400_000_000L?combo+1:1;lastManual=now;}
        boolean rested=now-lastActivity>=60_000_000_000L,wasSleeping=dozing;wake();
        MuyuState.Hit result=state.hit(LocalDateTime.now(),combo,manual,rested);
        if(!state.muted)audio.play(state.volume);fish.strike(state.reducedMotion,combo);effects.merit(manual?combo:0,state.reducedMotion);
        if(result.quote()!=null)quoteId=result.quote();
        if(wasSleeping)effects.say("醒啦。刚才梦见烦恼下班了。",2,3.5);
        if(!result.unlocked().isEmpty()){
            List<Catalog.Badge> unlocked=result.unlocked();Catalog.Badge b=unlocked.getFirst();
            effects.say(unlocked.size()>1?"新成就："+String.join("、",unlocked.stream().map(Catalog.Badge::title).toList()):"解锁："+b.title(),4,4);
            Catalog.Skin newSkin=Catalog.SKINS.stream().filter(s->s.threshold()>0&&s.threshold()==state.total).findFirst().orElse(null);
            if(newSkin!=null){effects.say("收到新皮肤「"+newSkin.name()+"」\n旁边的小礼物可以拆开。",4,5);effects.gift(()->{state.selectSkin(newSkin.id());fish.setSkin(newSkin);effects.say("换好啦。今天是"+newSkin.name()+"。",4,3);if(!state.reducedMotion)effects.burst("star");scheduleSave();});}
            if(!state.reducedMotion)effects.burst("star");
        }
        if(result.surprise()!=null){effects.say(result.surprise(),5,5);if(!state.reducedMotion){if(state.total%10000==404)react("vanish");else if(state.total%10000==888){effects.meteor();react("jump");}else{effects.burst(state.total%10000==520?"heart":"star");react(state.total%10000==233?"shake":"jump");}}}
        else if(manual&&!state.reducedMotion){
            if(combo==10){react("jump");effects.say("敲出节奏来了。",1,2);}
            else if(combo==30){effects.burst("leaf");react("shake");effects.say("慢点慢点，木屑都要掉啦。",1,3);}
            else if(combo==50){effects.meteor();react("jump");effects.say("好家伙，今天功德加班。",2,3);}
            else if(state.total%17==0){react("tilt");effects.say(new String[]{"收到，烦恼又少一点。","这一下，敲得很有水平。","木鱼在线，随时接单。","别光敲我，记得喝水。"}[(int)(state.total/17%4)],1,3);}
        }
        if(manual){
            String secret=secrets.tap(now/1_000_000,localX,localY,state.skin,wasSleeping);
            if(secret!=null && (!secret.equals("wink")||now-eyeTime>1_500_000_000L)){
                if(secret.equals("wink"))eyeTime=now;
                discover(secret);
            }
            manualHits++;
            if(manualHits%32==7||manualHits%32==23){
                boolean plant=manualHits%32==7;
                effects.visit(plant,this::discover);
            }
            if(manualHits%13==0 && secret==null)skinFlourish();
        }
        if(result.quote()!=null)effects.say(Catalog.QUOTES.get(quoteId),3,5);
        refreshStats();scheduleSave();
    }
    private void skinFlourish(){
        switch(state.skin){
            case "jade" -> effects.play("pond");
            case "sakura","lotus" -> effects.play("flower");
            case "bamboo","walnut" -> effects.play("wind");
            case "cat" -> effects.play("paw");
            case "moon" -> effects.play("moon");
            case "galaxy" -> effects.meteor();
            default -> effects.play("spark");
        }
    }
    private void discover(String id){
        Secrets.Find f=Secrets.find(id);
        boolean first=state.discoveries.add(id);
        effects.say((first?"发现「"+f.name()+"」\n":"")+f.line(),first?4:2,first?3.6:2.5);
        effects.play(f.motion());
        if(!state.reducedMotion&&id.equals("rush"))react("shake");
        if(first)scheduleSave();
    }
    private int corner(){
        Rectangle2D b=Screen.getScreensForRectangle(stage.getX(),stage.getY(),stage.getWidth(),stage.getHeight())
            .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        double dx=stage.getX()-b.getMinX(),dy=stage.getY()-b.getMinY();
        double right=b.getWidth()-stage.getWidth()-dx,bottom=b.getHeight()-stage.getHeight()-dy;
        if(Math.min(dx,right)>55||Math.min(dy,bottom)>55)return -1;
        return (dx<right?0:1)+(dy<bottom?0:2);
    }
    private void react(String kind){
        if(reaction!=null)reaction.stop();fish.setTranslateY(0);fish.setRotate(0);fish.setOpacity(1);
        reaction=switch(kind){
            case "vanish"->new Timeline(new KeyFrame(Duration.millis(130),new KeyValue(fish.opacityProperty(),.05)),new KeyFrame(Duration.millis(500),new KeyValue(fish.opacityProperty(),1)));
            case "shake"->new Timeline(new KeyFrame(Duration.millis(80),new KeyValue(fish.rotateProperty(),-5)),new KeyFrame(Duration.millis(160),new KeyValue(fish.rotateProperty(),5)),new KeyFrame(Duration.millis(240),new KeyValue(fish.rotateProperty(),-4)),new KeyFrame(Duration.millis(320),new KeyValue(fish.rotateProperty(),4)),new KeyFrame(Duration.millis(430),new KeyValue(fish.rotateProperty(),0)));
            case "tilt"->new Timeline(new KeyFrame(Duration.millis(160),new KeyValue(fish.rotateProperty(),-6)),new KeyFrame(Duration.millis(520),new KeyValue(fish.rotateProperty(),0,Interpolator.EASE_OUT)));
            default->new Timeline(new KeyFrame(Duration.millis(150),new KeyValue(fish.translateYProperty(),-21,Interpolator.EASE_OUT)),new KeyFrame(Duration.millis(350),new KeyValue(fish.translateYProperty(),0,Interpolator.EASE_IN)),new KeyFrame(Duration.millis(430),new KeyValue(fish.translateYProperty(),-5)),new KeyFrame(Duration.millis(550),new KeyValue(fish.translateYProperty(),0)));
        };reaction.play();
    }
    private ContextMenu contextMenu(){
        ContextMenu menu=new ContextMenu();MenuItem info=new MenuItem("功德 "+fmt(state.total)+"  ·  今日 "+fmt(state.today));info.setDisable(true);
        Menu skins=new Menu("换皮肤");for(Catalog.Skin s:Catalog.SKINS){CheckMenuItem item=new CheckMenuItem(s.name()+(state.total<s.threshold()?"（"+s.threshold()+" 次解锁）":""));item.setSelected(s.id().equals(state.skin));item.setDisable(state.total<s.threshold());item.setOnAction(e->changeSkin(s));skins.getItems().add(item);}
        Menu size=new Menu("大小  "+state.sizePercent+"%");
        for(int pct:new int[]{100,125,150,175,200,225,255}){
            CheckMenuItem option=new CheckMenuItem(pct+"%"+(pct==100?"  默认":""));
            option.setSelected(pct==state.sizePercent);
            option.setOnAction(e->{setSize(pct);keepOnScreen();scheduleSave();});
            size.getItems().add(option);
        }
        CheckMenuItem pin=new CheckMenuItem("始终置顶");pin.setSelected(state.pinned);pin.setOnAction(e->{state.pinned=!state.pinned;stage.setAlwaysOnTop(state.pinned);scheduleSave();});
        CheckMenuItem mute=new CheckMenuItem("静音");mute.setSelected(state.muted);mute.setOnAction(e->{state.muted=!state.muted;scheduleSave();});
        CheckMenuItem auto=new CheckMenuItem(state.total<108?"自在敲（108 次解锁）":"自在敲");auto.setSelected(autoRunning);auto.setDisable(state.total<108);auto.setOnAction(e->setAuto(!autoRunning));
        MenuItem fortune=item("今日签",this::fortune),favorite=item(quoteId!=null&&state.favorites.contains(quoteId)?"取消心藏这句语录":"心藏刚才的语录",this::favorite);favorite.setDisable(quoteId==null);
        MenuItem book=item("互动彩蛋  "+state.discoveries.size()+" / 12",()->openDrawer(2));MenuItem cabinet=item("皮肤、语录与设置…",()->openDrawer(0));MenuItem quit=item("保存并退出",this::quit);
        menu.getItems().addAll(info,new SeparatorMenuItem(),skins,size,pin,mute,auto,new SeparatorMenuItem(),fortune,favorite,book,cabinet,new SeparatorMenuItem(),quit);return menu;
    }
    private MenuItem item(String name,Runnable action){MenuItem item=new MenuItem(name);item.setOnAction(e->action.run());return item;}
    private void changeSkin(Catalog.Skin skin){if(!state.selectSkin(skin.id()))return;fish.setSkin(skin);if(!state.reducedMotion){react("tilt");effects.burst(skin.motif().equals("flower")?"heart":"leaf");}effects.say(skin.name()+"，换好了。",2,2.5);scheduleSave();}
    private void favorite(){if(quoteId==null)return;if(state.favorites.remove(quoteId))effects.say("放回语录册了。",2,2);else{state.favorites.add(quoteId);effects.say("这句话，替你记下了。",2,2);if(!state.reducedMotion)effects.burst("heart");}scheduleSave();}
    private void fortune(){String[] f=state.fortune(LocalDate.now()).split("\\|");effects.say("今日 · "+f[0]+"\n"+f[1]+"\n"+f[2],4,6);state.badges.add("fortune");scheduleSave();}
    private void setAuto(boolean value){if(value&&state.total<108)return;autoRunning=value;if(autoTimeline!=null)autoTimeline.stop();if(value){wake();autoTimeline=new Timeline(new KeyFrame(Duration.seconds(state.autoSeconds),e->knock(false)));autoTimeline.setCycleCount(Animation.INDEFINITE);autoTimeline.play();}}
    private void setSize(int percent){
        state.sizePercent=Math.clamp(percent,100,255);
        double s=state.renderScale(),width=Math.max(268,320*s),height=116+200*s;
        if(stage.isShowing()){
            stage.setX(stage.getX()+(stage.getWidth()-width)/2);
            stage.setY(stage.getY()+stage.getHeight()-height);
        }
        scaled.getTransforms().setAll(new javafx.scene.transform.Scale(s,s));
        scaled.setLayoutX(width/2-192*s);scaled.setLayoutY(height-248*s);
        effects.arrange(width,height,s);
        stage.setWidth(width);stage.setHeight(height);
    }
    private void refreshStats(){String stats="累计 "+fmt(state.total)+"  ·  今日 "+fmt(state.today)+"  ·  连击 "+combo;statsTip.setText(stats+"\n"+Catalog.title(state.total)+"\n右键打开菜单 · Ctrl + 滚轮缩放");if(drawerStats!=null)drawerStats.setText(stats+"\n最高连击 "+state.bestCombo+"  ·  相伴 "+state.days.size()+" 天");}

    private void openDrawer(int selected){
        if(drawer==null){drawer=new Stage();drawer.initOwner(stage);drawer.getIcons().setAll(stage.getIcons());drawer.setTitle("木鱼的小抽屉");drawer.setMinWidth(420);drawer.setMinHeight(450);drawer.setOnCloseRequest(e->{e.consume();drawer.hide();});}
        BorderPane layout=new BorderPane();layout.getStyleClass().add("drawer");drawerStats=new Label();drawerStats.getStyleClass().add("drawer-stats");drawerStats.setPadding(new Insets(16,20,16,20));layout.setTop(drawerStats);
        drawerTabs=new TabPane();drawerTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        drawerTabs.getTabs().addAll(tab("皮肤",this::skinsPage),tab("语录",this::quotesPage),tab("成就",this::badgesPage),tab("设置",this::settingsPage));layout.setCenter(drawerTabs);drawerTabs.getSelectionModel().select(Math.clamp(selected,0,3));
        Scene scene=new Scene(layout,460,590);scene.getStylesheets().add(getClass().getResource("/pet.css").toExternalForm());drawer.setScene(scene);refreshStats();drawer.show();drawer.toFront();
    }
    private Tab tab(String name,Supplier<Node> content){Tab tab=new Tab(name,content.get());tab.setOnSelectionChanged(e->{if(tab.isSelected())tab.setContent(content.get());});return tab;}
    private ScrollPane scroll(Node node){ScrollPane scroll=new ScrollPane(node);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);return scroll;}
    private VBox list(){VBox box=new VBox(14);box.setPadding(new Insets(18,20,22,20));return box;}
    private Node skinsPage(){
        VBox page=list();page.getChildren().add(new Label("已解锁 "+Catalog.SKINS.stream().filter(s->state.total>=s.threshold()).count()+" / 10"));GridPane grid=new GridPane();grid.setHgap(22);grid.setVgap(24);
        for(int i=0;i<Catalog.SKINS.size();i++){
            Catalog.Skin s=Catalog.SKINS.get(i);boolean unlocked=state.total>=s.threshold();MuyuView image=new MuyuView(s,false);image.setPetMode();image.resize(340,244);image.setMouseTransparent(true);
            Group scaledImage=new Group(image);scaledImage.setScaleX(.45);scaledImage.setScaleY(.45);StackPane preview=new StackPane(scaledImage);preview.setMinSize(160,100);preview.setPrefSize(160,100);preview.setMaxSize(160,100);
            Button use=new Button(s.id().equals(state.skin)?"正在使用":unlocked?"使用":"还差 "+fmt(s.threshold()-state.total)+" 次");use.setDisable(!unlocked);use.setOnAction(e->{changeSkin(s);drawerTabs.getTabs().getFirst().setContent(skinsPage());});
            VBox skin=new VBox(5,preview,new Label(s.name()),use);skin.setAlignment(Pos.CENTER);if(!unlocked)preview.setOpacity(.45);grid.add(skin,i%2,i/2);
        }page.getChildren().add(grid);return scroll(page);
    }
    private Node quotesPage(){
        VBox page=list();CheckBox only=new CheckBox("只看心藏");Label info=new Label("每 10 次收到一句 · 已收集 "+state.quotes.size()+" / 80");page.getChildren().addAll(info,only);VBox rows=new VBox(15);page.getChildren().add(rows);
        Runnable[] render={null};render[0]=()->{rows.getChildren().clear();List<Integer> ids=new ArrayList<>(only.isSelected()?state.favorites:state.quotes);Collections.reverse(ids);if(ids.isEmpty())rows.getChildren().add(new Label(only.isSelected()?"还没有心藏的句子。":"再敲几下，第一句就来了。"));for(int id:ids){Label text=new Label(Catalog.QUOTES.get(id));text.setWrapText(true);text.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(text,Priority.ALWAYS);Button heart=new Button(state.favorites.contains(id)?"♥":"♡");heart.setOnAction(e->{if(!state.favorites.remove(id))state.favorites.add(id);scheduleSave();render[0].run();});HBox row=new HBox(12,text,heart);row.setAlignment(Pos.CENTER_LEFT);rows.getChildren().addAll(row,new Separator());}};
        only.setOnAction(e->render[0].run());render[0].run();return scroll(page);
    }
    private Node badgesPage(){
        VBox page=list();
        page.getChildren().add(new Label("互动彩蛋   "+state.discoveries.size()+" / "+Secrets.BOOK.size()));
        for(Secrets.Find f:Secrets.BOOK){
            boolean known=state.discoveries.contains(f.id());
            Label name=new Label(known?f.name():"未发现");
            name.setStyle(known?"-fx-font-weight:bold;":"-fx-text-fill:#777;");
            Label clue=new Label(f.hint());clue.setWrapText(true);clue.getStyleClass().add("hint");
            VBox text=new VBox(4,name,clue);text.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(text,Priority.ALWAYS);
            HBox row=new HBox(10,text);row.setAlignment(Pos.CENTER_LEFT);
            if(known){
                Button replay=new Button("回放");replay.setMinWidth(Region.USE_PREF_SIZE);
                replay.setOnAction(e->{drawer.hide();stage.toFront();effects.clearSpeech();discover(f.id());});
                row.getChildren().add(replay);
            }
            page.getChildren().addAll(row,new Separator());
        }
        page.getChildren().add(new Label("成就 "+state.badges.size()+" / "+Catalog.BADGES.size()));for(Catalog.Badge b:Catalog.BADGES){boolean earned=state.badges.contains(b.id());Label title=new Label((earned?"✓  ":"○  ")+b.title());title.setStyle(earned?"-fx-font-weight: bold;":"-fx-text-fill: #888;");Label detail=new Label(b.description());detail.setStyle("-fx-text-fill: #888; -fx-font-size: 14;");page.getChildren().addAll(new VBox(5,title,detail),new Separator());}return scroll(page);}
    private Node settingsPage(){
        VBox page=list();CheckBox mute=new CheckBox("静音");mute.setSelected(state.muted);mute.setOnAction(e->{state.muted=mute.isSelected();scheduleSave();});
        CheckBox pinned=new CheckBox("始终置顶");pinned.setSelected(state.pinned);pinned.setOnAction(e->{state.pinned=pinned.isSelected();stage.setAlwaysOnTop(state.pinned);scheduleSave();});
        CheckBox reduced=new CheckBox("减少动效");reduced.setSelected(state.reducedMotion);reduced.setOnAction(e->{state.reducedMotion=reduced.isSelected();effects.quiet(state.reducedMotion);scheduleSave();});
        CheckBox auto=new CheckBox("自在敲"+(state.total<108?" · 108 次解锁":""));auto.setDisable(state.total<108);auto.setSelected(autoRunning);auto.setOnAction(e->setAuto(auto.isSelected()));
        page.getChildren().addAll(pinned,mute,reduced,auto,new Separator(),slider("音量",0,100,state.volume*100,v->{state.volume=v/100;scheduleSave();}),slider("敲击间隔 / 秒",.5,5,state.autoSeconds,v->{state.autoSeconds=v;if(autoRunning)setAuto(true);scheduleSave();}),slider("木鱼大小",100,255,state.sizePercent,v->{setSize((int)Math.round(v));keepOnScreen();scheduleSave();}),slider("不透明度",55,100,state.opacity*100,v->{state.opacity=v/100;stage.setOpacity(state.opacity);scheduleSave();}));
        TextField wish=new TextField(state.wish);wish.setPromptText("留一句心愿，最多 60 字");wish.setTextFormatter(new TextFormatter<String>(c->c.getControlNewText().length()<=60?c:null));Button keep=new Button("保存心愿");keep.setOnAction(e->{state.wish=wish.getText().strip();scheduleSave();effects.say(state.wish.isBlank()?"留个空位，等下一个心愿。":"心愿收好啦。",2,3);});
        Button backup=new Button("导出存档备份…");backup.setOnAction(e->exportProgress());Label about=new Label("长按摸鱼 · 拖动搬家 · 右键菜单\nCtrl + 滚轮调整大小\n\n10 款皮肤 / 24 枚成就 / 12 个互动彩蛋\n进度仅保存在本机，退出时自动保存。\n电子木鱼仅供放松娱乐。");about.setStyle("-fx-text-fill: #888; -fx-font-size: 14;");
        page.getChildren().addAll(new Separator(),wish,keep,backup,about);return scroll(page);
    }
    private String displayValue(String title,double value){return title.contains("秒")?String.format(Locale.ROOT,"%.1f",value):Math.round(value)+"%";}
    private Node slider(String title,double min,double max,double value,java.util.function.DoubleConsumer action){Label label=new Label(title+"  "+displayValue(title,value));Slider s=new Slider(min,max,value);s.valueProperty().addListener((o,a,b)->{label.setText(title+"  "+displayValue(title,b.doubleValue()));action.accept(b.doubleValue());});return new VBox(8,label,s);}
    private void exportProgress(){FileChooser chooser=new FileChooser();chooser.setTitle("备份木鱼进度");chooser.setInitialFileName("木鱼-"+LocalDate.now()+".properties");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("木鱼进度","*.properties"));java.io.File target=chooser.showSaveDialog(drawer);if(target==null)return;if(!state.save()){effects.say(state.saveError,5,5);return;}try{Path from=MuyuState.defaultDirectory().resolve("progress.properties");if(!from.toAbsolutePath().normalize().equals(target.toPath().toAbsolutePath().normalize()))Files.copy(from,target.toPath(),StandardCopyOption.REPLACE_EXISTING);effects.say("备份保存好了。",3,3);}catch(Exception e){new Alert(Alert.AlertType.ERROR,"无法导出，请换一个可写的目录。",ButtonType.OK).showAndWait();}}

    private void restorePosition(){if(Double.isFinite(state.windowX)&&Double.isFinite(state.windowY)){stage.setX(state.windowX);stage.setY(state.windowY);}else{Rectangle2D b=Screen.getPrimary().getVisualBounds();stage.setX(b.getMaxX()-stage.getWidth()-25);stage.setY(b.getMaxY()-stage.getHeight()-25);}keepOnScreen();}
    private void keepOnScreen(){Screen screen=Screen.getScreensForRectangle(stage.getX(),stage.getY(),stage.getWidth(),stage.getHeight()).stream().findFirst().orElse(Screen.getPrimary());Rectangle2D b=screen.getVisualBounds();stage.setX(Math.clamp(stage.getX(),b.getMinX(),Math.max(b.getMinX(),b.getMaxX()-stage.getWidth())));stage.setY(Math.clamp(stage.getY(),b.getMinY(),Math.max(b.getMinY(),b.getMaxY()-stage.getHeight())));}
    private void scheduleSave(){if(!closing)saveDelay.playFromStart();}
    private void save(){state.save();lastSaved=System.nanoTime();}
    private void installTray(){if(!java.awt.SystemTray.isSupported())return;java.awt.EventQueue.invokeLater(()->{try{
            java.awt.Dimension size=java.awt.SystemTray.getSystemTray().getTrayIconSize();
            int px=Math.max(size.width,size.height);
            int source=java.util.stream.IntStream.of(16,20,24,32,40,48,64,96,128,256).filter(n->n>=px).findFirst().orElse(256);
            var icon=ImageIO.read(Objects.requireNonNull(getClass().getResource("/icons/wood-"+source+".png")));
            java.awt.PopupMenu menu=new java.awt.PopupMenu();java.awt.MenuItem show=new java.awt.MenuItem("显示木鱼");show.addActionListener(e->Platform.runLater(()->{stage.show();stage.setIconified(false);stage.toFront();}));java.awt.MenuItem settings=new java.awt.MenuItem("设置");settings.addActionListener(e->Platform.runLater(()->openDrawer(3)));java.awt.MenuItem exit=new java.awt.MenuItem("保存并退出");exit.addActionListener(e->Platform.runLater(this::quit));menu.add(show);menu.add(settings);menu.addSeparator();menu.add(exit);trayIcon=new java.awt.TrayIcon(icon,"木鱼 · 双击找回",menu);trayIcon.setImageAutoSize(true);trayIcon.addActionListener(e->Platform.runLater(()->{stage.show();stage.setIconified(false);stage.toFront();}));java.awt.SystemTray.getSystemTray().add(trayIcon);}catch(Exception ignored){}});}
    private void quit(){if(closing)return;if(!state.save()){Alert alert=new Alert(Alert.AlertType.CONFIRMATION,"保存失败，退出会丢失尚未保存的进度。",ButtonType.CANCEL,ButtonType.OK);alert.initOwner(stage);if(alert.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;}closing=true;saveDelay.stop();if(heartbeat!=null)heartbeat.stop();if(autoTimeline!=null)autoTimeline.stop();if(audio!=null)audio.close();if(trayIcon!=null)java.awt.SystemTray.getSystemTray().remove(trayIcon);Platform.exit();}
    @Override public void stop(){if(hitTimer!=null)hitTimer.stop();if(nativeHit!=null)nativeHit.close();if(!closing){state.save();if(audio!=null)audio.close();if(trayIcon!=null)java.awt.SystemTray.getSystemTray().remove(trayIcon);}try{if(instanceLock!=null)instanceLock.release();if(instanceChannel!=null)instanceChannel.close();}catch(java.io.IOException ignored){}}
    private static String fmt(long n){return String.format(Locale.US,"%,d",n);}

    private void runSmoke(){
        List<Runnable> steps=new ArrayList<>();
        steps.add(()->{snapshot(root,"01-idle");if(root.snapshot(new SnapshotParameters(){{setFill(Color.TRANSPARENT);}},null).getPixelReader().getColor(0,0).getOpacity()!=0)throw new AssertionError("background is not transparent");if(!fish.contains(170,140)||fish.contains(0,0)||fish.contains(338,240))throw new AssertionError("fish hit geometry");});
        steps.add(()->{
            if(stage.getIcons().size()!=10||stage.getIcons().stream().anyMatch(javafx.scene.image.Image::isError))throw new AssertionError("application icons");
            if(state.sizePercent!=100||Math.abs(fish.localToScreen(270,140).getX()-fish.localToScreen(70,140).getX()-110)>.5)throw new AssertionError("default size");
            effects.say("每次敲响木鱼，藏起来的好事就离你近了一点。",3,4);
            Label bubble=(Label)root.lookup("#speech");
            if(bubble.getFont().getSize()<16||bubble.getWidth()>stage.getWidth()||bubble.getLayoutY()<0)throw new AssertionError("bubble sizing");
            snapshot(root,"09-quote");effects.clearSpeech();setSize(200);
        });
        steps.add(()->{
            if(state.sizePercent!=200||Math.abs(fish.localToScreen(270,140).getX()-fish.localToScreen(70,140).getX()-220)>.5)throw new AssertionError("double size");
            setSize(100);keepOnScreen();
            effects.visit(true,this::discover);
            effects.visit(false,this::discover);
            Node pot=root.lookup("#seedling");
            for(int i=0;i<3;i++)pot.fireEvent(mouse(MouseEvent.MOUSE_CLICKED,0,0,false));
            if(!state.discoveries.contains("bloom")||state.total!=0)throw new AssertionError("plant");
        });
        steps.add(()->{
            snapshot(root,"10-flower");effects.clearSpeech();
            root.lookup("#fallen-star").fireEvent(mouse(MouseEvent.MOUSE_CLICKED,0,0,false));
            if(!state.discoveries.contains("star")||state.total!=0)throw new AssertionError("star");
            effects.clearSpeech();
        });
        steps.add(()->{press(false);release();if(state.total!=1)throw new AssertionError("mouse");lastManual=0;root.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED," "," ",KeyCode.SPACE,false,false,false,false));root.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED," "," ",KeyCode.SPACE,false,false,false,false));if(state.total!=2)throw new AssertionError("keyboard");effects.clearSpeech();});
        steps.add(()->{effects.clearSpeech();press(false);pressTime-=1_000_000_000L;release();if(state.total!=2)throw new AssertionError("hold counts as hit");});
        steps.add(()->{snapshot(root,"02-pet");});
        steps.add(()->{press(false);fish.fireEvent(mouse(MouseEvent.MOUSE_DRAGGED,pressX+35,pressY-20,true));release();if(state.total!=2)throw new AssertionError("drag counts as hit");for(int i=2;i<108;i++){lastManual=0;knock(true);}if(state.total!=108||state.quotes.size()!=10||!state.badges.contains("n108"))throw new AssertionError("unlock");favorite();if(state.favorites.size()!=1)throw new AssertionError("favorite");snapshot(root,"03-unlock");});
        steps.add(()->{Node gift=root.lookup("#skin-gift");if(gift==null)throw new AssertionError("unlock gift missing");gift.fireEvent(mouse(MouseEvent.MOUSE_CLICKED,0,0,false));if(!state.skin.equals("lotus")||state.total!=108)throw new AssertionError("gift interaction");effects.clearSpeech();openDrawer(0);});
        steps.add(()->snapshot(drawer.getScene().getRoot(),"04-skins"));
        steps.add(()->drawerTabs.getSelectionModel().select(1));steps.add(()->snapshot(drawer.getScene().getRoot(),"05-quotes"));
        steps.add(()->drawerTabs.getSelectionModel().select(2));steps.add(()->snapshot(drawer.getScene().getRoot(),"06-badges"));
        steps.add(()->drawerTabs.getSelectionModel().select(3));steps.add(()->snapshot(drawer.getScene().getRoot(),"07-settings"));
        steps.add(()->{
            if(!drawer.getIcons().equals(stage.getIcons()))throw new AssertionError("drawer icons");
            drawer.hide();effects.clearSpeech();discover("duet");
        });
        steps.add(()->snapshot(root,"11-koi"));
        steps.add(()->{setAuto(true);effects.clearSpeech();});
        steps.add(()->snapshot(root,"08-floating"));
        steps.add(()->{
            if(state.total<=108)throw new AssertionError("auto");setAuto(false);effects.clearSpeech();nativeBaseline=state.total;
            if(!getParameters().getRaw().contains("--native-probe")){
                nativeTestAvailable=false;return;
            }
            nativeProbe=new Stage(StageStyle.UNDECORATED);Button behind=new Button("透明窗口命中检查");behind.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);behind.setOnAction(e->probeClicks++);
            nativeProbe.setScene(new Scene(new StackPane(behind),stage.getWidth(),stage.getHeight()));nativeProbe.setX(stage.getX());nativeProbe.setY(stage.getY());nativeProbe.setAlwaysOnTop(true);nativeProbe.show();stage.toFront();
            testRobot=new javafx.scene.robot.Robot();pointerBeforeTest=new Point2D(testRobot.getMouseX(),testRobot.getMouseY());
            if(Boolean.getBoolean("muyu.debug")){System.out.println("NATIVE stage="+stage.getX()+","+stage.getY()+" scale="+state.renderScale()+" attached="+(nativeHit!=null));root.addEventFilter(MouseEvent.MOUSE_PRESSED,e->System.out.println("PET_PRESS "+e.getX()+","+e.getY()+" target="+e.getTarget()));behind.addEventFilter(MouseEvent.MOUSE_PRESSED,e->System.out.println("PROBE_PRESS"));}
        });
        steps.add(()->{if(nativeTestAvailable)testRobot.mouseMove(stage.getX()+18,stage.getY()+18);});
        steps.add(()->{
            if(!nativeTestAvailable)return;
            if(Math.hypot(testRobot.getMouseX()-(stage.getX()+18),testRobot.getMouseY()-(stage.getY()+18))>4){nativeTestAvailable=false;nativeProbe.close();System.out.println("NATIVE_UI_SKIPPED: desktop pointer is unavailable in this session");return;}
            testRobot.mouseClick(MouseButton.PRIMARY);
        });
        steps.add(()->{if(!nativeTestAvailable)return;if(probeClicks!=1||state.total!=nativeBaseline)throw new AssertionError("transparent padding native click: probe="+probeClicks+" count="+state.total+" baseline="+nativeBaseline);stage.toFront();testRobot.mouseMove(fish.localToScreen(180,140));});
        steps.add(()->{if(nativeTestAvailable)testRobot.mouseClick(MouseButton.PRIMARY);});
        steps.add(()->{
            if(nativeTestAvailable&&(state.total!=nativeBaseline+1||probeClicks!=1))throw new AssertionError("native fish picking");
            if(nativeTestAvailable){nativeProbe.close();testRobot.mouseMove(pointerBeforeTest);}state.save();MuyuState loaded=new MuyuState(MuyuState.defaultDirectory());loaded.load();
            if(loaded.total!=state.total||!loaded.skin.equals("lotus")||loaded.favorites.size()!=1||!loaded.discoveries.equals(state.discoveries))throw new AssertionError("roundtrip");
            System.out.println("UI_SMOKE_OK transparent=true nativeDesktop="+(nativeTestAvailable?"PASS":"SKIPPED")+" drag=true hold=true count="+state.total+" screenshots=11");quit();
        });
        final int[] step={0};Timeline runner=new Timeline(new KeyFrame(Duration.millis(900),e->{try{if(step[0]<steps.size())steps.get(step[0]++).run();}catch(Throwable t){t.printStackTrace();System.out.println("UI_SMOKE_FAILED");if(nativeProbe!=null)nativeProbe.close();if(testRobot!=null&&pointerBeforeTest!=null)testRobot.mouseMove(pointerBeforeTest);quit();}}));runner.setCycleCount(steps.size());runner.play();
    }
    private MouseEvent mouse(javafx.event.EventType<MouseEvent> type,double sx,double sy,boolean down){return new MouseEvent(type,170,130,sx,sy,MouseButton.PRIMARY,1,false,false,false,false,down,false,false,false,false,true,null);}
    private void press(boolean ignored){fish.fireEvent(mouse(MouseEvent.MOUSE_PRESSED,stage.getX()+170,stage.getY()+180,true));}
    private void release(){fish.fireEvent(mouse(MouseEvent.MOUSE_RELEASED,pressX,pressY,false));}
    private void snapshot(Node node,String name){try{node.applyCss();if(node instanceof Parent p)p.layout();Path dir=Path.of(System.getProperty("muyu.screenshots","work/pet-screenshots"));Files.createDirectories(dir);SnapshotParameters params=new SnapshotParameters();params.setFill(Color.TRANSPARENT);ImageIO.write(SwingFXUtils.fromFXImage(node.snapshot(params,null),null),"png",dir.resolve(name+".png").toFile());}catch(Exception e){throw new RuntimeException(e);}}
    public static void main(String[] args){launch(args);}
}
