package com.kawaii;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Small original enamel-style symbols; their shape still identifies each game tab. */
final class KawaiiTabArt
{
    private static final Color INK = new Color(0x372B40);
    private static final Color CREAM = new Color(0xFFF0D8);
    private static final Color PINK = new Color(0xEDA9C5);
    private static final Color MINT = new Color(0xB3D6BF);
    private static final Color LILAC = new Color(0xC2B1E4);

    private KawaiiTabArt() { }

    static BufferedImage draw(KawaiiUiArt.Kind kind, int width, int height)
    {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        KawaiiArt.antialias(g);
        double scale = Math.min(width, height) / 24.0;
        g.translate((width - 24 * scale) / 2, (height - 24 * scale) / 2);
        g.scale(scale, scale);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind)
        {
            case BAG:
            case DEPOSIT_BAG:
            case LOOT_BAG:
                g.setColor(INK);
                g.drawArc(7, 2, 10, 11, 0, 180);
                filled(g, new RoundRectangle2D.Double(4, 7, 16, 14, 5, 5), PINK);
                g.drawLine(5, 12, 19, 12);
                filled(g, polygon(12, 12, 8, 10, 8, 15, 12, 13, 16, 15, 16, 10), CREAM);
                break;
            case SHIRT:
            case DEPOSIT_SHIRT:
                filled(g, polygon(8, 3, 10, 5, 14, 5, 16, 3, 22, 8, 18, 12,
                    17, 10, 17, 21, 7, 21, 7, 10, 6, 12, 2, 8), MINT);
                g.setColor(CREAM);
                g.drawLine(9, 18, 15, 18);
                break;
            case BOOK:
            case MAGIC:
                filled(g, new RoundRectangle2D.Double(4, 3, 16, 19, 3, 3), kind == KawaiiUiArt.Kind.BOOK ? PINK : LILAC);
                g.setColor(CREAM);
                g.drawLine(7, 5, 7, 19);
                g.drawLine(9, 19, 18, 19);
                if (kind == KawaiiUiArt.Kind.BOOK)
                {
                    g.setColor(INK);
                    g.drawLine(10, 8, 16, 8);
                    g.drawLine(10, 11, 15, 11);
                    g.setColor(MINT);
                    g.fillRect(15, 2, 3, 7);
                }
                else star(g, 14, 11, 4, CREAM);
                break;
            case STATS:
                filled(g, new RoundRectangle2D.Double(3, 13, 5, 8, 2, 2), MINT);
                filled(g, new RoundRectangle2D.Double(10, 8, 5, 13, 2, 2), PINK);
                filled(g, new RoundRectangle2D.Double(17, 3, 5, 18, 2, 2), LILAC);
                break;
            case SWORDS:
                filled(g, polygon(4, 2, 17, 15, 14, 18, 2, 5), CREAM);
                filled(g, polygon(20, 2, 22, 5, 10, 18, 7, 15), MINT);
                g.setColor(PINK);
                g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(13, 17, 19, 12);
                g.drawLine(5, 12, 11, 17);
                g.setColor(CREAM);
                g.drawLine(16, 17, 20, 21);
                g.drawLine(8, 17, 4, 21);
                break;
            case PRAYER:
                star(g, 12, 12, 10, CREAM);
                star(g, 12, 12, 4, PINK);
                break;
            case FRIENDS:
            case IGNORE:
            case GROUP:
            case CLAN:
                if (kind == KawaiiUiArt.Kind.GROUP || kind == KawaiiUiArt.Kind.CLAN) person(g, 9, 1, LILAC);
                person(g, 2, 6, MINT);
                person(g, 12, 7, PINK);
                if (kind == KawaiiUiArt.Kind.IGNORE)
                {
                    g.setColor(CREAM);
                    g.setStroke(new BasicStroke(2.5f));
                    g.drawLine(17, 15, 22, 21);
                    g.drawLine(22, 15, 17, 21);
                }
                if (kind == KawaiiUiArt.Kind.CLAN) star(g, 12, 18, 4, CREAM);
                break;
            case GEAR:
                g.setColor(MINT);
                g.setStroke(new BasicStroke(5, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < 8; i++)
                {
                    double angle = i * Math.PI / 4;
                    g.drawLine((int) (12 + 6 * Math.cos(angle)), (int) (12 + 6 * Math.sin(angle)),
                        (int) (12 + 8 * Math.cos(angle)), (int) (12 + 8 * Math.sin(angle)));
                }
                g.setStroke(new BasicStroke(1.5f));
                filled(g, new java.awt.geom.Ellipse2D.Double(5, 5, 14, 14), MINT);
                filled(g, new java.awt.geom.Ellipse2D.Double(9, 9, 6, 6), CREAM);
                break;
            case SMILE:
                filled(g, new java.awt.geom.Ellipse2D.Double(2, 2, 20, 20), CREAM);
                g.fillOval(7, 8, 2, 3);
                g.fillOval(15, 8, 2, 3);
                g.drawArc(8, 11, 8, 6, 180, 180);
                g.setColor(PINK);
                g.fillOval(4, 12, 4, 3);
                g.fillOval(16, 12, 4, 3);
                break;
            case MUSIC:
                g.setColor(PINK);
                g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(9, 5, 9, 18);
                g.drawLine(20, 2, 20, 15);
                g.drawLine(9, 5, 20, 2);
                filled(g, new java.awt.geom.Ellipse2D.Double(2, 15, 8, 6), CREAM);
                filled(g, new java.awt.geom.Ellipse2D.Double(13, 12, 8, 6), CREAM);
                break;
            case DOOR:
                filled(g, new RoundRectangle2D.Double(4, 2, 13, 20, 2, 2), LILAC);
                g.setColor(INK);
                g.fillOval(7, 11, 2, 2);
                g.setColor(CREAM);
                g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(12, 12, 22, 12);
                g.drawLine(18, 8, 22, 12);
                g.drawLine(18, 16, 22, 12);
                break;
            case SEARCH:
                filled(g,new java.awt.geom.Ellipse2D.Double(3,2,14,14),MINT);
                g.setColor(CREAM); g.drawArc(5,4,9,9,60,110);
                g.setStroke(new BasicStroke(4,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.setColor(PINK); g.drawLine(15,15,21,21); break;
            case GRID:
                for(int y=3;y<22;y+=7) for(int x=3;x<22;x+=7)
                    filled(g,new RoundRectangle2D.Double(x,y,5,5,2,2),y==10?MINT:PINK);
                break;
            case PLUS:
                g.setColor(INK); g.setStroke(new BasicStroke(6,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(12,5,12,19); g.drawLine(5,12,19,12);
                g.setColor(MINT); g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(12,5,12,19); g.drawLine(5,12,19,12); break;
            case MENU:
                for(int y=5;y<22;y+=6) {
                    filled(g,new RoundRectangle2D.Double(4,y,16,3,2,2),CREAM);
                } break;
            case LOCK:
                g.setColor(CREAM); g.setStroke(new BasicStroke(3)); g.drawArc(7,2,10,13,0,180);
                filled(g,new RoundRectangle2D.Double(4,10,16,12,4,4),PINK);
                g.fillOval(11,13,3,3); g.drawLine(12,15,12,18); break;
            default: throw new IllegalArgumentException("Not a UI icon: " + kind);
        }
        if(kind==KawaiiUiArt.Kind.DEPOSIT_BAG || kind==KawaiiUiArt.Kind.DEPOSIT_SHIRT || kind==KawaiiUiArt.Kind.LOOT_BAG) {
            filled(g,polygon(17,10,21,10,21,15,24,15,19,21,14,15,17,15),CREAM);
        }
        g.dispose();
        return image;
    }

    private static void person(Graphics2D g, int x, int y, Color color)
    {
        filled(g, new RoundRectangle2D.Double(x, y + 7, 9, 8, 5, 5), color);
        filled(g, new java.awt.geom.Ellipse2D.Double(x + 1, y, 7, 8), CREAM);
    }

    private static void star(Graphics2D g, int x, int y, int radius, Color color)
    {
        filled(g, polygon(x, y - radius, x + 2, y - 2, x + radius, y,
            x + 2, y + 2, x, y + radius, x - 2, y + 2, x - radius, y, x - 2, y - 2), color);
    }

    private static void filled(Graphics2D g, Shape shape, Color color)
    {
        g.setColor(color);
        g.fill(shape);
        g.setColor(INK);
        g.draw(shape);
    }

    private static Shape polygon(int... coordinates)
    {
        Path2D p = new Path2D.Double();
        p.moveTo(coordinates[0], coordinates[1]);
        for (int i = 2; i < coordinates.length; i += 2) p.lineTo(coordinates[i], coordinates[i + 1]);
        p.closePath();
        return p;
    }
}
