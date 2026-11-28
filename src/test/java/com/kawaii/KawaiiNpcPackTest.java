package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiNpcPackTest
{
    private JsonArray array(String json) { return new JsonParser().parse(json).getAsJsonArray(); }
    private JsonArray targets() { return array("[{\"id\":3029,\"gameval\":\"GOBLIN_UNARMED_MELEE_1\",\"skinColors\":[11941,12060],\"clothColors\":[6331]}]"); }

    @Test public void preservesUpstreamRulesAndScopesEveryNewSurface() throws Exception
    {
        JsonArray original = array("[{\"npcIds\":[99],\"hideVanillaShadows\":true}]");
        JsonArray merged = KawaiiNpcPack.merge(original, targets());
        assertEquals(1, original.size());
        assertEquals(original.get(0), merged.get(0));
        JsonObject rule = merged.get(1).getAsJsonObject();
        assertEquals(3, rule.size()); // description, NPC selectors, and face-color overrides only
        assertEquals("GOBLIN_UNARMED_MELEE_1", rule.getAsJsonArray("npcIds").get(0).getAsString());
        JsonArray colors = rule.getAsJsonArray("colorOverrides");
        assertEquals(2, colors.size());
        assertEquals(array("[11941,12060]"), colors.get(0).getAsJsonObject().get("colors"));
        assertEquals("BOX", colors.get(0).getAsJsonObject().get("uvType").getAsString());
        assertTrue(colors.get(0).getAsJsonObject().get("forceMaterialChanges").getAsBoolean());
        assertTrue(colors.get(0).getAsJsonObject().get("matchUnlitFaceColors").getAsBoolean());
    }

    @Test public void refusesNumericAndSymbolicUpstreamConflicts()
    {
        for (String id : new String[]{"3029", "\"GOBLIN_UNARMED_MELEE_1\""})
            assertThrows(IOException.class, () -> KawaiiNpcPack.merge(array("[{\"npcIds\":[" + id + "]}]"), targets()));
    }

    @Test public void refusesDuplicateTargetsAndOverlappingSkinAndCloth()
    {
        JsonArray targets = targets();
        targets.add(targets.get(0).deepCopy());
        assertThrows(IOException.class, () -> KawaiiNpcPack.merge(new JsonArray(), targets));
        JsonArray overlap = targets();
        overlap.get(0).getAsJsonObject().getAsJsonArray("clothColors").add(11941);
        assertThrows(IOException.class, () -> KawaiiNpcPack.merge(new JsonArray(), overlap));
    }

    @Test public void reviewedNpcSplitPreservesOtherSelectorsAreaFixesAndFirstMatchMasks() throws Exception {
        JsonArray original=array("[{\"description\":\"fix\",\"npcIds\":[99,3029],\"objectIds\":[700],\"areas\":[\"TEST\"],\"hideVanillaShadows\":true,\"colorOverrides\":[{\"colors\":\"a < 255\",\"hide\":true}]}]");
        JsonArray targets=targets();
        JsonObject pinned=original.get(0).getAsJsonObject().deepCopy();pinned.remove("npcIds");pinned.remove("objectIds");
        JsonArray pins=new JsonArray();pins.add(pinned);targets.get(0).getAsJsonObject().add("upstreamRules",pins);
        JsonArray merged=KawaiiNpcPack.merge(original,targets);
        JsonObject untouched=original.get(0).getAsJsonObject().deepCopy();untouched.add("npcIds",array("[99]"));
        assertEquals(untouched,merged.get(0));
        JsonObject split=merged.get(2).getAsJsonObject();assertFalse(split.has("objectIds"));
        assertEquals(array("[\"TEST\"]"),split.get("areas"));assertTrue(split.get("hideVanillaShadows").getAsBoolean());
        assertEquals(pinned.getAsJsonArray("colorOverrides").get(0),split.getAsJsonArray("colorOverrides").get(0));
        assertEquals(3,split.getAsJsonArray("colorOverrides").size());
        original.get(0).getAsJsonObject().addProperty("hideVanillaShadows",false);
        assertThrows(IOException.class,()->KawaiiNpcPack.merge(original,targets));
        assertThrows(IOException.class,()->KawaiiNpcPack.merge(new JsonArray(),targets));
    }

    @Test public void bestiaryMasksMatchCacheEvidenceAndKeepSkinTexturesAndHiddenFaces() throws Exception {
        JsonArray designs=array(Files.readString(Path.of("art/hd/bestiary.json")));
        JsonArray evidence=array(Files.readString(Path.of("art/hd/bestiary-evidence.json")));
        java.util.Map<Integer,JsonObject> byId=new java.util.HashMap<>();
        for(JsonElement e:evidence) byId.put(e.getAsJsonObject().get("id").getAsInt(),e.getAsJsonObject());
        java.util.Set<Integer> ids=new java.util.HashSet<>();java.util.Set<String> materials=new java.util.HashSet<>();
        for(JsonElement e:designs) {
            JsonObject d=e.getAsJsonObject(),source=byId.get(d.get("id").getAsInt());
            assertTrue(ids.add(d.get("id").getAsInt())); assertNotNull(source);
            assertEquals(source.get("models"),d.get("models"));assertEquals(source.get("gameval"),d.get("gameval"));
            java.util.Set<Integer> used=new java.util.HashSet<>();
            for(JsonElement s:d.getAsJsonArray("surfaces")) {
                materials.add(s.getAsJsonObject().get("material").getAsString());
                for(JsonElement c:s.getAsJsonObject().getAsJsonArray("colors")) {
                    assertTrue(source.getAsJsonObject("colors").has(c.getAsString()));assertTrue(used.add(c.getAsInt()));
                    assertFalse(source.getAsJsonArray("retainedColors").contains(c));
                }
            }
            if(d.get("family").getAsString().equals("Araxxor")) {
                for(int color:new int[]{19922,20288,26262,26392,26398,26535,26537,26545,26570,26892,26896,33116})
                    assertFalse("Araxxor poison/web effect colors must survive",used.contains(color));
            }
        }
        assertTrue(ids.size()>500);assertTrue(materials.size()>=10);
        for(int id:new int[]{1633,2148,2149,2150,2151,239,8061,2042,2043,2044,5862,494,8615,8619,8620,8621,13668,7221,8583}) assertTrue("NPC "+id,ids.contains(id));
        for(JsonElement e:designs) {
            JsonObject d=e.getAsJsonObject();int id=d.get("id").getAsInt();
            if(id!=1633&&id!=2148)continue;
            JsonPrimitive cloth=new JsonPrimitive(id==1633?45:47382);boolean found=false;
            for(JsonElement s:d.getAsJsonArray("surfaces")) found|=s.getAsJsonObject().getAsJsonArray("colors").contains(cloth);
            assertTrue("Main banker/clerk clothing must change, not just buttons: "+id,found);
        }
        JsonArray hd=array(Files.readString(Path.of("hd-integration/src/main/resources/com/kawaii/hd/scene/model_overrides.json")));
        assertTrue(KawaiiNpcPack.merge(hd,designs).size()>hd.size());
    }

    @Test public void customMaterialsNeverReplaceExistingDefinitions() throws Exception
    {
        JsonArray existing = array("[{\"name\":\"KAWAII_GOBLIN_SKIN\"}]");
        assertThrows(IOException.class, () -> KawaiiNpcPack.addMaterials(existing, existing));
        assertThrows(IOException.class, () -> KawaiiNpcPack.addMaterials(new JsonArray(), array("[{\"name\":\"WATER\"}]")));
        assertEquals(existing, KawaiiNpcPack.addMaterials(new JsonArray(), existing));
    }

    @Test public void checkedInGoblinRulesExcludeHobgoblinsAndKeepSoldierDyes() throws Exception
    {
        JsonArray targets = array(Files.readString(Path.of("art/hd/goblins.json")));
        assertEquals(38, targets.size());
        JsonArray merged = KawaiiNpcPack.merge(new JsonArray(), targets);
        for (JsonElement e : targets)
        {
            int id = e.getAsJsonObject().get("id").getAsInt();
            assertFalse(id == 3049 || id == 3050);
        }
        assertEquals(38, merged.size());
        JsonObject manifest = new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json"))).getAsJsonObject();
        assertTrue(manifest.getAsJsonArray("preserveBaseColors").contains(new JsonPrimitive("KAWAII_GOBLIN_CLOTH")));
    }

    @Test public void creatureSurfacesUseExactFaceColorsAndRejectOverlaps() throws Exception
    {
        JsonArray targets = array("[{\"id\":1173,\"gameval\":\"CHICKEN\",\"surfaces\":[{\"material\":\"KAWAII_CREATURE_FEATHERS\",\"uvScale\":0.4,\"colors\":[6466,6470,6474]}]}]");
        JsonObject rule = KawaiiNpcPack.merge(new JsonArray(), targets).get(0).getAsJsonObject();
        JsonObject feathers = rule.getAsJsonArray("colorOverrides").get(0).getAsJsonObject();
        assertEquals(array("[6466,6470,6474]"), feathers.get("colors"));
        assertEquals("KAWAII_CREATURE_FEATHERS", feathers.get("material").getAsString());
        assertFalse(rule.has("material")); // No whole-body override covering beak/comb/feet.
        JsonArray parts = targets.get(0).getAsJsonObject().getAsJsonArray("surfaces");
        parts.add(parts.get(0).deepCopy());
        assertThrows(IOException.class, () -> KawaiiNpcPack.merge(new JsonArray(), targets));
    }

    @Test public void rejectsInvalidCreatureUvScaleAndMissingMaterial() throws Exception
    {
        JsonArray targets = array("[{\"id\":1173,\"gameval\":\"CHICKEN\",\"surfaces\":[{\"material\":\"KAWAII_MISSING\",\"uvScale\":0,\"colors\":[6466]}]}]");
        assertThrows(IOException.class, () -> KawaiiNpcPack.merge(new JsonArray(), targets));
        targets.get(0).getAsJsonObject().getAsJsonArray("surfaces").get(0).getAsJsonObject().addProperty("uvScale", 0.5);
        assertThrows(IOException.class, () -> KawaiiHdPack.validateNpcMaterials(targets, new JsonObject()));
    }

    @Test public void completeNpcManifestHasNoDuplicateSelectorsAndPreservesAnimalColors() throws Exception
    {
        JsonArray targets = array(Files.readString(Path.of("art/hd/goblins.json")));
        JsonArray creatures = array(Files.readString(Path.of("art/hd/creatures.json")));
        targets.addAll(creatures);
        JsonArray townsfolk = array(Files.readString(Path.of("art/hd/townsfolk.json")));
        targets.addAll(townsfolk);
        JsonObject pack = new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json"))).getAsJsonObject();
        targets.addAll(array(Files.readString(Path.of("art/hd/maggot-king.json"))));
        targets.addAll(array(Files.readString(Path.of("art/hd/bestiary.json"))));
        KawaiiHdPack.validateNpcMaterials(targets, pack.getAsJsonObject("replacements"));
        assertEquals(61, creatures.size());
        assertEquals(22, townsfolk.size());
        JsonArray schemaOnly=targets.deepCopy();for(JsonElement e:schemaOnly)e.getAsJsonObject().remove("upstreamRules");
        assertEquals(targets.size(), KawaiiNpcPack.merge(new JsonArray(), schemaOnly).size());
        for (String name : new String[]{"KAWAII_CREATURE_FUR", "KAWAII_CREATURE_FEATHERS", "KAWAII_CREATURE_WOOL"})
            assertTrue(pack.getAsJsonArray("preserveBaseColors").contains(new JsonPrimitive(name)));
        for (JsonElement town : townsfolk) for (JsonElement surface : town.getAsJsonObject().getAsJsonArray("surfaces"))
            for (JsonElement color : surface.getAsJsonObject().getAsJsonArray("colors"))
                assertFalse("Clothing must not select common skin/eye colors", java.util.Set.of(0, 61, 4550).contains(color.getAsInt()));
    }
}
