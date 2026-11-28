$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $base='hd-integration/src/main/resources/com/kawaii/hd/scene'
    $models=Get-Content "$base/model_overrides.json" -Raw|ConvertFrom-Json
    $tiles=Get-Content "$base/tile_overrides.json" -Raw|ConvertFrom-Json
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $surfaces=[ordered]@{
        KAWAII_ARENA_TITANS_ICE='royal-titans-pearl-frost.png'
        KAWAII_ARENA_TITANS_FIRE='royal-titans-rose-basalt.png'
        KAWAII_ARENA_TITANS_SNOW='storybook-frost.png'
        KAWAII_ARENA_TITANS_ROCK='araxxor-lilac-cavern.png'
        KAWAII_ARENA_TITANS_EARTH='maggot-lair-earth.png'
    }
    foreach($name in $surfaces.Keys){if($name -notin $pack.customMaterials.name){$pack.customMaterials+=[pscustomobject]@{name=$name}};$pack.replacements|Add-Member $name $surfaces[$name] -Force}
    $pack|ConvertTo-Json -Depth 30|Set-Content art/hd/pack.json -Encoding UTF8
    $plan=Get-Content art/hd/arenas.json -Raw|ConvertFrom-Json
    $zone='Royal Titans and Ice Dungeon approach'
    $plan.zones=@($plan.zones|Where-Object {$_ -ne $zone})+@($zone)
    foreach($key in @('modelPatches','tilePatches','scopedTiles')){$plan.$key=@($plan.$key|Where-Object zone -ne $zone)}
    $plan.groundMaterials=@($plan.groundMaterials|Where-Object {$_.name -notlike 'KAWAII_ARENA_TITANS_*'})
    foreach($suffix in @('ICE','SNOW','EARTH','ROCK')){$plan.groundMaterials+=[pscustomobject]@{name="KAWAII_ARENA_TITANS_$suffix";materials=@("KAWAII_ARENA_TITANS_$suffix")}}
    function Surface([string]$source) {
        if($source -match 'SNOW'){return 'KAWAII_ARENA_TITANS_SNOW'}
        if($source -match '^ICE'){return 'KAWAII_ARENA_TITANS_ICE'}
        if($source -match '^DIRT'){return 'KAWAII_ARENA_TITANS_EARTH'}
        if($source -match 'WOOD|BARK'){return 'KAWAII_ARENA_WOOD'}
        if($source -match 'METALLIC'){return 'KAWAII_ARENA_PLUM'}
        return 'KAWAII_ARENA_TITANS_ROCK'
    }
    foreach($rule in $models) {
        if(!$rule.objectIds -or $rule.npcIds -or $rule.projectileIds -or $rule.graphicsObjectIds){continue}
        $renderFix=$rule.description -eq 'Remove flickering shadows from various portals'
        if(!$rule.baseMaterial -and !$renderFix){continue}
        if($rule.baseMaterial -match '^(NONE|BLACK|PURE_BLACK|LAVA|WATER)'){continue}
        $local=$rule.description -match '^Asgarnia Ice Dungeon' -and $rule.description -notmatch 'Plants near entrance'
        $subset=@($rule.objectIds|Where-Object {$_ -match '^(WYVERN_|CAVEWALL_SHORTCUT_(WYVERN|ROYAL_TITANS)|ROYAL_TITANS_|THRONE_ICE01_|FLOORKIT_OBSIDIAN0[12]_)'})
        if(!$local -and !$subset.Count){continue}
        $surface=if($rule.description -match 'Lava Trim'){'KAWAII_ARENA_TITANS_FIRE'}else{Surface $rule.baseMaterial}
        $patch=[ordered]@{zone=$zone;expected=$rule;material=$surface;forceMaterialChanges=$true}
        if(!$local -and $subset.Count -lt @($rule.objectIds|Sort-Object -Unique).Count){$patch.objectSubset=$subset}
        if($renderFix){$patch.addBaseMaterial=$true}
        $nested=@()
        for($i=0;$i -lt $rule.colorOverrides.Count;$i++) {
            $part=$rule.colorOverrides[$i]
            if(!$part.baseMaterial -or $part.baseMaterial -match '^(NONE|BLACK|PURE_BLACK|LEAF|GRASS|WATER|LAVA)' -or ($part.colors|ConvertTo-Json -Compress) -match 'a\s*[<>=]'){continue}
            $nested+=[pscustomobject]@{index=$i;material=(Surface $part.baseMaterial)}
        }
        if($nested.Count){$patch.colorMaterials=$nested}
        $plan.modelPatches+=[pscustomobject]$patch
    }
    foreach($tile in $tiles|Where-Object {$_.area -like 'ASGARNIA_ICE_DUNGEON*' -and $_.groundMaterial -and !$_.waterType}) {
        $plan.tilePatches+=[pscustomobject]@{zone=$zone;expected=$tile;material=(Surface $tile.groundMaterial)}
    }
    # Area-scoped fallback copies also cover ordinary ground outside the boss room.
    # Insertions stay after all HD room-specific rules, and before the original global fallback.
    foreach($tile in $tiles|Where-Object {$_.area -eq 'ALL' -and $_.name -in @('OVERLAY_SNOW','OVERLAY_DIRT_PATH','OVERLAY_DIRT','UNDERLAY_DIRT','OVERLAY_GRUNGE','UNDERLAY_GRUNGE','OVERLAY_12')}) {
        $surface=if($tile.name -match 'SNOW'){'KAWAII_ARENA_TITANS_SNOW'}elseif($tile.name -match 'DIRT'){'KAWAII_ARENA_TITANS_EARTH'}else{'KAWAII_ARENA_TITANS_ROCK'}
        $plan.scopedTiles+=[pscustomobject]@{zone=$zone;expected=$tile;area='ASGARNIA_ICE_DUNGEON';material=$surface}
    }
    $plan|ConvertTo-Json -Depth 40|Set-Content art/hd/arenas.json -Encoding UTF8
    Write-Output "Royal Titans scenery rules: $(@($plan.modelPatches|Where-Object zone -eq $zone).Count); direct floors: $(@($plan.tilePatches|Where-Object zone -eq $zone).Count); approach ground categories: $(@($plan.scopedTiles|Where-Object zone -eq $zone).Count)"
}finally{Pop-Location}
