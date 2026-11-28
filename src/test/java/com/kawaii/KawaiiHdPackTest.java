package com.kawaii;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class KawaiiHdPackTest
{
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void sharesIdenticalTextureBytesWithoutChangingMaterialProperties() throws Exception {
        Path pack = temp.newFolder("deduplicated").toPath();
        Path textures = Files.createDirectory(pack.resolve("textures"));
        byte[] original = new byte[]{1, 2, 3, 4};
        Files.write(textures.resolve("a.png"), original);
        Files.write(textures.resolve("b.png"), original);
        Files.write(textures.resolve("c.png"), new byte[]{5, 6});
        Files.writeString(pack.resolve("materials.json"),
            "[{\"name\":\"A\"},{\"name\":\"B\",\"brightness\":0.7,\"hasTransparency\":true},{\"name\":\"C\"}]");
        KawaiiHdPack.deduplicateTextures(pack);
        JsonArray result = new JsonParser().parse(Files.readString(pack.resolve("materials.json"))).getAsJsonArray();
        assertArrayEquals(original, Files.readAllBytes(textures.resolve("a.png")));
        assertFalse(Files.exists(textures.resolve("b.png")));
        assertTrue(Files.exists(textures.resolve("c.png")));
        JsonObject b = result.get(1).getAsJsonObject();
        assertEquals("a", b.get("texture").getAsString());
        assertEquals(0.7, b.get("brightness").getAsDouble(), 0);
        assertTrue(b.get("hasTransparency").getAsBoolean());
        assertEquals("a", new com.kawaii.hd.scene.materials.Material().name("B").texture("a").getTextureName());
        assertEquals("c", new com.kawaii.hd.scene.materials.Material().name("C").getTextureName());
    }

    private static final String MATERIALS = "[{\"name\":\"GRASS_1\",\"normalMap\":\"OLD_NORMAL\"},"
        + "{\"name\":\"WATER\",\"flowMap\":\"WATER_FLOW_MAP\",\"hasTransparency\":true}]";

    @Test
    public void preservesUnchangedMaterialsAndOriginalInput() throws Exception
    {
        JsonArray original = new JsonParser().parse(MATERIALS).getAsJsonArray();
        JsonArray merged = KawaiiHdPack.merge(original, replacements("grass.png"));
        assertEquals(original.get(1), merged.get(1));
        assertEquals("OLD_NORMAL", original.get(0).getAsJsonObject().get("normalMap").getAsString());
        JsonObject grass = merged.get(0).getAsJsonObject();
        assertTrue(grass.get("overrideBaseColor").getAsBoolean());
        assertTrue(grass.get("normalMap").isJsonNull());
        assertTrue(grass.get("displacementMap").isJsonNull());
    }

    @Test public void compactsIdenticalCustomSurfacesWithoutMergingRenderFlagsOrGroundNames() {
        JsonArray defs=new JsonParser().parse("[{\"name\":\"KAWAII_GEAR_A\"},{\"name\":\"KAWAII_NPC_A\"},"
            +"{\"name\":\"KAWAII_CUTOUT_A\",\"hasTransparency\":true},{\"name\":\"UPSTREAM\"}]").getAsJsonArray();
        JsonObject replacements=new JsonObject();
        for(String n:new String[]{"KAWAII_GEAR_A","KAWAII_NPC_A","KAWAII_CUTOUT_A","UPSTREAM"})replacements.addProperty(n,"same.png");
        var aliases=KawaiiHdPack.compactCustomMaterials(defs,replacements);
        assertEquals(java.util.Map.of("KAWAII_NPC_A","KAWAII_GEAR_A"),aliases);assertEquals(3,defs.size());
        JsonObject refs=new JsonParser().parse("{\"name\":\"KAWAII_NPC_A\",\"groundMaterial\":\"KAWAII_NPC_A\","
            +"\"materials\":[\"KAWAII_NPC_A\"],\"override\":{\"material\":\"KAWAII_NPC_A\"},"
            +"\"baseMaterial\":\"KAWAII_NPC_A\"}").getAsJsonObject();
        KawaiiHdPack.remapMaterials(refs,aliases);
        assertEquals("KAWAII_NPC_A",refs.get("name").getAsString());
        assertEquals("KAWAII_NPC_A",refs.get("groundMaterial").getAsString());
        assertEquals("KAWAII_GEAR_A",refs.getAsJsonArray("materials").get(0).getAsString());
        assertEquals("KAWAII_GEAR_A",refs.getAsJsonObject("override").get("material").getAsString());
        assertEquals("KAWAII_GEAR_A",refs.get("baseMaterial").getAsString());
    }

    @Test
    public void missingMaterialFailsInsteadOfPretendingThePackApplied()
    {
        JsonObject mapping = new JsonObject();
        mapping.addProperty("RENAMED_BY_HD", "grass.png");
        IOException error = assertThrows(IOException.class,
            () -> KawaiiHdPack.merge(new JsonParser().parse(MATERIALS).getAsJsonArray(), mapping));
        assertTrue(error.getMessage().contains("RENAMED_BY_HD"));
    }

    @Test public void matteEnvironmentFinishCapsInheritedGlareWithoutDimmingGearOrFire() throws Exception {
        JsonArray input=new JsonParser().parse("[{\"name\":\"HD_BRICK\"},{\"name\":\"BRIGHT\",\"parent\":\"HD_BRICK\",\"brightness\":3.25,\"specularStrength\":1.5},"
            +"{\"name\":\"DARK\",\"parent\":\"HD_BRICK\",\"brightness\":0.7},"
            +"{\"name\":\"CHILD\",\"parent\":\"BRIGHT\"},{\"name\":\"KAWAII_ARENA_TEST\"},"
            +"{\"name\":\"KAWAII_GEAR_TEST\"},{\"name\":\"FIRE_CAPE\",\"unlit\":true},{\"name\":\"WATER\"}]").getAsJsonArray();
        JsonObject replacements=new JsonObject();
        for(String name:new String[]{"HD_BRICK","KAWAII_ARENA_TEST","KAWAII_GEAR_TEST","FIRE_CAPE"})replacements.addProperty(name,"surface.png");
        JsonArray result=KawaiiHdPack.merge(input,replacements);
        assertEquals(.62,result.get(0).getAsJsonObject().get("brightness").getAsDouble(),.0001);
        assertEquals(.6572,result.get(1).getAsJsonObject().get("brightness").getAsDouble(),.0001);
        assertEquals(.434,result.get(2).getAsJsonObject().get("brightness").getAsDouble(),.0001);
        assertEquals(.6572,result.get(3).getAsJsonObject().get("brightness").getAsDouble(),.0001);
        assertEquals(.62,result.get(4).getAsJsonObject().get("brightness").getAsDouble(),.0001);
        for(int i=0;i<5;i++)assertTrue(result.get(i).getAsJsonObject().get("specularStrength").getAsDouble()<=.035);
        for(int i:new int[]{5,6})assertEquals(1,result.get(i).getAsJsonObject().get("brightness").getAsDouble(),0);
        assertEquals(input.get(7),result.get(7));
        assertEquals(3.25,input.get(1).getAsJsonObject().get("brightness").getAsDouble(),0);
    }

    @Test
    public void animatedEquipmentKeepsScrollFlowAndEmissiveBehavior() throws Exception
    {
        JsonArray original = new JsonParser().parse("[{\"name\":\"FIRE_CAPE\",\"vanillaTextureIndex\":40,"
            + "\"flowMap\":\"LAVA_FLOW_MAP\",\"flowMapStrength\":0.05,\"scrollSpeed\":[0,0.33333334],\"unlit\":true}]").getAsJsonArray();
        JsonObject mapping = new JsonObject(); mapping.addProperty("FIRE_CAPE", "storybook-fire-cape.png");
        JsonObject result = KawaiiHdPack.merge(original, mapping).get(0).getAsJsonObject();
        for (String field : new String[]{"vanillaTextureIndex", "flowMap", "flowMapStrength", "scrollSpeed", "unlit"})
            assertEquals(original.get(0).getAsJsonObject().get(field), result.get(field));
    }

    @Test
    public void removesChildDetailMapsAndPreservesFabricDyes() throws Exception
    {
        JsonArray original = new JsonParser().parse("[{\"name\":\"GRASS_1\"},"
            + "{\"name\":\"CHILD\",\"parent\":\"GRASS_1\",\"normalMap\":\"GRIT\",\"overrideBaseColor\":true}]").getAsJsonArray();
        JsonObject mapping = replacements("grass.png");
        JsonArray merged = KawaiiHdPack.merge(original, mapping);
        assertTrue(merged.get(1).getAsJsonObject().get("normalMap").isJsonNull());
        JsonArray preserve = new JsonArray();
        preserve.add("GRASS_1");
        KawaiiHdPack.applyBaseColorPolicy(merged, mapping, preserve);
        for (var element : merged) assertFalse(element.getAsJsonObject().get("overrideBaseColor").getAsBoolean());
        assertTrue(original.get(1).getAsJsonObject().get("overrideBaseColor").getAsBoolean());
    }

    @Test
    public void inheritedMaterialCannotSilentlyUseItsParentsTexture()
    {
        JsonArray materials = new JsonParser().parse("[{\"name\":\"GRASS_1\",\"parent\":\"BASE\"}]").getAsJsonArray();
        assertThrows(IOException.class, () -> KawaiiHdPack.merge(materials, replacements("grass.png")));
    }

    @Test
    public void preparesCompleteFallbackSetAndBindsNewPngWithoutEditingJar() throws Exception
    {
        Path art = art("grass.png");
        Path jar = archive("water.png", true);
        byte[] jarBefore = Files.readAllBytes(jar);
        Path output = KawaiiHdPack.prepare(jar, art, temp.newFolder("build").toPath());
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(output.resolve("textures/water.png")));
        assertArrayEquals(Files.readAllBytes(art.resolve("grass.png")), Files.readAllBytes(output.resolve("textures/grass_1.png")));
        assertArrayEquals(jarBefore, Files.readAllBytes(jar));
        assertFalse(Files.exists(output.resolve("TextureManager.class")));
        JsonObject report = new JsonParser().parse(Files.readString(output.resolve("coverage.json"))).getAsJsonObject();
        assertEquals(1, report.get("replacementMaterials").getAsInt());
        assertEquals(64, report.get("sourceHdSha256").getAsString().length());
        JsonArray materials = new JsonParser().parse(Files.readString(output.resolve("materials.json"))).getAsJsonArray();
        assertTrue(materials.get(0).getAsJsonObject().get("normalMap").isJsonNull());
    }

    @Test
    public void unsupportedHdFailsBeforeStartingTheClient() throws Exception
    {
        Path art = art("grass.png");
        Path jar = archive("water.png", false);
        assertThrows(IOException.class, () -> KawaiiHdPack.prepare(jar, art, temp.newFolder("build").toPath()));
    }

    @Test
    public void refusesPathsOutsidePack() throws Exception
    {
        Path art = art("../outside.png");
        Path jar = archive("water.png", true);
        assertThrows(IOException.class, () -> KawaiiHdPack.prepare(jar, art, temp.newFolder("build").toPath()));
    }

    @Test
    public void refusesArchiveTraversal() throws Exception
    {
        Path art = art("grass.png");
        Path jar = archive("../../escape.txt", true);
        assertThrows(IOException.class, () -> KawaiiHdPack.prepare(jar, art, temp.newFolder("build").toPath()));
        assertFalse(Files.exists(temp.getRoot().toPath().resolve("escape.txt")));
    }

    @Test
    public void refusesTransparentOpaqueSurfaceAsset() throws Exception
    {
        Path art = art("grass.png");
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), "png", art.resolve("grass.png").toFile());
        Path jar = archive("water.png", true);
        IOException error = assertThrows(IOException.class,
            () -> KawaiiHdPack.prepare(jar, art, temp.newFolder("build").toPath()));
        assertTrue(error.getMessage().contains("transparency"));
    }

    private Path art(String filename) throws Exception
    {
        Path art = temp.newFolder("art").toPath();
        JsonObject manifest = new JsonObject();
        manifest.addProperty("schema", 1);
        manifest.add("replacements", replacements(filename));
        Files.writeString(art.resolve("pack.json"), manifest.toString());
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", art.resolve("grass.png").toFile());
        return art;
    }

    @Test
    public void cutoutValidationRejectsFakeTransparencyAndEmptyImages() throws Exception
    {
        Path file = temp.newFile("leaves.png").toPath();
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "png", file.toFile());
        assertThrows(IOException.class, () -> KawaiiHdPack.validateImage(file, true));
        BufferedImage cutout = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(cutout, "png", file.toFile());
        assertThrows(IOException.class, () -> KawaiiHdPack.validateImage(file, true));
        cutout.setRGB(20, 20, 0xFF90B68D);
        ImageIO.write(cutout, "png", file.toFile());
        KawaiiHdPack.validateImage(file, true);
        assertThrows(IOException.class, () -> KawaiiHdPack.validateImage(file, false));
    }

    @Test
    public void cutoutPolicyUsesNewLeafSilhouettesIncludingInheritedShadows() throws Exception
    {
        JsonArray materials = new JsonParser().parse("[{\"name\":\"LEAVES\",\"hasTransparency\":true,\"doubleSidedFaces\":true},"
            + "{\"name\":\"CHILD\",\"parent\":\"LEAVES\",\"shadowAlphaMap\":\"OLD_SHAPE\"},"
            + "{\"name\":\"STONE\"}]").getAsJsonArray();
        KawaiiHdPack.applyCutoutPolicy(materials, java.util.Set.of("LEAVES"));
        assertTrue(materials.get(1).getAsJsonObject().get("shadowAlphaMap").isJsonNull());
        assertTrue(materials.get(0).getAsJsonObject().get("doubleSidedFaces").getAsBoolean());
        assertFalse(materials.get(2).getAsJsonObject().has("shadowAlphaMap"));
        assertThrows(IOException.class, () -> KawaiiHdPack.applyCutoutPolicy(materials, java.util.Set.of("STONE")));
    }

    private Path archive(String assetName, boolean supported) throws Exception
    {
        Path jar = temp.newFile("hd.jar").toPath();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar)))
        {
            put(zip, "com/kawaii/hd/scene/materials.json", MATERIALS.getBytes(StandardCharsets.UTF_8));
            put(zip, "com/kawaii/hd/scene/TextureManager.class", (supported ? "kawaii.hd.texture-path" : "old-api").getBytes(StandardCharsets.UTF_8));
            put(zip, "com/kawaii/hd/scene/MaterialManager.class", "kawaii.hd.materials-path".getBytes(StandardCharsets.UTF_8));
            put(zip, "com/kawaii/hd/scene/textures/" + assetName, new byte[]{1, 2, 3});
        }
        return jar;
    }

    private static void put(ZipOutputStream zip, String name, byte[] data) throws Exception
    {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }

    private static JsonObject replacements(String filename)
    {
        JsonObject replacements = new JsonObject();
        replacements.addProperty("GRASS_1", filename);
        return replacements;
    }
}
