$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $base='hd-integration/src/main/resources/com/kawaii/hd/scene'
    $models=Get-Content "$base/model_overrides.json" -Raw | ConvertFrom-Json
    $tiles=Get-Content "$base/tile_overrides.json" -Raw | ConvertFrom-Json
    $gamevals=Get-Content "$base/gamevals.json" -Raw | ConvertFrom-Json
    $patches=@()
    foreach($rule in $models) {
        if(!$rule.objectIds -or $rule.npcIds -or $rule.projectileIds -or $rule.graphicsObjectIds) { continue }
        if($rule.baseMaterial -notmatch '^(STONE|SMOOTH_STONE|ROCK|GRUNGE|MARBLE|CARPET|BLANK)') { continue }
        $zone=$null; $material=$null
        if($rule.description -match '^COX_|^Raids - Tar Swamp') { $zone='Chambers of Xeric'; $material='CRYSTAL' }
        elseif($rule.description -match '^Theatre of Blood -' -and $rule.description -notmatch 'Web Platform') { $zone='Theatre of Blood'; $material='ROSE' }
        elseif($rule.description -match '^ToA -' -and $rule.description -match 'Wall|Pillar|Floor Tiles|Entrance|Exit|Statue|pottery|Debris|Burial Chamber' -and $rule.description -notmatch 'golden symbols|Chest') { $zone='Tombs of Amascut'; $material='LOTUS' }
        elseif($rule.description -match '^God Wars Dungeon -') { $zone='God Wars Dungeon'; $material='CRYSTAL' }
        elseif($rule.description -match '^Ungael -') { $zone='Vorkath / Ungael'; $material='CRYSTAL' }
        elseif($rule.description -match '^Nightmare of Ashihama - (Arena Floor|Marble Supports|Torii Gates)$') { $zone='Nightmare'; $material='ROSE' }
        if($zone) { $patches += [ordered]@{zone=$zone; expected=$rule; material="KAWAII_ARENA_$material"} }
    }
    $newIds=@($gamevals.objects.PSObject.Properties | Where-Object { $_.Name -match '^RAIDS_WALL_(1|2|TOP_CORNER_INNER|TOP_CORNER_OUTER|TOP_EDGE|TOP_FILLED|TOP_PLANE|TOP_DOOR)$' } | ForEach-Object { $_.Name })
    if($newIds.Count -ne 8) { throw 'Review Chambers wall gamevals after HD update' }
    $tileNames=@('TOA_BOSS_ENTRANCE_FLOOR_PATTERN','TOA_DISABLE_BLENDING_LOOT_ROOM_CHEST_PLATFORM','TOA_DISABLE_BLENDING_LOOT_ROOM',
        'TOA_KEPHRI_STONE_TILE','TOA_APMEKEN_PUZZLE_FLOOR','TOA_CRONDIS_PUZZLE_FLOOR','TOA_HET_PUZZLE_FLOOR',
        'TOA_AMASCUT_FLOOR_STONE_UNDERLAY','TOA_AMASCUT_FLOOR_STONE_RED_LOBBY','TOA_AMASCUT_FLOOR_STONE_LOBBY',
        'TOA_AMASCUT_FLOOR_STONE','TOA_AMASCUT_FLOOR_STONE_TILES')
    $tilePatches=@($tiles | Where-Object { $_.name -in $tileNames } | ForEach-Object {
        $surface=if($_.name -eq 'TOA_AMASCUT_FLOOR_STONE_RED_LOBBY') {'ROSE'} elseif($_.name -eq 'TOA_AMASCUT_FLOOR_STONE_UNDERLAY') {'CRYSTAL'} else {'LOTUS'}
        [ordered]@{zone='Tombs of Amascut'; expected=$_; material="KAWAII_ARENA_$surface"}
    })
    if($tilePatches.Count -ne $tileNames.Count) { throw 'Missing reviewed ToA floor rule' }
    $scoped=@($tiles | Where-Object { $_.name -in @('UNDERLAY_GRUNGE','UNDERLAY_DIRT','OVERLAY_GRUNGE','OVERLAY_12') } | ForEach-Object {
        [ordered]@{zone='Chambers of Xeric'; expected=$_; area='CHAMBERS_OF_XERIC'; material='KAWAII_ARENA_CRYSTAL'}
    })
    # Explicit Maggot King surfaces, including nested bone/flesh/soil masks.
    $maggotSurfaces=@{
        'Maggot King Floor'='NEST'
        'Maggot King Detritus'='EARTH'
        'Maggot King Bones'='BONE'
        'Maggot King Bone Wall'='BONE'
        'Maggot King Corpse Pile'='EARTH'
    }
    foreach($name in $maggotSurfaces.Keys | Sort-Object) {
        $found=@($models|Where-Object description -eq $name)
        if($found.Count -ne 1) { throw "Missing/ambiguous Maggot scenery: $name" }
        $rule=$found[0]
        $patch=[ordered]@{zone='Maggot King';expected=$rule;material="KAWAII_ARENA_MAGGOT_$($maggotSurfaces[$name])"}
        if($name -eq 'Maggot King Detritus') { $patch.colorMaterials=@([ordered]@{index=0;material='KAWAII_ARENA_MAGGOT_ROSE'}) }
        if($name -eq 'Maggot King Bone Wall') { $patch.colorMaterials=@([ordered]@{index=0;material='KAWAII_ARENA_MAGGOT_EARTH'}) }
        if($name -eq 'Maggot King Corpse Pile') { $patch.colorMaterials=@(
            [ordered]@{index=0;material='KAWAII_ARENA_MAGGOT_ROSE'},
            [ordered]@{index=1;material='KAWAII_ARENA_MAGGOT_EARTH'},
            [ordered]@{index=2;material='KAWAII_ARENA_MAGGOT_BONE'}) }
        $patches+=$patch
    }
    foreach($rule in $models) {
        $subset=@($rule.objectIds|Where-Object { $_ -match '^VAMPYRIUM01_MAGGOT01_DUGUPSOIL0[123]$' })
        if($subset.Count) { $patches += [ordered]@{zone='Maggot King';expected=$rule;objectSubset=$subset;material='KAWAII_ARENA_MAGGOT_EARTH'} }
    }
    $maggotDirt=@($tiles|Where-Object name -eq 'Maggot King Arena - Dirt')
    if($maggotDirt.Count -ne 1) { throw 'Review Maggot King ground rule' }
    $tilePatches += [ordered]@{zone='Maggot King';expected=$maggotDirt[0];material='KAWAII_ARENA_MAGGOT_EARTH'}
    # Authored hearth surfaces; preserve transparent flames, smoke and every UV/fix field.
    foreach($rule in $models|Where-Object {$_.description -match 'Fireplace' -and $_.objectIds}) {
        $base=if($rule.baseMaterial -match 'METALLIC'){'KAWAII_ARENA_PLUM'}else{'KAWAII_ARENA_ROSE'}
        $patch=[ordered]@{zone='Town fireplaces';expected=$rule;material=$base}
        $nested=@()
        for($i=0;$i -lt $rule.colorOverrides.Count;$i++) {
            $part=$rule.colorOverrides[$i]
            if(($part.colors|ConvertTo-Json -Compress) -match 'a\s*[<>=]' -or $part.baseMaterial -in @('NONE','BLACK')) {continue}
            $material=if($part.baseMaterial -match 'WOOD|BARK'){'KAWAII_ARENA_WOOD'}elseif($part.baseMaterial -match 'METALLIC'){'KAWAII_ARENA_PLUM'}else{'KAWAII_ARENA_CRYSTAL'}
            $nested+=[ordered]@{index=$i;material=$material}
        }
        if($nested.Count){$patch.colorMaterials=$nested}
        $patches+=$patch
    }
    $plan=[ordered]@{
        schema=1
        zones=@('Chambers of Xeric','Theatre of Blood','Tombs of Amascut','God Wars Dungeon','Vorkath / Ungael','Nightmare','Maggot King','Town fireplaces')
        groundMaterials=@('CRYSTAL','ROSE','LOTUS' | ForEach-Object { [ordered]@{name="KAWAII_ARENA_$_";materials=@("KAWAII_ARENA_$_")} })
        modelPatches=$patches
        newModels=@([ordered]@{zone='Chambers of Xeric'; rule=[ordered]@{description='Kawaii Chambers crystal masonry walls';objectIds=$newIds;areas=@('CHAMBERS_OF_XERIC');baseMaterial='KAWAII_ARENA_CRYSTAL';uvType='BOX';uvScale=1.0}})
        tilePatches=$tilePatches
        scopedTiles=$scoped
    }
    $plan.groundMaterials += [ordered]@{name='KAWAII_ARENA_MAGGOT_EARTH';materials=@('KAWAII_ARENA_MAGGOT_EARTH')}
    $plan.newModels += [ordered]@{zone='Maggot King';rule=[ordered]@{
        description='Kawaii Maggot nest corner and end pieces'
        objectIds=@('FLOORKIT_MAGGOT03_CORNER02','FLOORKIT_MAGGOT03_END01','FLOORKIT_MAGGOT03_END01_M')
        areas=@('MAGGOT_KING_ARENA');baseMaterial='KAWAII_ARENA_MAGGOT_NEST';uvType='BOX';uvScale=1.0
    }}
    $plan | ConvertTo-Json -Depth 35 | Set-Content art/hd/arenas.json -Encoding UTF8
    $patches | Group-Object { $_.zone } | Select-Object Name,Count | Format-Table
    Write-Output "Tile patches: $($tilePatches.Count); scoped ground categories: $($scoped.Count); new wall IDs: $($newIds.Count)"
    & (Join-Path $PSScriptRoot 'Extend-TownScenery.ps1')
    & (Join-Path $PSScriptRoot 'Build-AraxxorPass.ps1') -SceneryOnly
    & (Join-Path $PSScriptRoot 'Build-RoyalTitansPass.ps1')
} finally { Pop-Location }
