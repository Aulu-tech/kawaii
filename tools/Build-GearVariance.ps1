$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    & ./tools/Expand-GearDesigns.ps1 -ApplyMasks -OnlyMissing
    $designs=@(Get-Content art/hd/gear-designs.json -Raw|ConvertFrom-Json)
    foreach($item in $designs) {
        if($item.paletteMode -eq 'authored') {continue}
        $base='KAWAII_GEAR_LAVENDER';$trim='KAWAII_GEAR_PARCHMENT'
        switch -Regex ($item.name) {
            '^(Strength|Hitpoints|Cooking|Firemaking) cape' {$base='KAWAII_GEAR_ROSE';break}
            '^(Ranging|Farming|Herblore|Woodcutting|Fletching|Hunter) cape' {$base='KAWAII_GEAR_MINT';break}
            '^(Attack|Mining|Smithing|Construction|Crafting) cape' {$base='KAWAII_GEAR_HONEY';break}
            '^(Defence|Fishing|Sailing|Agility|Magic) cape' {$base='KAWAII_GEAR_ICE';break}
            '^Bronze |^Gilded |^3rd age |^Vesta|^Statius' {$base='KAWAII_GEAR_HONEY';$trim='KAWAII_GEAR_PLUM';break}
            '^Iron |^Rune |^Blue |Saradomin|Armadyl|Ancestral|Eternal|Spectral|Elysian|Tome of water' {$base='KAWAII_GEAR_ICE';$trim='KAWAII_GEAR_ROSE';break}
            '^Steel |^White |^Justiciar|^Holy |^Infinity|^Spirit shield' {$base='KAWAII_GEAR_PARCHMENT';$trim='KAWAII_GEAR_LAVENDER';break}
            '^Adamant |^Green |Guthix|Bandos|Crystal|Bow of Faerdhinen|Blade of saeldor|Pegasian|Tome of earth|Book of balance|Book of law' {$base='KAWAII_GEAR_MINT';$trim='KAWAII_GEAR_HONEY';break}
            '^Dragon |^Red |Zamorak|^Blood |Primordial|^Sanguine|^Sanguinesti|^Fire|Unholy|Book of war' {$base='KAWAII_GEAR_ROSE';$trim='KAWAII_GEAR_PARCHMENT';break}
            '^Black |^Torva|^Obsidian|^Abyssal|^Ancient|Nightmare|^Void|^Elite void|Book of darkness|Necromancy' {$base='KAWAII_GEAR_PLUM';$trim='KAWAII_GEAR_ROSE';break}
            '^Avernic treads' {$base='KAWAII_GEAR_PLUM';$trim='KAWAII_GEAR_ROSE';break}
            '^Masori|^Karil|^Leather|^Hardleather|^Mixed hide|^Rogue|^Morrigan' {$base='KAWAII_GEAR_MINT';$trim='KAWAII_GEAR_PLUM';break}
            '^Dharok|^Guthan|^Torag|^Verac|^Inquisitor|^Oathplate' {$base='KAWAII_GEAR_LAVENDER';$trim='KAWAII_GEAR_HONEY';break}
        }
        # Keep compiled face boundaries, assigning coordinated main and trim materials.
        for($i=0;$i -lt $item.surfaces.Count;$i++) {$item.surfaces[$i].material=if($i -eq 0){$base}else{$trim}}
    }
    $audit=Get-Content build/player-gear-audit.json -Raw|ConvertFrom-Json
    foreach($item in $designs|Where-Object family -eq 'Avernic treads') {
        $available=@($audit|Where-Object id -eq $item.id|ForEach-Object {$_.sourceColors.PSObject.Properties.Name}|ForEach-Object {[int]$_}|Sort-Object -Unique)
        $groups=@{}
        foreach($color in $available) {
            $material=switch($color) {
                {$_ -in @(43026,43038,43146)} {'KAWAII_GEAR_PLUM';break}
                {$_ -in @(21526,21534,21539,21541)} {'KAWAII_GEAR_MINT';break}
                {$_ -in @(59462,61516)} {'KAWAII_GEAR_ROSE';break}
                40090 {'KAWAII_GEAR_LAVENDER';break}
                {$_ -in @(32842,32856,32865,32877)} {
                    switch($item.id) {31091{'KAWAII_GEAR_ROSE'}31092{'KAWAII_GEAR_MINT'}31093{'KAWAII_GEAR_ICE'}31097{'KAWAII_GEAR_HONEY'}33172{'KAWAII_GEAR_HONEY'}default{'KAWAII_GEAR_LAVENDER'}}
                    break
                }
                default {'KAWAII_GEAR_PARCHMENT'}
            }
            if(!$groups.ContainsKey($material)){$groups[$material]=@()};$groups[$material]+=$color
        }
        $item.surfaces=@($groups.Keys|Sort-Object|ForEach-Object {[pscustomobject]@{material=$_;sourceColors=$groups[$_]}})
        $item|Add-Member paletteMode 'authored' -Force
    }
    $designs|ConvertTo-Json -Depth 12|Set-Content art/hd/gear-designs.json -Encoding UTF8
    & ./tools/Build-ArmourDetails.ps1
    & ./tools/Build-WeaponDetails.ps1
    Write-Output "Gear variants: $($designs.Count); material palette: $(($designs.surfaces.material|Sort-Object -Unique).Count)"
} finally {Pop-Location}
