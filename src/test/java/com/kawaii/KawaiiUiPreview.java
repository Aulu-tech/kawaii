package com.kawaii;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static com.kawaii.KawaiiUiArt.Kind.*;

/** Contact sheet of actual UI drawing routines, not a simulated in-game result. */
public final class KawaiiUiPreview
{
    public static void main(String[] args) throws Exception
    {
        Path output = Path.of(args[0]);
        Files.createDirectories(output.toAbsolutePath().getParent());
        BufferedImage image = new BufferedImage(1000, 780, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        KawaiiArt.antialias(g);
        g.setColor(new Color(0x211B29));
        g.fillRect(0, 0, 1000, 780);
        g.drawImage(KawaiiArt.icon(52), 28, 24, null);
        g.setColor(new Color(0xF4E8DD));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
        g.drawString("Kawaii / interface artwork", 100, 48);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        g.setColor(new Color(0xBDA9BD));
        g.drawString("Original sprite artwork · cream paper, plum fabric, rose enamel", 100, 74);

        label(g, "Chat paper", 28, 118);
        g.drawImage(KawaiiUiArt.draw(PAPER, 519, 165), 28, 130, null);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        g.setColor(new Color(0x392B40));
        g.drawString("Player: Anyone up for a quest?", 42, 155);
        String[] chat = {"All", "Game", "Public", "Private", "Channel", "Clan", "Trade"};
        for (int i = 0; i < chat.length; i++)
        {
            g.drawImage(KawaiiUiArt.draw(i == 0 ? SELECTED : BUTTON, 73, 27), 28 + i * 74, 300, null);
            g.setColor(new Color(0xF4E8DD));
            g.drawString(chat[i], 36 + i * 74, 317);
        }
        label(g, "Sidebar surface", 580, 118);
        g.drawImage(KawaiiUiArt.draw(PANEL, 205, 275), 580, 130, null);
        label(g, "Control states", 28, 371);
        KawaiiUiArt.Kind[] kinds = {BUTTON, HOVER, SELECTED};
        String[] labels = {"Default", "Hover", "Selected"};
        for (int i = 0; i < kinds.length; i++)
        {
            g.drawImage(KawaiiUiArt.draw(kinds[i], 140, 42), 28 + i * 158, 385, null);
            g.setColor(new Color(0xF4E8DD));
            g.drawString(labels[i], 48 + i * 158, 411);
        }
        label(g, "Scroll / close", 815, 118);
        KawaiiUiArt.Kind[] controls = {UP, THUMB, DOWN, CLOSE, CLOSE_HOVER};
        for (int i = 0; i < controls.length; i++)
            g.drawImage(KawaiiUiArt.draw(controls[i], 24, 24), 818 + i % 3 * 40, 140 + i / 3 * 42, null);
        label(g, "Curved frame sample", 815, 265);
        int[] frameMask = new int[120 * 120];
        for (int y = 0; y < 120; y++) for (int x = 0; x < 120; x++)
        {
            double radius = Math.hypot(x - 59.5, y - 59.5);
            if (radius < 59 && radius > 46) frameMask[y * 120 + x] = 1;
        }
        g.drawImage(KawaiiUiArt.curvedFrame(120, 120, frameMask, false), 820, 280, null);
        int tabX = 28;
        for (KawaiiUiArt.Kind kind : KawaiiUiArt.Kind.values())
            if (kind.icon)
            {
                g.drawImage(KawaiiUiArt.draw(kind, 28, 28), tabX, 450, null);
                tabX += 42;
            }
        g.setColor(new Color(0xBDA9BD));
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        label(g, "Opaque bank fabric / deposit and search controls", 28, 510);
        g.drawImage(KawaiiUiArt.draw(FABRIC, 520, 180), 28, 525, null);
        KawaiiUiArt.Kind[] bank = {SEARCH, DEPOSIT_BAG, DEPOSIT_SHIRT, LOOT_BAG, GRID, PLUS, MENU, LOCK};
        for(int i=0;i<bank.length;i++) {
            g.drawImage(KawaiiUiArt.draw(BUTTON, 42, 38), 42+i*62, 650, null);
            g.drawImage(KawaiiUiArt.draw(bank[i], 28, 28), 49+i*62, 655, null);
        }
        label(g, "Equipment slot / selected state", 580, 510);
        g.drawImage(KawaiiUiArt.draw(BUTTON, 42, 38), 580, 525, null);
        g.drawImage(KawaiiUiArt.draw(SELECTED, 42, 38), 638, 525, null);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.setColor(new Color(0xBDA9BD));
        g.drawString("Artwork contact sheet — not a game screenshot. Font and sample text here are preview annotations.", 28, 735);
        g.drawString("Native dimensions and offsets retained. Backgrounds are opaque; frame cutouts retain their shape.", 28, 758);
        g.dispose();
        ImageIO.write(image, "png", output.toFile());
        System.out.println("UI artwork sheet: " + output.toAbsolutePath());
    }

    private static void label(Graphics2D g, String text, int x, int y)
    {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        g.setColor(new Color(0xF4E8DD));
        g.drawString(text, x, y);
    }
}
