package com.kawaii;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import javax.imageio.ImageIO;
import net.runelite.cache.definitions.ModelDefinition;

/** Asset-inspection render of cached geometry, not an in-game screenshot. */
final class KawaiiGoblinModelPreview
{
    private final BufferedImage image;
    private final Graphics2D g;
    private final Set<Integer> ids;
    private int row;

    KawaiiGoblinModelPreview()
    {
        this(Set.of(3029, 3030, 3047, 3048), "Goblin source colors / candidate skin mask");
    }

    KawaiiGoblinModelPreview(Set<Integer> ids, String title)
    {
        this.ids = ids;
        image = new BufferedImage(1200, ((ids.size() + 1) / 2) * 350 + 80, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setColor(new Color(0x29242F)); g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        g.setColor(Color.WHITE);
        g.drawString(title + ". Static inspection geometry, not final textures or in-game shading.", 20, 25);
    }

    void add(int npc, List<ModelDefinition> models, int dominant)
    {
        Set<Integer> colors = new HashSet<>();
        for (ModelDefinition model : models) for (short color : model.faceColors)
        {
            int c = color & 65535;
            if ((c >> 10) == (dominant >> 10) && Math.abs((c >> 7 & 7) - (dominant >> 7 & 7)) <= 1) colors.add(c);
        }
        add(npc, models, colors);
    }

    void add(int npc, List<ModelDefinition> models, Set<Integer> colors)
    {
        if (!ids.contains(npc)) return;
        int cell = row++;
        draw(models, colors, (cell % 2) * 600, (cell / 2) * 350 + 55, false);
        draw(models, colors, (cell % 2) * 600 + 290, (cell / 2) * 350 + 55, true);
        g.setColor(Color.WHITE);
        g.drawString("NPC " + npc + " source / selected surface", (cell % 2) * 600 + 20, (cell / 2) * 350 + 65);
    }

    private void draw(List<ModelDefinition> models, Set<Integer> colors, int ox, int oy, boolean mask)
    {
        List<Face> faces = new ArrayList<>();
        double minX = Double.POSITIVE_INFINITY, maxX = -minX, minY = minX, maxY = -minX;
        for (ModelDefinition model : models)
            for (int i = 0; i < model.faceCount; i++)
            {
                if (model.faceTransparencies != null && (model.faceTransparencies[i] & 255) > 240) continue;
                int color = model.faceColors[i] & 65535;
                int[] vertices = {model.faceIndices1[i], model.faceIndices2[i], model.faceIndices3[i]};
                Face face = new Face(); face.color = color;
                for (int j = 0; j < 3; j++)
                {
                    int v = vertices[j];
                    double x = model.vertexX[v] * .9 + model.vertexZ[v] * .435;
                    double z = model.vertexZ[v] * .9 - model.vertexX[v] * .435;
                    double y = model.vertexY[v] * .98 - z * .2;
                    face.x[j] = x; face.y[j] = y; face.depth += z;
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                }
                faces.add(face);
            }
        double scale = Math.min(260 / (maxX - minX), 300 / (maxY - minY));
        faces.sort(Comparator.comparingDouble(f -> f.depth));
        for (Face face : faces)
        {
            Polygon polygon = new Polygon();
            for (int j = 0; j < 3; j++)
                polygon.addPoint(ox + 15 + (int)((face.x[j] - minX) * scale), oy + 25 + (int)((face.y[j] - minY) * scale));
            boolean skin = colors.contains(face.color);
            g.setColor(mask ? skin ? new Color(0xA9D8AC) : new Color(0x554B5E) : hsl(face.color));
            g.fill(polygon);
        }
    }

    void save(Path output) throws Exception
    {
        g.dispose(); ImageIO.write(image, "png", output.toFile());
    }

    private static Color hsl(int packed)
    {
        double h = (packed >> 10) / 64.0, s = ((packed >> 7 & 7) + .5) / 8.0, l = (packed & 127) / 128.0;
        double c = (1 - Math.abs(2 * l - 1)) * s, x = c * (1 - Math.abs(h * 6 % 2 - 1)), m = l - c / 2;
        double[] rgb = h < 1.0/6 ? new double[]{c,x,0} : h < 2.0/6 ? new double[]{x,c,0}
            : h < .5 ? new double[]{0,c,x} : h < 4.0/6 ? new double[]{0,x,c}
            : h < 5.0/6 ? new double[]{x,0,c} : new double[]{c,0,x};
        return new Color((float)(rgb[0]+m), (float)(rgb[1]+m), (float)(rgb[2]+m));
    }

    private static final class Face
    {
        final double[] x = new double[3], y = new double[3]; double depth; int color;
    }
}
