package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Compiles reviewed gear face masks and rest-pose UVs from a workspace cache copy. */
public final class KawaiiGearCompiler {
    // RuneScape's two player-body recolor source palettes. These faces are never painted.
    private static final Set<Integer> BODY_COLORS = Set.of(6798,8741,25238,4626,4550,9104,10275,7595,3610,7975);
    public static void main(String[] args) throws Exception {
        Path cache = Path.of(args[0]).toAbsolutePath().normalize(), workspace = Path.of("..").toAbsolutePath().normalize();
        if (!cache.startsWith(workspace) || cache.equals(workspace)) throw new IllegalArgumentException("Use a workspace cache copy");
        boolean inspect = Arrays.asList(args).contains("--inspect");
        KawaiiGearModelPreview preview = Arrays.asList(args).contains("--preview") ? new KawaiiGearModelPreview() : null;
        JsonArray designs = new JsonParser().parse(Files.readString(Path.of("art/hd/gear-designs.json"))).getAsJsonArray();
        JsonArray compiled = new JsonArray(), audit = new JsonArray();
        try (Store store = new Store(cache.toFile())) {
            store.load(); ItemManager items = new ItemManager(store); items.load(); items.link();
            for (JsonElement element : designs) {
                JsonObject design = element.getAsJsonObject();
                int id = design.get("id").getAsInt();
                ItemDefinition item = items.getItem(id);
                if (item == null || !item.name.equals(design.get("name").getAsString())) throw new IllegalStateException("Changed gear ID/name: " + id);
                Set<Integer> declared = new HashSet<>(), matched = new HashSet<>();
                if (!inspect) for (JsonElement surface : design.getAsJsonArray("surfaces"))
                    for (JsonElement color : surface.getAsJsonObject().getAsJsonArray("sourceColors"))
                        if (!declared.add(color.getAsInt())) throw new IllegalStateException("Overlapping gear masks: " + id);
                for (int gender = 0; gender < 2; gender++) {
                    int[] models = gender == 0 ? new int[]{item.maleModel0,item.maleModel1,item.maleModel2}
                        : new int[]{item.femaleModel0,item.femaleModel1,item.femaleModel2};
                    JsonObject rule = new JsonObject(); rule.addProperty("itemId", id); rule.addProperty("gender", gender);
                    rule.addProperty("name", item.name);
                    JsonArray components = new JsonArray(); rule.add("components", components);
                    List<ModelDefinition> previewModels = new ArrayList<>();
                    Map<Integer,Integer> colorCounts = new TreeMap<>();
                    Set<Integer> reviewed = new HashSet<>();
                    for (int modelId : models) {
                        if (modelId < 0) continue;
                        Archive archive = store.getIndex(IndexType.MODELS).getArchive(modelId);
                        if (archive == null) throw new IllegalStateException("Missing model " + modelId);
                        byte[] raw = store.getStorage().loadArchive(archive);
                        ModelDefinition model = new ModelLoader().load(modelId, archive.getFiles(raw).getFiles().iterator().next().getContents());
                        if (preview != null && preview.includes(id)) previewModels.add(model);
                        JsonObject part = new JsonObject(); part.addProperty("modelId",modelId);
                        JsonArray colors = new JsonArray(), textures = new JsonArray(), triangles = new JsonArray(), uvs = new JsonArray();
                        Map<String,Integer> vertices = new HashMap<>();
                        Map<String,JsonArray> masks = new LinkedHashMap<>();
                        for (int f = 0; f < model.faceCount; f++) {
                            int source = model.faceColors[f] & 65535, color = recolor(source,item.colorFind,item.colorReplace);
                            int texture = model.faceTextures == null || model.faceTextures[f] == -1 ? -1
                                : recolor(model.faceTextures[f] & 65535,item.textureFind,item.textureReplace);
                            if (texture == 65535) texture = -1;
                            boolean bodyFace = BODY_COLORS.contains(source) || BODY_COLORS.contains(color);
                            colors.add(bodyFace ? -1 : color); textures.add(texture);
                            if (texture == -1 && !bodyFace && source != 0) colorCounts.merge(source,1,Integer::sum);
                            int[] face = {model.faceIndices1[f],model.faceIndices2[f],model.faceIndices3[f]};
                            for (int v : face) {
                                String position = model.vertexX[v]+","+model.vertexY[v]+","+model.vertexZ[v];
                                triangles.add(vertices.computeIfAbsent(position,k -> vertices.size()));
                            }
                            appendUvs(uvs,model,face);
                            if (!inspect && texture == -1 && !bodyFace) for (JsonElement s : design.getAsJsonArray("surfaces")) {
                                JsonObject surface = s.getAsJsonObject();
                                if (surface.getAsJsonArray("sourceColors").contains(new JsonPrimitive(source))) {
                                    String material = surface.get("material").getAsString();
                                    masks.computeIfAbsent(material,k -> new JsonArray()).add(f);
                                    reviewed.add(source);
                                }
                            }
                        }
                        part.add("colors",colors); part.add("textures",textures); part.add("triangles",triangles); part.add("uvs",uvs);
                        JsonArray surfaces = new JsonArray();
                        for (Map.Entry<String,JsonArray> mask : masks.entrySet()) {
                            JsonObject s = new JsonObject(), override = new JsonObject();
                            override.addProperty("material",mask.getKey()); override.addProperty("uvType","GEOMETRY");
                            override.addProperty("forceMaterialChanges",true); override.addProperty("retainVanillaUvs",false);
                            s.add("faces",mask.getValue()); s.add("override",override); surfaces.add(s);
                        }
                        part.add("surfaces",surfaces); components.add(part);
                    }
                    if (components.size() == 0) throw new IllegalStateException("No worn model for " + id + ":" + gender);
                    if (!inspect && reviewed.isEmpty()) throw new IllegalStateException("No reviewed faces for " + id + ":" + gender);
                    matched.addAll(reviewed);
                    compiled.add(rule);
                    if (!inspect && preview != null && preview.includes(id)) preview.add(rule,previewModels);
                    JsonObject evidence = new JsonObject(); evidence.addProperty("id",id); evidence.addProperty("name",item.name);
                    evidence.addProperty("gender",gender); evidence.add("sourceColors",new Gson().toJsonTree(colorCounts)); audit.add(evidence);
                }
                if (!inspect && !matched.equals(declared)) throw new IllegalStateException("Reviewed gear palette changed: " + id);
            }
        }
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Files.createDirectories(Path.of("build"));
        Files.writeString(Path.of("build/player-gear-audit.json"),gson.toJson(audit));
        if (!inspect) {
            JsonObject pack = new JsonObject(); pack.addProperty("schema",1); pack.add("items",compiled);
            Files.writeString(Path.of("art/hd/player-equipment.json"),new Gson().toJson(pack));
        }
        System.out.println((inspect ? "Inspected" : "Compiled") + " worn gear bodies: " + compiled.size());
        if (preview != null && !inspect) preview.saveIndex();
    }

    private static int recolor(int value, short[] from, short[] to) {
        if (from != null) for (int i=0;i<from.length;i++) if (value == (from[i]&65535)) value=to[i]&65535;
        return value;
    }

    // Dominant-axis projection in the source mesh, baked before animation.
    private static void appendUvs(JsonArray out, ModelDefinition m, int[] v) {
        double ax=m.vertexX[v[1]]-m.vertexX[v[0]], ay=m.vertexY[v[1]]-m.vertexY[v[0]], az=m.vertexZ[v[1]]-m.vertexZ[v[0]];
        double bx=m.vertexX[v[2]]-m.vertexX[v[0]], by=m.vertexY[v[2]]-m.vertexY[v[0]], bz=m.vertexZ[v[2]]-m.vertexZ[v[0]];
        double nx=Math.abs(ay*bz-az*by), ny=Math.abs(az*bx-ax*bz), nz=Math.abs(ax*by-ay*bx);
        for (int vertex : v) {
            float u=nx>=ny && nx>=nz ? m.vertexZ[vertex] : m.vertexX[vertex];
            float w=ny>nx && ny>=nz ? m.vertexZ[vertex] : m.vertexY[vertex];
            out.add(u/64f); out.add(w/64f);
        }
    }
}
