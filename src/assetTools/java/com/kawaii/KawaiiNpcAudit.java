package com.kawaii;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import net.runelite.cache.IndexType;
import net.runelite.cache.NpcManager;
import net.runelite.cache.definitions.ModelDefinition;
import net.runelite.cache.definitions.NpcDefinition;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.Archive;
import net.runelite.cache.fs.Store;

/** Run only against a workspace COPY of game assets. Never opens the live cache. */
public final class KawaiiNpcAudit
{
    public static void main(String[] args) throws Exception
    {
        Path cache = Path.of(args[0]).toAbsolutePath().normalize();
        Path output = Path.of(args[1]).toAbsolutePath();
        Path workspace = Path.of("..").toAbsolutePath().normalize();
        if (!cache.startsWith(workspace) || cache.equals(workspace))
            throw new IllegalArgumentException("Use a workspace copy of the cache for asset inspection");
        JsonArray rows = new JsonArray();
        KawaiiGoblinModelPreview preview = new KawaiiGoblinModelPreview();
        try (Store store = new Store(cache.toFile()))
        {
            store.load();
            NpcManager manager = new NpcManager(store);
            manager.load();
            for (NpcDefinition npc : manager.getNpcs().stream()
                .filter(n -> "Goblin".equals(n.name)).sorted(Comparator.comparingInt(n -> n.id)).toArray(NpcDefinition[]::new))
            {
                JsonObject row = new JsonObject();
                row.addProperty("id", npc.id);
                row.addProperty("combatLevel", npc.combatLevel);
                row.addProperty("models", Arrays.toString(npc.models));
                Map<Integer, Integer> colors = new TreeMap<>();
                java.util.List<ModelDefinition> parts = new java.util.ArrayList<>();
                JsonArray missing = new JsonArray();
                if (npc.models != null)
                    for (int id : npc.models)
                    {
                        Archive archive = store.getIndex(IndexType.MODELS).getArchive(id);
                        byte[] raw = archive == null ? null : store.getStorage().loadArchive(archive);
                        if (raw == null) { missing.add(id); continue; }
                        byte[] data = archive.getFiles(raw).getFiles().iterator().next().getContents();
                        ModelDefinition model = new ModelLoader().load(id, data);
                        for (int face = 0; face < model.faceColors.length; face++)
                        {
                            short color = model.faceColors[face];
                            if (npc.recolorToFind != null)
                                for (int i = 0; i < npc.recolorToFind.length; i++)
                                    if (color == npc.recolorToFind[i]) color = npc.recolorToReplace[i];
                            colors.merge(color & 65535, 1, Integer::sum);
                            model.faceColors[face] = color;
                        }
                        parts.add(model);
                    }
                JsonArray palette = new JsonArray();
                colors.forEach((hsl, count) -> {
                    JsonObject color = new JsonObject();
                    color.addProperty("hsl", hsl);
                    color.addProperty("h", hsl >> 10);
                    color.addProperty("s", hsl >> 7 & 7);
                    color.addProperty("l", hsl & 127);
                    color.addProperty("faces", count);
                    palette.add(color);
                });
                row.add("colors", palette);
                row.add("missingModels", missing);
                rows.add(row);
                if (!colors.isEmpty()) preview.add(npc.id, parts, colors.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey());
            }
        }
        // Keep checked-in selectors grounded in actual cache data after game updates.
        JsonArray targets = new JsonParser().parse(Files.readString(Path.of("art/hd/goblins.json"))).getAsJsonArray();
        for (JsonElement target : targets)
        {
            JsonObject palette = target.getAsJsonObject();
            int id = palette.get("id").getAsInt();
            JsonObject found = null;
            for (JsonElement row : rows)
                if (row.getAsJsonObject().get("id").getAsInt() == id) found = row.getAsJsonObject();
            if (found == null || found.getAsJsonArray("missingModels").size() != 0)
                throw new IllegalStateException("Missing goblin geometry for " + id);
            java.util.Set<Integer> available = new java.util.HashSet<>();
            for (JsonElement color : found.getAsJsonArray("colors"))
                available.add(color.getAsJsonObject().get("hsl").getAsInt());
            for (String part : new String[]{"skinColors", "clothColors"})
                for (JsonElement color : palette.getAsJsonArray(part))
                    if (!available.contains(color.getAsInt()))
                        throw new IllegalStateException("Stale " + part + " selector " + color + " for goblin " + id);
        }
        Files.createDirectories(output.getParent());
        Files.writeString(output, new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        preview.save(output.resolveSibling("goblin-model-inspection.png"));
        System.out.println("Goblin definitions inspected: " + rows.size() + " -> " + output);
        System.out.println("Checked-in goblin palettes validated against cache: " + targets.size());
    }
}
