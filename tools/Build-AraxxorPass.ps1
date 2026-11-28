param([switch]$BossOnly,[switch]$SceneryOnly)
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $materials=[ordered]@{
        KAWAII_ARAXXOR_SHELL='araxxor-rose-carapace.png'
        KAWAII_ARAXXOR_LEGS='bestiary-lilac-hide.png'
        KAWAII_ARAXXOR_PEARL='maggot-ivory-bone.png'
        KAWAII_ARENA_ARAXXOR_ROCK='araxxor-lilac-cavern.png'
        KAWAII_ARENA_ARAXXOR_FLOOR='araxxor-silk-floor-v2.png'
        KAWAII_ARENA_ARAXXOR_SILK='araxxor-hanging-silk.png'
        KAWAII_ARENA_ARAXXOR_BARK='chestnut-bark.png'
    }
    foreach($name in $materials.Keys) {
        if($name -notin $pack.customMaterials.name) {
            $definition=[ordered]@{name=$name}
            if($name -eq 'KAWAII_ARENA_ARAXXOR_SILK') {$definition.hasTransparency=$true;$definition.doubleSidedFaces=$true}
            $pack.customMaterials+=[pscustomobject]$definition
        }
        $pack.replacements|Add-Member $name $materials[$name] -Force
    }
    if('KAWAII_ARENA_ARAXXOR_SILK' -notin $pack.alphaCutoutMaterials){$pack.alphaCutoutMaterials+='KAWAII_ARENA_ARAXXOR_SILK'}
    # Retire both dense purple web paintings. Opaque ground stays opaque; hanging silk is separate.
    foreach($name in @('GROUND_WEB_1','GROUND_WEB_2','GROUND_WEB_3')) {$pack.replacements.$name='araxxor-silk-floor-v2.png'}
    $pack|ConvertTo-Json -Depth 30|Set-Content art/hd/pack.json -Encoding UTF8
    $world=Get-Content art/hd/world-surfaces.json -Raw|ConvertFrom-Json
    foreach($family in $world.families) {
        if($family.asset -in @('storybook-web-floor.png','storybook-web-floor-dense.png')){$family.asset='araxxor-silk-floor-v2.png'}
    }
    $world|ConvertTo-Json -Depth 15|Set-Content art/hd/world-surfaces.json -Encoding UTF8
    if(!$SceneryOnly) {
        $rows=Get-Content art/hd/bestiary.json -Raw|ConvertFrom-Json
        $evidence=Get-Content art/hd/bestiary-evidence.json -Raw|ConvertFrom-Json
        $bosses=@($rows|Where-Object family -eq 'Araxxor')
        if($bosses.Count -ne 2){throw 'Review Araxxor live/corpse definitions'}
        foreach($boss in $bosses) {
            $boss.surfaces=@(
                [pscustomobject]@{material='KAWAII_ARAXXOR_SHELL';uvScale=0.85;colors=@(138,142,148,154)}
                [pscustomobject]@{material='KAWAII_ARAXXOR_LEGS';uvScale=0.7;colors=@(262,274,278,404,5268,5272,5276,9536)}
                [pscustomobject]@{material='KAWAII_ARAXXOR_PEARL';uvScale=0.6;colors=@(935,941,1319,2731,2842,2849,2859,3885,3901,4432)}
                [pscustomobject]@{material='KAWAII_NPC_PLUM';uvScale=0.7;colors=@(20,24)}
            )
            $source=$evidence|Where-Object id -eq $boss.id
            foreach($c in @($boss.surfaces|ForEach-Object {$_.colors})) {
                if(!$source.colors.PSObject.Properties["$c"] -or $c -in $source.retainedColors){throw "Invalid Araxxor body color $c"}
            }
        }
        $rows|ConvertTo-Json -Depth 40|Set-Content art/hd/bestiary.json -Encoding UTF8
    }
    if(!$BossOnly) {
        $base='hd-integration/src/main/resources/com/kawaii/hd/scene'
        $models=Get-Content "$base/model_overrides.json" -Raw|ConvertFrom-Json
        $tiles=Get-Content "$base/tile_overrides.json" -Raw|ConvertFrom-Json
        $plan=Get-Content art/hd/arenas.json -Raw|ConvertFrom-Json
        $zone='Araxxor and araxyte caves'
        $plan.zones=@($plan.zones|Where-Object {$_ -ne $zone})+@($zone)
        $plan.modelPatches=@($plan.modelPatches|Where-Object zone -ne $zone)
        $plan.tilePatches=@($plan.tilePatches|Where-Object zone -ne $zone)
        $plan.groundMaterials=@($plan.groundMaterials|Where-Object {$_.name -notlike 'KAWAII_ARENA_ARAXXOR_*'})
        $plan.groundMaterials+=[pscustomobject]@{name='KAWAII_ARENA_ARAXXOR_FLOOR';materials=@('KAWAII_ARENA_ARAXXOR_FLOOR')}
        foreach($rule in $models) {
            if(!$rule.objectIds -or !$rule.baseMaterial){continue}
            $bones=@($rule.objectIds|Where-Object {$_ -like 'ARAXXOR_BONES*'})
            if(!$bones.Count -and $rule.description -notmatch '^Morytania (Spider Cave|ground webs|webbed trees)|^Araaxor Cave'){continue}
            if($rule.baseMaterial -in @('BLACK','PURE_BLACK','NONE') -or $rule.description -match 'Ripples'){continue}
            $surface=if($bones.Count){'KAWAII_ARENA_MAGGOT_BONE'}elseif($rule.baseMaterial -match '^GROUND_WEB'){'KAWAII_ARENA_ARAXXOR_SILK'}elseif($rule.description -match 'Egg'){'KAWAII_ARENA_IVORY'}elseif($rule.baseMaterial -eq 'BARK'){'KAWAII_ARENA_ARAXXOR_BARK'}else{'KAWAII_ARENA_ARAXXOR_ROCK'}
            $patch=[ordered]@{zone=$zone;expected=$rule;material=$surface;forceMaterialChanges=$true}
            if($bones.Count){$patch.objectSubset=$bones}
            if($rule.description -eq 'Morytania ground webs'){$patch.objectSubset=@($rule.objectIds|Where-Object {$_ -like 'CAVEKIT_*'})}
            $nested=@()
            for($i=0;$i -lt $rule.colorOverrides.Count;$i++) {
                $part=$rule.colorOverrides[$i]
                if(!$part.baseMaterial -or $part.baseMaterial -match '^(NONE|BLACK|PURE_BLACK|GRASS|LEAF|WATER)'){continue}
                $surface=if($part.baseMaterial -match '^GROUND_WEB'){'KAWAII_ARENA_ARAXXOR_SILK'}elseif($part.description -eq 'Scroll'){'KAWAII_ARENA_IVORY'}elseif($part.baseMaterial -match 'DIRT'){'KAWAII_ARENA_ARAXXOR_FLOOR'}else{'KAWAII_ARENA_ARAXXOR_ROCK'}
                $nested+=[pscustomobject]@{index=$i;material=$surface}
            }
            if($nested.Count){$patch.colorMaterials=$nested}
            $plan.modelPatches+=[pscustomobject]$patch
        }
        foreach($tile in $tiles|Where-Object {$_.name -in @('ARAXXOR_WEB_OVERLAY','ARAXXOR_DIRT','MORYTANIA_SPIDER_CAVES_WEB_1','MORYTANIA_SPIDER_CAVES_WEB_2')}) {
            $plan.tilePatches+=[pscustomobject]@{zone=$zone;expected=$tile;material='KAWAII_ARENA_ARAXXOR_FLOOR'}
        }
        $plan|ConvertTo-Json -Depth 40|Set-Content art/hd/arenas.json -Encoding UTF8
        Write-Output "Araxxor scenery rules: $(@($plan.modelPatches|Where-Object zone -eq $zone).Count); ground rules: $(@($plan.tilePatches|Where-Object zone -eq $zone).Count)"
    }
}finally{Pop-Location}
