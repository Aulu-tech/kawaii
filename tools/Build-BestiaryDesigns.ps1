$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $audit=@(Get-Content build/bestiary-audit.json -Raw|ConvertFrom-Json)
    $upstream=Get-Content hd-integration/src/main/resources/com/kawaii/hd/scene/model_overrides.json -Raw|ConvertFrom-Json
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $materials=[ordered]@{
        KAWAII_NPC_MINT='bestiary-mint-scales.png'; KAWAII_NPC_LILAC='bestiary-lilac-hide.png'; KAWAII_NPC_ROSE='bestiary-rose-shell.png'
        KAWAII_NPC_IVORY='maggot-ivory-bone.png'; KAWAII_NPC_ICE='storybook-frost.png'; KAWAII_NPC_PLUM='storybook-plum-marble.png'
        KAWAII_NPC_BARK='chestnut-bark.png'; KAWAII_NPC_FUR='storybook-fur.png'; KAWAII_NPC_FEATHER='storybook-feathers.png'
        KAWAII_GEAR_ICE='storybook-frost.png'; KAWAII_GEAR_HONEY='honey-wood.png'
        KAWAII_ARENA_PLUM='storybook-plum-marble.png'; KAWAII_ARENA_WOOD='honey-wood.png'
        KAWAII_TITANS_FIRE='royal-titans-rose-basalt.png'; KAWAII_TITANS_ICE='royal-titans-pearl-frost.png'
        KAWAII_TITANS_PEARL='maggot-ivory-bone.png'; KAWAII_TITANS_ROSE_ARMOUR='rose-enamel-gear-v2.png'
        KAWAII_TITANS_LAVENDER='bestiary-lilac-hide.png'
    }
    foreach($name in $materials.Keys) {
        if($name -notin $pack.customMaterials.name) {$pack.customMaterials+= [pscustomobject]@{name=$name}}
        $pack.replacements|Add-Member $name $materials[$name] -Force
    }
    $pack.replacements.KAWAII_GEAR_ROSE='rose-enamel-gear-v2.png'
    $pack.replacements.KAWAII_ARENA_ROSE='raid-rose-masonry-v2.png'
    if('bestiary.json' -notin $pack.npcPaletteFiles) {$pack.npcPaletteFiles+='bestiary.json'}
    $rows=@();$excluded=@()
    foreach($npc in $audit) {
        if($npc.models -eq '[16238]') {$excluded+=[pscustomobject]@{id=$npc.id;reason='Mounted-head placeholder geometry'};continue}
        $human=$npc.family -in @('Bankers','Grand Exchange staff','Town merchants','Town guards','Temple folk')
        $eligible=@($npc.colors.PSObject.Properties|Where-Object {
            [int]$_.Name -notin $npc.retainedColors -and [int]$_.Name -notin @(0,4,61,127,960) -and [int]$_.Value -ge 3
        })
        if(!$eligible.Count) {$excluded+=[pscustomobject]@{id=$npc.id;reason='No eligible opaque palette'};continue}
        $base='KAWAII_NPC_LILAC';$trim='KAWAII_NPC_IVORY'
        switch($npc.family) {
            'Dragons' {
                $base=if($npc.name -match 'green|adamant'){'KAWAII_NPC_MINT'}elseif($npc.name -match 'blue|mithril|rune'){'KAWAII_NPC_ICE'}elseif($npc.name -match 'red|lava|bronze'){'KAWAII_NPC_ROSE'}elseif($npc.name -match 'black'){'KAWAII_NPC_PLUM'}else{'KAWAII_NPC_LILAC'}
            }
            'Demons' {$base=if($npc.name -match 'black|abyssal'){'KAWAII_NPC_PLUM'}elseif($npc.name -eq 'Hellhound'){'KAWAII_NPC_FUR'}else{'KAWAII_NPC_ROSE'}}
            'Giants' {$base=if($npc.name -match 'Moss'){'KAWAII_NPC_MINT'}elseif($npc.name -match 'Ice'){'KAWAII_NPC_ICE'}elseif($npc.name -match 'Fire'){'KAWAII_NPC_ROSE'}else{'KAWAII_NPC_LILAC'}}
            'Undead' {$base=if($npc.name -eq 'Skeleton'){'KAWAII_NPC_IVORY'}elseif($npc.name -eq 'Ankou'){'KAWAII_NPC_PLUM'}else{'KAWAII_NPC_MINT'};$trim='KAWAII_NPC_LILAC'}
            'Slayer beasts' {$base=if($npc.name -match 'Gargoyle|Basilisk'){'KAWAII_NPC_ICE'}elseif($npc.name -match 'Bloodveld|Nechryael'){'KAWAII_NPC_ROSE'}elseif($npc.name -match 'Kurask|Turoth|spectre'){'KAWAII_NPC_MINT'}elseif($npc.name -match 'Dark beast|Cave horror'){'KAWAII_NPC_PLUM'}else{'KAWAII_NPC_LILAC'}}
            'King Black Dragon' {$base='KAWAII_NPC_PLUM';$trim='KAWAII_NPC_LILAC'}
            'Vorkath' {$base='KAWAII_NPC_ICE';$trim='KAWAII_NPC_PLUM'}
            'Zulrah' {$base=switch($npc.id){2042{'KAWAII_NPC_MINT'}2043{'KAWAII_NPC_ROSE'}2044{'KAWAII_NPC_ICE'}}}
            'Cerberus' {$base='KAWAII_NPC_PLUM';$trim='KAWAII_NPC_ROSE'}
            'Kraken' {$base='KAWAII_NPC_LILAC';$trim='KAWAII_NPC_MINT'}
            'God Wars' {$base=if($npc.name -match 'Graardor|Sergeant'){'KAWAII_NPC_MINT'}elseif($npc.name -match 'Kree|Skree|Geerin|Kilisa'){'KAWAII_NPC_FEATHER'}elseif($npc.name -match "K'ril|Karlak|Gritch|Kreeyath"){'KAWAII_NPC_ROSE'}else{'KAWAII_NPC_ICE'}}
            'Wilderness bosses' {$base=if($npc.name -match 'Callisto|Artio'){'KAWAII_NPC_FUR'}elseif($npc.name -match 'Venenatis|Spindel|Scorpia'){'KAWAII_NPC_ROSE'}elseif($npc.name -match "Vet'ion|Calvar"){'KAWAII_NPC_IVORY'}else{'KAWAII_NPC_LILAC'};$trim='KAWAII_NPC_PLUM'}
            'Alchemical Hydra' {$base=if($npc.gameval -match '_4|FINALDEATH'){'KAWAII_NPC_PLUM'}elseif($npc.gameval -match '_3$|P3_TRANSITION'){'KAWAII_NPC_ROSE'}elseif($npc.gameval -match '_2$|P2_TRANSITION'){'KAWAII_NPC_ICE'}else{'KAWAII_NPC_MINT'}}
            'Giant bosses' {$base=if($npc.name -eq 'Bryophyta'){'KAWAII_NPC_MINT'}else{'KAWAII_NPC_LILAC'}}
            'Sarachnis' {$base='KAWAII_NPC_ROSE';$trim='KAWAII_NPC_PLUM'}
            'Hespori' {$base='KAWAII_NPC_BARK';$trim='KAWAII_NPC_MINT'}
            'Scurrius' {$base='KAWAII_NPC_FUR';$trim='KAWAII_NPC_ROSE'}
            'Araxxor' {$base='KAWAII_NPC_PLUM';$trim='KAWAII_NPC_MINT'}
            'Phantom Muspah' {$base=if($npc.gameval -match 'MELEE|BREACH'){'KAWAII_NPC_ROSE'}else{'KAWAII_NPC_ICE'};$trim='KAWAII_NPC_PLUM'}
            'Kalphite Queen' {$base=if($npc.gameval -match 'FLYING|SWAN_KALPHITE_2'){'KAWAII_NPC_ROSE'}else{'KAWAII_NPC_MINT'}}
            'Bankers' {$base='KAWAII_GEAR_LAVENDER';$trim='KAWAII_GEAR_PARCHMENT'}
            'Grand Exchange staff' {$base='KAWAII_GEAR_MINT';$trim='KAWAII_GEAR_HONEY'}
            'Town merchants' {$base='KAWAII_GEAR_MINT';$trim='KAWAII_GEAR_PARCHMENT'}
            'Town guards' {$base='KAWAII_GEAR_LAVENDER';$trim='KAWAII_GEAR_ROSE'}
            'Temple folk' {$base='KAWAII_GEAR_PARCHMENT';$trim='KAWAII_GEAR_LAVENDER'}
            'Royal Titans fire' {$base='KAWAII_TITANS_FIRE';$trim='KAWAII_TITANS_PEARL'}
            'Royal Titans ice' {$base='KAWAII_TITANS_ICE';$trim='KAWAII_TITANS_PEARL'}
            'Frozen guardians' {$base='KAWAII_TITANS_ICE';$trim='KAWAII_TITANS_PEARL'}
        }
        $groups=@{}
        foreach($entry in $eligible) {
            $c=[int]$entry.Name;$h=$c -shr 10;$s=($c -shr 7)-band 7;$l=$c-band 127
            # Offline art classification only. The runtime receives exact reviewed integer masks.
            $material=$base
            if($npc.family -eq 'Royal Titans fire') {
                if($s -le 2 -and $l -lt 40){$material='KAWAII_TITANS_ROSE_ARMOUR'}
                elseif($l -ge 60){$material=$trim}
            } elseif($npc.family -eq 'Royal Titans ice') {
                if($h -lt 16 -or $l -ge 80){$material=$trim}
                elseif($h -ge 45 -or $l -lt 24){$material='KAWAII_TITANS_LAVENDER'}
            } elseif($human) {
                # Raw skin/hair palettes and their NPC recolors were excluded by the audit.
                # Select substantial garment regions, including the classic black banker vest.
                if([int]$entry.Value -lt 8 -or ($s -eq 0 -and $l -lt 15)) {continue}
                if($l -ge 65) {$material=$trim}
            } elseif($npc.family -eq 'Hespori') {
                if($h -ge 13 -and $h -le 25) {$material='KAWAII_NPC_MINT'}
            } elseif($npc.family -eq 'Vorkath') {
                if($h -ge 48) {$material='KAWAII_NPC_LILAC'}
                elseif($h -lt 25) {$material='KAWAII_NPC_IVORY'}
            } elseif($l -ge 70 -and $s -le 3) {$material=$trim}
            elseif($h -le 8 -and $l -ge 35 -and $npc.family -notin @('Undead','Scurrius')) {$material=$trim}
            if(!$groups.ContainsKey($material)) {$groups[$material]=@()};$groups[$material]+=$c
        }
        if(!$groups.Count) {$excluded+=[pscustomobject]@{id=$npc.id;reason='No selected clothing/body surface'};continue}
        $surfaces=@($groups.Keys|Sort-Object|ForEach-Object {[pscustomobject]@{material=$_;uvScale=0.65;colors=@($groups[$_]|Sort-Object)}})
        $pins=@($upstream|Where-Object {$npc.gameval -cin $_.npcIds -or $npc.id -in $_.npcIds}|ForEach-Object {
            $copy=$_|ConvertTo-Json -Depth 35|ConvertFrom-Json
            foreach($key in @('npcIds','objectIds','projectileIds','graphicsObjectIds')) {$copy.PSObject.Properties.Remove($key)}
            $copy
        })
        $rows+=[pscustomobject][ordered]@{id=$npc.id;gameval=$npc.gameval;family=$npc.family;name=$npc.name;models=$npc.models;surfaces=$surfaces;upstreamRules=$pins}
    }
    $rows|Sort-Object id|ConvertTo-Json -Depth 40|Set-Content art/hd/bestiary.json -Encoding UTF8
    $excluded|ConvertTo-Json -Depth 5|Set-Content art/hd/bestiary-exclusions.json -Encoding UTF8
    Copy-Item -LiteralPath build/bestiary-audit.json -Destination art/hd/bestiary-evidence.json
    $pack|ConvertTo-Json -Depth 30|Set-Content art/hd/pack.json -Encoding UTF8
    $rows|Group-Object family|Select-Object Name,Count|Format-Table -AutoSize
    Write-Output "Bestiary: $($rows.Count); excluded: $($excluded.Count)"
    & (Join-Path $PSScriptRoot 'Build-AraxxorPass.ps1') -BossOnly
} finally {Pop-Location}
