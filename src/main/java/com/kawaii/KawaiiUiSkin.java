package com.kawaii;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.client.callback.ClientThread;

@Singleton
final class KawaiiUiSkin
{
    private final Client client;
    private final ClientThread clientThread;
    private final Map<Integer, SpritePixels> installed = new HashMap<>();
    private final Map<Integer, SpritePixels> previous = new HashMap<>();
    private volatile long generation;
    private volatile boolean enabled;

    @Inject
    KawaiiUiSkin(Client client, ClientThread clientThread)
    {
        this.client = client;
        this.clientThread = clientThread;
    }

    void startUp()
    {
        enabled = true;
        generation++;
        refresh();
    }

    void refresh()
    {
        long request = generation;
        clientThread.invokeLater(() -> {
            if (!enabled || generation != request) return true;
            if (client.getWidgetSpriteCache() == null || client.getGameState() == GameState.STARTING)
                return false;
            apply();
            return true;
        });
    }

    // Client thread only. Existing overrides are restored only while we still own the slot.
    void apply()
    {
        Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
        boolean changed = false;
        for (Map.Entry<Integer, KawaiiUiArt.Kind> entry : KawaiiUiSprites.ALL.entrySet())
        {
            int id = entry.getKey();
            if (installed.containsKey(id)) continue;
            SpritePixels[] originals = client.getSprites(client.getIndexSprites(), id, 0);
            if (originals == null || originals.length == 0 || originals[0] == null) continue;
            SpritePixels original = originals[0];
            if (original.getWidth() <= 0 || original.getHeight() <= 0) continue;
            SpritePixels replacement = createSprite(original, entry.getValue());
            previous.put(id, overrides.put(id, replacement));
            installed.put(id, replacement);
            changed = true;
        }
        if (changed) client.getWidgetSpriteCache().reset();
    }

    SpritePixels createSprite(SpritePixels original, KawaiiUiArt.Kind kind)
    {
        int width = original.getWidth();
        int height = original.getHeight();
        boolean curved = kind == KawaiiUiArt.Kind.CURVED_FRAME || kind == KawaiiUiArt.Kind.CURVED_FRAME_HOVER;
        BufferedImage art = curved
            ? KawaiiUiArt.curvedFrame(width, height, original.getPixels(), kind == KawaiiUiArt.Kind.CURVED_FRAME_HOVER)
            : KawaiiUiArt.draw(kind, width, height);
        int[] pixels = art.getRGB(0, 0, width, height, null, 0, width);
        int[] silhouette = original.getPixels();
        for (int i = 0; i < pixels.length; i++)
        {
            // RuneLite sprites use zero for transparency, not a Java ARGB alpha byte.
            // Frame cutouts retain their silhouette; panel backgrounds fill old holes.
            boolean transparent = kind.icon ? (pixels[i] >>> 24) < 128
                : !KawaiiUiArt.opaqueBackground(kind) && silhouette[i] == 0;
            pixels[i] = transparent ? 0 : pixels[i] & 0xFFFFFF;
        }
        SpritePixels sprite = client.createSpritePixels(pixels, width, height);
        sprite.setMaxWidth(original.getMaxWidth());
        sprite.setMaxHeight(original.getMaxHeight());
        sprite.setOffsetX(original.getOffsetX());
        sprite.setOffsetY(original.getOffsetY());
        return sprite;
    }

    void shutDown()
    {
        enabled = false;
        generation++;
        // Queue before any later startUp work; never remove a newly enabled generation.
        clientThread.invokeLater(this::restore);
    }

    void restore()
    {
        Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
        installed.forEach((id, sprite) -> {
            if (overrides.get(id) == sprite)
            {
                SpritePixels before = previous.get(id);
                if (before == null) overrides.remove(id);
                else overrides.put(id, before);
            }
        });
        installed.clear();
        previous.clear();
        if (client.getWidgetSpriteCache() != null) client.getWidgetSpriteCache().reset();
    }
}
