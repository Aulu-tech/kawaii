package com.kawaii.hd;

import com.google.gson.Gson;
import com.google.inject.Injector;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.runelite.client.callback.ClientThread;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class EmbeddedLifecycleTest {
    @Test public void disablingBeforeTexturesExistCancelsPendingStartup() throws Exception {
        HdPlugin engine = new HdPlugin();
        Injector injector = mock(Injector.class);
        when(injector.getInstance(Gson.class)).thenReturn(new Gson());
        ClientThread thread = mock(ClientThread.class);
        List<BooleanSupplier> pending = new ArrayList<>();
        doAnswer(call -> { pending.add(call.getArgument(0)); return null; })
            .when(thread).invoke(any(BooleanSupplier.class));
        set(engine, "injector", injector);
        set(engine, "clientThread", thread);
        engine.startUp();
        assertEquals(1, pending.size());
        engine.shutDown();
        // A cancelled startup completes without touching textures, the canvas or OpenGL.
        assertTrue(pending.get(0).getAsBoolean());
        engine.startUp();
        assertEquals(2, pending.size());
        assertTrue(pending.get(0).getAsBoolean());
        engine.shutDown();
        assertTrue(pending.get(1).getAsBoolean());
        assertFalse(engine.isActive());
    }
    private static void set(HdPlugin target, String name, Object value) throws Exception {
        Field f = HdPlugin.class.getDeclaredField(name); f.setAccessible(true); f.set(target, value);
    }
}
