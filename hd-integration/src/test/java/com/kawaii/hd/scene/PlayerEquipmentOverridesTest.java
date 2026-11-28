package com.kawaii.hd.scene;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.runelite.api.*;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.materials.Material;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static com.kawaii.hd.scene.PlayerEquipmentOverrides.*;

public class PlayerEquipmentOverridesTest {
    @org.junit.Rule public TemporaryFolder temp = new TemporaryFolder();

    private Component piece() {
        Component c = new Component();
        c.colors = new int[]{100,200,-1}; c.textures = new int[]{-1,-1,-1};
        c.triangles = new int[]{0,1,2,2,1,3,3,1,4}; c.uvs = new float[18];
        c.uvs[0] = .25f; c.uvs[1] = .75f;
        Surface s = new Surface(); s.faces = new int[]{0,1}; s.override = new ModelOverride();
        c.surfaces = new Surface[]{s};
        c.resolved = new ModelOverride[]{new ModelOverride(),new ModelOverride(),null};
        return c;
    }

    private Rule rule(Component... parts) { Rule r = new Rule(); r.itemId = 11832; r.components = parts; return r; }
    private Model model(short[] colors, int[] triangles) {
        Model m = mock(Model.class);
        when(m.getFaceCount()).thenReturn(colors.length); when(m.getUnlitFaceColors()).thenReturn(colors);
        int[] a = new int[colors.length], b = a.clone(), c = a.clone();
        for (int f=0;f<colors.length;f++) { a[f]=triangles[3*f]; b[f]=triangles[3*f+1]; c[f]=triangles[3*f+2]; }
        when(m.getFaceIndices1()).thenReturn(a); when(m.getFaceIndices2()).thenReturn(b); when(m.getFaceIndices3()).thenReturn(c);
        return m;
    }
    private Model equipped() {
        return model(new short[]{100,100,200,12345,200},new int[]{50,51,52,10,11,12,12,11,13,13,11,14,60,61,62});
    }

    @Test public void matchesConnectivityDespiteVertexRenumberingAndDifferentSkinColor() {
        Component c=piece(); Model m=equipped();
        assertEquals(1,uniqueMatch(c,m));
        ModelOverride result=bind(List.of(rule(c)),m,ModelOverride.NONE);
        assertSame(c.resolved[0],result.faceOverrides[1]); assertSame(c.resolved[1],result.faceOverrides[2]);
        assertSame(result,result.faceOverrides[0]); assertSame(result,result.faceOverrides[3]); assertSame(result,result.faceOverrides[4]);
        assertNull(ModelOverride.NONE.faceOverrides);
    }

    @Test public void refusesChangedColorsTopologyTexturesAndAmbiguousRepeatedMeshes() {
        Component c=piece(); Model m=equipped();
        m.getFaceIndices2()[2]=99; assertEquals(-1,uniqueMatch(c,m));
        m=equipped(); m.getUnlitFaceColors()[2]=201; assertEquals(-1,uniqueMatch(c,m));
        m=equipped(); when(m.getFaceTextures()).thenReturn(new short[]{-1,-1,40,-1,-1}); assertEquals(-1,uniqueMatch(c,m));
        m=model(new short[]{100,200,999,100,200,123},new int[]{0,1,2,2,1,3,3,1,4,10,11,12,12,11,13,13,11,14});
        assertEquals(-1,uniqueMatch(c,m));
        assertSame(ModelOverride.NONE,bind(List.of(rule(c)),m,ModelOverride.NONE));
    }

    @Test public void overlappingEquipmentClaimsBothFallBackInsteadOfFirstRuleWinning() {
        assertSame(ModelOverride.NONE,bind(List.of(rule(piece()),rule(piece())),equipped(),ModelOverride.NONE));
    }

    @Test public void incompleteMultiModelItemIsNotPartiallyPainted() {
        Component absent=piece(); absent.colors[0]=777;
        assertSame(ModelOverride.NONE,bind(List.of(rule(piece(),absent)),equipped(),ModelOverride.NONE));
    }

