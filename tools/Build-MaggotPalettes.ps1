$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $rows=Get-Content build/maggot-audit.json -Raw|ConvertFrom-Json
    $targets=@()
    foreach($row in $rows) {
        $groups=[ordered]@{
            WING=@(32906,32910,32916)
            CARAPACE=@(398,520,538,790,902,904,906,910,912,914,916,1560,1562,1564,1566,1568,1686,1936,2699,2960,3734,3988,64396,64400)
            BELLY=@(4890,5664,5790,6558,7586,7706,10398,10656,12578,12704,17566,59796,59920,60826,61598,62878)
            BONE=@(4506,4626,4638,4758,5532,8360)
        }
        if($row.gameval -eq 'UR_MAGGOT_LARVAE') {
            $groups=[ordered]@{BELLY=@(12583,12587);CARAPACE=@(908,910,3635,3745,3757,3875,4005);BONE=@(6682)}
        }
        $available=@($row.colors.PSObject.Properties.Name|ForEach-Object{[int]$_})
        $surfaces=@()
        foreach($part in $groups.Keys) {
            $colors=@($groups[$part]|Where-Object{$_ -in $available})
            if($colors.Count) { $surfaces += [ordered]@{material="KAWAII_MAGGOT_$part";uvScale=0.5;colors=$colors} }
        }
        $targets += [ordered]@{id=$row.id;gameval=$row.gameval;models=$row.models;surfaces=$surfaces}
    }
    if($targets.Count -ne 5) { throw 'Expected five audited Maggot family NPCs' }
    $targets|ConvertTo-Json -Depth 12|Set-Content art/hd/maggot-king.json -Encoding UTF8
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $mapping=[ordered]@{
        KAWAII_MAGGOT_WING='maggot-lilac-membrane.png'
        KAWAII_MAGGOT_CARAPACE='maggot-rose-carapace.png'
        KAWAII_MAGGOT_BELLY='maggot-pearl-belly.png'
        KAWAII_MAGGOT_BONE='maggot-ivory-bone.png'
        KAWAII_ARENA_MAGGOT_EARTH='maggot-lair-earth.png'
        KAWAII_ARENA_MAGGOT_NEST='maggot-nest-silk.png'
        KAWAII_ARENA_MAGGOT_BONE='maggot-ivory-bone.png'
        KAWAII_ARENA_MAGGOT_ROSE='maggot-rose-carapace.png'
    }
    foreach($material in $mapping.Keys) {
        if($material -notin $pack.customMaterials.name) { $pack.customMaterials += [pscustomobject]@{name=$material} }
        $pack.replacements|Add-Member -NotePropertyName $material -NotePropertyValue $mapping[$material] -Force
    }
    if('maggot-king.json' -notin $pack.npcPaletteFiles) { $pack.npcPaletteFiles += 'maggot-king.json' }
    $pack|ConvertTo-Json -Depth 15|Set-Content art/hd/pack.json -Encoding UTF8
    Write-Output 'Five explicit boss-family palettes and eight material bindings written.'
} finally { Pop-Location }
