package com.kawaii.hd.scene;

import net.runelite.api.Model;
import org.junit.Test;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import com.kawaii.hd.model.ModelHasher;
import com.kawaii.hd.HdPlugin;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SourceColorOverrideTest {
    @Test public void cachedMaterialsSeparateSourcePalettesAndOrientation() throws Exception {
        Model model=mock(Model.class);when(model.getFaceCount()).thenReturn(1);
        when(model.getFaceColors1()).thenReturn(new int[]{47370});
        when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)47382});
        ModelOverride rule=new ModelOverride();rule.colorOverrides=new ModelOverride[]{source(47382)};
        ModelHasher hasher=new ModelHasher();
        java.lang.reflect.Field plugin=ModelHasher.class.getDeclaredField("plugin");
        plugin.setAccessible(true);plugin.set(hasher,mock(HdPlugin.class));
        hasher.setModel(model,rule,0);long original=hasher.uvHash;
        when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)4550});
        hasher.setModel(model,rule,0);assertNotEquals(original,hasher.uvHash);
        when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)47382});
        hasher.setModel(model,rule,512);assertNotEquals(original,hasher.uvHash);
    }
    private ModelOverride source(int color) {
        ModelOverride result=new ModelOverride();result.matchUnlitFaceColors=true;
        result.ahslCondition=ahsl->(ahsl&65535)==color;return result;
    }
    @Test public void clerkUniformMatchesSourceAcrossLightingAndKeepsSkin() {
        Model model=mock(Model.class);
        when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)47382,(short)4550,(short)47502});
        ModelOverride outfit=source(47382), trim=source(47502), rule=new ModelOverride();
        rule.colorOverrides=new ModelOverride[]{outfit,trim};
        for(int lightness:new int[]{2,10,30,70,120}) {
            int lit=0xFF0000|(47382&~127)|lightness;
            assertSame(outfit,rule.testFaceColorOverrides(model,0,lit));
            assertNull(rule.testFaceColorOverrides(model,1,lit));
            assertSame("Same lit value, different source palette must not reuse a cached result",trim,rule.testFaceColorOverrides(model,2,lit));
        }
        assertTrue(rule.hasSourceColorOverrides());
        assertTrue(outfit.copy().matchUnlitFaceColors);
    }
    @Test public void existingAlphaMasksKeepPriorityAndMissingSourceFailsClosed() {
        Model model=mock(Model.class);when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)47382});
        ModelOverride shadow=new ModelOverride();shadow.ahslCondition=a->(a>>>16)<255;
        ModelOverride outfit=source(47382),rule=new ModelOverride();rule.colorOverrides=new ModelOverride[]{shadow,outfit};
        assertSame(shadow,rule.testFaceColorOverrides(model,0,0x800004));
        assertSame(outfit,rule.testFaceColorOverrides(model,0,0xFF0020));
        when(model.getUnlitFaceColors()).thenReturn(null);
        assertNull(rule.testFaceColorOverrides(model,0,0xFF0000|47382));
    }
}