    @Test public void preservesExistingFaceOverridesOutsideTheGear() {
        ModelOverride base=new ModelOverride(), custom=new ModelOverride();
        base.faceOverrides=new ModelOverride[]{custom,base,base,base,base};
        ModelOverride result=bind(List.of(rule(piece())),equipped(),base);
        assertSame(custom,result.faceOverrides[0]); assertSame(base,base.faceOverrides[1]);
    }

    @Test public void schemaRejectsPaintingProtectedBodyFacesOrExistingTextures() {
        Pack pack=new Pack(); pack.schema=1; Component c=piece(); pack.items=new Rule[]{rule(c)};
        c.surfaces[0].faces=new int[]{2};
        assertThrows(IOException.class,()->validate(pack));
        c.surfaces[0].faces=new int[]{0}; c.textures[0]=40;
        assertThrows(IOException.class,()->validate(pack));
        c.textures[0]=-1; c.uvs[0]=Float.NaN;
        assertThrows(IOException.class,()->validate(pack));
    }

    @Test public void selectedPlayerGearCachesAcrossAnimationAndRestoresOnDisable() throws Exception {
        Component c=piece(); Pack pack=new Pack(); pack.schema=1; pack.items=new Rule[]{rule(c)};
        PlayerEquipmentOverrides manager=loaded(pack);
        Player player=mock(Player.class); PlayerComposition composition=mock(PlayerComposition.class);
        when(player.getPlayerComposition()).thenReturn(composition);
        when(composition.getTransformedNpcId()).thenReturn(-1);
        int[] outfit={PlayerComposition.ITEM_OFFSET+11832}; when(composition.getEquipmentIds()).thenReturn(outfit);
        Model m=equipped();
        assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
        manager.setEnabled(true);
        ModelOverride first=manager.resolve(player,m,ModelOverride.NONE);
        assertNotSame(ModelOverride.NONE,first);
        float[] uv = new float[12]; assertTrue(first.fillFaceUvs(uv, 1));
        assertArrayEquals(new float[]{.25f,.75f,0,0,0,0,0,0,0,0,0,0},uv,0);
        assertSame("Material is shared across surface faces", first.faceOverrides[1],first.faceOverrides[2]);
        assertFalse(first.fillFaceUvs(uv, 0));
        assertFalse(first.fillFaceUvs(uv, 3));
        when(m.getVerticesX()).thenReturn(new float[]{100,200}); // animation leaves topology and UV attachment unchanged
        assertSame(first,manager.resolve(player,m,ModelOverride.NONE));
        outfit[0]=PlayerComposition.ITEM_OFFSET+999;
        assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
        outfit[0]=PlayerComposition.ITEM_OFFSET+11832;
        when(composition.getGender()).thenReturn(1); assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
        when(composition.getGender()).thenReturn(0);
        when(composition.getTransformedNpcId()).thenReturn(123); assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
        when(composition.getTransformedNpcId()).thenReturn(-1);
        manager.setEnabled(false); assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
        manager.setEnabled(true); manager.clear(); assertSame(ModelOverride.NONE,manager.resolve(player,m,ModelOverride.NONE));
    }

    @Test public void mutableClientArraysCannotReturnAnOldBindingAndNpcsAreNotPlayers() throws Exception {
        Pack pack=new Pack(); pack.schema=1; pack.items=new Rule[]{rule(piece())};
        PlayerEquipmentOverrides manager=loaded(pack); manager.setEnabled(true);
        Player p=mock(Player.class); PlayerComposition pc=mock(PlayerComposition.class);
        when(p.getPlayerComposition()).thenReturn(pc); when(pc.getTransformedNpcId()).thenReturn(-1);
        when(pc.getEquipmentIds()).thenReturn(new int[]{PlayerComposition.ITEM_OFFSET+11832});
        Model m=equipped(); assertNotSame(ModelOverride.NONE,manager.resolve(p,m,ModelOverride.NONE));
        m.getUnlitFaceColors()[2]=777; assertSame(ModelOverride.NONE,manager.resolve(p,m,ModelOverride.NONE));
        assertSame(ModelOverride.NONE,manager.resolve(mock(NPC.class),equipped(),ModelOverride.NONE));
    }

