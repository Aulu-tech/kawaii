package com.kawaii;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/** Build-time pack compiler. Excluded from the plugin JAR. */
public final class KawaiiHdPack
{
    private static final String ROOT = "com/kawaii/hd/scene/";
    private static final Gson JSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();

    private KawaiiHdPack() { }

    public static void main(String[] args) throws Exception
    {
        Path result = prepare(configuredJar(), Path.of(System.getProperty("kawaii.artDir", "art/hd")),
            Path.of(System.getProperty("kawaii.packDir", "build/hd-pack")));
        deduplicateTextures(result);
        System.out.println("Kawaii texture pack prepared.");
    }

    /** Share byte-identical PNGs without merging materials or changing image data. */
    static void deduplicateTextures(Path pack) throws IOException {
        Path textures = pack.resolve("textures");
        Map<String, String> byHash = new HashMap<>();
        Map<String, String> aliases = new HashMap<>();
        try (Stream<Path> files = Files.list(textures)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".png")).sorted()::iterator) {
                String name = file.getFileName().toString();
                name = name.substring(0, name.length() - 4);
                String first = byHash.putIfAbsent(sha256(file), name);
                if (first != null) aliases.put(name, first);
            }
        }
        Path definitions = pack.resolve("materials.json");
        JsonArray materials = new JsonParser().parse(Files.readString(definitions)).getAsJsonArray();
        Set<String> replaced = new HashSet<>();
        for (JsonElement entry : materials) {
            JsonObject material = entry.getAsJsonObject();
            String name = material.get("name").getAsString().toLowerCase(java.util.Locale.ROOT);
            if (aliases.containsKey(name)) {
                material.addProperty("texture", aliases.get(name));
                replaced.add(name);
            }
        }
        Files.writeString(definitions, JSON.toJson(materials));
        for (String name : replaced) Files.delete(textures.resolve(name + ".png"));
    }

    static Path configuredJar() throws IOException
    {
        String explicit = System.getProperty("kawaii.hdJar");
        if (explicit != null) return Path.of(explicit);
        throw new IOException("Supply the embedded renderer JAR with -Dkawaii.hdJar.");
    }

    static Path prepare(Path jar, Path art, Path build) throws IOException
    {
        art = art.toAbsolutePath().normalize();
        JsonObject manifest;
        try (var reader = Files.newBufferedReader(art.resolve("pack.json")))
        {
            manifest = new JsonParser().parse(reader).getAsJsonObject();
        }
        if (manifest.get("schema").getAsInt() != 1) throw new IOException("Unsupported Kawaii pack schema");
        JsonObject replacements = manifest.getAsJsonObject("replacements");
        if (replacements == null || replacements.size() == 0) throw new IOException("Empty texture pack");
        Set<String> cutouts = new HashSet<>();
        if (manifest.has("alphaCutoutMaterials")) for (JsonElement name : manifest.getAsJsonArray("alphaCutoutMaterials"))
        {
            if (!replacements.has(name.getAsString()) || !cutouts.add(name.getAsString()))
                throw new IOException("Invalid cutout material: " + name);
        }
        Map<String, Path> sources = new HashMap<>();
        Map<Path, Boolean> imageModes = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : replacements.entrySet())
        {
            if (!entry.getKey().matches("[A-Z][A-Z0-9_]*")) throw new IOException("Invalid material name");
            String filename = entry.getValue().getAsString();
            if (!filename.matches("[a-z0-9-]+\\.png")) throw new IOException("Invalid texture filename: " + filename);
            Path source = art.resolve(filename).normalize();
            if (!source.startsWith(art) || !Files.isRegularFile(source)) throw new IOException("Missing texture: " + filename);
            boolean cutout = cutouts.contains(entry.getKey());
            Boolean previousMode = imageModes.putIfAbsent(source, cutout);
            if (previousMode == null) validateImage(source, cutout);
            else if (previousMode != cutout) throw new IOException("Texture used as both opaque and cutout: " + filename);
            sources.put(entry.getKey(), source);
        }
        try (ZipFile zip = new ZipFile(jar.toFile()))
        {
            requireProperty(zip, ROOT + "TextureManager.class", "kawaii.hd.texture-path");
            requireProperty(zip, ROOT + "MaterialManager.class", "kawaii.hd.materials-path");
            JsonArray materials;
            ZipEntry entry = zip.getEntry(ROOT + "materials.json");
            if (entry == null) throw new IOException("117 HD material schema is unsupported by this pack");
            try (var reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8))
            {
                materials = new JsonParser().parse(reader).getAsJsonArray();
            }
            JsonArray definitions = KawaiiNpcPack.addMaterials(materials, manifest.getAsJsonArray("customMaterials"));
            JsonArray merged = merge(definitions, replacements);
            applyBaseColorPolicy(merged, replacements, manifest.getAsJsonArray("preserveBaseColors"));
            applyCutoutPolicy(merged, cutouts);
            JsonArray equipment = new JsonArray();
            if (manifest.has("equipmentCoverage"))
            {
                String filename = manifest.get("equipmentCoverage").getAsString();
                if (!filename.matches("[a-z0-9-]+\\.json")) throw new IOException("Invalid equipment coverage filename");
                try (var reader = Files.newBufferedReader(art.resolve(filename)))
                {
                    equipment = new JsonParser().parse(reader).getAsJsonArray();
                }
                KawaiiEquipmentCoverage.validate(equipment, definitions, replacements);
            }
            JsonObject playerGear = null;
            if (manifest.has("playerEquipment"))
            {
                requireProperty(zip, ROOT + "PlayerEquipmentOverrides.class", "kawaii.hd.equipment-overrides-path");
                String filename = manifest.get("playerEquipment").getAsString();
                if (!filename.matches("[a-z0-9-]+\\.json")) throw new IOException("Invalid player equipment filename");
                playerGear = new JsonParser().parse(Files.readString(art.resolve(filename))).getAsJsonObject();
                KawaiiPlayerGearPack.validate(playerGear, replacements);
            }
            JsonArray npcTargets = new JsonArray();
            JsonArray models = null;
            if (manifest.has("npcPalettes") || manifest.has("npcPaletteFiles"))
            {
                requireProperty(zip, ROOT + "ModelOverrideManager.class", "kawaii.hd.model-overrides-path");
                requireProperty(zip, "com/kawaii/hd/scene/model_overrides/ModelOverride.class", "matchUnlitFaceColors");
                JsonArray files = new JsonArray();
                if (manifest.has("npcPalettes")) files.add(manifest.get("npcPalettes"));
                if (manifest.has("npcPaletteFiles")) files.addAll(manifest.getAsJsonArray("npcPaletteFiles"));
                for (JsonElement file : files)
                {
                    String filename = file.getAsString();
                    if (!filename.matches("[a-z0-9-]+\\.json")) throw new IOException("Invalid NPC palette filename");
                    try (var reader = Files.newBufferedReader(art.resolve(filename)))
                    {
                        npcTargets.addAll(new JsonParser().parse(reader).getAsJsonArray());
                    }
                }
                validateNpcMaterials(npcTargets, replacements);
                ZipEntry modelEntry = zip.getEntry(ROOT + "model_overrides.json");
                if (modelEntry == null) throw new IOException("117 HD model overrides are missing");
                try (var reader = new InputStreamReader(zip.getInputStream(modelEntry), StandardCharsets.UTF_8))
                {
                    models = KawaiiNpcPack.merge(new JsonParser().parse(reader).getAsJsonArray(), npcTargets);
                }
            }
            KawaiiArenaPack.Result arenas = null;
            if (manifest.has("arenas")) {
                requireProperty(zip, ROOT + "ModelOverrideManager.class", "kawaii.hd.model-overrides-path");
                requireProperty(zip, ROOT + "TileOverrideManager.class", "kawaii.hd.tile-overrides-path");
                requireProperty(zip, ROOT + "GroundMaterialManager.class", "kawaii.hd.ground-materials-path");
                String filename=manifest.get("arenas").getAsString();
                if(!filename.matches("[a-z0-9-]+\\.json")) throw new IOException("Invalid arena filename");
                JsonObject plan=new JsonParser().parse(Files.readString(art.resolve(filename))).getAsJsonObject();
                if(models==null) models=readSceneJson(zip,"model_overrides.json").getAsJsonArray();
                arenas=KawaiiArenaPack.merge(plan,models,readSceneJson(zip,"tile_overrides.json").getAsJsonArray(),
                    readSceneJson(zip,"ground_materials.json").getAsJsonArray(),readSceneJson(zip,"areas.json").getAsJsonArray(),
                    readSceneJson(zip,"gamevals.json").getAsJsonObject(),replacements);
                models=arenas.models;
            }
            Map<String,String> materialAliases = compactCustomMaterials(merged, replacements);
            remapMaterials(merged, materialAliases);
            remapMaterials(models, materialAliases);
            remapMaterials(playerGear, materialAliases);
            if (arenas != null) remapMaterials(arenas.grounds, materialAliases);
            Files.createDirectories(build);
            // An isolated fresh directory prevents stale textures from an older HD build.
            Path output = Files.createTempDirectory(build.toAbsolutePath(), "session-");
            Path textures = Files.createDirectory(output.resolve("textures"));
            int fallbackCount = 0;
            var entries = zip.entries();
            while (entries.hasMoreElements())
            {
                ZipEntry asset = entries.nextElement();
                String prefix = ROOT + "textures/";
                if (asset.isDirectory() || !asset.getName().startsWith(prefix)) continue;
                String basename = asset.getName().substring(prefix.length());
                // Only direct files in HD's texture directory; never extract arbitrary ZIP paths/code.
                if (!basename.matches("[A-Za-z0-9_.-]+") || basename.equals(".") || basename.equals(".."))
                    throw new IOException("Unsafe texture entry in HD archive: " + basename);
                try (InputStream stream = zip.getInputStream(asset))
                {
                    Files.copy(stream, textures.resolve(basename));
                }
                fallbackCount++;
            }
            if (fallbackCount == 0) throw new IOException("117 HD archive contains no fallback textures");
            for (Map.Entry<String, Path> source : sources.entrySet())
                Files.copy(source.getValue(), textures.resolve(source.getKey().toLowerCase(java.util.Locale.ROOT) + ".png"),
                    StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(output.resolve("materials.json"), JSON.toJson(merged));
            if (models != null) Files.writeString(output.resolve("model_overrides.json"), JSON.toJson(models));
            if (playerGear != null) Files.writeString(output.resolve("player-equipment.json"), playerGear.toString());
            if (arenas != null) {
                Files.writeString(output.resolve("tile_overrides.json"),JSON.toJson(arenas.tiles));
                Files.writeString(output.resolve("ground_materials.json"),JSON.toJson(arenas.grounds));
                Files.writeString(output.resolve("arena-coverage.json"),JSON.toJson(arenas.coverage));
            }
            JsonObject report = new JsonObject();
            report.addProperty("sourceHdSha256", sha256(jar));
            report.addProperty("fallbackFiles", fallbackCount);
            report.addProperty("replacementMaterials", replacements.size());
            report.addProperty("packedMaterialDefinitions", merged.size());
            report.add("materialAliases", JSON.toJsonTree(materialAliases));
            report.addProperty("alphaCutoutMaterials", cutouts.size());
            report.add("replacements", replacements.deepCopy());
            JsonObject materialCoverage = KawaiiMaterialCoverage.audit(definitions, replacements);
            report.add("materialCoverage", materialCoverage);
            long goblins = 0;
            for (JsonElement npc : npcTargets) if (npc.getAsJsonObject().get("gameval").getAsString().startsWith("GOBLIN_")) goblins++;
            report.addProperty("goblinDefinitions", goblins);
            report.addProperty("npcDefinitions", npcTargets.size());
            report.addProperty("verifiedEquipmentDefinitions", equipment.size());
            report.addProperty("playerEquipmentBodyRules", playerGear == null ? 0 : playerGear.getAsJsonArray("items").size());
            report.add("equipmentTextureCoverage", equipment.deepCopy());
            report.add("npcPalettes", npcTargets.deepCopy());
            if (arenas != null) report.add("arenas",arenas.coverage);
            report.addProperty("scope", "World textures, NPC palettes, and explicit worn-gear mesh surfaces using the extended HD renderer. Remaining gear and player skin/hair are unchanged. Logged-in acceptance pending.");
            Files.writeString(output.resolve("coverage.json"), JSON.toJson(report));
            int gaps = materialCoverage.getAsJsonArray("conditionalReplacementGaps").size();
            if (gaps > 0)
                System.out.println("Kawaii coverage: " + gaps + " HD/seasonal branches still bypass artwork; see coverage.json.");
            Files.writeString(build.resolve("last-pack.txt"), output.toString());
            return output;
        }
    }

    // Reuse identical custom surfaces instead of exhausting the GPU's 64 KiB material UBO.
    // Upstream definitions and custom surfaces with different render properties stay distinct.
    static Map<String,String> compactCustomMaterials(JsonArray materials, JsonObject replacements) {
        Map<JsonObject,String> canonical = new HashMap<>();
        Map<String,String> aliases = new HashMap<>();
        for (int pass=0;pass<2;pass++) for (JsonElement e:materials) {
            JsonObject m=e.getAsJsonObject();String name=m.get("name").getAsString();
            if (!name.startsWith("KAWAII_") || !replacements.has(name) || m.has("parent")) continue;
            if (name.startsWith("KAWAII_GEAR_") != (pass==0)) continue;
            JsonObject signature=m.deepCopy();signature.remove("name");
            signature.add("sourceArtwork",replacements.get(name));
            String previous=canonical.putIfAbsent(signature,name);
            if (previous!=null) aliases.put(name,previous);
        }
        for (int i=materials.size()-1;i>=0;i--)
            if (aliases.containsKey(materials.get(i).getAsJsonObject().get("name").getAsString())) materials.remove(i);
        return aliases;
    }

    static void remapMaterials(JsonElement element, Map<String,String> aliases) {
        if (element==null || element.isJsonNull()) return;
        if (element.isJsonArray()) {for (JsonElement child:element.getAsJsonArray()) remapMaterials(child,aliases);return;}
        if (!element.isJsonObject()) return;
        JsonObject object=element.getAsJsonObject();
        for (Map.Entry<String,JsonElement> field:object.entrySet()) {
            JsonElement value=field.getValue();
            if (Set.of("material","baseMaterial","textureMaterial","parent").contains(field.getKey())
                && value.isJsonPrimitive() && aliases.containsKey(value.getAsString()))
                field.setValue(new com.google.gson.JsonPrimitive(aliases.get(value.getAsString())));
            else if (field.getKey().equals("materials") && value.isJsonArray()) {
                JsonArray list=value.getAsJsonArray();
                for(int i=0;i<list.size();i++) {
                    JsonElement child=list.get(i);
                    if(child.isJsonPrimitive() && aliases.containsKey(child.getAsString()))
                        list.set(i,new com.google.gson.JsonPrimitive(aliases.get(child.getAsString())));
                    else remapMaterials(child,aliases);
                }
            } else remapMaterials(value,aliases);
        }
    }

    private static JsonElement readSceneJson(ZipFile zip,String filename) throws IOException {
        ZipEntry entry=zip.getEntry(ROOT+filename);
        if(entry==null) throw new IOException("HD arena input missing: "+filename);
        try(var reader=new InputStreamReader(zip.getInputStream(entry),StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader);
        }
    }

    static JsonArray merge(JsonArray materials, JsonObject replacements) throws IOException
    {
        JsonArray result = materials.deepCopy();
        Set<String> found = new HashSet<>();
        for (JsonElement element : result)
        {
            JsonObject material = element.getAsJsonObject();
            String name = material.get("name").getAsString();
            if (!replacements.has(name)) continue;
            if (material.has("parent")) throw new IOException("Replacement must target a root material: " + name);
            found.add(name);
            // Original painted colors replace the surface. No inherited vanilla tint or
            // mismatched gritty normal/displacement detail should be layered on top.
            material.addProperty("overrideBaseColor", true);
            material.addProperty("brightness", 1.0);
            material.addProperty("specularStrength", 0.12);
            material.addProperty("specularGloss", 20.0);
            for (String map : new String[]{"normalMap", "displacementMap", "roughnessMap", "ambientOcclusionMap"})
                material.add(map, JsonNull.INSTANCE);
        }
        Set<String> missing = new HashSet<>(replacements.keySet());
        missing.removeAll(found);
        if (!missing.isEmpty()) throw new IOException("HD version has incompatible material names: " + missing);
        // Child definitions may add their own detail maps, overriding the cleaned root.
        Map<String, JsonObject> index = new HashMap<>();
        for (JsonElement e : result) index.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
        for (Map.Entry<String, JsonObject> entry : index.entrySet())
            if (replacements.has(KawaiiMaterialCoverage.textureOwner(entry.getKey(), index)))
                for (String map : new String[]{"normalMap", "displacementMap", "roughnessMap", "ambientOcclusionMap"})
                    entry.getValue().add(map, JsonNull.INSTANCE);
        applyEnvironmentFinish(result, replacements);
        return result;
    }

    private static void applyEnvironmentFinish(JsonArray materials, JsonObject replacements) throws IOException {
        Map<String,JsonObject> original=new HashMap<>();
        for(JsonElement e:materials) {
            JsonObject m=e.getAsJsonObject();original.put(m.get("name").getAsString(),m.deepCopy());
        }
        for(JsonElement e:materials) {
            JsonObject material=e.getAsJsonObject();String name=material.get("name").getAsString();
            String root=KawaiiMaterialCoverage.textureOwner(name,original);
            if(!replacements.has(root) || (root.startsWith("KAWAII_") && !root.startsWith("KAWAII_ARENA_"))) continue;
            JsonObject owner=original.get(root);
            // Emissive fire/cape effects keep their original behaviour.
            if(owner.has("unlit") && owner.get("unlit").getAsBoolean()) continue;
            double brightness=inheritedNumber(name,"brightness",original,1);
            // HD's old bright variants (e.g. brick at 3.25x) overwhelm the pale artwork.
            // Retain dark variants, but bound bright variants and use a matte scene finish.
            material.addProperty("brightness",.62*Math.min(1.06,brightness));
            material.addProperty("specularStrength",Math.min(.035,inheritedNumber(name,"specularStrength",original,.12)));
            material.addProperty("specularGloss",16.0);
        }
    }

    private static double inheritedNumber(String name,String field,Map<String,JsonObject> materials,double fallback) {
        Set<String> visited=new HashSet<>();
        while(visited.add(name)) {
            JsonObject m=materials.get(name);if(m==null)break;
            if(m.has(field) && !m.get(field).isJsonNull())return m.get(field).getAsDouble();
            if(!m.has("parent"))break;name=m.get("parent").getAsString();
        }
        return fallback;
    }

    static void validateNpcMaterials(JsonArray targets, JsonObject replacements) throws IOException
    {
        // Run the schema validator before publishing any generated pack files.
        JsonArray surfacesOnly=targets.deepCopy();
        for(JsonElement target:surfacesOnly) target.getAsJsonObject().remove("upstreamRules");
        JsonArray rules = KawaiiNpcPack.merge(new JsonArray(), surfacesOnly);
        for (JsonElement rule : rules)
            for (JsonElement part : rule.getAsJsonObject().getAsJsonArray("colorOverrides"))
            {
                String material = part.getAsJsonObject().get("material").getAsString();
                if (!replacements.has(material)) throw new IOException("NPC surface references an unmapped material: " + material);
            }
    }

    static void applyBaseColorPolicy(JsonArray materials, JsonObject replacements, JsonArray preserve) throws IOException
    {
        if (preserve == null) return;
        Set<String> names = new HashSet<>();
        for (JsonElement name : preserve)
        {
            if (!replacements.has(name.getAsString())) throw new IOException("Color policy targets an unmapped material: " + name);
            names.add(name.getAsString());
        }
        Map<String, JsonObject> index = new HashMap<>();
        for (JsonElement e : materials) index.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
        for (Map.Entry<String, JsonObject> entry : index.entrySet())
            if (names.contains(KawaiiMaterialCoverage.textureOwner(entry.getKey(), index)))
                entry.getValue().addProperty("overrideBaseColor", false);
    }

    private static void requireProperty(ZipFile zip, String name, String property) throws IOException
    {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null) throw new IOException("Unsupported HD version: " + name);
        try (InputStream in = zip.getInputStream(entry))
        {
            if (!new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains(property))
                throw new IOException("Installed 117 HD does not support " + property);
        }
    }

    static void applyCutoutPolicy(JsonArray materials, Set<String> cutouts) throws IOException
    {
        Map<String, JsonObject> index = new HashMap<>();
        for (JsonElement e : materials) index.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
        for (String name : cutouts)
        {
            JsonObject material = index.get(name);
            if (material == null || !material.has("hasTransparency") || !material.get("hasTransparency").getAsBoolean())
                throw new IOException("Cutout artwork requires an existing transparent material: " + name);
        }
        for (Map.Entry<String, JsonObject> e : index.entrySet())
            if (cutouts.contains(KawaiiMaterialCoverage.textureOwner(e.getKey(), index)))
            {
                e.getValue().addProperty("hasTransparency", true);
                // Old silhouettes would cast shadows shaped like the previous leaf art.
                e.getValue().add("shadowAlphaMap", JsonNull.INSTANCE);
            }
    }

    static void validateImage(Path source, boolean cutout) throws IOException
    {
        BufferedImage image = ImageIO.read(source.toFile());
        if (image == null || image.getWidth() < 64 || image.getWidth() != image.getHeight())
            throw new IOException("Expected a square texture, at least 64px: " + source.getFileName());
        boolean clear = false, visible = false;
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
            {
                int alpha = image.getRGB(x, y) >>> 24;
                clear |= alpha == 0;
                visible |= alpha >= 128;
                if (!cutout && alpha != 255)
                    throw new IOException("Opaque surface texture contains transparency: " + source.getFileName());
            }
        if (cutout && (!clear || !visible))
            throw new IOException("Cutout texture needs visible artwork and real transparent gaps: " + source.getFileName());
    }

    private static String sha256(Path file) throws IOException
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = Files.newInputStream(file))
            {
                byte[] buffer = new byte[65536];
                for (int count; (count = input.read(buffer)) != -1;) digest.update(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
