package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Exact boss-family geometry evidence from the workspace cache, never the live client. */
public final class KawaiiMaggotAudit {
    public static void main(String[] args) throws Exception {
        Path cache=Path.of(args[0]).toAbsolutePath().normalize();
        Path workspace=Path.of("..").toAbsolutePath().normalize();
        if(!cache.startsWith(workspace) || cache.equals(workspace)) throw new IllegalArgumentException("Workspace cache only");
        JsonObject gamevals=new JsonParser().parse(Files.readString(Path.of("hd-integration/src/main/resources/com/kawaii/hd/scene/gamevals.json"))).getAsJsonObject();
        Map<Integer,String> targets=new TreeMap<>();
        for(String key:List.of("MAGGOT_KING","MAGGOT_KING_CORPSE","UR_MAGGOT_LARVAE","MAGGOT_KING_PET","POH_MAGGOT_KING_PET"))
            targets.put(gamevals.getAsJsonObject("npcs").get(key).getAsInt(),key);
        JsonArray rows=new JsonArray();
        JsonArray designs=Files.exists(Path.of("art/hd/maggot-king.json"))
            ? new JsonParser().parse(Files.readString(Path.of("art/hd/maggot-king.json"))).getAsJsonArray() : new JsonArray();
        KawaiiGoblinModelPreview preview=new KawaiiGoblinModelPreview(targets.keySet(),"Maggot family source / selected body surfaces");
        Map<String,KawaiiGoblinModelPreview> partPreviews=new TreeMap<>();
        try(Store store=new Store(cache.toFile())) {
            store.load(); NpcManager manager=new NpcManager(store); manager.load();
            for(NpcDefinition npc:manager.getNpcs()) if(targets.containsKey(npc.id)) {
                JsonObject row=new JsonObject(); row.addProperty("id",npc.id); row.addProperty("gameval",targets.get(npc.id));
                row.addProperty("name",npc.name); row.addProperty("models",Arrays.toString(npc.models));
                row.add("definition",new Gson().toJsonTree(npc));
                Map<Integer,Integer> colors=new TreeMap<>(),textures=new TreeMap<>();
                List<ModelDefinition> parts=new ArrayList<>();
                if(npc.models==null) throw new IllegalStateException("No direct models for "+npc.id);
                for(int id:npc.models) {
                    Archive archive=store.getIndex(IndexType.MODELS).getArchive(id);
                    byte[] raw=archive==null?null:store.getStorage().loadArchive(archive);
                    if(raw==null) throw new IllegalStateException("Missing boss model "+id);
                    ModelDefinition model=new ModelLoader().load(id,archive.getFiles(raw).getFiles().iterator().next().getContents());
                    for(int f=0;f<model.faceCount;f++) {
                        if(model.faceTextures!=null && model.faceTextures[f]!=-1) { textures.merge(model.faceTextures[f]&65535,1,Integer::sum); continue; }
                        short color=model.faceColors[f];
                        if(npc.recolorToFind!=null) for(int i=0;i<npc.recolorToFind.length;i++)
                            if(color==npc.recolorToFind[i]) color=npc.recolorToReplace[i];
                        model.faceColors[f]=color; colors.merge(color&65535,1,Integer::sum);
                    }
                    parts.add(model);
                }
                row.add("colors",new Gson().toJsonTree(colors)); row.add("textures",new Gson().toJsonTree(textures)); rows.add(row);
                Set<Integer> selected=new HashSet<>();
                for(JsonElement e:designs) {
                    JsonObject design=e.getAsJsonObject();
                    if(design.get("id").getAsInt()!=npc.id) continue;
                    if(!design.get("models").equals(row.get("models")) || !design.get("gameval").equals(row.get("gameval")))
                        throw new IllegalStateException("Boss identity/models changed: "+npc.id);
                    for(JsonElement s:design.getAsJsonArray("surfaces")) {
                        JsonObject surface=s.getAsJsonObject(); Set<Integer> mask=new HashSet<>();
                        for(JsonElement c:surface.getAsJsonArray("colors")) {
                            if(!colors.containsKey(c.getAsInt()) || !selected.add(c.getAsInt())) throw new IllegalStateException("Stale/overlapping boss palette: "+npc.id+" / "+c);
                            mask.add(c.getAsInt());
                        }
                        String material=surface.get("material").getAsString();
                        partPreviews.computeIfAbsent(material,k->new KawaiiGoblinModelPreview(targets.keySet(),k)).add(npc.id,parts,mask);
                    }
                }
                if(selected.isEmpty()) preview.add(npc.id,parts,colors.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey());
                else preview.add(npc.id,parts,selected);
            }
        }
        if(rows.size()!=targets.size()) throw new IllegalStateException("Missing boss NPC definitions");
        Files.createDirectories(Path.of("build"));
        Files.writeString(Path.of("build/maggot-audit.json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        preview.save(Path.of("build/maggot-model-inspection.png"));
        for(Map.Entry<String,KawaiiGoblinModelPreview> entry:partPreviews.entrySet())
            entry.getValue().save(Path.of("build/"+entry.getKey().toLowerCase(Locale.ROOT)+"-inspection.png"));
        System.out.println("Maggot family models inspected: "+rows.size()+"; checked-in palettes: "+designs.size());
    }
}
