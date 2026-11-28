package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.util.*;

/** Patches reviewed HD scenery rules in place, preserving their selectors and rendering fixes. */
final class KawaiiArenaPack {
    static final class Result {
        final JsonArray models, tiles, grounds;
        final JsonObject coverage=new JsonObject();
        Result(JsonArray models,JsonArray tiles,JsonArray grounds) {
            this.models=models; this.tiles=tiles; this.grounds=grounds;
        }
    }

    static Result merge(JsonObject plan,JsonArray models,JsonArray tiles,JsonArray grounds,
                        JsonArray areas,JsonObject gamevals,JsonObject materials) throws IOException {
        if(plan.get("schema").getAsInt()!=1) throw new IOException("Unsupported arena schema");
        Result out=new Result(models.deepCopy(),tiles.deepCopy(),grounds.deepCopy());
        Set<String> areaNames=new HashSet<>(), groundNames=new HashSet<>();
        for(JsonElement e:areas) areaNames.add(e.getAsJsonObject().get("name").getAsString());
        for(JsonElement e:grounds) groundNames.add(e.getAsJsonObject().get("name").getAsString());
        for(JsonElement e:plan.getAsJsonArray("groundMaterials")) {
            JsonObject g=e.getAsJsonObject(); String name=g.get("name").getAsString();
            if(!name.startsWith("KAWAII_ARENA_") || !groundNames.add(name)) throw new IOException("Duplicate arena ground: "+name);
            for(JsonElement m:g.getAsJsonArray("materials")) requireMaterial(materials,m.getAsString());
            out.grounds.add(g.deepCopy());
        }
        Set<Integer> edited=new HashSet<>();
        Set<String> touchedObjects=new HashSet<>();
        int splitRules=0;
        for(JsonElement e:plan.getAsJsonArray("modelPatches")) {
            JsonObject p=e.getAsJsonObject(), expected=p.getAsJsonObject("expected");
            int index=uniqueIndex(models,expected);
            if(!edited.add(index) || !expected.has("objectIds") || expected.has("npcIds")
                || expected.has("graphicsObjectIds") || expected.has("projectileIds"))
                throw new IOException("Arena patch must target one scenery rule");
            if(!expected.has("baseMaterial")) {
                // A pinned render-fix rule may lack any artwork. Add a surface only to
                // an explicit split, keeping the original fix for all other objects.
                if(!p.has("addBaseMaterial")||!p.get("addBaseMaterial").equals(new JsonPrimitive(true))||!p.has("objectSubset")
                    ||expected.has("hide")||expected.has("textureMaterial")||expected.has("colorOverrides"))
                    throw new IOException("Adding a scenery material requires an explicit render-fix split");
            } else if(p.has("addBaseMaterial")) throw new IOException("Scenery already has a base material");
            String material=p.get("material").getAsString(); requireMaterial(materials,material);
            JsonObject rule=out.models.get(index).getAsJsonObject();
            if(p.has("objectSubset")) {
                // Split shared scenery rules so boss artwork cannot repaint unrelated props.
                Set<String> subset=new HashSet<>(), available=new HashSet<>();
                for(JsonElement id:expected.getAsJsonArray("objectIds")) available.add(id.getAsString());
                for(JsonElement id:p.getAsJsonArray("objectSubset"))
                    if(!available.contains(id.getAsString()) || !subset.add(id.getAsString()))
                        throw new IOException("Unknown or duplicate split object: "+id);
                if(subset.isEmpty() || subset.size()>=available.size()) throw new IOException("Scenery split needs a proper nonempty subset");
                JsonArray remaining=new JsonArray(), selected=new JsonArray();
                for(JsonElement id:expected.getAsJsonArray("objectIds")) {
                    if(subset.contains(id.getAsString())) selected.add(id); else remaining.add(id);
                }
                JsonObject split=rule.deepCopy(); rule.add("objectIds",remaining); split.add("objectIds",selected);
                out.models.add(split); rule=split; splitRules++;
            }
            rule.addProperty("baseMaterial",material);
            if(p.has("addBaseMaterial")) rule.addProperty("uvType","BOX");
            if(p.has("forceMaterialChanges")) {
                if(!p.get("forceMaterialChanges").isJsonPrimitive() || !p.get("forceMaterialChanges").getAsJsonPrimitive().isBoolean()) throw new IOException("Invalid scenery force flag");
                rule.add("forceMaterialChanges",p.get("forceMaterialChanges"));
            }
            if(p.has("colorMaterials")) {
                JsonArray colors=rule.getAsJsonArray("colorOverrides"); Set<Integer> changed=new HashSet<>();
                for(JsonElement c:p.getAsJsonArray("colorMaterials")) {
                    JsonObject change=c.getAsJsonObject(); JsonElement selector=change.get("index");
                    if(selector==null || !selector.isJsonPrimitive() || !selector.getAsJsonPrimitive().isNumber()
                        || selector.getAsDouble()!=selector.getAsInt()) throw new IOException("Invalid nested surface index");
                    int slot=selector.getAsInt();
                    if(colors==null || slot<0 || slot>=colors.size() || !changed.add(slot)
                        || !colors.get(slot).getAsJsonObject().has("baseMaterial")) throw new IOException("Missing or duplicate nested surface");
                    String nested=change.get("material").getAsString(); requireMaterial(materials,nested);
                    colors.get(slot).getAsJsonObject().addProperty("baseMaterial",nested);
                    if(p.has("forceMaterialChanges")) colors.get(slot).getAsJsonObject().add("forceMaterialChanges",p.get("forceMaterialChanges"));
                }
            }
            // Only reviewed materials/selectors change; masks, UVs, alpha, animation and fixes survive.
            for(JsonElement id:rule.getAsJsonArray("objectIds")) touchedObjects.add(id.getAsString());
        }
        Set<String> usedIds=new HashSet<>();
        for(JsonElement e:models) if(e.getAsJsonObject().has("objectIds"))
            for(JsonElement id:e.getAsJsonObject().getAsJsonArray("objectIds")) {
                usedIds.add(id.getAsString());
                JsonElement numeric=gamevals.getAsJsonObject("objects").get(id.getAsString());
                if(numeric!=null) usedIds.add(numeric.getAsString());
            }
        for(JsonElement e:plan.getAsJsonArray("newModels")) {
            JsonObject rule=e.getAsJsonObject().getAsJsonObject("rule");
            for(String key:rule.keySet()) if(!Set.of("description","objectIds","areas","baseMaterial","uvType","uvScale").contains(key))
                throw new IOException("Unexpected new scenery field: "+key);
            requireMaterial(materials,rule.get("baseMaterial").getAsString());
            for(JsonElement a:rule.getAsJsonArray("areas")) requireArea(areaNames,a.getAsString());
            for(JsonElement id:rule.getAsJsonArray("objectIds")) {
                String key=id.getAsString(); JsonElement numeric=gamevals.getAsJsonObject("objects").get(key);
                if(numeric==null || !usedIds.add(key) || usedIds.contains(numeric.getAsString()))
                    throw new IOException("Missing or conflicting arena object: "+key);
                usedIds.add(numeric.getAsString()); touchedObjects.add(key);
            }
            out.models.add(rule.deepCopy());
        }
        edited.clear();
        for(JsonElement e:plan.getAsJsonArray("tilePatches")) {
            JsonObject p=e.getAsJsonObject(), expected=p.getAsJsonObject("expected");
            int index=uniqueIndex(tiles,expected);
            if(!edited.add(index)) throw new IOException("Duplicate arena tile patch");
            checkGroundPatch(expected,p,groundNames);
            out.tiles.get(index).getAsJsonObject().addProperty("groundMaterial",p.get("material").getAsString());
        }
        // Insert scoped copies immediately before their global fallback. Earlier room-specific
        // exceptions, water, invisible tiles and mechanics retain their original priority.
        Set<String> scopedNames=new HashSet<>();
        for(JsonElement e:tiles) if(e.getAsJsonObject().has("name")) scopedNames.add(e.getAsJsonObject().get("name").getAsString());
        for(JsonElement e:plan.getAsJsonArray("scopedTiles")) {
            JsonObject p=e.getAsJsonObject(), expected=p.getAsJsonObject("expected");
            checkGroundPatch(expected,p,groundNames);
            if(!"ALL".equals(expected.get("area").getAsString()) || expected.has("replacements"))
                throw new IOException("Scoped arena tile must copy an unconditional global fallback");
            String area=p.get("area").getAsString(); requireArea(areaNames,area);
            JsonObject scoped=expected.deepCopy(); String name="KAWAII_"+area+"_"+expected.get("name").getAsString();
            if(!scopedNames.add(name)) throw new IOException("Duplicate scoped arena tile");
            scoped.addProperty("name",name); scoped.addProperty("area",area);
            scoped.addProperty("groundMaterial",p.get("material").getAsString());
            int index=uniqueIndex(out.tiles,expected); JsonArray replacement=new JsonArray();
            for(int i=0;i<out.tiles.size();i++) { if(i==index) replacement.add(scoped); replacement.add(out.tiles.get(i)); }
            // Gson arrays have no indexed insert; copy back without changing the Result reference.
            while(out.tiles.size()>0) out.tiles.remove(out.tiles.size()-1);
            out.tiles.addAll(replacement);
        }
        out.coverage.addProperty("modelRulesPatched",plan.getAsJsonArray("modelPatches").size());
        out.coverage.addProperty("modelRulesAdded",plan.getAsJsonArray("newModels").size()+splitRules);
        out.coverage.addProperty("modelRulesSplit",splitRules);
        out.coverage.addProperty("objectSelectors",touchedObjects.size());
        out.coverage.addProperty("tileRulesPatched",plan.getAsJsonArray("tilePatches").size());
        out.coverage.addProperty("scopedGroundRules",plan.getAsJsonArray("scopedTiles").size());
        out.coverage.add("zones",plan.getAsJsonArray("zones").deepCopy());
        out.coverage.addProperty("scope","Scenery catalogue only; NPC surfaces are recorded separately. Attacks, puzzle indicators and unlisted scenery retain their existing rules. Logged-in review pending.");
        return out;
    }

