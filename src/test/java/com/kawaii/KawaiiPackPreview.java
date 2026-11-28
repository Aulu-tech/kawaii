package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

/** Local asset review page; source images are referenced without modifying them. */
public final class KawaiiPackPreview
{
    public static void main(String[] args) throws Exception
    {
        Path art = Path.of("art/hd").toAbsolutePath();
        Path output = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(output.getParent());
        JsonObject pack = new JsonParser().parse(Files.readString(art.resolve("pack.json"))).getAsJsonObject();
        Map<String, List<String>> files = new TreeMap<>();
        for (Map.Entry<String, JsonElement> e : pack.getAsJsonObject("replacements").entrySet())
            files.computeIfAbsent(e.getValue().getAsString(), k -> new ArrayList<>()).add(e.getKey());
        StringBuilder html = new StringBuilder("<!doctype html><html lang='en'><meta charset='utf-8'>"
            + "<meta name='viewport' content='width=device-width,initial-scale=1'><title>Kawaii texture artwork</title>"
            + "<style>body{margin:32px;background:#241c2d;color:#f7e6d8;font:16px system-ui}"
            + "h1{color:#efb6cf}p{max-width:80ch;line-height:1.6}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(310px,1fr));gap:24px}"
            + "article{background:#392b40;padding:18px;border-radius:16px}h2{font-size:18px}"
            + ".checker{background:repeating-conic-gradient(#51405b 0% 25%,#78657f 0% 50%) 0/20px 20px;border-radius:10px;overflow:hidden}"
            + ".tile{height:240px;background-size:120px 120px;background-repeat:repeat}"
            + "img{display:block;width:100%;aspect-ratio:1;object-fit:contain}a{color:#ffd0e5}summary{cursor:pointer;margin:14px 0}"
            + "li{font:12px monospace;overflow-wrap:anywhere;margin:6px 0}ul{padding-left:16px}</style>"
            + "<h1>Kawaii texture artwork</h1><p>Original surface assets and their material mappings. "
            + "Each lower sample repeats the texture to expose seams; checkerboard shows transparent gaps. "
            + "These are asset swatches, not game screenshots. In-game UV scale, lighting and appearance still need review.</p>");
        if(pack.has("arenas")) {
            JsonObject arenas=new JsonParser().parse(Files.readString(art.resolve(pack.get("arenas").getAsString()))).getAsJsonObject();
            html.append("<h2>Raid interiors and boss arenas</h2><p>Crystal cavern masonry, rose gothic stone and lotus sandstone replace selected scenery surfaces. "
                + "Existing attack effects, puzzle indicators, water and invisible geometry retain their HD rules.</p><ul>");
            for(JsonElement zone:arenas.getAsJsonArray("zones")) {
                String name=zone.getAsString(); int models=0,tiles=0;
                for(String type:new String[]{"modelPatches","newModels","tilePatches","scopedTiles"})
                    for(JsonElement entry:arenas.getAsJsonArray(type)) if(entry.getAsJsonObject().get("zone").getAsString().equals(name)) {
                        if(type.equals("modelPatches") || type.equals("newModels")) models++; else tiles++;
                    }
                html.append("<li>").append(escape(name)).append(": ").append(models).append(" scenery rules, ")
                    .append(tiles).append(" ground rules</li>");
            }
            html.append("</ul><p>Counts describe explicit rules, not complete rooms. Live raid appearance and combat readability still need review.</p>");
        }
        if(pack.has("npcPaletteFiles") && pack.getAsJsonArray("npcPaletteFiles").contains(new JsonPrimitive("maggot-king.json"))) {
            html.append("<h2>Maggot King and lair</h2><p>Five boss-family NPC definitions: the king, corpse, larvae and both pet forms. "
                + "Distinct lilac wings, rose carapace, pearl abdomen and ivory bones match the lair's nest lining and earth. "
                + "The scenery catalogue targets 41 object variants plus the dirt floor. These swatches do not show the final animated boss.</p><ul>");
            for(String file:new String[]{"maggot-lilac-membrane.png","maggot-rose-carapace.png","maggot-pearl-belly.png",
                "maggot-ivory-bone.png","maggot-nest-silk.png","maggot-lair-earth.png"}) {
                if(!files.containsKey(file)) throw new IllegalArgumentException("Unmapped Maggot artwork: "+file);
                html.append("<li><a href='#").append(file).append("'>").append(file).append("</a></li>");
            }
            html.append("</ul>");
        }
        Path bestiary=art.resolve("bestiary.json");
        if(Files.isRegularFile(bestiary)) {
            Map<String,Integer> counts=new TreeMap<>();
            for(JsonElement e:new JsonParser().parse(Files.readString(bestiary)).getAsJsonArray())
                counts.merge(e.getAsJsonObject().get("family").getAsString(),1,Integer::sum);
            html.append("<h2>Bestiary and town staff expansion</h2><p>Exact face masks on existing models, with separate skin, scale, shell and clothing materials. Counts include alternate definitions. Final in-game appearance still needs review.</p><ul>");
            for(Map.Entry<String,Integer> entry:counts.entrySet()) html.append("<li>").append(escape(entry.getKey())).append(": ").append(entry.getValue()).append(" NPC definitions</li>");
            html.append("</ul>");
        }
        Path worldCatalogue=art.resolve("world-surfaces.json");
        if(Files.isRegularFile(worldCatalogue)) {
            JsonObject world=new JsonParser().parse(Files.readString(worldCatalogue)).getAsJsonObject();
            html.append("<h2>World surface families</h2><p>Canopy cutouts, cottage materials, paintings, mineral surfaces, Abyssal folds, dungeon webs and animated lava variants. "
                + "Shared metal and fur materials retain their model dyes. Select a family to inspect its source artwork.</p><ul>");
            for(JsonElement e:world.getAsJsonArray("families")) {
                JsonObject family=e.getAsJsonObject(); String asset=family.get("asset").getAsString();
                if(!files.containsKey(asset)) throw new IllegalArgumentException("Unmapped world artwork: "+asset);
                for(JsonElement name:family.getAsJsonArray("materials"))
                    if(!files.get(asset).contains(name.getAsString())) throw new IllegalArgumentException("Stale world material: "+name);
                html.append("<li><a href='#").append(escape(asset)).append("'>").append(escape(family.get("name").getAsString()))
                    .append("</a> — ").append(family.getAsJsonArray("materials").size()).append(" material roots</li>");
            }
            html.append("</ul>");
        }
        html.append("<div class='grid'>");
        for (Map.Entry<String, List<String>> e : files.entrySet())
        {
            if (!e.getKey().matches("[a-z0-9-]+\\.png") || !Files.isRegularFile(art.resolve(e.getKey())))
                throw new IllegalArgumentException("Missing or invalid artwork: " + e.getKey());
            String url = output.getParent().relativize(art.resolve(e.getKey())).toString().replace('\\', '/');
            html.append("<article id='").append(e.getKey()).append("'><h2>").append(e.getKey()).append("</h2><a href='").append(url)
                .append("'><div class='checker'><img alt='").append(e.getKey()).append("' src='").append(url)
                .append("'></div></a><p>Repeated sample</p><div class='checker'><div class='tile' style=\"background-image:url('")
                .append(url).append("')\"></div></div><details><summary>").append(e.getValue().size()).append(" material mappings</summary><ul>");
            for (String name : e.getValue())
            {
                if (!name.matches("[A-Z][A-Z0-9_]*")) throw new IllegalArgumentException("Invalid material name");
                html.append("<li>").append(name).append("</li>");
            }
            html.append("</ul></details></article>");
        }
        html.append("</div></html>"); Files.writeString(output, html);
        System.out.println("Texture artwork gallery: " + output);
    }

    private static String escape(String value) {
        return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }
}
