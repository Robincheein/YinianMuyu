package studio.yinian.muyu;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;

/** Small drawings centred at (0,0), in screen units, independent of zoom. */
final class Doodles {
    private static Shape paint(Shape shape,String fill){
        shape.setFill(Color.web(fill));
        shape.setStroke(Color.web("#563629"));shape.setStrokeWidth(1.35);
        shape.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return shape;
    }
    private static Shape path(String d,String color){
        SVGPath p=new SVGPath();p.setContent(d);return paint(p,color);
    }
    static Group sprout(int step){
        Group g=new Group(path("M-10 5 L10 5 L7 16 H-7 Z","#d77146"),
            paint(new Rectangle(-12,2,24,5),"#ffb36d"));
        int top=-3-5*step;
        Line stem=new Line(0,2,0,top);stem.setStroke(Color.web("#426836"));stem.setStrokeWidth(3);
        g.getChildren().add(stem);
        for(int i=0;i<=Math.min(step,2);i++){
            Shape leaf=path("M0 0 Q-1 -10 -13 -9 Q-12 2 0 0 Z","#9dce5c");
            leaf.setScaleX(i%2==0?1:-1);leaf.setTranslateX(i%2==0?0:13);leaf.setTranslateY(1-i*5);
            g.getChildren().add(leaf);
        }
        if(step>=3){
            for(int i=0;i<6;i++){
                double a=i*Math.PI/3;
                g.getChildren().add(paint(new Circle(7*Math.cos(a),top+7*Math.sin(a),5.5),"#ff99aa"));
            }
            g.getChildren().add(paint(new Circle(0,top,5),"#ffda56"));
        }
        return g;
    }
    static Group draw(String kind){
        return switch(kind){
            case "koi" -> new Group(path("M-9 0 L-19 -8 Q-15 0 -19 8 Z","#ff9667"),
                paint(new Ellipse(1,0,13,8),"#fff8d8"),paint(new Ellipse(-3,-2,5,5),"#ff8155"),
                new Circle(8,-2,2,Color.web("#502d24")));
            case "paw" -> new Group(paint(new Ellipse(0,4,8,6),"#ffa6a1"),
                paint(new Circle(-9,-3,3.3),"#ffb6b3"),paint(new Circle(0,-8,4),"#ffb6b3"),paint(new Circle(9,-3,3.3),"#ffb6b3"));
            case "boat" -> new Group(path("M-20 0 H20 L12 10 H-10 Z","#db6141"),
                path("M-1 -2 V-22 L-16 -2 Z","#fff1ca"),path("M2 -2 V-17 L14 -2 Z","#ffc665"));
            case "moon" -> new Group(path("M8 -16 A17 17 0 1 0 17 8 Q-5 8 8 -16 Z","#ffda77"),
                new Circle(-7,3,1.8,Color.web("#694126")));
            case "wind" -> new Group(path("M-12 6 Q-14 -10 13 -7 Q9 11 -12 6 Z","#b6d764"),new Line(-13,7,6,-3));
            case "flower" -> sprout(3);
            case "wink" -> new Group(path("M-10 -6 Q-4 -3 6 1 Q-3 2 -10 7 L-10 4 L-3 1 L-10 -3 Z","#442316"));
            default -> new Group(path("M0 -18 L5 -6 L18 -5 L9 4 L11 16 L0 10 L-11 16 L-9 4 L-18 -5 L-5 -6 Z","#ffda54"),
                new Circle(-4,0,1.7,Color.web("#4e3022")),new Circle(4,0,1.7,Color.web("#4e3022")));
        };
    }
}
