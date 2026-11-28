package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiPlayerGearPackTest {
    private JsonObject pack() throws Exception {
        return new JsonParser().parse(Files.readString(Path.of("art/hd/player-equipment.json"))).getAsJsonObject();
    }
    private JsonObject mappings() throws Exception {
        return new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json"))).getAsJsonObject().getAsJsonObject("replacements");
    }
    @Test public void expandedGearCatalogueHasValidatedMaleAndFemaleMeshes() throws Exception {
        JsonObject pack=pack(); assertTrue(pack.getAsJsonArray("items").size() > 1800);
        JsonArray designs=new JsonParser().parse(Files.readString(Path.of("art/hd/gear-designs.json"))).getAsJsonArray();
        Set<Integer> expected=new HashSet<>(), actual=new HashSet<>();
        for (JsonElement e : designs) expected.add(e.getAsJsonObject().get("id").getAsInt());
        for (JsonElement e : pack.getAsJsonArray("items")) actual.add(e.getAsJsonObject().get("itemId").getAsInt());
        assertEquals(expected,actual);
        assertEquals(expected.size()*2,pack.getAsJsonArray("items").size());
        KawaiiPlayerGearPack.validate(pack,mappings());
    }

    @Test public void armourFamiliesIncludeDegradedAndRecoloredVariants() throws Exception {
        JsonArray designs=new JsonParser().parse(Files.readString(Path.of("art/hd/gear-designs.json"))).getAsJsonArray();
        Map<String,Integer> names=new HashMap<>(), families=new HashMap<>();
        for (JsonElement e : designs) {
            JsonObject d=e.getAsJsonObject(); names.merge(d.get("name").getAsString(),1,Integer::sum);
            if(d.has("family")) families.merge(d.get("family").getAsString(),1,Integer::sum);
        }
        for(String name : new String[]{"Dharok's platebody 75","Ahrim's robetop 25","Karil's leathertop 100",
            "Crystal body","Elite void top","Blood Moon chestplate","Blue Moon tassets","Eclipse Moon helm",
            "Justiciar chestguard","Inquisitor's hauberk","Neitiznot faceguard","Slayer helmet (i)","Mystic robe top (dark)"})
            assertTrue(name,names.containsKey(name));
        assertTrue(names.get("Crystal body")>=9);
        assertTrue(families.get("Graceful")>=100);
        assertTrue(families.size()>=35);
    }

    @Test public void weaponsIncludePopularMeleeRangedMagicAndTheirVariants() throws Exception {
        JsonArray designs=new JsonParser().parse(Files.readString(Path.of("art/hd/gear-designs.json"))).getAsJsonArray();
        Set<String> names=new HashSet<>(); int weapons=0;
        for(JsonElement e:designs) {
            JsonObject d=e.getAsJsonObject();
            if(d.has("family") && d.get("family").getAsString().startsWith("Weapons:")) {
                names.add(d.get("name").getAsString()); weapons++;
                assertTrue(d.getAsJsonArray("surfaces").size()>0);
            }
        }
        assertTrue("Expected broad weapon coverage",weapons>=450);
        for(String name:new String[]{"Abyssal whip","Abyssal dagger (p++)","Dragon scimitar (or)",
            "Armadyl godsword (or)","Osmumten's fang","Ghrazi rapier","Scythe of Vitur",
            "Dharok's greataxe 75","Twisted bow","Bow of Faerdhinen (c)","Toxic blowpipe",
            "Dragon hunter crossbow","Zaryte crossbow","Magic shortbow (i)","Tumeken's shadow",
            "Trident of the Swamp","Sanguinesti staff","Kodai wand","Dragon hunter wand"})
            assertTrue(name,names.contains(name));
        assertFalse(names.contains("Magic shortbow (u)"));
    }

    @Test public void newGearArtworkReplacesBaseColorsInsteadOfBeingMultipliedByOldDyes() throws Exception {
        JsonObject manifest=new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json"))).getAsJsonObject();
        JsonArray defs=new JsonArray();
        for(String material : new String[]{"KAWAII_GEAR_ROSE","KAWAII_GEAR_LAVENDER","KAWAII_GEAR_MINT",
            "KAWAII_GEAR_PLUM","KAWAII_GEAR_PARCHMENT","KAWAII_GEAR_EMBER","KAWAII_GEAR_ICE","KAWAII_GEAR_HONEY"}) {
            JsonObject d=new JsonObject(); d.addProperty("name",material); defs.add(d);
            assertFalse(manifest.getAsJsonArray("preserveBaseColors").contains(new JsonPrimitive(material)));
        }
        JsonObject selected=new JsonObject();
        for(JsonElement d : defs) {
            String name=d.getAsJsonObject().get("name").getAsString();
            selected.add(name,manifest.getAsJsonObject("replacements").get(name));
        }
        JsonArray merged=KawaiiHdPack.merge(defs,selected);
        KawaiiHdPack.applyBaseColorPolicy(merged,selected,new JsonArray());
        for(JsonElement d : merged) assertTrue(d.getAsJsonObject().get("overrideBaseColor").getAsBoolean());
    }
    @Test public void rejectsMissingBodyOrUnmappedMaterial() throws Exception {
        JsonObject pack=pack(); pack.getAsJsonArray("items").remove(0);
        assertThrows(IOException.class,()->KawaiiPlayerGearPack.validate(pack,mappings()));
        JsonObject map=mappings(); map.remove("KAWAII_GEAR_ROSE");
        assertThrows(IOException.class,()->KawaiiPlayerGearPack.validate(pack(),map));
    }

    @Test public void ancientCapeFabricAndSigilAndFireBookStateHaveSeparateWornSurfaces() throws Exception {
        JsonObject document=pack();
        for(int gender=0;gender<2;gender++) {
            for(int id:new int[]{12197,20714,20716,27358,34607,34625,34633,34635,34637,34639})
                assertNotNull("Missing cape/book body "+id+":"+gender,findBody(document,id,gender));
            JsonObject cape=findBody(document,34633,gender).getAsJsonArray("components").get(0).getAsJsonObject();
            Map<Integer,String> capeFaces=faceMaterials(cape);
            for(int face=0;face<cape.getAsJsonArray("colors").size();face++) {
                int color=cape.getAsJsonArray("colors").get(face).getAsInt();
                if(color==16 || color==18) assertEquals("Black cape fabric must actually change","KAWAII_GEAR_LAVENDER",capeFaces.get(face));
                else assertEquals("The Zaros emblem/trim must contrast with cloth","KAWAII_GEAR_PLUM",capeFaces.get(face));
            }
            JsonObject charged=findBody(document,20714,gender).getAsJsonArray("components").get(0).getAsJsonObject();
            JsonObject empty=findBody(document,20716,gender).getAsJsonArray("components").get(0).getAsJsonObject();
            Map<Integer,String> chargedFaces=faceMaterials(charged), emptyFaces=faceMaterials(empty);
            int stateFaces=0;
            assertEquals(charged.get("triangles"),empty.get("triangles"));
            for(int face=0;face<charged.getAsJsonArray("colors").size();face++) {
                int source=charged.getAsJsonArray("colors").get(face).getAsInt();
                assertNotNull(chargedFaces.get(face)); assertNotNull(emptyFaces.get(face));
                if(source==687) {
                    stateFaces++;
                    assertEquals("KAWAII_GEAR_EMBER",chargedFaces.get(face));
                    assertEquals("KAWAII_GEAR_PLUM",emptyFaces.get(face));
                } else assertEquals(chargedFaces.get(face),emptyFaces.get(face));
            }
            assertTrue("The loaded/empty detail must not disappear",stateFaces>0);
        }
    }

    private static JsonObject findBody(JsonObject pack,int item,int gender) {
        for(JsonElement e:pack.getAsJsonArray("items")) {
            JsonObject r=e.getAsJsonObject();
            if(r.get("itemId").getAsInt()==item && r.get("gender").getAsInt()==gender) return r;
        }
        return null;
    }

    @Test public void expansionIncludesAllAvernicTreadsBodiesAndContrastingPanels() throws Exception {
        JsonObject document=pack();
        for(int gender=0;gender<2;gender++) for(int id:new int[]{31088,31091,31092,31093,31094,31095,31096,31097,33172}) {
            JsonObject body=findBody(document,id,gender);assertNotNull(body);
            Set<String> materials=new HashSet<>();
            for(JsonElement c:body.getAsJsonArray("components")) materials.addAll(faceMaterials(c.getAsJsonObject()).values());
            assertTrue(materials.contains("KAWAII_GEAR_PLUM"));assertTrue(materials.contains("KAWAII_GEAR_MINT"));
            assertTrue(materials.contains("KAWAII_GEAR_PARCHMENT"));assertTrue(materials.size()>=5);
        }
        assertTrue(document.getAsJsonArray("items").size()>=3800);
    }
    private static Map<Integer,String> faceMaterials(JsonObject component) {
        Map<Integer,String> result=new HashMap<>();
        for(JsonElement e:component.getAsJsonArray("surfaces")) {
            JsonObject s=e.getAsJsonObject();
            for(JsonElement f:s.getAsJsonArray("faces")) result.put(f.getAsInt(),s.getAsJsonObject("override").get("material").getAsString());
        }
        return result;
    }
    @Test public void detailedArmourHasSubstantialContrastingRegionsOnBothBodies() throws Exception {
        JsonObject document=pack();
        for(int gender=0;gender<2;gender++) for(int id:new int[]{1127,21892,11832,11828,26384,27229,21021,
            22327,24420,23975,26243,29022,29013,29004,4720,4736,13072}) {
            JsonObject body=findBody(document,id,gender);assertNotNull(body);
            Map<String,Integer> areas=new HashMap<>();int total=0;
            for(JsonElement e:body.getAsJsonArray("components")) {
                JsonObject component=e.getAsJsonObject();Map<Integer,String> faces=faceMaterials(component);
                for(Map.Entry<Integer,String> face:faces.entrySet()) {
                    assertNotEquals("Never paint protected body faces",-1,component.getAsJsonArray("colors").get(face.getKey()).getAsInt());
                    assertEquals("Keep existing textured details",-1,component.getAsJsonArray("textures").get(face.getKey()).getAsInt());
                    areas.merge(face.getValue(),1,Integer::sum);total++;
                }
            }
            assertTrue("At least three materials on "+id+":"+gender,areas.size()>=3);
            assertTrue("Avoid a token accent on otherwise single-colour armour: "+id+":"+gender,
                Collections.max(areas.values()) < total*.85);
        }
    }
    @Test public void armourDetailsSeparateKnownPlateTrimAndLiningPalettes() throws Exception {
        JsonObject document=pack();
        Map<Integer,Map<Integer,String>> expected=Map.of(
            11832,Map.of(10266,"KAWAII_GEAR_MINT",8375,"KAWAII_GEAR_ARMOUR_PEARL",9523,"KAWAII_GEAR_ARMOUR_GOLD",22,"KAWAII_GEAR_ARMOUR_LINING"),
            26384,Map.of(18,"KAWAII_GEAR_ROSE",26,"KAWAII_GEAR_ROSE",57,"KAWAII_GEAR_ARMOUR_PEARL",72,"KAWAII_GEAR_ARMOUR_GOLD"),
            27229,Map.of(32906,"KAWAII_GEAR_MINT",38036,"KAWAII_GEAR_ARMOUR_LINING",7081,"KAWAII_GEAR_ARMOUR_GOLD",284,"KAWAII_GEAR_ROSE"),
            24420,Map.of(16,"KAWAII_GEAR_ARMOUR_LINING",268,"KAWAII_GEAR_ROSE",37,"KAWAII_GEAR_ARMOUR_PEARL",3346,"KAWAII_GEAR_ARMOUR_GOLD"));
        for(int gender=0;gender<2;gender++) for(Map.Entry<Integer,Map<Integer,String>> entry:expected.entrySet()) {
            Set<Integer> seen=new HashSet<>();
            for(JsonElement e:findBody(document,entry.getKey(),gender).getAsJsonArray("components")) {
                JsonObject component=e.getAsJsonObject();Map<Integer,String> faces=faceMaterials(component);
                for(int face=0;face<component.getAsJsonArray("colors").size();face++) {
                    int color=component.getAsJsonArray("colors").get(face).getAsInt();
                    if(entry.getValue().containsKey(color)) {
                        seen.add(color);assertEquals(entry.getValue().get(color),faces.get(face));
                    }
                }
            }
            assertEquals("Model regions must exist on each body",entry.getValue().keySet(),seen);
        }
    }
    @Test public void everydayArmourRetainsContrastAndDragonhideSetIdentity() throws Exception {
        JsonObject document=pack();
        for(int gender=0;gender<2;gender++) {
            for(int id:new int[]{1069,1087,1113,1135,1155,4091}) {
                Set<String> materials=new HashSet<>();
                for(JsonElement c:findBody(document,id,gender).getAsJsonArray("components"))
                    materials.addAll(faceMaterials(c.getAsJsonObject()).values());
                assertTrue("Contrasting ordinary armour: "+id,materials.size()>=(id==4091?3:2));
            }
            for(Map.Entry<Integer,String> entry:Map.of(1135,"MINT",2499,"ICE",2501,"ROSE",2503,"LAVENDER").entrySet()) {
                Set<String> materials=new HashSet<>();
                for(JsonElement c:findBody(document,entry.getKey(),gender).getAsJsonArray("components"))
                    materials.addAll(faceMaterials(c.getAsJsonObject()).values());
                assertTrue(materials.contains("KAWAII_GEAR_"+entry.getValue()));
                assertTrue(materials.contains("KAWAII_GEAR_ARMOUR_PEARL"));
            }
        }
    }
    @Test public void scythesAndPopularWeaponsHaveSeparateDetailedSurfacesOnBothBodies() throws Exception {
        JsonObject document=pack();
        for(int gender=0;gender<2;gender++)for(int id:new int[]{22325,22486,25736,25738,25739,25741,27275,27277,22324,26219,27246,20997,22978}) {
            Set<String> materials=new HashSet<>();
            for(JsonElement c:findBody(document,id,gender).getAsJsonArray("components"))materials.addAll(faceMaterials(c.getAsJsonObject()).values());
            assertTrue("Distinct weapon regions: "+id,materials.size()>=3);
            assertTrue("Engraved metal must be present: "+id,materials.contains("KAWAII_GEAR_ARMOUR_PEARL") || materials.contains("KAWAII_GEAR_ARMOUR_GOLD"));
            assertTrue("Dark structural detail: "+id,materials.contains("KAWAII_GEAR_ARMOUR_LINING") || materials.contains("KAWAII_GEAR_ICE"));
        }
    }
    @Test public void rejectsChangedFaceBoundsAndDuplicateBodies() throws Exception {
        JsonObject pack=pack();
        JsonObject component=pack.getAsJsonArray("items").get(0).getAsJsonObject().getAsJsonArray("components").get(0).getAsJsonObject();
        component.getAsJsonArray("surfaces").get(0).getAsJsonObject().getAsJsonArray("faces").add(999999);
        assertThrows(IOException.class,()->KawaiiPlayerGearPack.validate(pack,mappings()));
        JsonObject duplicate=pack(); duplicate.getAsJsonArray("items").add(duplicate.getAsJsonArray("items").get(0).deepCopy());
        assertThrows(IOException.class,()->KawaiiPlayerGearPack.validate(duplicate,mappings()));
    }
}
