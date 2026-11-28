package com.kawaii;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

final class KawaiiArt
{
    static final Shape HEART = heart();
    static final Shape PETAL = petal();
    static final Shape STAR = star();

    private KawaiiArt() { }

    static void antialias(Graphics2D g)
    {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    static BufferedImage icon(int size)
    {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        antialias(g);
        g.scale(size / 48.0, size / 48.0);
        g.setColor(new Color(0xFBE3EE));
        g.fillRoundRect(1, 1, 46, 46, 15, 15);
        g.setColor(new Color(0xFFF9F2));
        g.fillOval(12, 5, 9, 24);
        g.fillOval(27, 5, 9, 24);
        g.fillOval(8, 18, 32, 26);
        g.setColor(new Color(0xEAB1CC));
        g.fillOval(15, 9, 3, 13);
        g.fillOval(30, 9, 3, 13);
        g.fillOval(11, 31, 8, 5);
        g.fillOval(29, 31, 8, 5);
        g.setColor(new Color(0x635063));
        g.fillOval(17, 28, 3, 4);
        g.fillOval(28, 28, 3, 4);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(20, 32, 4, 4, 180, 180);
        g.drawArc(24, 32, 4, 4, 180, 180);
        g.dispose();
        return image;
    }

    private static Shape heart()
    {
        Path2D p = new Path2D.Double();
        p.moveTo(0, 0.8);
        p.curveTo(-1.5, -0.1, -1, -1.2, -0.35, -0.8);
        p.quadTo(-0.1, -0.7, 0, -0.45);
        p.curveTo(0.65, -1.5, 1.7, -0.35, 0, 0.8);
        p.closePath();
        return p;
    }

    private static Shape petal()
    {
        Path2D p = new Path2D.Double();
        p.moveTo(0, 1);
        p.curveTo(-1.2, 0.1, -0.9, -1.1, -0.2, -0.85);
        p.lineTo(0, -0.55);
        p.lineTo(0.2, -0.85);
        p.curveTo(0.9, -1.1, 1.2, 0.1, 0, 1);
        p.closePath();
        return p;
    }

    private static Shape star()
    {
        Path2D p = new Path2D.Double();
        p.moveTo(0, -1);
        p.lineTo(0.25, -0.25);
        p.lineTo(1, 0);
        p.lineTo(0.25, 0.25);
        p.lineTo(0, 1);
        p.lineTo(-0.25, 0.25);
        p.lineTo(-1, 0);
        p.lineTo(-0.25, -0.25);
        p.closePath();
        return p;
    }
}
