param(
    [string]$AuditPath = 'build/creature-audit.json',
    [string]$NpcIdsPath = '../.kawaii-tools/NpcID.java'
)
$ErrorActionPreference = 'Stop'
# Reviewed source-color families, not a runtime classifier or a dominant-color heuristic.
$ids = @{}
Get-Content -LiteralPath $NpcIdsPath | ForEach-Object {
    if ($_ -match 'public static final int (\w+) = (\d+);') { $ids[[int]$Matches[2]] = $Matches[1] }
}
$furByModel = @{
    '[23889]' = @(8070,7690,7442,7566,5190,5198,5186)
    '[23893]' = @(4510,4515,4267,4391,4634,5190,5198,5186,5206)
    '[23895]' = @(3470,3346,3226,3350,5190,5198,5186)
    '[23896]' = @(4641,4517,4397,4521,4634,6466,6474,6457,6461)
    '[23890]' = @(4641,4517,4397,4521,4634,6466,6474,6457,6461)
    '[9610]' = @(8741)
    '[28272]' = @(8412,8404)
}
$rows = @(Get-Content -LiteralPath $AuditPath -Raw | ConvertFrom-Json | ForEach-Object {
    $npc = $_; $base = @(); $material = ''; $scale = 0.5
    if ($furByModel.ContainsKey($npc.models) -and $npc.name -in @('Cow','Cow calf','Rat','Dog')) {
        $base = $furByModel[$npc.models]; $material = 'KAWAII_CREATURE_FUR'
    }
    if ($npc.models -eq '[23905]' -and $npc.name -eq 'Chicken') {
        $base = @(6466,6474,6470); $material = 'KAWAII_CREATURE_FEATHERS'; $scale = 0.4
    }
    if ($npc.models -in @('[20290, 20291]','[20292, 20295, 20293]','[20292, 20295, 20294]') -and $npc.name -in @('Sheep','Ram')) {
        $base = @(99,115,90,103,123); $material = 'KAWAII_CREATURE_WOOL'; $scale = 0.65
    }
    if ($base.Count -gt 0) {
        if ($npc.missingModels.Count -gt 0 -or !$ids.ContainsKey([int]$npc.id)) { throw 'Incomplete target metadata' }
        $colors = @($base | ForEach-Object {
            $color = $_
            $npc.recolors.PSObject.Properties | ForEach-Object {
                if ([int]$_.Name -eq $color) { $color = [int]$_.Value }
            }
            $color
        } | Sort-Object -Unique)
        foreach ($color in $colors) {
            if ($color -notin $npc.colors.hsl) { throw "Missing color $color in NPC $($npc.id)" }
        }
        [pscustomobject][ordered]@{
            id = [int]$npc.id; gameval = $ids[[int]$npc.id]; family = $npc.name; models = $npc.models
            surfaces = @([ordered]@{material = $material; uvScale = $scale; colors = $colors})
        }
    }
})
if ($rows.Count -eq 0) { throw 'No reviewed creatures found' }
$rows | ConvertTo-Json -Depth 12 | Set-Content art/hd/creatures.json -Encoding UTF8
$rows | Group-Object family | Select-Object Name,Count
