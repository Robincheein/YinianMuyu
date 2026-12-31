import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Rebuild the Windows icon and the matching window/tray resources from the project root. */
public class MakeIcon {
    static final int[] SIZES={16,20,24,32,40,48,64,96,128,256};
    static Color c(int rgb){return new Color(rgb);}
    static void paint(Graphics2D g,Shape s,Paint fill,int edge,float stroke){
        g.setPaint(fill);g.fill(s);g.setColor(c(edge));g.setStroke(new BasicStroke(stroke,1,1));g.draw(s);
    }
    static BufferedImage draw(int size){
        int factor=4;
        BufferedImage hi=new BufferedImage(size*factor,size*factor,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=hi.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        double scale=size*factor/256.0;g.scale(scale,scale);
        boolean tiny=size<=32;
        int rim=0x532911;
        Path2D.Double fish=new Path2D.Double();
        fish.moveTo(10,157);fish.curveTo(8,65,113,46,166,111);
        fish.curveTo(182,141,179,84,214,97);
        fish.curveTo(230,102,239,125,233,144);
        fish.curveTo(275,190,199,243,118,239);
        fish.curveTo(53,236,10,209,10,157);fish.closePath();
        paint(g,fish,new GradientPaint(100,66,c(0xf0a956),140,235,c(0x91401e)),rim,tiny?10:6);
        if(!tiny){
            g.setClip(fish);
            g.setColor(new Color(0x493f1f0c,true));g.setStroke(new BasicStroke(2));
            for(int i=0;i<10;i++){
                int y=104+14*i;
                g.draw(new CubicCurve2D.Double(0,y,66,y-31,124,y+35,259,y-18));
            }
            g.setColor(new Color(0x63ffdc91,true));g.setStroke(new BasicStroke(5,1,1));
            g.draw(new CubicCurve2D.Double(26,136,41,91,92,67,132,97));g.setClip(null);
        }
        g.setStroke(new BasicStroke(tiny?23:15,1,1));g.setColor(c(0x3c1b0d));
        g.draw(new CubicCurve2D.Double(59,179,99,201,186,188,225,160));
        double r=tiny?11:9;
        paint(g,new Ellipse2D.Double(205-r,131-r,r*2,r*2),c(0x35190e),0xfac582,tiny?4:3);
        g.translate(7,4);
        g.rotate(-.30,106,49);
        paint(g,new RoundRectangle2D.Double(103,39,115,21,20,20),c(0xe9a04d),rim,tiny?9:5);
        paint(g,new RoundRectangle2D.Double(63,20,65,56,32,32),new GradientPaint(70,18,c(0xffedba),108,76,c(0xe39243)),rim,tiny?9:5);
        if(!tiny){g.setColor(c(0xb56631));g.setStroke(new BasicStroke(4));g.drawLine(105,23,105,73);}
        g.dispose();
        BufferedImage out=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        Graphics2D render=out.createGraphics();
        render.drawImage(hi.getScaledInstance(size,size,Image.SCALE_AREA_AVERAGING),0,0,null);render.dispose();
        return out;
    }
    public static void main(String[] args)throws Exception{
        Path res=Files.createDirectories(Path.of("src/main/resources/icons"));
        int offset=6+16*SIZES.length;
        ByteBuffer directory=ByteBuffer.allocate(offset).order(ByteOrder.LITTLE_ENDIAN);
        directory.putShort((short)0).putShort((short)1).putShort((short)SIZES.length);
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        for(int size:SIZES){
            ByteArrayOutputStream image=new ByteArrayOutputStream();
            ImageIO.write(draw(size),"png",image);
            Files.write(res.resolve("wood-"+size+".png"),image.toByteArray());
            directory.put((byte)size).put((byte)size).putShort((short)0).putShort((short)1).putShort((short)32);
            directory.putInt(image.size()).putInt(offset+body.size());image.writeTo(body);
        }
        try(OutputStream out=Files.newOutputStream(Path.of("assets/muyu.ico"))){
            out.write(directory.array());body.writeTo(out);
        }
    }
}
