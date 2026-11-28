package com.kawaii;

import com.google.inject.Binder;
import javax.inject.Inject;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.PostClientTick;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.PlayerEquipmentOverrides;

@PluginDescriptor(
    name = "Kawaii",
    description = "Kawaii",
    tags = {"pastel", "cute", "kawaii", "pink", "cozy", "cosmetic", "hd"},
    conflicts = {"117 HD", "GPU"},
    enabledByDefault = false
)
public class KawaiiPlugin extends Plugin
{
    private final HdPlugin renderer = new HdPlugin();
    @Inject private PlayerEquipmentOverrides equipmentOverrides;
    @Inject private EventBus eventBus;
    @Inject private KawaiiUiSkin uiSkin;
    @Inject private KawaiiWidgetSkin widgetSkin;
    private volatile boolean active;

    @Override
    public void configure(Binder binder)
    {
        renderer.attach(this);
        binder.bind(HdPlugin.class).toInstance(renderer);
        binder.install(renderer);
    }

    @Override
    protected void startUp()
    {
        equipmentOverrides.setEnabled(true);
        eventBus.register(renderer);
        renderer.startUp();
        uiSkin.startUp();
        widgetSkin.startUp();
        active = true;
    }

    @Override
    protected void shutDown()
    {
        active = false;
        equipmentOverrides.setEnabled(false);
        uiSkin.shutDown();
        widgetSkin.shutDown();
        eventBus.unregister(renderer);
        renderer.shutDown();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (active) uiSkin.refresh();
    }

    @Subscribe(priority = -1)
    public void onPostClientTick(PostClientTick event)
    {
        if (active) widgetSkin.apply();
    }
}
