package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.util.*;

/** Explicit audited face palettes, consumed only by the development pack builder. */
final class KawaiiNpcPack
{
    private KawaiiNpcPack() { }

    static JsonArray addMaterials(JsonArray original, JsonArray additions) throws IOException
    {
        JsonArray result = original.deepCopy();
        Set<String> names = new HashSet<>();
        for (JsonElement e : original) names.add(e.getAsJsonObject().get("name").getAsString());
        if (additions != null) for (JsonElement e : additions)
        {
            JsonObject material = e.getAsJsonObject();
            String name = material.get("name").getAsString();
            if (!name.matches("KAWAII_[A-Z0-9_]+") || !names.add(name) || material.has("parent"))
                throw new IOException("Invalid or conflicting custom material: " + name);
            result.add(material.deepCopy());
        }
        return result;
    }

    static JsonArray merge(JsonArray original, JsonArray targets) throws IOException
    {
        Set<String> selectors = new HashSet<>();
        for (JsonElement e : targets)
        {
            JsonObject npc = e.getAsJsonObject();
            String name = npc.get("gameval").getAsString();
            int id = npc.get("id").getAsInt();
            if (!name.matches("[A-Z_][A-Z0-9_]+") || id < 0
                || !selectors.add(name) || !selectors.add(Integer.toString(id)))
                throw new IOException("Duplicate or invalid NPC selector: " + name);
        }
        // Existing rules must be explicitly reviewed and pinned in the catalogue.
        // Split only the selected NPC; preserve every other selector and rendering fix.
        Map<String, JsonArray> upstream = new HashMap<>();
        for (JsonElement e : targets) {
            JsonObject target = e.getAsJsonObject();
            JsonArray matches = new JsonArray();
            for (JsonElement rule : original) {
                JsonArray ids = rule.getAsJsonObject().getAsJsonArray("npcIds");
                if (ids != null && (ids.contains(target.get("gameval")) || ids.contains(target.get("id")))) {
                    JsonObject pinned=rule.getAsJsonObject().deepCopy();
                    pinned.remove("npcIds"); pinned.remove("objectIds"); pinned.remove("projectileIds"); pinned.remove("graphicsObjectIds");
                    matches.add(pinned);
                }
            }
            if (matches.size() > 0 && !matches.equals(target.get("upstreamRules")))
                throw new IOException("Unreviewed or changed HD NPC rules: " + target.get("gameval"));
            if (matches.size() == 0 && target.has("upstreamRules") && target.getAsJsonArray("upstreamRules").size() > 0)
                throw new IOException("Missing pinned HD NPC rule: " + target.get("gameval"));
            upstream.put(target.get("gameval").getAsString(), matches);
        }
        JsonArray result = new JsonArray();
        for (JsonElement e : original)
        {
            JsonObject copy=e.getAsJsonObject().deepCopy();
            JsonArray ids=copy.getAsJsonArray("npcIds");
            if(ids!=null) {
                JsonArray remaining=new JsonArray();
                for(JsonElement id:ids) if(!selectors.contains(id.getAsString())) remaining.add(id);
                if(remaining.size()>0) copy.add("npcIds",remaining); else copy.remove("npcIds");
                if(remaining.size()==0 && !copy.has("objectIds") && !copy.has("projectileIds") && !copy.has("graphicsObjectIds")) continue;
            }
            result.add(copy);
        }
        for (JsonElement e : targets)
        {
            JsonObject npc = e.getAsJsonObject();
            JsonObject rule = new JsonObject();
            rule.addProperty("description", "Kawaii storybook NPC: " + npc.get("gameval").getAsString());
            JsonArray ids = new JsonArray();
            ids.add(npc.get("gameval").getAsString());
            rule.add("npcIds", ids);
            JsonArray colors = new JsonArray();
            Set<Integer> used = new HashSet<>();
            JsonArray surfaces = npc.getAsJsonArray("surfaces");
            if (surfaces != null)
            {
                if (surfaces.size() == 0) throw new IOException("Empty NPC surfaces");
                for (JsonElement s : surfaces)
                {
                    JsonObject part = s.getAsJsonObject();
                    colors.add(surface(part.getAsJsonArray("colors"), part.get("material").getAsString(),
                        part.get("uvScale").getAsDouble(), used));
                }
            }
            else
            {
                colors.add(surface(npc.getAsJsonArray("skinColors"), "KAWAII_GOBLIN_SKIN", 1.0, used));
                JsonArray cloth = npc.getAsJsonArray("clothColors");
                if (cloth != null && cloth.size() > 0)
                    colors.add(surface(cloth, "KAWAII_GOBLIN_CLOTH", 0.5, used));
            }
            rule.add("colorOverrides", colors);
            result.add(rule);
            for(JsonElement old : upstream.get(npc.get("gameval").getAsString())) {
                JsonObject copy=old.getAsJsonObject().deepCopy();
                copy.remove("objectIds"); copy.remove("projectileIds"); copy.remove("graphicsObjectIds");
                copy.add("npcIds",ids.deepCopy());
                JsonArray combined=copy.has("colorOverrides") ? copy.getAsJsonArray("colorOverrides").deepCopy() : new JsonArray();
                // First-match priority: upstream transparency/shadow masks win.
                combined.addAll(colors.deepCopy()); copy.add("colorOverrides",combined); result.add(copy);
            }
        }
        return result;
    }

    private static JsonObject surface(JsonArray colors, String material, double scale, Set<Integer> used) throws IOException
    {
        if (!material.matches("KAWAII_[A-Z0-9_]+") || !Double.isFinite(scale) || scale <= 0 || scale > 16)
            throw new IOException("Invalid NPC material/UV scale: " + material);
        if (colors == null || colors.size() == 0) throw new IOException("Empty NPC face palette: " + material);
        for (JsonElement color : colors)
        {
            if (!color.isJsonPrimitive() || !color.getAsJsonPrimitive().isNumber()
                || color.getAsDouble() != color.getAsInt() || color.getAsInt() < 0 || color.getAsInt() > 65535
                || !used.add(color.getAsInt())) throw new IOException("Invalid or overlapping face color: " + color);
        }
        JsonObject result = new JsonObject();
        result.add("colors", colors.deepCopy());
        result.addProperty("material", material);
        result.addProperty("uvType", "BOX");
        result.addProperty("uvScale", scale);
        result.addProperty("forceMaterialChanges", true);
        result.addProperty("matchUnlitFaceColors", true);
        return result;
    }
}
