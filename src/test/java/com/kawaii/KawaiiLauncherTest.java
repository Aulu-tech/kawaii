package com.kawaii;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;

public class KawaiiLauncherTest
{
    @Test
    public void directLaunchEnablesDeveloperModeForJagexAccountPanel()
    {
        assertArrayEquals(new String[]{"--developer-mode"}, KawaiiLauncher.withDeveloperMode(new String[0]));
    }

    @Test
    public void preservesOtherArgumentsWithoutDuplicatingDeveloperMode()
    {
        String[] args = {"--developer-mode", "--world=301"};
        assertArrayEquals(args, KawaiiLauncher.withDeveloperMode(args));
        assertArrayEquals(new String[]{"--world=301", "--developer-mode"},
            KawaiiLauncher.withDeveloperMode(new String[]{"--world=301"}));
    }
}
