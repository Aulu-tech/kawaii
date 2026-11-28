package com.kawaii;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NodeCache;
import net.runelite.api.SpritePixels;
import net.runelite.client.callback.ClientThread;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiUiSkinTest
{
    private final Map<Integer, SpritePixels> overrides = new HashMap<>();
    private final int target = KawaiiUiSprites.ALL.keySet().iterator().next();
    private final SpritePixels original = sprite(new int[]{0, 0x123456, 0x123456, 0, 0x123456, 0}, 3, 2);
    private int resets;
    private boolean available = true;
    private final NodeCache cache = (NodeCache) Proxy.newProxyInstance(NodeCache.class.getClassLoader(),
        new Class<?>[]{NodeCache.class}, (p, m, a) -> {
            if (m.getName().equals("reset")) { resets++; return null; }
            throw new AssertionError(m.getName());
        });
    private final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
        new Class<?>[]{Client.class}, (p, m, a) -> {
            switch (m.getName())
            {
                case "getSpriteOverrides": return overrides;
                case "getWidgetSpriteCache": return cache;
                case "getGameState": return GameState.LOGIN_SCREEN;
                case "getIndexSprites": return null;
                case "getSprites": return available && (Integer) a[1] == target ? new SpritePixels[]{original} : null;
                case "createSpritePixels": return sprite((int[]) a[0], (Integer) a[1], (Integer) a[2]);
                default: throw new AssertionError("Unexpected client mutation/access: " + m.getName());
            }
        });
    private final QueueThread thread = new QueueThread();
    private final KawaiiUiSkin skin = new KawaiiUiSkin(client, thread);

    @Test
    public void preservesSilhouetteOffsetsAndDoesNotMutateSource()
    {
        original.setMaxWidth(7);
        original.setMaxHeight(8);
        original.setOffsetX(2);
        original.setOffsetY(3);
        int[] before = original.getPixels().clone();
        SpritePixels replacement = skin.createSprite(original, KawaiiUiArt.Kind.FRAME);
        assertEquals(3, replacement.getWidth());
        assertEquals(2, replacement.getHeight());
        assertEquals(7, replacement.getMaxWidth());
        assertEquals(8, replacement.getMaxHeight());
        assertEquals(2, replacement.getOffsetX());
        assertEquals(3, replacement.getOffsetY());
        for (int i = 0; i < before.length; i++)
            assertEquals(before[i] == 0, replacement.getPixels()[i] == 0);
        assertArrayEquals(before, original.getPixels());
        assertNotEquals(before[1], replacement.getPixels()[1]);
    }

    @Test
    public void panelBackgroundsFillOldTransparentPixelsButKeepTheirDimensions()
    {
        for(KawaiiUiArt.Kind kind : new KawaiiUiArt.Kind[]{KawaiiUiArt.Kind.PANEL,KawaiiUiArt.Kind.PAPER,KawaiiUiArt.Kind.FABRIC}) {
            SpritePixels replacement=skin.createSprite(original,kind);
            assertTrue(Arrays.stream(replacement.getPixels()).allMatch(pixel->pixel!=0));
            assertEquals(original.getWidth(),replacement.getWidth());
            assertEquals(original.getHeight(),replacement.getHeight());
        }
    }

    @Test
    public void newIconsUseTheirOwnSilhouetteInsideTheOriginalDimensions()
    {
        SpritePixels empty = sprite(new int[24 * 24], 24, 24);
        SpritePixels bag = skin.createSprite(empty, KawaiiUiArt.Kind.BAG);
        assertEquals(0, bag.getPixels()[0]);
        assertTrue(Arrays.stream(bag.getPixels()).anyMatch(pixel -> pixel != 0));
        assertEquals(24, bag.getWidth());
        assertEquals(24, bag.getHeight());
    }

    @Test
    public void minimapFrameKeepsInteriorHolesAndDrawsFromGeometryOnly()
    {
        int size = 24;
        int[] mask = new int[size * size];
        Arrays.fill(mask, 0xABCDEF);
        for (int y = 7; y < 17; y++) for (int x = 7; x < 17; x++) mask[y * size + x] = 0;
        SpritePixels first = skin.createSprite(sprite(mask, size, size), KawaiiUiArt.Kind.CURVED_FRAME);
        int[] differentlyColored = mask.clone();
        for (int i = 0; i < mask.length; i++) if (mask[i] != 0) differentlyColored[i] = 0x112233;
        SpritePixels second = skin.createSprite(sprite(differentlyColored, size, size), KawaiiUiArt.Kind.CURVED_FRAME);
        assertArrayEquals(first.getPixels(), second.getPixels());
        for (int i = 0; i < mask.length; i++) assertEquals(mask[i] == 0, first.getPixels()[i] == 0);
        assertNotEquals(first.getPixels()[5 * size + 12], first.getPixels()[6 * size + 12]);
        SpritePixels hover = skin.createSprite(sprite(mask, size, size), KawaiiUiArt.Kind.CURVED_FRAME_HOVER);
        assertFalse(Arrays.equals(first.getPixels(), hover.getPixels()));
    }

    @Test
    public void restoresEarlierOverridesAndInvalidatesCache()
    {
        SpritePixels earlier = sprite(new int[]{1}, 1, 1);
        overrides.put(target, earlier);
        skin.apply();
        assertNotSame(earlier, overrides.get(target));
        skin.restore();
        assertSame(earlier, overrides.get(target));
        assertEquals(2, resets);
    }

    @Test
    public void disablingDoesNotDeleteAnotherPluginsNewerOverride()
    {
        skin.apply();
        SpritePixels later = sprite(new int[]{2}, 1, 1);
        overrides.put(target, later);
        skin.restore();
        assertSame(later, overrides.get(target));
    }

    @Test
    public void repeatedRefreshDoesNotReplaceTheSavedOriginal()
    {
        skin.apply();
        SpritePixels installed = overrides.get(target);
        skin.apply();
        assertSame(installed, overrides.get(target));
        skin.restore();
        assertFalse(overrides.containsKey(target));
    }

    @Test
    public void disabledBeforeQueuedStartupCannotLeaveSpritesInstalled()
    {
        skin.startUp();
        skin.shutDown();
        thread.drain();
        assertTrue(overrides.isEmpty());
    }

    @Test
    public void rapidToggleRestoresThenInstallsNewGeneration()
    {
        skin.startUp();
        thread.drain();
        skin.shutDown();
        skin.startUp();
        thread.drain();
        assertNotNull(overrides.get(target));
        skin.shutDown();
        thread.drain();
        assertTrue(overrides.isEmpty());
    }

    @Test
    public void missingSpriteIsRetriedWhenGameStateRefreshes()
    {
        available = false;
        skin.startUp();
        thread.drain();
        assertTrue(overrides.isEmpty());
        available = true;
        skin.refresh();
        thread.drain();
        assertNotNull(overrides.get(target));
    }

    private static SpritePixels sprite(int[] pixels, int width, int height)
    {
        Map<String, Integer> dimensions = new HashMap<>();
        dimensions.put("Width", width);
        dimensions.put("Height", height);
        dimensions.put("MaxWidth", width);
        dimensions.put("MaxHeight", height);
        dimensions.put("OffsetX", 0);
        dimensions.put("OffsetY", 0);
        return (SpritePixels) Proxy.newProxyInstance(SpritePixels.class.getClassLoader(),
            new Class<?>[]{SpritePixels.class}, (p, m, a) -> {
                if (m.getName().equals("getPixels")) return pixels;
                if (m.getName().startsWith("get")) return dimensions.get(m.getName().substring(3));
                if (m.getName().startsWith("set")) { dimensions.put(m.getName().substring(3), (Integer) a[0]); return null; }
                if (m.getName().equals("equals")) return p == a[0];
                if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                throw new AssertionError(m.getName() + Arrays.toString(a));
            });
    }

    private static final class QueueThread extends ClientThread
    {
        private final Queue<BooleanSupplier> calls = new ArrayDeque<>();
        @Override public void invokeLater(BooleanSupplier call) { calls.add(call); }
        @Override public void invokeLater(Runnable call) { calls.add(() -> { call.run(); return true; }); }
        void drain()
        {
            while (!calls.isEmpty()) assertTrue("Unexpected deferred retry", calls.remove().getAsBoolean());
        }
    }
}
