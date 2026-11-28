package com.kawaii;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class KawaiiLauncher
{
    private KawaiiLauncher() { }

    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(KawaiiPlugin.class);
        RuneLite.main(withDeveloperMode(args));
    }

    static String[] withDeveloperMode(String[] args)
    {
        List<String> options = new ArrayList<>(Arrays.asList(args));
        if (!options.contains("--developer-mode"))
        {
            options.add("--developer-mode");
        }
        return options.toArray(new String[0]);
    }
}
