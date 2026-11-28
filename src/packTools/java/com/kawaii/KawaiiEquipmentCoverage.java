package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.util.*;

/** Coverage evidence for textured worn models, not a player-body override. */
final class KawaiiEquipmentCoverage
{
    private KawaiiEquipmentCoverage() { }

    static void validate(JsonArray equipment, JsonArray materials, JsonObject replacements) throws IOException
    {
        Map<String, JsonObject> definitions = new HashMap<>();
        for (JsonElement e : materials) definitions.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
        Set<Integer> ids = new HashSet<>();
        for (JsonElement e : equipment)
        {
            JsonObject item = e.getAsJsonObject();
            int id = item.get("id").getAsInt();
            if (id < 0 || !ids.add(id)) throw new IOException("Duplicate or invalid equipment evidence: " + id);
            Set<Integer> mapped = new HashSet<>();
            JsonArray surfaces = item.getAsJsonArray("surfaces");
            if (surfaces == null || surfaces.size() == 0)
                throw new IOException("Missing equipment surfaces: " + id);
            for (JsonElement surface : surfaces)
            {
                JsonObject s = surface.getAsJsonObject();
                String name = s.get("material").getAsString();
                int texture = s.get("textureId").getAsInt();
                JsonObject material = definitions.get(name);
                if (texture < 0 || !mapped.add(texture) || !replacements.has(name)
                    || material == null || !material.has("vanillaTextureIndex")
                    || material.get("vanillaTextureIndex").getAsInt() != texture)
                    throw new IOException("Equipment texture mapping changed: " + name);
            }
            Set<Integer> observed = new HashSet<>();
            for (String body : new String[]{"male", "female"})
            {
                JsonObject model = item.getAsJsonObject(body);
                if (model == null || model.getAsJsonArray("models").size() == 0
                    || model.getAsJsonArray("missingModels").size() != 0
                    || model.getAsJsonArray("textures").size() == 0)
                    throw new IOException("Incomplete worn-model evidence for " + id + ": " + body);
                for (JsonElement texture : model.getAsJsonArray("textures"))
                {
                    if (!mapped.contains(texture.getAsInt()))
                        throw new IOException("Unmapped worn texture for " + id + ": " + body + ": " + texture);
                    observed.add(texture.getAsInt());
                }
            }
            if (!observed.equals(mapped)) throw new IOException("Unused equipment surface for " + id);
        }
    }
}
