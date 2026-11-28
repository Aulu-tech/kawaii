package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Offline, exact face palettes for deliberately selected creature families. */
public final class KawaiiCreatureAudit
{
    public static void main(String[] args) throws Exception
    {
        Path cache = Path.of(args[0]).toAbsolutePath().normalize();
        Path workspace = Path.of("..").toAbsolutePath().normalize();
        if (!cache.startsWith(workspace) || cache.equals(workspace))
            throw new IllegalArgumentException("Use a workspace copy of the cache");
        Set<String> names = Set.of("Cow", "Cow calf", "Chicken", "Sheep", "Ram", "Rat", "Giant rat", "Dog", "Guard", "Man", "Woman");
        JsonArray rows = new JsonArray();
        Map<Integer, Set<Integer>> candidates = Map.of(
            1173, Set.of(6466, 6474, 6470),
            2790, Set.of(8070, 7690, 7442, 7566, 5190, 5198, 5186),
            1020, Set.of(24),
            2693, Set.of(99, 115, 90, 103, 123),
            2510, Set.of(10283, 10287, 10279, 10295, 10291, 10275),
            1262, Set.of(99, 115, 90, 103, 123),
            8041, Set.of(9540, 9548));
        KawaiiGoblinModelPreview preview = new KawaiiGoblinModelPreview(candidates.keySet(), "Creature source colors / selected surface masks");
        Map<Integer, Set<Integer>> townCandidates = Map.of(
            3106, Set.of(6430, 43160), 3107, Set.of(3858, 12585), 3108, Set.of(10518, 21660),
            3111, Set.of(55194, 10508), 3112, Set.of(5784, 5652), 3113, Set.of(557, 920),
            3010, Set.of(8369, 8373, 8377, 8381, 8111, 8115, 7985));
        KawaiiGoblinModelPreview townPreview = new KawaiiGoblinModelPreview(townCandidates.keySet(), "Town NPC source colors / clothing candidate masks");
        try (Store store = new Store(cache.toFile()))
        {
            store.load();
            NpcManager manager = new NpcManager(store);
            manager.load();
            for (NpcDefinition npc : manager.getNpcs().stream().filter(n -> names.contains(n.name))
                .sorted(Comparator.comparingInt(n -> n.id)).toArray(NpcDefinition[]::new))
            {
                JsonObject row = new JsonObject();
                row.addProperty("id", npc.id);
                row.addProperty("name", npc.name);
                row.addProperty("models", Arrays.toString(npc.models));
                JsonObject recolors = new JsonObject();
                if (npc.recolorToFind != null) for (int i = 0; i < npc.recolorToFind.length; i++)
                    recolors.addProperty(Integer.toString(npc.recolorToFind[i] & 65535), npc.recolorToReplace[i] & 65535);
                row.add("recolors", recolors);
                Map<Integer, Integer> colors = new TreeMap<>();
                List<ModelDefinition> parts = new ArrayList<>();
                JsonArray missing = new JsonArray();
                if (npc.models != null) for (int id : npc.models)
                {
                    Archive archive = store.getIndex(IndexType.MODELS).getArchive(id);
                    byte[] raw = archive == null ? null : store.getStorage().loadArchive(archive);
                    if (raw == null) { missing.add(id); continue; }
                    byte[] data = archive.getFiles(raw).getFiles().iterator().next().getContents();
                    ModelDefinition model = new ModelLoader().load(id, data);
                    for (int face = 0; face < model.faceColors.length; face++)
                    {
                        if (model.faceTextures != null && model.faceTextures[face] != -1) continue;
                        short color = model.faceColors[face];
                        if (npc.recolorToFind != null) for (int i = 0; i < npc.recolorToFind.length; i++)
                            if (color == npc.recolorToFind[i]) color = npc.recolorToReplace[i];
                        colors.merge(color & 65535, 1, Integer::sum);
                        model.faceColors[face] = color;
                    }
                    parts.add(model);
                }
                JsonArray palette = new JsonArray();
                colors.forEach((color, count) -> {
                    JsonObject c = new JsonObject(); c.addProperty("hsl", color); c.addProperty("faces", count); palette.add(c);
                });
                row.add("colors", palette);
                row.add("missingModels", missing);
                rows.add(row);
                if (candidates.containsKey(npc.id)) preview.add(npc.id, parts, candidates.get(npc.id));
                if (townCandidates.containsKey(npc.id)) townPreview.add(npc.id, parts, townCandidates.get(npc.id));
            }
        }
        for (Path palettes : new Path[]{Path.of("art/hd/creatures.json"), Path.of("art/hd/townsfolk.json")})
        if (Files.exists(palettes))
        {
            JsonArray targets = new JsonParser().parse(Files.readString(palettes)).getAsJsonArray();
            for (JsonElement target : targets)
            {
                JsonObject t = target.getAsJsonObject();
                JsonObject found = null;
                for (JsonElement row : rows) if (row.getAsJsonObject().get("id").equals(t.get("id"))) found = row.getAsJsonObject();
                if (found == null || found.getAsJsonArray("missingModels").size() > 0
                    || !found.get("models").equals(t.get("models")))
                    throw new IllegalStateException("Creature models changed: " + t.get("gameval"));
                Set<Integer> available = new HashSet<>();
                for (JsonElement c : found.getAsJsonArray("colors")) available.add(c.getAsJsonObject().get("hsl").getAsInt());
                for (JsonElement s : t.getAsJsonArray("surfaces")) for (JsonElement c : s.getAsJsonObject().getAsJsonArray("colors"))
                    if (!available.contains(c.getAsInt())) throw new IllegalStateException("Creature palette changed: " + t.get("gameval"));
            }
            System.out.println("Checked-in creature palettes verified: " + targets.size());
        }
        Path output = Path.of(args[1]);
        Files.createDirectories(output.toAbsolutePath().getParent());
        Files.writeString(output, new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        preview.save(output.resolveSibling("creature-model-inspection.png"));
        townPreview.save(output.resolveSibling("town-model-inspection.png"));
        System.out.println("Creature/humanoid definitions inspected: " + rows.size());
    }
}