    @Test public void allCompiledCacheMeshesBindInsideACombinedPlayerModel() throws Exception {
        Gson gson=new GsonBuilder().registerTypeAdapter(Material.class,(JsonDeserializer<Material>)(j,t,c)->Material.NONE).create();
        Pack pack=gson.fromJson(Files.readString(Path.of("../art/hd/player-equipment.json")),Pack.class);
        assertTrue("Expanded armour catalogue", pack.items.length > 1800);
        PlayerEquipmentOverrides manager=loaded(pack); manager.setEnabled(true);
        for (Rule rule : pack.items) {
            List<Short> colors=new ArrayList<>(), textures=new ArrayList<>(); List<Integer> indices=new ArrayList<>();
            colors.add((short)100); for (int v : new int[]{0,1,2}) indices.add(v);
            textures.add((short)-1);
            int offset=10, painted=0;
            for (Component part : rule.components) {
                for (int color : part.colors) colors.add((short)(color==-1 ? 3210 : color));
                for (int texture : part.textures) textures.add((short)texture);
                int max=0;
                for (int index : part.triangles) { indices.add(index+offset); max=Math.max(max,index); }
                offset+=max+10;
                for (Surface surface : part.surfaces) painted+=surface.faces.length;
            }
            colors.add((short)200); for (int v : new int[]{offset,offset+1,offset+2}) indices.add(v);
            textures.add((short)-1);
            short[] colorArray=new short[colors.size()]; for (int i=0;i<colors.size();i++) colorArray[i]=colors.get(i);
            Model m=model(colorArray,indices.stream().mapToInt(Integer::intValue).toArray());
            short[] textureArray=new short[textures.size()]; for (int i=0;i<textures.size();i++) textureArray[i]=textures.get(i);
            when(m.getFaceTextures()).thenReturn(textureArray);
            Player p=mock(Player.class); PlayerComposition pc=mock(PlayerComposition.class);
            when(p.getPlayerComposition()).thenReturn(pc); when(pc.getTransformedNpcId()).thenReturn(-1);
            when(pc.getGender()).thenReturn(rule.gender); when(pc.getEquipmentIds()).thenReturn(new int[]{PlayerComposition.ITEM_OFFSET+rule.itemId});
            ModelOverride result=manager.resolve(p,m,ModelOverride.NONE);
            assertNotSame("item/body "+rule.itemId+":"+rule.gender,ModelOverride.NONE,result);
            long bound=Arrays.stream(result.faceOverrides).filter(o->o!=result).count();
            assertEquals("painted faces "+rule.itemId+":"+rule.gender,painted,bound);
            assertSame(result,result.faceOverrides[0]); assertSame(result,result.faceOverrides[colorArray.length-1]);
            for (int i=0;i<textureArray.length;i++) if (textureArray[i]!=-1) {
                assertSame("Existing textured face",result,result.faceOverrides[i]);
                assertNull(result.faceUvSources[i]);
            }
        }
    }

    private PlayerEquipmentOverrides loaded(Pack pack) throws Exception {
        Gson gson=new GsonBuilder().registerTypeAdapter(Material.class,(JsonSerializer<Material>)(m,t,c)->new JsonPrimitive("NONE"))
            .registerTypeAdapter(Material.class,(JsonDeserializer<Material>)(j,t,c)->Material.NONE).create();
        Path file=temp.newFile().toPath(); Files.writeString(file,gson.toJson(pack));
        HdPlugin plugin=mock(HdPlugin.class); when(plugin.getGson()).thenReturn(gson);
        PlayerEquipmentOverrides manager=new PlayerEquipmentOverrides();
        String old=System.getProperty(PATH_PROPERTY);
        try { System.setProperty(PATH_PROPERTY,file.toString()); manager.reload(plugin); }
        finally { if (old==null) System.clearProperty(PATH_PROPERTY); else System.setProperty(PATH_PROPERTY,old); }
        return manager;
    }
}
