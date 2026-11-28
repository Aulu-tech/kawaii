package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import net.runelite.cache.InterfaceManager;
import net.runelite.cache.definitions.InterfaceDefinition;
import net.runelite.cache.fs.Store;

/** Background-only interface evidence from the workspace cache copy. */
public final class KawaiiInterfaceAudit {
    public static void main(String[] args) throws Exception {
        Path cache=Path.of(args[0]).toAbsolutePath().normalize();
        if(!cache.startsWith(Path.of("..").toAbsolutePath().normalize())) throw new IllegalArgumentException("Workspace cache only");
        JsonArray rows=new JsonArray();
        try(Store store=new Store(cache.toFile())) {
            store.load(); InterfaceManager manager=new InterfaceManager(store); manager.load();
            for(int group:new int[]{12,15,161,164,548,300,335,334,387}) {
                InterfaceDefinition[] widgets=manager.getIntefaceGroup(group);
                if(widgets==null) continue;
                for(InterfaceDefinition w:widgets) if(w!=null && (w.type==3 || w.type==5 || w.onLoadListener!=null)) {
                    JsonObject row=new JsonObject(); row.addProperty("id",w.id); row.addProperty("group",group);
                    row.addProperty("child",w.id&65535); row.addProperty("type",w.type); row.addProperty("parent",w.parentId&65535);
                    row.addProperty("width",w.originalWidth); row.addProperty("height",w.originalHeight);
                    row.addProperty("sprite",w.spriteId); row.addProperty("opacity",w.opacity); row.addProperty("hidden",w.isHidden);
                    row.addProperty("color",w.textColor); row.addProperty("filled",w.filled);
                    row.add("onLoad",new Gson().toJsonTree(w.onLoadListener)); rows.add(row);
                }
            }
        }
        Files.writeString(Path.of("build/interface-audit.json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows));
        System.out.println("Interface background evidence: build/interface-audit.json");
    }
}
