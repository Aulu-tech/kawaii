package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.util.*;
import com.kawaii.hd.scene.PlayerEquipmentOverrides;
import com.kawaii.hd.scene.materials.Material;

/** Uses the renderer's schema validator before a pack can be launched. */
final class KawaiiPlayerGearPack {
    static void validate(JsonObject document, JsonObject replacements) throws IOException {
        Gson gson = new GsonBuilder().registerTypeAdapter(Material.class,
            (JsonDeserializer<Material>) (json, type, context) -> Material.NONE).create();
        try {
            PlayerEquipmentOverrides.validate(gson.fromJson(document, PlayerEquipmentOverrides.Pack.class));
            Set<String> bodies = new HashSet<>();
            for (JsonElement e : document.getAsJsonArray("items")) {
                JsonObject item = e.getAsJsonObject();
                if (!bodies.add(item.get("itemId") + ":" + item.get("gender"))) throw new IOException("Duplicate gear body");
                int mappedFaces = 0;
                for (JsonElement p : item.getAsJsonArray("components"))
                    for (JsonElement s : p.getAsJsonObject().getAsJsonArray("surfaces")) {
                        JsonObject surface = s.getAsJsonObject();
                        String material = surface.getAsJsonObject("override").get("material").getAsString();
                        if (!material.startsWith("KAWAII_GEAR_") || !replacements.has(material))
                            throw new IOException("Unmapped gear material: " + material);
                        mappedFaces += surface.getAsJsonArray("faces").size();
                    }
                if (mappedFaces == 0) throw new IOException("Gear rule has no painted faces");
            }
            for (String key : bodies) {
                String other = key.substring(0, key.indexOf(':') + 1) + (key.endsWith(":0") ? "1" : "0");
                if (!bodies.contains(other)) throw new IOException("Missing opposite body for " + key);
            }
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException ex) {
            throw new IOException("Invalid player equipment document", ex);
        }
    }
}
