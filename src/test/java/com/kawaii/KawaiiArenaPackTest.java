package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiArenaPackTest {
    private JsonElement read(String file) throws Exception { return new JsonParser().parse(Files.readString(Path.of(file))); }
    private JsonArray hd(String file) throws Exception { return read("hd-integration/src/main/resources/com/kawaii/hd/scene/"+file+".json").getAsJsonArray(); }
    private JsonObject plan() throws Exception { return read("art/hd/arenas.json").getAsJsonObject(); }
    private KawaiiArenaPack.Result merge(JsonObject plan) throws Exception {
        return KawaiiArenaPack.merge(plan,hd("model_overrides"),hd("tile_overrides"),hd("ground_materials"),hd("areas"),
            read("hd-integration/src/main/resources/com/kawaii/hd/scene/gamevals.json").getAsJsonObject(),
            read("art/hd/pack.json").getAsJsonObject().getAsJsonObject("replacements"));
    }
    @Test public void sceneryPatchesKeepEveryOtherHdFieldAndUntargetedRule() throws Exception {
        JsonObject plan=plan(); KawaiiArenaPack.Result result=merge(plan);
        JsonArray original=hd("model_overrides");
        Map<JsonElement,JsonObject> patches=new HashMap<>();
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject p=e.getAsJsonObject(); patches.put(p.get("expected"),p);
        }
        assertTrue(patches.size()>=70);
        for(int i=0;i<original.size();i++) {
            JsonObject expected=original.get(i).getAsJsonObject().deepCopy();
            JsonObject patch=patches.get(expected);
            if(patch!=null) {
                if(patch.has("objectSubset")) {
                    JsonArray remaining=new JsonArray();
                    for(JsonElement id:expected.getAsJsonArray("objectIds"))
                        if(!patch.getAsJsonArray("objectSubset").contains(id)) remaining.add(id);
                    expected.add("objectIds",remaining);
                } else {
                    expected.addProperty("baseMaterial",patch.get("material").getAsString());
                    if(patch.has("forceMaterialChanges")) expected.add("forceMaterialChanges",patch.get("forceMaterialChanges"));
                    if(patch.has("colorMaterials")) for(JsonElement c:patch.getAsJsonArray("colorMaterials")) {
                        JsonObject change=c.getAsJsonObject();
                        expected.getAsJsonArray("colorOverrides").get(change.get("index").getAsInt()).getAsJsonObject()
                            .addProperty("baseMaterial",change.get("material").getAsString());
                        if(patch.has("forceMaterialChanges")) expected.getAsJsonArray("colorOverrides").get(change.get("index").getAsInt()).getAsJsonObject().add("forceMaterialChanges",patch.get("forceMaterialChanges"));
                    }
                }
            }
            assertEquals("Scenery rule "+i,expected,result.models.get(i));
        }
        int splits=0;
        for(JsonElement p:plan.getAsJsonArray("modelPatches")) if(p.getAsJsonObject().has("objectSubset")) splits++;
        assertEquals(original.size()+plan.getAsJsonArray("newModels").size()+splits,result.models.size());
        assertEquals(plan.getAsJsonArray("zones"),result.coverage.getAsJsonArray("zones"));
    }
    @Test public void floorEditsKeepWaterPuzzleAndInvisibleRulesAndFallbackPriority() throws Exception {
        JsonObject plan=plan(); KawaiiArenaPack.Result result=merge(plan);
        Map<JsonElement,String> patches=new HashMap<>();
        for(JsonElement e:plan.getAsJsonArray("tilePatches")) {
            JsonObject p=e.getAsJsonObject(); patches.put(p.get("expected"),p.get("material").getAsString());
        }
        int originalIndex=0; JsonArray original=hd("tile_overrides");
        for(int i=0;i<result.tiles.size();i++) {
            JsonObject actual=result.tiles.get(i).getAsJsonObject();
            if(actual.has("name") && actual.get("name").getAsString().startsWith("KAWAII_")) {
                JsonObject selected=null;
                for(JsonElement s:plan.getAsJsonArray("scopedTiles")) {
                    JsonObject p=s.getAsJsonObject();
                    String name="KAWAII_"+p.get("area").getAsString()+"_"+p.getAsJsonObject("expected").get("name").getAsString();
                    if(name.equals(actual.get("name").getAsString()))selected=p;
                }
                assertNotNull(selected);
                JsonObject scoped=selected.getAsJsonObject("expected").deepCopy();
                scoped.add("name",actual.get("name"));scoped.add("area",selected.get("area"));scoped.add("groundMaterial",selected.get("material"));
                assertEquals(scoped,actual);
                int next=i+1;
                while(result.tiles.get(next).getAsJsonObject().get("name").getAsString().startsWith("KAWAII_"))next++;
                assertEquals(selected.get("expected"),result.tiles.get(next));
                assertFalse(actual.has("waterType")); continue;
            }
            JsonObject expected=original.get(originalIndex++).getAsJsonObject().deepCopy();
            if(patches.containsKey(expected)) expected.addProperty("groundMaterial",patches.get(expected));
            assertEquals(expected,actual);
        }
        assertEquals(original.size(),originalIndex);
        assertEquals(plan.getAsJsonArray("tilePatches").size(),patches.size());
    }

    @Test public void fireplacesChangeStructureAndPreserveFlamesAndSmoke() throws Exception {
        JsonObject plan=plan();KawaiiArenaPack.Result result=merge(plan);int patches=0;Set<String> ids=new HashSet<>();
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject p=e.getAsJsonObject();if(!p.get("zone").getAsString().equals("Town fireplaces"))continue;
            patches++;JsonObject expected=p.getAsJsonObject("expected"),actual=null;
            for(JsonElement r:result.models) if(expected.get("objectIds").equals(r.getAsJsonObject().get("objectIds"))) {actual=r.getAsJsonObject();break;}
            assertNotNull(actual);assertEquals(p.get("material"),actual.get("baseMaterial"));
            for(JsonElement id:expected.getAsJsonArray("objectIds"))ids.add(id.getAsString());
            if(expected.has("colorOverrides")) for(int i=0;i<expected.getAsJsonArray("colorOverrides").size();i++) {
                JsonObject old=expected.getAsJsonArray("colorOverrides").get(i).getAsJsonObject();
                if(old.get("colors").toString().contains("a <"))assertEquals(old,actual.getAsJsonArray("colorOverrides").get(i));
            }
        }
        assertEquals(17,patches);assertEquals(39,ids.size());
    }
    @Test public void exchangeCountersPillarsAndBannersChangeWithoutRepaintingFairyRing() throws Exception {
        KawaiiArenaPack.Result result=merge(plan());
        Map<String,JsonObject> rules=new HashMap<>();
        for(JsonElement e:result.models) {
            JsonObject rule=e.getAsJsonObject();
            if(rule.has("objectIds")) for(JsonElement id:rule.getAsJsonArray("objectIds")) rules.put(id.getAsString(),rule);
        }
        assertEquals("KAWAII_ARENA_WOOD",rules.get("EXCHANGE_BANK_WALL").get("baseMaterial").getAsString());
        assertEquals("KAWAII_ARENA_IVORY",rules.get("EXCHANGE_LOWER_CENTRE_PILLAR").get("baseMaterial").getAsString());
        JsonObject oldFloor=null;
        for(JsonElement e:hd("model_overrides")) if(e.getAsJsonObject().has("description")&&e.getAsJsonObject().get("description").getAsString().equals("GRAND_EXCHANGE_FLOOR")) oldFloor=e.getAsJsonObject();
        assertNotNull(oldFloor);
        JsonObject ring=oldFloor.deepCopy();JsonArray id=new JsonArray();id.add("SNAKEBOSS_FAIRY_MUSHROOM_RING");ring.add("objectIds",id);
        assertEquals(ring,rules.get("SNAKEBOSS_FAIRY_MUSHROOM_RING"));
        int townRules=0;
        for(JsonElement e:plan().getAsJsonArray("modelPatches")) {
            JsonObject patch=e.getAsJsonObject();if(!patch.get("zone").getAsString().equals("Towns and Grand Exchange"))continue;
            townRules++;JsonObject expected=patch.getAsJsonObject("expected");
            JsonArray ids=patch.has("objectSubset")?patch.getAsJsonArray("objectSubset"):expected.getAsJsonArray("objectIds");
            JsonObject actual=rules.get(ids.get(0).getAsString());
            assertTrue(actual.get("forceMaterialChanges").getAsBoolean());
            if(expected.has("colorOverrides")) for(int i=0;i<expected.getAsJsonArray("colorOverrides").size();i++) {
                JsonObject part=expected.getAsJsonArray("colorOverrides").get(i).getAsJsonObject();
                if(part.get("colors").toString().contains("a <")||part.toString().contains("LEAVES")) assertEquals(part,actual.getAsJsonArray("colorOverrides").get(i));
            }
        }
        assertTrue(townRules>=38);
    }
    @Test public void staleUpstreamRulesAndDuplicateTargetsFailClosed() throws Exception {
        JsonObject plan=plan();
        plan.getAsJsonArray("modelPatches").get(0).getAsJsonObject().getAsJsonObject("expected").addProperty("uvScale",999);
        assertThrows(IOException.class,()->merge(plan));
        JsonObject duplicate=plan(); duplicate.getAsJsonArray("modelPatches").add(duplicate.getAsJsonArray("modelPatches").get(0).deepCopy());
        assertThrows(IOException.class,()->merge(duplicate));
    }
    @Test public void newWallsRejectUnknownAreasMissingMaterialsAndExistingObjectClaims() throws Exception {
        JsonObject plan=plan();
        plan.getAsJsonArray("newModels").get(0).getAsJsonObject().getAsJsonObject("rule").getAsJsonArray("areas").set(0,new JsonPrimitive("ALL"));
        assertThrows(IOException.class,()->merge(plan));
        JsonObject missing=plan(); missing.getAsJsonArray("modelPatches").get(0).getAsJsonObject().addProperty("material","KAWAII_ARENA_MISSING");
        assertThrows(IOException.class,()->merge(missing));
        JsonObject conflict=plan();
        conflict.getAsJsonArray("newModels").get(0).getAsJsonObject().getAsJsonObject("rule").getAsJsonArray("objectIds").set(0,new JsonPrimitive("RAIDS_PILLAR1"));
        assertThrows(IOException.class,()->merge(conflict));
    }
    @Test public void arenaGroundsCannotReplaceWaterOrBecomeGlobal() throws Exception {
        JsonObject plan=plan();
        plan.getAsJsonArray("tilePatches").get(0).getAsJsonObject().getAsJsonObject("expected").addProperty("waterType","BLOOD");
        assertThrows(IOException.class,()->merge(plan));
        JsonObject global=plan(); global.getAsJsonArray("scopedTiles").get(0).getAsJsonObject().addProperty("area","ALL");
        assertThrows(IOException.class,()->merge(global));
    }

    @Test public void maggotSharedPropsAreSplitWithoutChangingOtherObjectsOrRenderingFixes() throws Exception {
        JsonObject plan=plan(); KawaiiArenaPack.Result result=merge(plan);
        int splits=0;
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject patch=e.getAsJsonObject(); if(!patch.has("objectSubset")||!patch.get("zone").getAsString().equals("Maggot King")) continue;
            splits++;
            JsonObject expected=patch.getAsJsonObject("expected").deepCopy();
            expected.add("objectIds",patch.getAsJsonArray("objectSubset").deepCopy());
            expected.addProperty("baseMaterial","KAWAII_ARENA_MAGGOT_EARTH");
            assertTrue(result.models.contains(expected));
            for(JsonElement id:patch.getAsJsonArray("objectSubset")) {
                int claims=0;
                for(JsonElement rule:result.models) {
                    JsonArray ids=rule.getAsJsonObject().getAsJsonArray("objectIds");
                    if(ids!=null && ids.contains(id)) claims++;
                }
                assertEquals("One surviving claim per separated prop",1,claims);
            }
        }
        assertEquals(2,splits);
        // This shadow rule and these attack/clickbox objects must not be repainted by scenery work.
        for(JsonElement e:hd("model_overrides")) {
            JsonObject r=e.getAsJsonObject();
            if(r.has("description") && r.get("description").getAsString().equals("Maggot King Debris Shadows")) assertTrue(result.models.contains(r));
        }
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject p=e.getAsJsonObject(); if(!p.get("zone").getAsString().equals("Maggot King")) continue;
            JsonArray ids=p.has("objectSubset")?p.getAsJsonArray("objectSubset"):p.getAsJsonObject("expected").getAsJsonArray("objectIds");
            for(String name:List.of("MAGGOT_KING_POISONOUS_BILE","MAGGOT_KING_STICKY_BILE","MAGGOT_KING_HEAD_CLICKBOX","MAGGOT_KING_BLOOD"))
                assertFalse(ids.contains(new JsonPrimitive(name)));
        }
    }

    @Test public void invalidSplitsAndNestedPaletteEditsAreRejected() throws Exception {
        for(int variant=0;variant<6;variant++) {
            JsonObject plan=plan(), split=null, nested=null;
            for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
                JsonObject p=e.getAsJsonObject(); if(p.has("objectSubset")) split=p;
                if(p.has("colorMaterials")) nested=p;
            }
            if(variant==0) split.add("objectSubset",new JsonArray());
            if(variant==1) split.getAsJsonArray("objectSubset").add("UNRELATED_OBJECT");
            if(variant==2) split.getAsJsonArray("objectSubset").add(split.getAsJsonArray("objectSubset").get(0));
            if(variant==3) nested.getAsJsonArray("colorMaterials").get(0).getAsJsonObject().addProperty("index",0.5);
            if(variant==4) nested.getAsJsonArray("colorMaterials").get(0).getAsJsonObject().addProperty("index",99);
            if(variant==5) nested.getAsJsonArray("colorMaterials").get(0).getAsJsonObject().addProperty("material","KAWAII_ARENA_MISSING");
            assertThrows(IOException.class,()->merge(plan));
        }
    }
}
