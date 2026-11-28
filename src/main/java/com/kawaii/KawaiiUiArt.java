package com.kawaii;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Original, resolution-aware interface artwork. No source colors are sampled. */
final class KawaiiUiArt
{
    enum Kind
    {
        PAPER, PANEL, FABRIC, FRAME, CURVED_FRAME, CURVED_FRAME_HOVER, BUTTON, SELECTED, HOVER, UP, DOWN, THUMB, CLOSE, CLOSE_HOVER,
        BAG(true), SHIRT(true), BOOK(true), STATS(true), SWORDS(true), PRAYER(true), MAGIC(true),
        FRIENDS(true), IGNORE(true), GROUP(true), CLAN(true), GEAR(true), SMILE(true), MUSIC(true), DOOR(true),
        SEARCH(true), DEPOSIT_BAG(true), DEPOSIT_SHIRT(true), LOOT_BAG(true), GRID(true), PLUS(true), MENU(true), LOCK(true);

        final boolean icon;
        Kind() { this(false); }
        Kind(boolean icon) { this.icon = icon; }
    }

    private static final Color INK = new Color(0x392B40);
    private static final Color PLUM = new Color(0x51405B);
    private static final Color ROSE = new Color(0xBD819D);
    private static final Color PEARL = new Color(0xF7E6D8);

    private KawaiiUiArt() { }

    static boolean opaqueBackground(Kind kind) {
        return kind == Kind.PAPER || kind == Kind.PANEL || kind == Kind.FABRIC;
    }

    /** Paint pearl/rose bevels around the actual cutouts, including the inner rim.
     * Only occupancy is read; no original texture colors enter the new artwork. */
    static BufferedImage curvedFrame(int width, int height, int[] silhouette, boolean hover)
    {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++)
        {
            if (silhouette[y * width + x] == 0) continue;
            int distance = 5;
            boolean upperEdge = false;
            for (int r = 1; r <= 4; r++)
            {
                boolean top = empty(silhouette, width, height, x, y - r)
                    || empty(silhouette, width, height, x - r, y);
                boolean bottom = empty(silhouette, width, height, x, y + r)
                    || empty(silhouette, width, height, x + r, y);
                if (top || bottom) { distance = r; upperEdge = top; break; }
            }
            int color = hover ? 0x80617E : 0x614A68;
            if (distance == 1) color = 0x392B40;
            else if (distance == 2) color = upperEdge ? 0xF7E6D8 : 0xAC6B8D;
            else if (distance == 3) color = hover ? 0xE8B8CD : 0xC88FAA;
            else if ((x + y) % 18 == 0 && x % 3 == 0) color = 0xAD8CA8;
            image.setRGB(x, y, 0xFF000000 | color);
        }
        return image;
    }

    private static boolean empty(int[] mask, int width, int height, int x, int y)
    {
        return x < 0 || y < 0 || x >= width || y >= height || mask[y * width + x] == 0;
    }

    static BufferedImage draw(Kind kind, int width, int height)
    {
        if (kind.icon) return KawaiiTabArt.draw(kind, width, height);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        if (kind == Kind.FABRIC) {
            // This sprite is tiled by the client: no bevel around each repeated tile.
            g.setColor(new Color(0x403449)); g.fillRect(0,0,width,height);
            g.setColor(new Color(0x44384D));
            for(int y=3;y<height;y+=8) for(int x=(y%16==3?3:7);x<width;x+=8) g.fillRect(x,y,1,1);
            g.dispose(); return image;
        }
        boolean paper = kind == Kind.PAPER;
        boolean selected = kind == Kind.SELECTED;
        boolean hover = kind == Kind.HOVER || kind == Kind.CLOSE_HOVER;
        g.setColor(paper ? new Color(0xF4E8DD) : selected ? new Color(0x87516E) : hover ? new Color(0x715A79) : kind == Kind.PANEL ? new Color(0x403449) : PLUM);
        g.fillRect(0, 0, width, height);

        if (kind == Kind.PAPER || kind == Kind.PANEL)
        {
            // Quiet woven paper pattern; no decoration through text or item slots.
            g.setColor(paper ? new Color(0xEDE0D5) : new Color(0x44384D));
            for (int y = 7; y < height; y += 8)
            {
                for (int x = (y % 16 == 7 ? 5 : 9); x < width; x += 8)
                {
                    g.fillRect(x, y, 1, 1);
                }
            }
        }
        g.setColor(INK);
        g.drawRect(0, 0, width - 1, height - 1);
        if (width > 3 && height > 3)
        {
            g.setColor(selected || hover || paper ? ROSE : new Color(0x997A97));
            g.drawRect(1, 1, width - 3, height - 3);
            g.setColor(paper ? PEARL : new Color(0xB89BB0));
            g.drawLine(2, 2, width - 3, 2);
        }
        if (selected && width > 10 && height > 7)
        {
            g.setColor(PEARL);
            g.fillRect(4, height - 5, width - 8, 2);
        }
        if (kind == Kind.FRAME)
        {
            g.setColor(ROSE);
            if (width > height)
            {
                g.drawLine(0, height / 2, width, height / 2);
                g.setColor(PEARL);
                for (int x = 5; x < width; x += 12) g.fillRect(x, height / 2, 2, 1);
            }
            else
            {
                g.drawLine(width / 2, 0, width / 2, height);
                g.setColor(PEARL);
                for (int y = 5; y < height; y += 12) g.fillRect(width / 2, y, 1, 2);
            }
        }
        if (kind == Kind.UP || kind == Kind.DOWN)
        {
            int cx = width / 2;
            int cy = height / 2;
            int r = Math.max(2, Math.min(width, height) / 4);
            int direction = kind == Kind.UP ? -1 : 1;
            g.setColor(PEARL);
            g.fillPolygon(new int[]{cx, cx - r, cx + r},
                new int[]{cy + direction * r, cy - direction * r, cy - direction * r}, 3);
        }
        if (kind == Kind.CLOSE || kind == Kind.CLOSE_HOVER)
        {
            g.setStroke(new BasicStroke(2));
            g.setColor(PEARL);
            int inset = Math.max(4, Math.min(width, height) / 3);
            g.drawLine(inset, inset, width - inset - 1, height - inset - 1);
            g.drawLine(width - inset - 1, inset, inset, height - inset - 1);
        }
        if (kind == Kind.THUMB && width > 7 && height > 7)
        {
            g.setColor(ROSE);
            for (int y = height / 2 - 2; y <= height / 2 + 2; y += 2)
                g.drawLine(4, y, width - 5, y);
        }
        if (paper && width > 80 && height > 60)
        {
            g.setColor(ROSE);
            for (int x : new int[]{6, width - 9})
                for (int y : new int[]{6, height - 9})
                {
                    g.fillRect(x + 1, y, 1, 3);
                    g.fillRect(x, y + 1, 3, 1);
                }
        }
        g.dispose();
        return image;
    }
}
