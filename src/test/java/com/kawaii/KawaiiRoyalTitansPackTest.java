package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;
import net.runelite.api.Model;
import org.junit.Test;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.materials.Material;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class KawaiiRoyalTitansPackTest {
    private static final String ZONE="Royal Titans and Ice Dungeon approach";
    private JsonElement read(String file) throws Exception {return new JsonParser().parse(Files.readString(Path.of(file)));}
    private JsonArray hd(String name) throws Exception {return read("hd-integration/src/main/resources/com/kawaii/hd/scene/"+name+".json").getAsJsonArray();}
    private KawaiiArenaPack.Result merge(JsonObject p) throws Exception {
        return KawaiiArenaPack.merge(p,hd("model_overrides"),hd("tile_overrides"),hd("ground_materials"),hd("areas"),read("hd-integration/src/main/resources/com/kawaii/hd/scene/gamevals.json").getAsJsonObject(),read("art/hd/pack.json").getAsJsonObject().getAsJsonObject("replacements"));
    }
    @Test public void bothBossStatesPetsAndElementalsHaveDistinctSurfacesAcrossLighting() throws Exception {
        JsonArray targets=new JsonArray();Set<Integer> ids=new HashSet<>();
        for(JsonElement e:read("art/hd/bestiary.json").getAsJsonArray()) {
            JsonObject row=e.getAsJsonObject();
            if(row.get("family").getAsString().startsWith("Royal Titans")){targets.add(e);ids.add(row.get("id").getAsInt());}
        }
        assertEquals(Set.of(10476,12592,12593,12595,12596,14147,14148,14149,14150,14151),ids);
        Map<Integer,JsonObject> evidence=new HashMap<>();
        for(JsonElement e:read("art/hd/bestiary-evidence.json").getAsJsonArray()) evidence.put(e.getAsJsonObject().get("id").getAsInt(),e.getAsJsonObject());
        JsonArray rules=KawaiiNpcPack.merge(new JsonArray(),targets);
        Map<String,Material> materials=new HashMap<>();
        Gson gson=new GsonBuilder().registerTypeAdapter(Material.class,(JsonDeserializer<Material>)(j,t,c)->materials.computeIfAbsent(j.getAsString(),name->{Material m=new Material();m.name=name;return m;})).create();
        for(int i=0;i<targets.size();i++) {
            JsonObject target=targets.get(i).getAsJsonObject(),source=evidence.get(target.get("id").getAsInt()),json=rules.get(i).getAsJsonObject().deepCopy();json.remove("npcIds");
            ModelOverride rule=gson.fromJson(json,ModelOverride.class);rule.normalize(mock(HdPlugin.class));
            Model model=mock(Model.class);int selected=0,total=0;Set<String> names=new HashSet<>();
            for(Map.Entry<String,JsonElement> c:source.getAsJsonObject("colors").entrySet()) total+=c.getValue().getAsInt();
            for(JsonElement s:target.getAsJsonArray("surfaces")) {
                JsonObject surface=s.getAsJsonObject();String name=surface.get("material").getAsString();names.add(name);
                for(JsonElement c:surface.getAsJsonArray("colors")) {
                    int raw=c.getAsInt();selected+=source.getAsJsonObject("colors").get(c.getAsString()).getAsInt();
                    assertFalse(source.getAsJsonArray("retainedColors").contains(c));when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)raw});
                    for(int lightness:new int[]{2,40,100}) {
                        ModelOverride match=rule.testFaceColorOverrides(model,0,0xFF0000|(raw&~127)|lightness);
                        assertNotNull(match);assertEquals(name,match.material.name);assertFalse("Retain translucent ice body alpha",match.modifiesAlpha);
                    }
                }
            }
            boolean fire=target.get("family").getAsString().endsWith("fire");
            assertTrue(names.contains(fire?"KAWAII_TITANS_FIRE":"KAWAII_TITANS_ICE"));
            assertFalse(names.contains(fire?"KAWAII_TITANS_ICE":"KAWAII_TITANS_FIRE"));
            assertTrue("Substantial body coverage: "+target.get("id"),selected>total*.7);
            for(JsonElement c:source.getAsJsonArray("retainedColors")) {
                when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)c.getAsInt()});
                assertNull(rule.testFaceColorOverrides(model,0,0xFF0000|c.getAsInt()));
            }
        }
    }

    @Test public void approachHasScopedFloorsAndPreservesWaterAndGlobalFallbacks() throws Exception {
        JsonObject p=read("art/hd/arenas.json").getAsJsonObject();KawaiiArenaPack.Result r=merge(p);int floors=0,scoped=0;
        for(JsonElement e:p.getAsJsonArray("tilePatches")) if(e.getAsJsonObject().get("zone").getAsString().equals(ZONE))floors++;
        for(JsonElement e:p.getAsJsonArray("scopedTiles")) {
            JsonObject s=e.getAsJsonObject();if(!s.get("zone").getAsString().equals(ZONE))continue;scoped++;
            assertEquals("ASGARNIA_ICE_DUNGEON",s.get("area").getAsString());assertTrue(r.tiles.contains(s.get("expected")));
        }
        assertEquals(5,floors);assertEquals(7,scoped);
        for(JsonElement e:hd("tile_overrides")) if(e.getAsJsonObject().has("waterType"))assertTrue(r.tiles.contains(e));
        Set<String> ids=new HashSet<>();
        for(JsonElement e:p.getAsJsonArray("modelPatches")) {
            JsonObject s=e.getAsJsonObject();if(!s.get("zone").getAsString().equals(ZONE))continue;
            for(JsonElement id:s.has("objectSubset")?s.getAsJsonArray("objectSubset"):s.getAsJsonObject("expected").getAsJsonArray("objectIds"))ids.add(id.getAsString());
        }
        assertTrue(ids.containsAll(Set.of("ROYAL_TITANS_ENTRANCE","ROYAL_TITANS_EXIT","ROYAL_TITANS_SCOREBOARD","THRONE_ICE01_ELDRIC01","CAVEWALL_SHORTCUT_ROYAL_TITANS_EAST","WYVERN_DUGUPSOIL_2","WYVERN_ICICLE_BIG","FAI_TRAPDOOR")));
        for(String id:ids)assertFalse(id.startsWith("VFX_")||id.contains("SPAWN01")||id.contains("DEATH01"));
    }

    @Test public void previouslyUntexturedApproachPropsKeepTheirShadowFixWithoutChangingOtherPortals() throws Exception {
        JsonObject p=read("art/hd/arenas.json").getAsJsonObject(),patch=null;
        for(JsonElement e:p.getAsJsonArray("modelPatches"))if(e.getAsJsonObject().has("addBaseMaterial"))patch=e.getAsJsonObject();
        assertNotNull(patch);JsonObject original=patch.getAsJsonObject("expected"),expected=original.deepCopy();
        JsonArray remaining=new JsonArray();
        for(JsonElement id:original.getAsJsonArray("objectIds"))if(!patch.getAsJsonArray("objectSubset").contains(id))remaining.add(id);
        expected.add("objectIds",remaining);KawaiiArenaPack.Result r=merge(p);assertTrue(r.models.contains(expected));
        JsonObject painted=original.deepCopy();painted.add("objectIds",patch.get("objectSubset"));painted.add("baseMaterial",patch.get("material"));painted.addProperty("uvType","BOX");painted.addProperty("forceMaterialChanges",true);
        assertTrue(r.models.contains(painted));assertEquals(original.get("shadowOpacityThreshold"),painted.get("shadowOpacityThreshold"));
        patch.remove("objectSubset");assertThrows(IOException.class,()->merge(p));
    }
}
