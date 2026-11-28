package com.kawaii.hd.renderer.legacy;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Model;
import org.junit.Test;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.materials.Material;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import com.kawaii.hd.utils.buffer.GpuFloatBuffer;
import com.kawaii.hd.utils.buffer.GpuIntBuffer;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class LegacyEquipmentUvTest {
    @Test public void sourceMaskedNpcUploadsMaterialWithoutCaching() throws Exception {
        LegacyModelPusher pusher=new LegacyModelPusher();set(LegacyModelPusher.class,pusher,"plugin",mock(HdPlugin.class));
        LegacySceneContext ctx=mock(LegacySceneContext.class);
        set(LegacySceneContext.class,ctx,"modelFaceVertices",new int[12]);set(LegacySceneContext.class,ctx,"modelFaceUvs",new float[12]);
        set(LegacySceneContext.class,ctx,"modelFaceNormals",new float[12]);set(LegacySceneContext.class,ctx,"modelPusherResults",new int[2]);
        ctx.stagingBufferVertices=mock(GpuIntBuffer.class);ctx.stagingBufferNormals=mock(GpuFloatBuffer.class);ctx.stagingBufferUvs=mock(GpuFloatBuffer.class);
        List<float[]> uploaded=new ArrayList<>();doAnswer(call->{uploaded.add(((float[])call.getArgument(0)).clone());return null;}).when(ctx.stagingBufferUvs).put(any(float[].class));
        Model model=mock(Model.class);when(model.getFaceCount()).thenReturn(1);
        when(model.getFaceIndices1()).thenReturn(new int[]{0});when(model.getFaceIndices2()).thenReturn(new int[]{1});when(model.getFaceIndices3()).thenReturn(new int[]{2});
        when(model.getFaceColors1()).thenReturn(new int[]{47370});when(model.getFaceColors2()).thenReturn(new int[]{47372});when(model.getFaceColors3()).thenReturn(new int[]{47374});
        when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)47382});
        when(model.getVerticesX()).thenReturn(new float[]{0,64,0});when(model.getVerticesY()).thenReturn(new float[]{0,0,64});when(model.getVerticesZ()).thenReturn(new float[]{0,0,0});
        ModelOverride base=new ModelOverride(),outfit=new ModelOverride();outfit.material=new Material();outfit.material.uboIndex=1;
        outfit.matchUnlitFaceColors=true;outfit.ahslCondition=a->(a&65535)==47382;outfit.uvs=new float[]{0,0,1,0,0,1};
        base.colorOverrides=new ModelOverride[]{outfit};
        // Dynamic NPC requests caching, but no model cache exists (disabled or low-memory mode).
        pusher.pushModel(ctx,null,0,model,base,0,true);
        assertNotEquals(0,Float.floatToRawIntBits(uploaded.get(0)[3]));
    }
    @Test public void pusherKeepsRestPoseUvsOnGearAcrossAnimation() throws Exception {
        LegacyModelPusher pusher = new LegacyModelPusher();
        set(LegacyModelPusher.class, pusher, "plugin", mock(HdPlugin.class));
        LegacySceneContext ctx = mock(LegacySceneContext.class);
        set(LegacySceneContext.class, ctx, "modelFaceVertices", new int[12]);
        set(LegacySceneContext.class, ctx, "modelFaceUvs", new float[12]);
        set(LegacySceneContext.class, ctx, "modelFaceNormals", new float[12]);
        set(LegacySceneContext.class, ctx, "modelPusherResults", new int[2]);
        ctx.stagingBufferVertices = mock(GpuIntBuffer.class);
        ctx.stagingBufferNormals = mock(GpuFloatBuffer.class);
        ctx.stagingBufferUvs = mock(GpuFloatBuffer.class);
        List<float[]> uploaded = new ArrayList<>();
        doAnswer(call -> { uploaded.add(((float[]) call.getArgument(0)).clone()); return null; })
            .when(ctx.stagingBufferUvs).put(any(float[].class));
        Model model = mock(Model.class);
        when(model.getFaceCount()).thenReturn(1);
        when(model.getFaceIndices1()).thenReturn(new int[]{0});
        when(model.getFaceIndices2()).thenReturn(new int[]{1});
        when(model.getFaceIndices3()).thenReturn(new int[]{2});
        when(model.getFaceColors1()).thenReturn(new int[]{100});
        when(model.getFaceColors2()).thenReturn(new int[]{100});
        when(model.getFaceColors3()).thenReturn(new int[]{100});
        when(model.getVerticesX()).thenReturn(new float[]{0,64,0});
        when(model.getVerticesY()).thenReturn(new float[]{0,0,64});
        when(model.getVerticesZ()).thenReturn(new float[]{0,0,0});
        ModelOverride base = new ModelOverride(), gear = new ModelOverride();
        gear.material = new Material(); gear.material.uboIndex = 1;
        gear.uvs = new float[]{.25f,.75f,1.25f,.75f,.25f,1.75f};
        base.faceOverrides = new ModelOverride[]{gear};
        base.faceUvSources = new float[][]{gear.uvs};
        base.faceUvIndices = new int[]{0};
        float[] expected = new float[12]; gear.fillCustomUvs(expected, 0);
        gear.uvs = null; // The material is shared; sparse UVs belong to the combined model.
        pusher.pushModel(ctx, null, 0, model, base, 0, false);
        for (int i : new int[]{0,1,2,4,5,6,8,9,10}) assertEquals(expected[i], uploaded.get(0)[i], 0);
        assertNotEquals(0, Float.floatToRawIntBits(uploaded.get(0)[3]));
        when(model.getVerticesX()).thenReturn(new float[]{30,100,20});
        when(model.getVerticesY()).thenReturn(new float[]{-25,7,80});
        pusher.pushModel(ctx, null, 0, model, base, 512, false);
        assertArrayEquals(uploaded.get(0), uploaded.get(1), 0);
    }

    private static void set(Class<?> type, Object object, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(object, value);
    }
}
