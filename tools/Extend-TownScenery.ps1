$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $models=Get-Content hd-integration/src/main/resources/com/kawaii/hd/scene/model_overrides.json -Raw|ConvertFrom-Json
    $plan=Get-Content art/hd/arenas.json -Raw|ConvertFrom-Json
    $plan.modelPatches=@($plan.modelPatches|Where-Object zone -ne 'Towns and Grand Exchange')
    $plan.zones=@($plan.zones|Where-Object {$_ -ne 'Towns and Grand Exchange'})+@('Towns and Grand Exchange')
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $materials=@{KAWAII_ARENA_IVORY='storybook-marble.png';KAWAII_ARENA_MINT='mint-leather-gear.png';KAWAII_ARENA_LAVENDER='lavender-quilt-gear.png'}
    foreach($name in $materials.Keys){if($name -notin $pack.customMaterials.name){$pack.customMaterials+=[pscustomobject]@{name=$name}};$pack.replacements|Add-Member $name $materials[$name] -Force}
    foreach($rule in $models){
        if(!$rule.objectIds -or $rule.npcIds -or !$rule.baseMaterial){continue}
        if($rule.description -notmatch 'GRAND_EXCHANGE|Grand Exchange|Bank.Booth|Bank booths|Stall|\bBench|lamp post'){continue}
        # This pass covers fixtures; leave herb/plant base surfaces to the foliage pack.
        if($rule.baseMaterial -match 'LEAF|LEAVES|WATER'){continue}
        $base=if($rule.description -match 'FLOOR'){'KAWAII_ARENA_LOTUS'}elseif($rule.description -match 'Teller|Bank.Booth|Bank booths'){'KAWAII_ARENA_WOOD'}elseif($rule.description -match 'BANNER|CANOPY|Stall'){'KAWAII_ARENA_MINT'}elseif($rule.description -match 'PILLARS|Bench'){'KAWAII_ARENA_PLUM'}else{'KAWAII_ARENA_IVORY'}
        $patch=[ordered]@{zone='Towns and Grand Exchange';expected=$rule;material=$base;forceMaterialChanges=$true}
        if($rule.description -eq 'GRAND_EXCHANGE_FLOOR'){$patch.objectSubset=@($rule.objectIds|Where-Object {$_ -like 'EXCHANGE_*'})}
        $nested=@()
        for($i=0;$i -lt $rule.colorOverrides.Count;$i++){
            $part=$rule.colorOverrides[$i]
            if(!$part.baseMaterial -or ($part.colors|ConvertTo-Json -Compress) -match 'a\s*[<>=]' -or $part.baseMaterial -match 'LEAVES|WATER|NONE|BLACK'){continue}
            $material=if($part.baseMaterial -match 'WOOD|BARK'){'KAWAII_ARENA_WOOD'}elseif($part.baseMaterial -match 'CARPET'){'KAWAII_ARENA_LAVENDER'}elseif($part.baseMaterial -match 'METALLIC|GRAY'){'KAWAII_ARENA_PLUM'}else{'KAWAII_ARENA_ROSE'}
            $nested+=[ordered]@{index=$i;material=$material}
        }
        if($nested.Count){$patch.colorMaterials=$nested}
        $plan.modelPatches+=$patch
    }
    foreach($p in $plan.modelPatches|Where-Object zone -eq 'Town fireplaces'){$p|Add-Member forceMaterialChanges $true -Force}
    $plan|ConvertTo-Json -Depth 40|Set-Content art/hd/arenas.json -Encoding UTF8
    $pack|ConvertTo-Json -Depth 30|Set-Content art/hd/pack.json -Encoding UTF8
    $town=@($plan.modelPatches|Where-Object zone -eq 'Towns and Grand Exchange')
    Write-Output "Town scenery patches: $($town.Count)"
}finally{Pop-Location}
