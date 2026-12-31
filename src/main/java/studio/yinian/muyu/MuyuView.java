package studio.yinian.muyu;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.canvas.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.util.Duration;
import java.util.Random;

final class MuyuView extends StackPane {
    private final Canvas canvas = new Canvas(340,244);
    private final javafx.scene.Group fish = new javafx.scene.Group(canvas);
    private final javafx.scene.layout.Pane effects = new javafx.scene.layout.Pane();
    private Catalog.Skin skin;
    private Animation press;
    private final Random random = new Random();
    private boolean petMode;
    private final Canvas beater=new Canvas(160,100);
    private Animation beaterMotion;
    MuyuView(Catalog.Skin skin, boolean miniature) {
        this.skin=skin;
        setAlignment(Pos.CENTER); setPrefSize(360,246); setMinHeight(246); setMaxHeight(246);
        setCursor(Cursor.HAND); setAccessibleRole(AccessibleRole.BUTTON); setAccessibleText("敲木鱼，功德加一");
        effects.setMouseTransparent(true); effects.setPickOnBounds(false);
        getChildren().addAll(fish,effects);
        if(miniature) { setScaleX(.69); setScaleY(.69); }
        draw();
    }
    void setSkin(Catalog.Skin value) { skin=value; draw(); }
    void setPetMode(){
        petMode=true;
        setMinSize(340,244);setPrefSize(340,244);setMaxSize(340,244);
        canvas.setMouseTransparent(true);fish.setMouseTransparent(true);setPickOnBounds(false);
        SVGPath hit=new SVGPath();hit.setContent("M69 142 C68 94 108 61 164 62 C205 61 237 73 252 95 C266 91 267 71 283 75 C307 79 314 105 306 125 C326 140 316 170 291 182 C264 212 204 224 149 210 C103 201 70 181 69 142 Z");
        setShape(hit);setScaleShape(false);setCenterShape(false);
        setBackground(new javafx.scene.layout.Background(new javafx.scene.layout.BackgroundFill(Color.TRANSPARENT,javafx.scene.layout.CornerRadii.EMPTY,javafx.geometry.Insets.EMPTY)));
        beater.setManaged(false);beater.setLayoutX(185);beater.setLayoutY(15);beater.setMouseTransparent(true);beater.setVisible(false);getChildren().add(beater);
        GraphicsContext b=beater.getGraphicsContext2D();b.translate(32,61);b.rotate(-32);b.setFill(Color.web("#855235"));b.fillRoundRect(-4,-4,103,10,8,8);b.setFill(Color.web("#d9b184"));b.fillRoundRect(-18,-15,33,30,16,16);b.setStroke(Color.web("#a77e52"));b.setLineWidth(2);b.strokeLine(-8,-12,-8,11);
        draw();
    }
    private void silhouette(GraphicsContext g) {
        g.beginPath(); g.moveTo(69,142);
        g.bezierCurveTo(68,94,108,61,164,62);
        g.bezierCurveTo(205,61,237,73,252,95);
        g.bezierCurveTo(266,91,267,71,283,75);
        g.bezierCurveTo(307,79,314,105,306,125);
        g.bezierCurveTo(326,140,316,170,291,182);
        g.bezierCurveTo(264,212,204,224,149,210);
        g.bezierCurveTo(103,201,70,181,69,142); g.closePath();
    }
    private void draw() {
        GraphicsContext g=canvas.getGraphicsContext2D(); g.clearRect(0,0,340,244);
        Color accent=Color.web(skin.accent()), base=Color.web(skin.base()), light=Color.web(skin.light());
        if(!petMode){g.setStroke(accent.deriveColor(0,1,1,.12)); g.setLineWidth(1);
        g.strokeOval(52,13,234,224); g.setLineDashes(2,8);g.strokeOval(42,3,254,244);g.setLineDashes();
        g.setFill(accent.deriveColor(0,1,1,.38)); g.fillOval(164,10,5,5);g.fillOval(45,123,4,4);g.fillOval(289,124,4,4);}
        g.setFill(new RadialGradient(0,0,.5,.5,.5,true,CycleMethod.NO_CYCLE,new Stop(0,Color.color(.28,.18,.1,.17)),new Stop(1,Color.TRANSPARENT)));
        g.fillOval(63,198,248,34);
        g.save(); g.setEffect(new DropShadow(13,1,9,Color.color(.24,.15,.08,.20)));
        silhouette(g); g.setFill(new LinearGradient(.2,0,.8,1,true,CycleMethod.NO_CYCLE,new Stop(0,light),new Stop(.48,base.interpolate(light,.35)),new Stop(1,base)));g.fill();g.restore();
        g.save(); silhouette(g);g.clip();
        g.setLineWidth(1.3);
        for(int i=0;i<19;i++) {
            double y=68+i*8;
            g.setStroke(i%3==0 ? light.deriveColor(0,.8,1,.21) : base.deriveColor(0,1,.6,.14));
            g.beginPath();g.moveTo(48,y);g.bezierCurveTo(130,y-28,189,y+28,328,y-8);g.stroke();
        }
        g.setStroke(light.deriveColor(0,.75,1,.20));g.setLineWidth(1.2);g.strokeOval(88,79,169,124);g.strokeOval(97,86,150,109);
        // Curved carved fins, rather than the concentric target decoration of the panel version.
        for(int i=0;i<8;i++){double a=i*.25;g.beginPath();g.moveTo(248+i*3,109+i*6);g.bezierCurveTo(231-i*2,116+i*5,233-i*4,142+i*3,253,147+i*4);g.stroke();}
        g.setFill(new RadialGradient(0,0,.5,.3,.6,true,CycleMethod.NO_CYCLE,new Stop(0,light.deriveColor(0,.6,1,.22)),new Stop(1,Color.TRANSPARENT)));g.fillOval(80,66,190,147);
        g.restore();
        // The carved mouth is the characteristic hollow of a wooden fish.
        g.setStroke(base.deriveColor(0,1,.42,1));g.setLineWidth(8);g.setLineCap(StrokeLineCap.ROUND);
        g.beginPath();g.moveTo(120,183);g.bezierCurveTo(180,194,268,171,291,148);g.stroke();
        g.setStroke(light.deriveColor(0,1,1,.40));g.setLineWidth(1.5);g.beginPath();g.moveTo(120,189);g.bezierCurveTo(182,200,273,178,295,153);g.stroke();
        g.setFill(base.deriveColor(0,1,.62,1));g.fillOval(273,105,15,15);g.setStroke(light.deriveColor(0,.7,1,.35));g.setLineWidth(2);g.strokeOval(273,105,15,15);g.setFill(base.deriveColor(0,1,.35,1));g.fillOval(278,110,5,5);
        g.setStroke(light.deriveColor(0,1,1,.45));g.setLineWidth(1.5);g.strokeArc(271,83,24,37,25,130,ArcType.OPEN);
        drawMotif(g,light,accent);
        // A small beater rests diagonally above the fish.
        if(!petMode){g.save();g.translate(252,45);g.rotate(-28);
        g.setEffect(new DropShadow(5,0,3,Color.color(.18,.1,.06,.16)));
        g.setFill(new LinearGradient(0,0,0,1,true,CycleMethod.NO_CYCLE,new Stop(0,Color.web("#ddb78a")),new Stop(1,Color.web("#94704c"))));
        g.fillRoundRect(-17,-5,96,9,8,8);g.setFill(light.interpolate(Color.web("#e9d4ac"),.45));g.fillRoundRect(-27,-13,27,25,11,11);
        g.setStroke(base.deriveColor(0,1,1,.25));g.setLineWidth(1);g.strokeLine(-18,-10,-18,8);g.restore();}
    }
    private void drawMotif(GraphicsContext g,Color light,Color accent) {
        g.setStroke(light.deriveColor(0,.6,1,.72));g.setFill(light.deriveColor(0,.4,1,.68));g.setLineWidth(1.5);
        double x=173,y=128;
        switch(skin.motif()) {
            case "flower", "lotus" -> {
                for(int i=0;i<5;i++){g.save();g.translate(x,y);g.rotate(i*72);g.strokeOval(-7,-24,14,24);g.restore();}g.fillOval(x-3,y-3,6,6);
            }
            case "moon" -> {g.fillOval(x-19,y-20,36,36);g.setFill(Color.web(skin.base()).interpolate(light,.27));g.fillOval(x-8,y-24,31,31);}
            case "cat" -> {g.strokeOval(x-20,y-15,40,31);g.strokePolyline(new double[]{x-19,x-21,x-7},new double[]{y-8,y-26,y-15},3);g.strokePolyline(new double[]{x+19,x+21,x+7},new double[]{y-8,y-26,y-15},3);g.strokeLine(x-11,y,x-6,y);g.strokeLine(x+6,y,x+11,y);g.strokeLine(x-3,y+6,x,y+9);g.strokeLine(x,y+9,x+3,y+6);}
            case "stars" -> {star(g,x,y,13);star(g,x-28,y-20,6);star(g,x+30,y-9,5);g.fillOval(x-18,y+21,3,3);}
            case "bamboo" -> {for(int i=0;i<3;i++){g.strokeLine(x-13+i*13,y-27,x-13+i*13,y+20);g.strokeLine(x-17+i*13,y-7,x-9+i*13,y-7);}g.strokeOval(x+14,y-26,17,7);}
            case "orange" -> {g.strokeOval(x-17,y-14,34,32);g.strokeLine(x,y-14,x+4,y-25);g.strokeOval(x+4,y-25,15,6);}
            case "cyber" -> {g.strokeRoundRect(x-22,y-20,44,37,8,8);g.strokePolyline(new double[]{x-14,x-5,x+3,x+12},new double[]{y+5,y-8,y+3,y-10},4);for(int i=0;i<3;i++){g.strokeLine(x-13+i*13,y-25,x-13+i*13,y-20);g.strokeLine(x-13+i*13,y+17,x-13+i*13,y+22);}}
            case "jade" -> {g.strokeOval(x-21,y-21,42,42);g.strokeOval(x-12,y-12,24,24);g.fillOval(x-3,y-3,6,6);}
            default -> {g.setStroke(light.deriveColor(0,.6,1,.15));for(int i=0;i<5;i++){g.strokeArc(x-43+i*5,y-29+i*3,76-i*8,60-i*6,30,280,ArcType.OPEN);}}
        }
    }
    private void star(GraphicsContext g,double x,double y,double r) {g.fillPolygon(new double[]{x,x+r*.28,x+r,x+r*.28,x,x-r*.28,x-r,x-r*.28},new double[]{y-r,y-r*.28,y,y+r*.28,y+r,y+r*.28,y,y-r*.28},8);}
    void strike(boolean reduced,int combo) {
        if(reduced)return;
        if(petMode){
            if(beaterMotion!=null)beaterMotion.stop();beater.setVisible(true);beater.setOpacity(1);
            beaterMotion=new Timeline(new KeyFrame(Duration.ZERO,new KeyValue(beater.rotateProperty(),-25),new KeyValue(beater.translateYProperty(),-13)),new KeyFrame(Duration.millis(70),new KeyValue(beater.rotateProperty(),20),new KeyValue(beater.translateYProperty(),26)),new KeyFrame(Duration.millis(220),new KeyValue(beater.rotateProperty(),-22),new KeyValue(beater.translateYProperty(),-10)),new KeyFrame(Duration.millis(380),new KeyValue(beater.opacityProperty(),0)));
            beaterMotion.setOnFinished(e->beater.setVisible(false));beaterMotion.play();
        }
        if(press!=null)press.stop();
        press=new Timeline(new KeyFrame(Duration.ZERO,new KeyValue(fish.scaleXProperty(),1),new KeyValue(fish.scaleYProperty(),1),new KeyValue(fish.rotateProperty(),0)),new KeyFrame(Duration.millis(65),new KeyValue(fish.scaleXProperty(),1.025),new KeyValue(fish.scaleYProperty(),.955),new KeyValue(fish.rotateProperty(),-1.2)),new KeyFrame(Duration.millis(240),new KeyValue(fish.scaleXProperty(),1,Interpolator.EASE_OUT),new KeyValue(fish.scaleYProperty(),1,Interpolator.EASE_OUT),new KeyValue(fish.rotateProperty(),0)));
        press.play();
        if(effects.getChildren().size()>28)return;
        double center=getWidth()/2;
        if(petMode)return;
        javafx.scene.control.Label merit=new javafx.scene.control.Label(combo>=10?"功德 +1  ✦":"功德 +1");
        merit.setStyle("-fx-font-family: 'Microsoft YaHei'; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: "+skin.accent()+";");
        merit.setLayoutX(center-36+random.nextDouble()*18);merit.setLayoutY(70);
        effects.getChildren().add(merit);
        Timeline floatUp=new Timeline(new KeyFrame(Duration.ZERO,new KeyValue(merit.opacityProperty(),0)),new KeyFrame(Duration.millis(90),new KeyValue(merit.opacityProperty(),1)),new KeyFrame(Duration.millis(900),new KeyValue(merit.translateYProperty(),-68),new KeyValue(merit.opacityProperty(),0)));
        floatUp.setOnFinished(e->effects.getChildren().remove(merit));floatUp.play();
        Circle ring=new Circle(center,131,80,Color.TRANSPARENT);ring.setStroke(Color.web(skin.accent(),.35));ring.setStrokeWidth(1.3);effects.getChildren().add(ring);
        Timeline ripple=new Timeline(new KeyFrame(Duration.millis(600),new KeyValue(ring.radiusProperty(),126),new KeyValue(ring.opacityProperty(),0)));ripple.setOnFinished(e->effects.getChildren().remove(ring));ripple.play();
    }
}
