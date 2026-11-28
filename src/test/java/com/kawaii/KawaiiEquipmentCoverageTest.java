package com.kawaii;

import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiEquipmentCoverageTest
{
    private JsonArray evidence() throws Exception
    {
        return new JsonParser().parse(Files.readString(Path.of("art/hd/equipment.json"))).getAsJsonArray();
    }
    private JsonArray materials() { return new JsonParser().parse("[{\"name\":\"FIRE_CAPE\",\"vanillaTextureIndex\":40},"
        + "{\"name\":\"INFERNAL_CAPE\",\"vanillaTextureIndex\":59},{\"name\":\"FROZEN_ABYSSAL_WHIP\",\"vanillaTextureIndex\":53},"
        + "{\"name\":\"LAVA\",\"vanillaTextureIndex\":31},{\"name\":\"MAGIC_STARS\",\"vanillaTextureIndex\":34}]").getAsJsonArray(); }
    private JsonObject mapping() throws Exception { return new JsonParser().parse(Files.readString(Path.of("art/hd/pack.json")))
        .getAsJsonObject().getAsJsonObject("replacements"); }

    @Test public void bothBodyModelsHaveEvidenceForEveryClaimedItem() throws Exception
    {
        JsonArray items = evidence();
        assertEquals(16, items.size());
        KawaiiEquipmentCoverage.validate(items, materials(), mapping());
    }

    @Test public void refusesChangedTextureIndexOrMissingFemaleModel() throws Exception
    {
        JsonArray items = evidence(); JsonObject mapping = mapping();
        items.get(0).getAsJsonObject().getAsJsonArray("surfaces").get(0).getAsJsonObject().addProperty("textureId", 99);
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(items, materials(), mapping));
        JsonArray incomplete = evidence();
        incomplete.get(0).getAsJsonObject().getAsJsonObject("female").add("models", new JsonArray());
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(incomplete, materials(), mapping));
    }

    @Test public void requiresFemaleFireMaxLiningAndRejectsInventedSurfaceCoverage() throws Exception
    {
        JsonArray items = evidence();
        JsonObject cape = null;
        for (JsonElement item : items)
            if (item.getAsJsonObject().get("id").getAsInt() == 13329) cape = item.getAsJsonObject();
        assertNotNull(cape);
        assertEquals(1, cape.getAsJsonObject("male").getAsJsonArray("textures").size());
        assertEquals(2, cape.getAsJsonObject("female").getAsJsonArray("textures").size());
        cape.getAsJsonArray("surfaces").remove(0); // texture 31, present only on the female model
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(items, materials(), mapping()));
        JsonArray invented = evidence();
        JsonObject extra = new JsonObject(); extra.addProperty("textureId", 34); extra.addProperty("material", "MAGIC_STARS");
        invented.get(0).getAsJsonObject().getAsJsonArray("surfaces").add(extra);
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(invented, materials(), mapping()));
    }

    @Test public void refusesMissingModelsOrAnUntexturedBody() throws Exception
    {
        JsonArray missing = evidence();
        missing.get(0).getAsJsonObject().getAsJsonObject("female").getAsJsonArray("missingModels").add(123);
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(missing, materials(), mapping()));
        JsonArray untextured = evidence();
        untextured.get(0).getAsJsonObject().getAsJsonObject("male").add("textures", new JsonArray());
        assertThrows(IOException.class, () -> KawaiiEquipmentCoverage.validate(untextured, materials(), mapping()));
    }
}