    private static void checkGroundPatch(JsonObject expected,JsonObject patch,Set<String> grounds) throws IOException {
        if(!expected.has("groundMaterial") || expected.has("waterType") || expected.has("forced")
            || Set.of("NONE","TRANSPARENT","PURE_BLACK").contains(expected.get("groundMaterial").getAsString())
            || !grounds.contains(patch.get("material").getAsString())) throw new IOException("Invalid arena ground patch");
    }
    private static int uniqueIndex(JsonArray rules,JsonObject expected) throws IOException {
        int found=-1;
        for(int i=0;i<rules.size();i++) if(rules.get(i).equals(expected)) {
            if(found!=-1) throw new IOException("Ambiguous HD scenery rule"); found=i;
        }
        if(found<0) throw new IOException("HD scenery rule changed; review arena mapping: "+expected.get("description")+" / "+expected.get("name"));
        return found;
    }
    private static void requireMaterial(JsonObject materials,String name) throws IOException {
        if(!name.startsWith("KAWAII_ARENA_") || !materials.has(name)) throw new IOException("Unmapped arena material: "+name);
    }
    private static void requireArea(Set<String> areas,String name) throws IOException {
        if(!areas.contains(name) || name.equals("ALL")) throw new IOException("Unknown or unbounded arena area: "+name);
    }
}
