package studio.yinian.muyu;

import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.util.Duration;
import java.util.Random;
import java.util.function.Consumer;

/** Draw text in screen coordinates so shrinking the wooden fish never shrinks its feedback. */
final class PetEffects extends Pane {
    private final Label speech=new Label();
    private final Random random=new Random();
    private final PauseTransition speechTimer=new PauseTransition(),expire=new PauseTransition();
    private int speechPriority,stage;
    private Node sleep,gift,visitor;
    private double cx,top,zoom;
    private boolean quiet;
    private String pendingQuote;
    private Runnable waitingVisitor;
    private long lastMerit;
    private final Pane particles=new Pane();

    PetEffects(){
        setManaged(false);setPickOnBounds(false);
        particles.setManaged(false);particles.setMouseTransparent(true);
        speech.setId("speech");speech.setManaged(false);speech.setMouseTransparent(true);
        speech.setWrapText(true);speech.setAlignment(Pos.CENTER);speech.getStyleClass().add("bubble");
        speech.setVisible(false);getChildren().addAll(particles,speech);
        speechTimer.setOnFinished(e->{
            speech.setVisible(false);speechPriority=0;
            if(pendingQuote!=null){String next=pendingQuote;pendingQuote=null;say(next,3,4);}
        });
        expire.setOnFinished(e->removeVisitor());
    }
    void arrange(double width,double height,double scale){
        resize(width,height);particles.resize(width,height);
        cx=width/2;zoom=scale;top=height-186*zoom;
        if(speech.isVisible())placeSpeech();
        if(sleep!=null)sleep.relocate(cx+69*zoom,top-18);
        if(gift!=null)gift.relocate(cx+97*zoom,top+118*zoom);
        if(visitor!=null)positionVisitor();
    }
    void quiet(boolean value){quiet=value;}
    private void placeSpeech(){
        speech.applyCss();
        double width=Math.min(getWidth()-10,Math.ceil(speech.prefWidth(-1))+2);
        double height=Math.ceil(speech.prefHeight(width))+1;
        speech.resizeRelocate(Math.rint(cx-width/2),Math.max(3,Math.rint(top-48-height)),width,height);
    }
    void say(String words,int priority,double seconds){
        if(speech.isVisible()&&priority<speechPriority){
            if(priority==3)pendingQuote=words;
            return;
        }
        if(priority==3)pendingQuote=null;
        else if(speech.isVisible()&&speechPriority==3)pendingQuote=speech.getText();
        speechPriority=priority;speech.setText(words);speech.setVisible(true);placeSpeech();speech.toFront();
        speechTimer.setDuration(Duration.seconds(seconds));speechTimer.playFromStart();
    }
    void clearSpeech(){speech.setVisible(false);speechPriority=0;pendingQuote=null;speechTimer.stop();}
    private void animate(Node n,KeyFrame... frames){
        n.setManaged(false);particles.getChildren().add(n);
        Timeline t=new Timeline(frames);t.setOnFinished(e->particles.getChildren().remove(n));t.play();
    }
    private static KeyFrame at(int ms,KeyValue... values){return new KeyFrame(Duration.millis(ms),values);}
    void merit(int combo,boolean reduced){
        long now=System.nanoTime();
        if(now-lastMerit<105_000_000L&&combo%5!=0)return;
        lastMerit=now;
        String words=combo>0&&combo%5==0?combo+" 连击  +1":"功德 +1";
        Text text=new Text(words);
        text.setFont(Font.font("Microsoft YaHei",FontWeight.BOLD,20));
        text.setFill(Color.web("#fff4c4"));text.setStroke(Color.web("#48281b"));
        text.setStrokeType(StrokeType.OUTSIDE);text.setStrokeWidth(1.7);text.setStrokeLineJoin(StrokeLineJoin.ROUND);
        text.relocate(Math.rint(cx-text.getLayoutBounds().getWidth()/2)+(reduced?0:random.nextInt(19)-9),top-13);
        animate(text,at(270,new KeyValue(text.opacityProperty(),1)),
            at(730,new KeyValue(text.opacityProperty(),0),new KeyValue(text.translateYProperty(),reduced?0:-33,Interpolator.EASE_OUT)));
    }
    void burst(String kind){
        if(quiet||particles.getChildren().size()>42)return;
        for(int i=0;i<12;i++){
            Shape p;
            if(kind.equals("heart")){
                SVGPath h=new SVGPath();h.setContent("M0 3 C-12 -7 -13 -15 -5 -15 C-2 -15 0 -12 0 -10 C0 -12 2 -15 5 -15 C13 -15 12 -7 0 3 Z");
                h.setFill(Color.web(i%2==0?"#ef7082":"#ffabbc"));p=h;
            }else if(kind.equals("leaf")){
                p=new Ellipse(3,7);p.setFill(Color.web(i%2==0?"#8da66a":"#b6c88a"));
            }else{
                p=new Polygon(0,-8,2,-2,7,0,2,2,0,8,-2,2,-7,0,-2,-2);
                p.setFill(Color.web(new String[]{"#ffbf3e","#ffe596","#abcdeb","#ffa9cc"}[i%4]));
            }
            p.setStroke(Color.web("#70473099"));p.setLayoutX(cx);p.setLayoutY(top+80*zoom);
            double dx=(i%2==0?1:-1)*(40+random.nextDouble()*(cx-56));
            animate(p,at(290,new KeyValue(p.translateXProperty(),dx*.65),new KeyValue(p.translateYProperty(),-zoom*80-random.nextDouble()*42)),
                at(1250,new KeyValue(p.translateXProperty(),dx),new KeyValue(p.translateYProperty(),70*zoom),
                    new KeyValue(p.rotateProperty(),random.nextDouble()*160-80),new KeyValue(p.opacityProperty(),0)));
        }
    }
    void meteor(){
        if(quiet)return;
        for(int i=0;i<5;i++){
            Line l=new Line(0,0,26,-18);l.setStroke(Color.web("#abd4ff"));l.setStrokeWidth(3);
            l.setLayoutX(cx-40+i*26);l.setLayoutY(top-32+i*10);
            animate(l,at(800+i*100,new KeyValue(l.translateXProperty(),-70),new KeyValue(l.translateYProperty(),90),new KeyValue(l.opacityProperty(),0)));
        }
    }
    void sleep(boolean value){
        if(sleep!=null){getChildren().remove(sleep);sleep=null;}
        if(!value)return;
        Label z=new Label("z  Z");z.setStyle("-fx-text-fill: #d6e7ff; -fx-font-family: Georgia; -fx-font-size: 20; -fx-effect: dropshadow(gaussian, #33333399, 2, 1, 0, 1);");
        z.setMouseTransparent(true);getChildren().add(z);z.relocate(cx+69*zoom,top-18);sleep=z;
    }
    void gift(Runnable open){
        if(gift!=null)getChildren().remove(gift);
        Rectangle box=new Rectangle(31,26,Color.web("#ca7864"));box.setArcWidth(4);box.setArcHeight(4);box.setStroke(Color.web("#663c2e"));Rectangle ribbon=new Rectangle(13,0,5,26);ribbon.setFill(Color.web("#f9deb0"));Rectangle cross=new Rectangle(0,7,31,5);cross.setFill(Color.web("#f9deb0"));Ellipse left=new Ellipse(10,-2,7,4);left.setFill(Color.TRANSPARENT);left.setStroke(Color.web("#f9deb0"));left.setStrokeWidth(3);Ellipse right=new Ellipse(22,-2,7,4);right.setFill(Color.TRANSPARENT);right.setStroke(Color.web("#f9deb0"));right.setStrokeWidth(3);
        Group present=new Group(box,ribbon,cross,left,right);present.setId("skin-gift");present.relocate(cx+97*zoom,top+118*zoom);present.setCursor(Cursor.HAND);gift=present;getChildren().add(present);
        present.setOnMouseClicked(e->{getChildren().remove(present);gift=null;open.run();e.consume();});
        RotateTransition wiggle=new RotateTransition(Duration.millis(210),present);wiggle.setFromAngle(-7);wiggle.setToAngle(7);wiggle.setAutoReverse(true);wiggle.setCycleCount(6);if(!quiet)wiggle.play();
        PauseTransition expire=new PauseTransition(Duration.seconds(15));expire.setOnFinished(e->{getChildren().remove(present);if(gift==present)gift=null;});expire.play();
    }
    void play(String kind){
        if(quiet||particles.getChildren().size()>55)return;
        if(kind.equals("pond")){
            for(int i=0;i<3;i++){
                Ellipse ring=new Ellipse(cx,top+143*zoom,18,4);
                ring.setStroke(Color.web("#65beed"));ring.setFill(null);ring.setStrokeWidth(2.5);
                animate(ring,at(i*200+1,new KeyValue(ring.radiusXProperty(),18)),
                    at(1000+i*200,new KeyValue(ring.radiusXProperty(),cx-12),new KeyValue(ring.radiusYProperty(),23),new KeyValue(ring.opacityProperty(),0)));
            }
            return;
        }
        if(kind.equals("spark")){burst("star");meteor();return;}
        int count=switch(kind){case "koi"->2;case "paw"->4;case "wind"->7;default->1;};
        for(int i=0;i<count;i++){
            Group g=Doodles.draw(kind);
            double x=cx,y=top+75*zoom,dx=0,dy=-65*zoom;
            int duration=1750;
            switch(kind){
                case "wink"->{x+=88*zoom;y=top+50*zoom;dy=0;duration=650;
                    Ellipse patch=new Ellipse(0,0,11*zoom,11*zoom);
                    patch.setFill(Color.web("#dd9b59"));g.getChildren().addFirst(patch);}
                case "koi","boat"->{int sign=i==0?1:-1;g.setScaleX(sign);x-=sign*(cx-24);y=top+(102+i*43)*zoom;dx=sign*(getWidth()-48);dy=0;duration=2050;}
                case "paw"->{x+=i*32-48;y+=i%2*15;dy=-43;g.setRotate(i%2==0?-18:18);}
                case "wind"->{x+=random.nextInt(65)-32;dx=(i%2==0?-1:1)*(cx-60);dy=-60-random.nextInt(35);}
                case "flower","moon"->{x-=56*zoom;dy=-98*zoom;}
            }
            g.setLayoutX(x);g.setLayoutY(y);g.setOpacity(0);
            int delay=i*110;
            animate(g,at(delay+1,new KeyValue(g.opacityProperty(),0)),
                at(delay+130,new KeyValue(g.opacityProperty(),1)),
                at(delay+duration/2,new KeyValue(g.translateYProperty(),dy-12),new KeyValue(g.rotateProperty(),kind.equals("wind")?210:8)),
                at(delay+duration-320,new KeyValue(g.opacityProperty(),1)),
                at(delay+duration,new KeyValue(g.translateXProperty(),dx),new KeyValue(g.translateYProperty(),dy),
                    new KeyValue(g.rotateProperty(),kind.equals("wind")?410:-6),new KeyValue(g.opacityProperty(),0)));
        }
    }
    private void removeVisitor(){
        if(visitor!=null)getChildren().remove(visitor);
        visitor=null;
        if(waitingVisitor!=null){
            Runnable next=waitingVisitor;waitingVisitor=null;next.run();
        }
    }
    private void positionVisitor(){
        visitor.setLayoutX(cx-116*zoom-15);visitor.setLayoutY(top+120*zoom);
    }
    void visit(boolean plant,Consumer<String> found){
        if(visitor!=null){
            if(!visitor.getId().equals(plant?"seedling":"fallen-star"))
                waitingVisitor=()->visit(plant,found);
            return;
        }
        say(plant?"小芽冒头了，点它三下试试。":"左边掉了一颗星，接住它！",2,3);
        stage=0;
        Group g=new Group(plant?Doodles.sprout(0):Doodles.draw("spark"));
        g.setPickOnBounds(true);g.setCursor(Cursor.HAND);g.setId(plant?"seedling":"fallen-star");
        visitor=g;positionVisitor();getChildren().add(g);
        g.setOnMouseClicked(e->{
            e.consume();if(e.getButton()!=javafx.scene.input.MouseButton.PRIMARY)return;
            if(plant && ++stage<3){
                g.getChildren().setAll(Doodles.sprout(stage));
                say(stage==1?"长叶子啦，再点两下。":"还差一下就开花了。",2,1.8);
                expire.playFromStart();
            }else{
                expire.stop();removeVisitor();found.accept(plant?"bloom":"star");
            }
        });
        expire.setDuration(Duration.seconds(14));expire.playFromStart();
    }
    boolean interactiveAt(Point2D point){
        return (gift!=null&&gift.getBoundsInParent().contains(point))
            || (visitor!=null&&visitor.getBoundsInParent().contains(point));
    }
}
