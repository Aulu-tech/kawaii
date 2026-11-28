package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Cache evidence for explicit bestiary designs; no runtime name or hue matching. */
public final class KawaiiBestiaryAudit {
    public static void main(String[] args) throws Exception {
        Path cache=Path.of(args[0]).toAbsolutePath().normalize();
        Path workspace=Path.of("..").toAbsolutePath().normalize();
        if(!cache.startsWith(workspace)||cache.equals(workspace)) throw new IllegalArgumentException("Workspace cache only");
        Gson gson=new GsonBuilder().setPrettyPrinting().create();
        JsonObject gamevals=new JsonParser().parse(Files.readString(Path.of("hd-integration/src/main/resources/com/kawaii/hd/scene/gamevals.json"))).getAsJsonObject().getAsJsonObject("npcs");
        Map<Integer,String> symbols=new HashMap<>();
        for(Map.Entry<String,JsonElement> e:gamevals.entrySet()) symbols.put(e.getValue().getAsInt(),e.getKey());
        JsonArray families=new JsonParser().parse(Files.readString(Path.of("art/hd/bestiary-families.json"))).getAsJsonArray();
        Set<Integer> alreadyDesigned=new HashSet<>();
        for(String file:List.of("goblins.json","creatures.json","townsfolk.json","maggot-king.json"))
            for(JsonElement row:new JsonParser().parse(Files.readString(Path.of("art/hd",file))).getAsJsonArray()) alreadyDesigned.add(row.getAsJsonObject().get("id").getAsInt());
        JsonArray rows=new JsonArray(); Map<Integer,List<ModelDefinition>> previews=new HashMap<>();
        try(Store store=new Store(cache.toFile())) {
            store.load(); NpcManager manager=new NpcManager(store); manager.load();
            for(NpcDefinition npc:manager.getNpcs()) {
                if(npc.models==null||npc.models.length==0||!symbols.containsKey(npc.id)||alreadyDesigned.contains(npc.id)) continue;
                JsonObject family=null;
                for(JsonElement f:families) {
                    JsonObject candidate=f.getAsJsonObject();
                    boolean matches=candidate.has("gamevals") ? candidate.getAsJsonArray("gamevals").contains(new JsonPrimitive(symbols.get(npc.id)))
                        : Pattern.compile(candidate.get("pattern").getAsString(),Pattern.CASE_INSENSITIVE).matcher(npc.name).matches();
                    if(matches){family=candidate;break;}
                }
                if(family==null) continue;
                JsonObject row=new JsonObject(); row.addProperty("id",npc.id);row.addProperty("gameval",symbols.get(npc.id));
                row.addProperty("name",npc.name);row.addProperty("family",family.get("family").getAsString());row.addProperty("models",Arrays.toString(npc.models));
                Map<Integer,Integer> colors=new TreeMap<>(),textures=new TreeMap<>();List<ModelDefinition> parts=new ArrayList<>();
                Set<Integer> retained=new TreeSet<>();JsonObject componentColors=new JsonObject();
                if(family.has("retainedColors")) for(JsonElement c:family.getAsJsonArray("retainedColors")) retained.add(c.getAsInt());
                for(int id:npc.models) {
                    Archive archive=store.getIndex(IndexType.MODELS).getArchive(id);
                    byte[] raw=archive==null?null:store.getStorage().loadArchive(archive);
                    if(raw==null) throw new IllegalStateException("Missing NPC model "+id);
                    ModelDefinition model=new ModelLoader().load(id,archive.getFiles(raw).getFiles().iterator().next().getContents());
                    Map<Integer,Integer> componentPalette=new TreeMap<>();
                    for(int face=0;face<model.faceCount;face++) {
                        short color=model.faceColors[face];
                        int source=color&65535;
                        if(npc.recolorToFind!=null) for(int j=0;j<npc.recolorToFind.length;j++) if(color==npc.recolorToFind[j]) color=npc.recolorToReplace[j];
                        model.faceColors[face]=color;
                        componentPalette.merge(color&65535,1,Integer::sum);
                        if(family.has("retainTranslucent")&&family.get("retainTranslucent").getAsBoolean()
                            &&model.faceTransparencies!=null&&(model.faceTransparencies[face]&255)>0) retained.add(color&65535);
                        boolean human=(family.has("human")&&family.get("human").getAsBoolean())||family.get("family").getAsString().equals("Bankers")||family.get("family").getAsString().equals("Grand Exchange staff");
                        // NPCs recolor the same default shirt/trouser palettes as player kits.
                        // Only skin, hair and eyes are protected here, not the clothing palettes.
                        if(human&&Set.of(0,61,6798,4550,9104,7975).contains(source)) retained.add(color&65535);
                        if(model.faceTextures!=null&&model.faceTextures[face]!=-1) {textures.merge(model.faceTextures[face]&65535,1,Integer::sum);retained.add(color&65535);continue;}
                        if(model.faceTransparencies!=null&&(model.faceTransparencies[face]&255)>240) {retained.add(color&65535);continue;}
                        colors.merge(color&65535,1,Integer::sum);
                    }
                    parts.add(model);
                    componentColors.add(Integer.toString(id),gson.toJsonTree(componentPalette));
                    if(npc.id==13668||npc.id==12596||npc.id==14147) {
                        KawaiiGoblinModelPreview partPreview=new KawaiiGoblinModelPreview(Set.of(id),"NPC "+npc.id+" component "+id);
                        partPreview.add(id,List.of(model),Collections.emptySet());partPreview.save(Path.of("build/npc-"+npc.id+"-component-"+id+".png"));
                    }
                }
                row.add("colors",gson.toJsonTree(colors));row.add("textures",gson.toJsonTree(textures));row.add("retainedColors",gson.toJsonTree(retained));row.add("componentColors",componentColors);rows.add(row);
                if(!previews.containsKey(family.get("previewId").getAsInt())&&npc.id==family.get("previewId").getAsInt()) previews.put(npc.id,parts);
            }
        }
        Files.writeString(Path.of("build/bestiary-audit.json"),gson.toJson(rows));
        for(JsonElement f:families) {
            JsonObject family=f.getAsJsonObject();int id=family.get("previewId").getAsInt();
            if(!previews.containsKey(id)) continue;
            KawaiiGoblinModelPreview preview=new KawaiiGoblinModelPreview(Set.of(id),family.get("family").getAsString()+" source / selected surface");
            Set<Integer> selected=new HashSet<>();
            Path designs=Path.of("art/hd/bestiary.json");
            if(Files.exists(designs)) for(JsonElement d:new JsonParser().parse(Files.readString(designs)).getAsJsonArray()) if(d.getAsJsonObject().get("id").getAsInt()==id)
                for(JsonElement s:d.getAsJsonObject().getAsJsonArray("surfaces")) for(JsonElement c:s.getAsJsonObject().getAsJsonArray("colors")) selected.add(c.getAsInt());
            preview.add(id,previews.get(id),selected);preview.save(Path.of("build/bestiary-"+id+".png"));
        }
        System.out.println("Bestiary models inspected: "+rows.size());
    }
}
