package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.cache.*;
import net.runelite.cache.definitions.*;
import net.runelite.cache.definitions.loaders.ModelLoader;
import net.runelite.cache.fs.*;

/** Raw and recolored worn palettes, including black cloth, for the cape/book repair. */
public final class KawaiiCapeBookAudit {
    public static void main(String[] args) throws Exception {
        Path cache=Path.of(args[0]).toAbsolutePath().normalize(), workspace=Path.of("..").toAbsolutePath().normalize();
        if(!cache.startsWith(workspace) || cache.equals(workspace)) throw new IllegalArgumentException("Workspace cache only");
        JsonArray rows=new JsonArray();
        KawaiiGoblinModelPreview preview=new KawaiiGoblinModelPreview(Set.of(12197,34633,20714),"Cape/book item IDs: source geometry / dark fabric or cover mask");
        try(Store store=new Store(cache.toFile())) {
            store.load(); ItemManager manager=new ItemManager(store); manager.load(); manager.link();
            for(ItemDefinition item:manager.getItems()) {
                if(item.notedTemplate!=-1 || item.placeholderTemplateId!=-1) continue;
                if(!item.name.matches("(?i)(Ancient cloak|Imbued ancient (max )?cape.*|Tome of Fire.*)")) continue;
                if(item.maleModel0<0 || item.femaleModel0<0) continue;
                for(int gender=0;gender<2;gender++) {
                    JsonObject row=new JsonObject(); row.addProperty("id",item.id); row.addProperty("name",item.name); row.addProperty("gender",gender);
                    int[] ids=gender==0?new int[]{item.maleModel0,item.maleModel1,item.maleModel2}:new int[]{item.femaleModel0,item.femaleModel1,item.femaleModel2};
                    row.add("models",new Gson().toJsonTree(ids)); Map<Integer,Integer> colors=new TreeMap<>(); JsonObject recolors=new JsonObject();
                    List<ModelDefinition> parts=new ArrayList<>();
                    for(int id:ids) if(id>=0) {
                        Archive archive=store.getIndex(IndexType.MODELS).getArchive(id); byte[] raw=store.getStorage().loadArchive(archive);
                        ModelDefinition m=new ModelLoader().load(id,archive.getFiles(raw).getFiles().iterator().next().getContents());
                        for(int f=0;f<m.faceCount;f++) {
                            if(m.faceTextures!=null && m.faceTextures[f]!=-1) throw new IllegalStateException("Review newly textured cape/book face");
                            int source=m.faceColors[f]&65535, color=source;
                            if(item.colorFind!=null) for(int i=0;i<item.colorFind.length;i++) if(color==(item.colorFind[i]&65535)) color=item.colorReplace[i]&65535;
                            colors.merge(source,1,Integer::sum); recolors.addProperty(Integer.toString(source),color); m.faceColors[f]=(short)color;
                        }
                        parts.add(m);
                    }
                    row.add("sourceColors",new Gson().toJsonTree(colors)); row.add("recolored",recolors); rows.add(row);
                    if(gender==0) {
                        Set<Integer> dark=new HashSet<>(); for(Map.Entry<String,JsonElement> e:recolors.entrySet()) if((e.getValue().getAsInt()&127)<20) dark.add(e.getValue().getAsInt());
                        preview.add(item.id,parts,dark);
                    }
                }
            }
        }
        Files.writeString(Path.of("build/cape-book-audit.json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        preview.save(Path.of("build/cape-book-inspection.png"));
        System.out.println("Cape/book bodies inspected: "+rows.size());
    }
}
