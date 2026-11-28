package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import net.runelite.api.Model;
import org.junit.Test;
import com.kawaii.hd.HdPlugin;
import com.kawaii.hd.scene.materials.Material;
import com.kawaii.hd.scene.model_overrides.ModelOverride;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class KawaiiAraxxorPackTest {
    private JsonElement read(String file) throws Exception {return new JsonParser().parse(Files.readString(Path.of(file)));}
    private JsonArray hd(String file) throws Exception {return read("hd-integration/src/main/resources/com/kawaii/hd/scene/"+file+".json").getAsJsonArray();}

    @Test public void liveAndDeadBossMasksReachRendererAcrossLightingWithoutChangingEffects() throws Exception {
        JsonArray targets=new JsonArray();
        for(JsonElement e:read("art/hd/bestiary.json").getAsJsonArray())
            if(e.getAsJsonObject().get("family").getAsString().equals("Araxxor")) targets.add(e);
        assertEquals(2,targets.size());
        JsonArray rules=KawaiiNpcPack.merge(new JsonArray(),targets);
        Map<String,Material> materials=new HashMap<>();
        Gson gson=new GsonBuilder().registerTypeAdapter(Material.class,(JsonDeserializer<Material>)(json,type,context)->materials.computeIfAbsent(json.getAsString(),name->{Material m=new Material();m.name=name;return m;})).create();
        for(int i=0;i<targets.size();i++) {
            JsonObject target=targets.get(i).getAsJsonObject(),json=rules.get(i).getAsJsonObject().deepCopy();
            assertEquals(target.get("gameval"),json.getAsJsonArray("npcIds").get(0));json.remove("npcIds");
            ModelOverride rule=gson.fromJson(json,ModelOverride.class);rule.normalize(mock(HdPlugin.class));
            Model model=mock(Model.class);
            Set<String> found=new HashSet<>();
            for(JsonElement s:target.getAsJsonArray("surfaces")) {
                JsonObject surface=s.getAsJsonObject();String material=surface.get("material").getAsString();
                for(JsonElement c:surface.getAsJsonArray("colors")) {
                    int raw=c.getAsInt();when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)raw});
                    for(int lightness:new int[]{2,35,80,120}) {
                        ModelOverride selected=rule.testFaceColorOverrides(model,0,0xFF0000|(raw&~127)|lightness);
                        assertNotNull("Araxxor source color "+raw,selected);assertEquals(material,selected.material.name);
                        assertTrue(selected.forceMaterialChanges);assertTrue(selected.matchUnlitFaceColors);found.add(material);
                    }
                }
            }
            assertTrue(found.containsAll(Set.of("KAWAII_ARAXXOR_SHELL","KAWAII_ARAXXOR_LEGS","KAWAII_ARAXXOR_PEARL")));
            for(int effect:new int[]{19922,20288,26262,26392,26398,26535,26537,26545,26570,26892,26896,33116}) {
                when(model.getUnlitFaceColors()).thenReturn(new short[]{(short)effect});
                assertNull("Venom/web effect color "+effect,rule.testFaceColorOverrides(model,0,0xFF0000|(effect&~127)|35));
            }
        }
    }

    @Test public void hangingWebsAreOpenAlphaAndGroundRemainsOpaque() throws Exception {
        JsonObject pack=read("art/hd/pack.json").getAsJsonObject(),replacements=pack.getAsJsonObject("replacements");
        String silk="KAWAII_ARENA_ARAXXOR_SILK",floor="KAWAII_ARENA_ARAXXOR_FLOOR";
        Path silkPath=Path.of("art/hd",replacements.get(silk).getAsString()),floorPath=Path.of("art/hd",replacements.get(floor).getAsString());
        KawaiiHdPack.validateImage(silkPath,true);KawaiiHdPack.validateImage(floorPath,false);
        assertTrue(pack.getAsJsonArray("alphaCutoutMaterials").contains(new JsonPrimitive(silk)));
        JsonArray definitions=KawaiiNpcPack.addMaterials(hd("materials"),pack.getAsJsonArray("customMaterials"));
        JsonArray merged=KawaiiHdPack.merge(definitions,replacements);
        KawaiiHdPack.applyCutoutPolicy(merged,Set.of(silk));
        for(JsonElement e:merged) {
            JsonObject m=e.getAsJsonObject();
            if(m.get("name").getAsString().equals(silk)) {
                assertTrue(m.get("hasTransparency").getAsBoolean());assertTrue(m.get("doubleSidedFaces").getAsBoolean());assertTrue(m.get("shadowAlphaMap").isJsonNull());
            }
            if(m.get("name").getAsString().equals("KAWAII_ARAXXOR_SHELL")) assertTrue(m.get("overrideBaseColor").getAsBoolean());
        }
        var image=ImageIO.read(silkPath.toFile());long clear=0,visible=0,total=(long)image.getWidth()*image.getHeight();
        for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++){int a=image.getRGB(x,y)>>>24;if(a==0)clear++;if(a>=128)visible++;}
        assertTrue("Real open gaps",clear>total/4);assertTrue("Visible fine strands",visible>total/100);assertTrue("Avoid opaque web sheets",visible<total/5);
        for(String key:List.of("GROUND_WEB_1","GROUND_WEB_2","GROUND_WEB_3")) assertEquals(replacements.get(floor),replacements.get(key));
    }

    @Test public void arenaTargetsCaveStructureAndLeavesVenomWaterAndVoidMasksAlone() throws Exception {
        JsonObject plan=read("art/hd/arenas.json").getAsJsonObject();
        KawaiiArenaPack.Result result=KawaiiArenaPack.merge(plan,hd("model_overrides"),hd("tile_overrides"),hd("ground_materials"),hd("areas"),read("hd-integration/src/main/resources/com/kawaii/hd/scene/gamevals.json").getAsJsonObject(),read("art/hd/pack.json").getAsJsonObject().getAsJsonObject("replacements"));
        int rules=0,tiles=0;Set<String> selected=new HashSet<>();
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject p=e.getAsJsonObject();if(!p.get("zone").getAsString().equals("Araxxor and araxyte caves"))continue;rules++;
            JsonObject old=p.getAsJsonObject("expected");
            for(JsonElement id:p.has("objectSubset")?p.getAsJsonArray("objectSubset"):old.getAsJsonArray("objectIds")) selected.add(id.getAsString());
            if(p.has("colorMaterials")) for(JsonElement c:p.getAsJsonArray("colorMaterials")) {
                JsonObject original=old.getAsJsonArray("colorOverrides").get(c.getAsJsonObject().get("index").getAsInt()).getAsJsonObject();
                assertFalse(Set.of("NONE","BLACK","PURE_BLACK").contains(original.get("baseMaterial").getAsString()));
            }
        }
        for(JsonElement e:plan.getAsJsonArray("tilePatches")) if(e.getAsJsonObject().get("zone").getAsString().equals("Araxxor and araxyte caves")) tiles++;
        assertEquals(16,rules);assertEquals(4,tiles);
        assertTrue(selected.containsAll(Set.of("ARAXXOR_CAVE_OUTER_TUNNEL_OP","ARAXXOR_STALAGMITE01_WEBBED01","ARAXXOR_BONES01","CAVEKIT_WEB01_FLOOR01")));
        assertFalse(selected.contains("ARAXXOR_ACIDPOOL"));assertFalse(selected.contains("ARAXXOR_RIPPLE_SMALL01"));assertFalse(selected.contains("SOTFA_WEB01_FLOOR01"));
        for(JsonElement e:hd("tile_overrides")) if(e.getAsJsonObject().has("waterType")) assertTrue(result.tiles.contains(e));
        for(JsonElement e:hd("model_overrides")) {
            JsonObject rule=e.getAsJsonObject();
            if(rule.has("baseMaterial")&&rule.get("baseMaterial").getAsString().equals("PURE_BLACK")) assertTrue(result.models.contains(rule));
        }
    }
}
