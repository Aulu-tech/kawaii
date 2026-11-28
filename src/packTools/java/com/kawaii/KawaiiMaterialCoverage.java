package com.kawaii;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Audits HD's material graph, including branches activated by HD/season settings. */
final class KawaiiMaterialCoverage
{
    private KawaiiMaterialCoverage() { }

    static JsonObject audit(JsonArray materials, JsonObject replacements)
    {
        Map<String, JsonObject> index = new LinkedHashMap<>();
        for (JsonElement element : materials)
        {
            JsonObject material = element.getAsJsonObject();
            index.put(material.get("name").getAsString(), material);
        }
        JsonObject inherited = new JsonObject();
        JsonArray remaining = new JsonArray();
        JsonArray gaps = new JsonArray();
        for (Map.Entry<String, JsonObject> entry : index.entrySet())
        {
            String name = entry.getKey();
            String owner = textureOwner(name, index);
            boolean covered = replacements.has(owner);
            if (covered && !replacements.has(name)) inherited.addProperty(name, owner);
            if (!covered) remaining.add(name);

            // Conditions are preserved, never evaluated here. Every possible branch
            // needs artwork, even if it is inactive in the current user's settings.
            JsonArray replaces = inheritedArray(name, "materialsToReplace", index);
            if (!covered && replaces != null)
            {
                JsonArray affected = new JsonArray();
                for (JsonElement target : replaces)
                    if (replacements.has(textureOwner(target.getAsString(), index))) affected.add(target);
                if (affected.size() > 0)
                {
                    JsonObject gap = new JsonObject();
                    gap.addProperty("material", name);
                    gap.addProperty("textureOwner", owner);
                    gap.add("canReplace", affected);
                    gaps.add(gap);
                }
            }
        }
        JsonObject report = new JsonObject();
        report.addProperty("materialDefinitions", index.size());
        report.addProperty("directReplacementDefinitions", replacements.size());
        report.addProperty("inheritedReplacementDefinitions", inherited.size());
        report.add("inheritedReplacements", inherited);
        report.add("conditionalReplacementGaps", gaps);
        report.add("remainingDefinitions", remaining);
        report.addProperty("interpretation", "Definition counts are not percentages of game coverage. Remaining definitions include shader/data maps and procedural water, not only paintable surfaces.");
        return report;
    }

    static String textureOwner(String name, Map<String, JsonObject> index)
    {
        Set<String> seen = new HashSet<>();
        while (seen.add(name))
        {
            JsonObject material = index.get(name);
            if (material == null || !material.has("parent") || material.get("parent").isJsonNull()) return name;
            name = material.get("parent").getAsString();
        }
        throw new IllegalArgumentException("Cyclic HD material parent: " + name);
    }

    private static JsonArray inheritedArray(String name, String key, Map<String, JsonObject> index)
    {
        Set<String> seen = new HashSet<>();
        while (seen.add(name))
        {
            JsonObject material = index.get(name);
            if (material == null) return null;
            if (material.has(key) && !material.get(key).isJsonNull()) return material.getAsJsonArray(key);
            if (!material.has("parent") || material.get("parent").isJsonNull()) return null;
            name = material.get("parent").getAsString();
        }
        throw new IllegalArgumentException("Cyclic HD material parent: " + name);
    }
}
