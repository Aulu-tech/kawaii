package com.kawaii;

import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.PlayerEquipmentOverrides;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class KawaiiHdConnectionTest
{
    @PluginDescriptor(name = "117 HD")
    public static class OtherHd extends Plugin { }
    @PluginDescriptor(name = "GPU")
    public static class OtherGpu extends Plugin { }

    @Test
    public void runeLiteRecognizesStandaloneEntryAndConflictsInBothDirections() throws Exception
    {
        KawaiiPlugin kawaii = new KawaiiPlugin();
        Plugin hd = new OtherHd(), gpu = new OtherGpu();
        assertEquals(Plugin.class, KawaiiPlugin.class.getSuperclass());
        assertEquals(0, KawaiiPlugin.class.getAnnotationsByType(PluginDependency.class).length);
        assertNull(HdPlugin.class.getAnnotation(PluginDescriptor.class));
        PluginManager manager = mock(PluginManager.class, CALLS_REAL_METHODS);
        set(manager, PluginManager.class, "plugins", new CopyOnWriteArrayList<>(List.of(kawaii, hd, gpu)));
        assertTrue(manager.conflictsForPlugin(kawaii).containsAll(List.of(hd, gpu)));
        assertTrue(manager.conflictsForPlugin(hd).contains(kawaii));
        assertTrue(manager.conflictsForPlugin(gpu).contains(kawaii));
    }

    @Test
    public void disablingStopsOwnedRendererEquipmentAndInterface() throws Exception
    {
        KawaiiPlugin plugin = new KawaiiPlugin();
        HdPlugin renderer = mock(HdPlugin.class);
        PlayerEquipmentOverrides gear = new PlayerEquipmentOverrides();
        EventBus events = mock(EventBus.class);
        KawaiiUiSkin ui = new KawaiiUiSkin(mock(net.runelite.api.Client.class), mock(net.runelite.client.callback.ClientThread.class));
        KawaiiWidgetSkin widgets = new KawaiiWidgetSkin(mock(net.runelite.api.Client.class), mock(net.runelite.client.callback.ClientThread.class));
        set(plugin, KawaiiPlugin.class, "renderer", renderer);
        set(plugin, KawaiiPlugin.class, "equipmentOverrides", gear);
        set(plugin, KawaiiPlugin.class, "eventBus", events);
        set(plugin, KawaiiPlugin.class, "uiSkin", ui);
        set(plugin, KawaiiPlugin.class, "widgetSkin", widgets);
        Field enabled = PlayerEquipmentOverrides.class.getDeclaredField("enabled");
        enabled.setAccessible(true);
        for (int i = 0; i < 2; i++) {
            plugin.startUp();
            assertTrue(enabled.getBoolean(gear));
            plugin.shutDown();
            assertFalse(enabled.getBoolean(gear));
        }
        verify(renderer, times(2)).startUp();
        verify(renderer, times(2)).shutDown();
        verify(events, times(2)).register(renderer);
        verify(events, times(2)).unregister(renderer);
    }

    private static void set(Object target, Class<?> type, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
