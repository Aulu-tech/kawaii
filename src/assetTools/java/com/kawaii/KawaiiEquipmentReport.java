package com.kawaii;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

/** Honest, cache-backed coverage review for the next equipment art passes. */
final class KawaiiEquipmentReport
{
    static void write(JsonArray audited, Path output) throws Exception
    {
        Set<Integer> covered = new HashSet<>();
        for (JsonElement e : read("art/hd/equipment.json"))
            covered.add(e.getAsJsonObject().get("id").getAsInt());
        Set<Integer> gear = new HashSet<>();
        JsonObject gearPack = new JsonParser().parse(Files.readString(Path.of("art/hd/player-equipment.json"))).getAsJsonObject();
        for (JsonElement e : gearPack.getAsJsonArray("items")) gear.add(e.getAsJsonObject().get("itemId").getAsInt());
        Set<String> priorities = new LinkedHashSet<>();
        for (JsonElement e : read("art/hd/equipment-priorities.json")) priorities.add(e.getAsString());
        Map<String, List<JsonObject>> byName = new TreeMap<>();
        for (JsonElement e : audited)
        {
            JsonObject item = e.getAsJsonObject();
            String name = item.get("name").getAsString();
            if (priorities.contains(name) || covered.contains(item.get("id").getAsInt()) || gear.contains(item.get("id").getAsInt()))
                byName.computeIfAbsent(name, k -> new ArrayList<>()).add(item);
        }
        StringBuilder html = new StringBuilder("<!doctype html><html lang='en'><meta charset='utf-8'>"
            + "<meta name='viewport' content='width=device-width,initial-scale=1'><title>Kawaii worn equipment</title>"
            + "<style>body{background:#241c2d;color:#f7e6d8;font:16px system-ui;margin:32px}h1,a{color:#efb6cf}"
            + "p{max-width:90ch;line-height:1.6}table{border-collapse:collapse;width:100%}td,th{text-align:left;padding:12px;border-bottom:1px solid #604c66}"
            + "th{background:#392b40}code{font-size:13px}.mapped{color:#b6dec5}.scroll{overflow-x:auto}</style>"
            + "<h1>Kawaii worn equipment coverage</h1><p>Cache evidence for popular gear and explicitly mapped equipment. "
            + "Mapped mesh surfaces use the extended HD renderer to texture explicit gear faces. Existing vanilla texture replacements are listed separately. "
            + "This is a coverage report, not an in-game preview. All entries still need logged-in visual review.</p><p>"
            + "Vanilla texture replacements also affect other models sharing those textures. Mesh surfaces target worn gear by item, body and mesh signature; exposed skin and hair remain unchanged. "
            + "Missing mappings below are not presented as completed redesigns.</p><p><a href='textures.html'>View source artwork</a> · "
            + "<a href='../equipment-audit.json'>Full cache audit (JSON)</a></p><p>")
            .append(audited.size()).append(" worn definitions inspected; ").append(covered.size())
            .append(" definitions have vanilla texture coverage; ").append(gear.size()).append(" have worn-mesh surface rules in the extended renderer.</p><div class='scroll'><table><thead><tr>"
            + "<th>Equipment / ID</th><th>Male model IDs</th><th>Female model IDs</th><th>Texture IDs (male / female)</th><th>Status</th>"
            + "</tr></thead><tbody>");
        for (List<JsonObject> entries : byName.values()) for (JsonObject item : entries)
        {
            JsonObject male = item.getAsJsonObject("male"), female = item.getAsJsonObject("female");
            boolean mapped = covered.contains(item.get("id").getAsInt());
            boolean mesh = gear.contains(item.get("id").getAsInt());
            boolean incomplete = false;
            for (JsonObject body : new JsonObject[]{male, female})
                incomplete |= body.getAsJsonArray("models").size() == 0 || body.getAsJsonArray("missingModels").size() != 0;
            boolean untextured = male.getAsJsonArray("textures").size() == 0 && female.getAsJsonArray("textures").size() == 0;
            String status = incomplete ? "Incomplete model evidence" : mesh ? "Gear mesh surfaces mapped — extended HD; in-game review pending"
                : mapped ? "Vanilla texture surfaces mapped; untextured faces unchanged"
                : untextured ? "Untextured — gear mesh artwork not authored yet" : "Textured — not explicitly verified in this pack";
            html.append("<tr><td>").append(escape(item.get("name").getAsString())).append(" <code>").append(item.get("id"))
                .append("</code></td><td><code>").append(male.get("models")).append("</code></td><td><code>")
                .append(female.get("models")).append("</code></td><td><code>").append(male.get("textures"))
                .append(" / ").append(female.get("textures")).append("</code></td><td class='").append(mapped || mesh ? "mapped" : "")
                .append("'>").append(status).append("</td></tr>");
        }
        html.append("</tbody></table></div><p>Priority names absent from this cache: ");
        List<String> absent = new ArrayList<>();
        for (String name : priorities) if (!byName.containsKey(name)) absent.add(name);
        html.append(escape(absent.isEmpty() ? "none" : String.join(", ", absent))).append(".</p></html>");
        Files.createDirectories(output.toAbsolutePath().getParent());
        Files.writeString(output, html);
        System.out.println("Equipment coverage report: " + output.toAbsolutePath());
    }

    private static JsonArray read(String path) throws Exception
    {
        return new JsonParser().parse(Files.readString(Path.of(path))).getAsJsonArray();
    }

    private static String escape(String value)
    {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
