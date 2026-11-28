package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Proves which vanilla material IDs are present in male and female worn models. */
public final class KawaiiEquipmentAudit
{
    public static void main(String[] args) throws Exception
    {
        Path cache = Path.of(args[0]).toAbsolutePath().normalize();
        Path workspace = Path.of("..").toAbsolutePath().normalize();
        if (!cache.startsWith(workspace) || cache.equals(workspace))
            throw new IllegalArgumentException("Use a workspace copy of the cache");
        JsonArray rows = new JsonArray();
        Map<Integer, ModelDefinition> decoded = new HashMap<>();
        try (Store store = new Store(cache.toFile()))
        {
            store.load();
            ItemManager manager = new ItemManager(store); manager.load(); manager.link();
            for (ItemDefinition item : manager.getItems().stream()
                .sorted(Comparator.comparingInt(i -> i.id)).toArray(ItemDefinition[]::new))
            {
                if (item.notedTemplate != -1 || item.placeholderTemplateId != -1) continue;
                if (item.maleModel0 < 0 && item.femaleModel0 < 0) continue;
                JsonObject row = new JsonObject(); row.addProperty("id", item.id); row.addProperty("name", item.name);
                row.add("male", inspect(store, decoded, item, new int[]{item.maleModel0, item.maleModel1, item.maleModel2}));
                row.add("female", inspect(store, decoded, item, new int[]{item.femaleModel0, item.femaleModel1, item.femaleModel2}));
                rows.add(row);
            }
        }
        Path evidence = Path.of("art/hd/equipment.json");
        if (Files.exists(evidence))
        {
            JsonArray expected = new JsonParser().parse(Files.readString(evidence)).getAsJsonArray();
            for (JsonElement e : expected)
            {
                JsonObject item = e.getAsJsonObject(); JsonObject found = null;
                for (JsonElement row : rows) if (row.getAsJsonObject().get("id").equals(item.get("id"))) found = row.getAsJsonObject();
                if (found == null) throw new IllegalStateException("Missing equipment: " + item.get("id"));
                for (String body : new String[]{"male", "female"})
                    if (!found.get(body).equals(item.get(body)))
                        throw new IllegalStateException("Worn model changed: " + item.get("id") + ": " + body);
            }
            System.out.println("Checked-in equipment evidence verified: " + expected.size());
        }
        Path output = Path.of(args[1]); Files.createDirectories(output.toAbsolutePath().getParent());
        Files.writeString(output, new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        System.out.println("Worn equipment definitions inspected: " + rows.size());
        KawaiiEquipmentReport.write(rows, output.toAbsolutePath().getParent().resolve("previews/equipment.html"));
    }

    private static JsonObject inspect(Store store, Map<Integer, ModelDefinition> decoded, ItemDefinition item, int[] ids) throws Exception
    {
        JsonObject result = new JsonObject(); JsonArray models = new JsonArray(); JsonArray missing = new JsonArray();
        Set<Integer> textures = new TreeSet<>();
        for (int id : ids)
        {
            if (id < 0) continue;
            models.add(id);
            if (!decoded.containsKey(id))
            {
                Archive archive = store.getIndex(IndexType.MODELS).getArchive(id);
                byte[] raw = archive == null ? null : store.getStorage().loadArchive(archive);
                decoded.put(id, raw == null ? null : new ModelLoader().load(id,
                    archive.getFiles(raw).getFiles().iterator().next().getContents()));
            }
            ModelDefinition model = decoded.get(id);
            if (model == null) { missing.add(id); continue; }
            if (model.faceTextures != null) for (short original : model.faceTextures)
            {
                if (original == -1) continue;
                short texture = original;
                if (item.textureFind != null) for (int i = 0; i < item.textureFind.length; i++)
                    if (texture == item.textureFind[i]) texture = item.textureReplace[i];
                if (texture != -1) textures.add(texture & 65535);
            }
        }
        JsonArray values = new JsonArray(); textures.forEach(values::add);
        result.add("models", models); result.add("textures", values); result.add("missingModels", missing);
        return result;
    }
}
