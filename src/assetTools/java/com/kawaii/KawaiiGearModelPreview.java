package com.kawaii;

import com.google.gson.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import net.runelite.cache.definitions.ModelDefinition;

/** Offline source-mesh inspection with compiled UVs, not an HD renderer or game screenshot. */
final class KawaiiGearModelPreview {
    private static final Set<Integer> ITEMS=Set.of(1127,21892,11832,11828,26384,27229,21021,22327,
        24420,23975,26243,29022,29013,29004,4720,4736,13072,1069,1113,1135,4091,
        22325,22486,25736,25739,27275,22324,26219,20997,22978);
    private final Map<String,BufferedImage> textures=new HashMap<>();
    private final Path directory=Path.of("build/previews/armour");
    private final StringBuilder index=new StringBuilder("<!doctype html><meta charset='utf-8'><title>Kawaii armour details</title>"
        +"<style>body{background:#29242f;color:#eee;font:16px system-ui;margin:24px}img{max-width:100%;height:auto}figure{margin:30px 0}</style>"
        +"<h1>Armour detail inspection</h1><p>Cache geometry and compiled texture UVs. Source colours / new front / new rear. "
        +"Flat albedo preview without HD lighting; not an in-game screenshot. Grey faces are protected body surfaces.</p>");
    KawaiiGearModelPreview() throws Exception {
        Files.createDirectories(directory);
        JsonObject mappings=new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json")))
            .getAsJsonObject().getAsJsonObject("replacements");
        for(Map.Entry<String,JsonElement> e:mappings.entrySet())
            if(e.getKey().startsWith("KAWAII_GEAR_"))
                textures.put(e.getKey(),ImageIO.read(Path.of("art/hd",e.getValue().getAsString()).toFile()));
    }
    boolean includes(int id) {return ITEMS.contains(id);}
    void add(JsonObject rule,List<ModelDefinition> models) throws Exception {
        BufferedImage image=new BufferedImage(1080,390,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();g.setColor(new Color(0x29242f));g.fillRect(0,0,1080,390);
        g.setColor(Color.WHITE);g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,15));
        String title=rule.get("name").getAsString()+" — body "+rule.get("gender").getAsInt();
        g.drawString(title,15,22);g.drawString("Source colours",15,48);
        g.drawString("Detailed front",375,48);g.drawString("Detailed rear",735,48);g.dispose();
        draw(image,rule,models,0,false,.35);draw(image,rule,models,360,true,.35);
        draw(image,rule,models,720,true,Math.PI+.35);
        String file=rule.get("itemId").getAsInt()+"-"+rule.get("gender").getAsInt()+".png";
        ImageIO.write(image,"png",directory.resolve(file).toFile());
        index.append("<figure><figcaption>").append(title.replace("&","&amp;").replace("<","&lt;"))
            .append("</figcaption><img loading='lazy' src='").append(file).append("'></figure>");
    }
    void saveIndex() throws Exception {Files.writeString(directory.resolve("index.html"),index.toString());}
    private void draw(BufferedImage image,JsonObject rule,List<ModelDefinition> models,int offset,boolean detailed,double angle) {
        double cos=Math.cos(angle),sin=Math.sin(angle),minX=1e9,maxX=-1e9,minY=1e9,maxY=-1e9;
        for(ModelDefinition m:models) for(int v=0;v<m.vertexCount;v++) {
            double x=m.vertexX[v]*cos+m.vertexZ[v]*sin,z=m.vertexZ[v]*cos-m.vertexX[v]*sin;
            double y=m.vertexY[v]*.96-z*.28;
            minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);
        }
        double scale=Math.min(320/Math.max(1,maxX-minX),300/Math.max(1,maxY-minY));
        double originX=offset+180-(minX+maxX)*scale/2,originY=65-minY*scale;
        double[] depth=new double[360*390];Arrays.fill(depth,-Double.MAX_VALUE);
        for(int part=0;part<models.size();part++) {
            ModelDefinition m=models.get(part);JsonObject component=rule.getAsJsonArray("components").get(part).getAsJsonObject();
            Map<Integer,BufferedImage> selected=new HashMap<>();
            for(JsonElement s:component.getAsJsonArray("surfaces")) {
                JsonObject surface=s.getAsJsonObject();BufferedImage texture=textures.get(surface.getAsJsonObject("override").get("material").getAsString());
                for(JsonElement f:surface.getAsJsonArray("faces"))selected.put(f.getAsInt(),texture);
            }
            for(int f=0;f<m.faceCount;f++) {
                if(m.faceTransparencies!=null && (m.faceTransparencies[f]&255)>240)continue;
                int[] vertices={m.faceIndices1[f],m.faceIndices2[f],m.faceIndices3[f]};
                double[] x=new double[3],y=new double[3],z=new double[3],u=new double[3],v=new double[3];
                for(int i=0;i<3;i++) {
                    int vertex=vertices[i];z[i]=m.vertexZ[vertex]*cos-m.vertexX[vertex]*sin;
                    x[i]=originX+(m.vertexX[vertex]*cos+m.vertexZ[vertex]*sin)*scale;
                    y[i]=originY+(m.vertexY[vertex]*.96-z[i]*.28)*scale;
                    u[i]=component.getAsJsonArray("uvs").get(f*6+i*2).getAsDouble();
                    v[i]=component.getAsJsonArray("uvs").get(f*6+i*2+1).getAsDouble();
                }
                double area=edge(x[0],y[0],x[1],y[1],x[2],y[2]);if(Math.abs(area)<.001)continue;
                BufferedImage texture=detailed?selected.get(f):null;
                int source=component.getAsJsonArray("colors").get(f).getAsInt();
                int base=source<0?0x77727c:hsl(source);
                for(int py=Math.max(60,(int)Math.floor(Math.min(y[0],Math.min(y[1],y[2]))));py<=Math.min(380,(int)Math.ceil(Math.max(y[0],Math.max(y[1],y[2]))));py++)
                    for(int px=Math.max(offset,(int)Math.floor(Math.min(x[0],Math.min(x[1],x[2]))));px<=Math.min(offset+359,(int)Math.ceil(Math.max(x[0],Math.max(x[1],x[2]))));px++) {
                        double a=edge(x[1],y[1],x[2],y[2],px+.5,py+.5)/area;
                        double b=edge(x[2],y[2],x[0],y[0],px+.5,py+.5)/area,c=1-a-b;
                        if(a<0 || b<0 || c<0)continue;double d=a*z[0]+b*z[1]+c*z[2];int p=py*360+px-offset;
                        if(d<depth[p])continue;depth[p]=d;int rgb=base;
                        if(texture!=null) {
                            double tu=a*u[0]+b*u[1]+c*u[2],tv=a*v[0]+b*v[1]+c*v[2];
                            rgb=texture.getRGB((int)((tu-Math.floor(tu))*texture.getWidth()),(int)((tv-Math.floor(tv))*texture.getHeight()));
                        }
                        image.setRGB(px,py,rgb);
                    }
            }
        }
    }
    private static double edge(double ax,double ay,double bx,double by,double px,double py) {return (px-ax)*(by-ay)-(py-ay)*(bx-ax);}
    private static int hsl(int packed) {
        double h=(packed>>10)/64.0,s=((packed>>7&7)+.5)/8.0,l=(packed&127)/128.0;
        double c=(1-Math.abs(2*l-1))*s,x=c*(1-Math.abs(h*6%2-1)),m=l-c/2;
        double[] rgb=h<1./6?new double[]{c,x,0}:h<2./6?new double[]{x,c,0}:h<.5?new double[]{0,c,x}
            :h<4./6?new double[]{0,x,c}:h<5./6?new double[]{x,0,c}:new double[]{c,0,x};
        return new Color((float)(rgb[0]+m),(float)(rgb[1]+m),(float)(rgb[2]+m)).getRGB();
    }
}
