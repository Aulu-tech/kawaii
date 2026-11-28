package com.kawaii;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;
import static org.junit.Assert.*;

public class KawaiiMaterialCoverageTest
{
    private static JsonArray materials(String text)
    {
        return new JsonParser().parse(text.replace('\'', '"')).getAsJsonArray();
    }

    private static JsonObject mapping(String... names)
    {
        JsonObject mapping = new JsonObject();
        for (String name : names) mapping.addProperty(name, "art.png");
        return mapping;
    }

    @Test
    public void detectsHdBranchThatWouldBypassVanillaArtwork()
    {
        JsonObject report = KawaiiMaterialCoverage.audit(materials("[{'name':'BRICK'},"
            + "{'name':'HD_BRICK','materialsToReplace':['BRICK'],'replacementCondition':'modelTextures'}]"), mapping("BRICK"));
        JsonArray gaps = report.getAsJsonArray("conditionalReplacementGaps");
        assertEquals(1, gaps.size());
        assertEquals("HD_BRICK", gaps.get(0).getAsJsonObject().get("material").getAsString());
    }

    @Test
    public void tracksSeasonalChainsAndInheritedTextureOwners()
    {
        JsonArray materials = materials("[{'name':'ROOF'},{'name':'HD_ROOF','materialsToReplace':['ROOF']},"
            + "{'name':'DARK_HD_ROOF','parent':'HD_ROOF'},"
            + "{'name':'SNOW_ROOF','materialsToReplace':['DARK_HD_ROOF']}]");
        JsonObject report = KawaiiMaterialCoverage.audit(materials, mapping("ROOF", "HD_ROOF"));
        assertEquals("HD_ROOF", report.getAsJsonObject("inheritedReplacements").get("DARK_HD_ROOF").getAsString());
        assertEquals("SNOW_ROOF", report.getAsJsonArray("conditionalReplacementGaps").get(0).getAsJsonObject().get("material").getAsString());
        assertEquals(0, KawaiiMaterialCoverage.audit(materials, mapping("ROOF", "HD_ROOF", "SNOW_ROOF"))
            .getAsJsonArray("conditionalReplacementGaps").size());
    }

    @Test
    public void leavesUnrelatedWaterAndDataMapsInRemainingDefinitions()
    {
        JsonObject report = KawaiiMaterialCoverage.audit(materials("[{'name':'GRASS'},{'name':'WATER'},"
            + "{'name':'WATER_NORMAL'}]"), mapping("GRASS"));
        assertEquals(2, report.getAsJsonArray("remainingDefinitions").size());
        assertEquals(0, report.getAsJsonArray("conditionalReplacementGaps").size());
    }

    @Test
    public void cyclicParentsFailInsteadOfHanging()
    {
        assertThrows(IllegalArgumentException.class, () -> KawaiiMaterialCoverage.audit(
            materials("[{'name':'A','parent':'B'},{'name':'B','parent':'A'}]"), mapping("A")));
    }
}
