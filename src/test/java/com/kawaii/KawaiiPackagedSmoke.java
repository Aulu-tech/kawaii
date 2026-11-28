package com.kawaii;

import com.kawaii.hd.HdPlugin;
import java.util.concurrent.*;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.plugins.PluginManager;

/** Login-screen smoke check using an isolated home directory and the assembled JAR. */
public final class KawaiiPackagedSmoke {
    public static void main(String[] args) throws Exception {
        ScheduledExecutorService deadline = Executors.newSingleThreadScheduledExecutor();
        deadline.schedule(() -> {
            System.err.println("PACKAGED SMOKE FAILED: client/renderer startup timed out");
            System.exit(1);
        }, 240, TimeUnit.SECONDS);
        try {
            KawaiiLauncher.main(new String[]{"--disable-telemetry", "--noupdate"});
            PluginManager manager = RuneLite.getInjector().getInstance(PluginManager.class);
            KawaiiPlugin plugin = (KawaiiPlugin) manager.getPlugins().stream()
                .filter(p -> p instanceof KawaiiPlugin).findFirst().orElseThrow();
            HdPlugin engine = plugin.getInjector().getInstance(HdPlugin.class);
            Client client = RuneLite.getInjector().getInstance(Client.class);
            ClientThread thread = RuneLite.getInjector().getInstance(ClientThread.class);
            if (!KawaiiPlugin.class.getProtectionDomain().getCodeSource().getLocation().toString().endsWith(".jar"))
                throw new AssertionError("Plugin was not loaded from its distributable JAR");
            // A previous interrupted check may have saved the plugin as enabled.
            SwingUtilities.invokeAndWait(() -> {
                try {
                    manager.setPluginEnabled(plugin, false);
                    manager.stopPlugin(plugin);
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            CompletableFuture<Void> reset = new CompletableFuture<>();
            thread.invokeLater(() -> { reset.complete(null); });
            reset.get(30, TimeUnit.SECONDS);
            for (int cycle = 0; cycle < 2; cycle++) {
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        manager.setPluginEnabled(plugin, true);
                        if (!manager.startPlugin(plugin)) throw new AssertionError("Plugin did not start");
                    } catch (Exception e) { throw new RuntimeException(e); }
                });
                CompletableFuture<Void> started = new CompletableFuture<>();
                thread.invokeLater(() -> {
                    if (!engine.isActive() || client.getDrawCallbacks() != engine.renderer) return false;
                    started.complete(null);
                    return true;
                });
                started.get(90, TimeUnit.SECONDS);
                Thread.sleep(2000);
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        manager.setPluginEnabled(plugin, false);
                        if (!manager.stopPlugin(plugin)) throw new AssertionError("Plugin did not stop");
                    } catch (Exception e) { throw new RuntimeException(e); }
                });
                CompletableFuture<Void> stopped = new CompletableFuture<>();
                thread.invokeLater(() -> {
                    if (engine.isActive() || client.isGpu() || client.getDrawCallbacks() != null)
                        stopped.completeExceptionally(new AssertionError("Renderer still owns the client"));
                    else stopped.complete(null);
                });
                stopped.get(30, TimeUnit.SECONDS);
                System.out.println("PACKAGED SMOKE: enable/disable cycle " + (cycle + 1) + " passed");
            }
            System.out.println("PACKAGED SMOKE PASSED (login screen; no account used)");
            System.exit(0);
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
