$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $audit=Get-Content build/cape-book-audit.json -Raw|ConvertFrom-Json
    $designs=@(Get-Content art/hd/gear-designs.json -Raw|ConvertFrom-Json)
    $new=@()
    foreach($row in $audit|Where-Object gender -eq 0) {
        $groups=[ordered]@{}
        $family='Zaros capes';$style='cloth'
        if($row.name -like 'Tome of Fire*') {
            $family='Offhands: Tome of Fire';$style='leather'
            $groups.KAWAII_GEAR_ROSE=@(666,677,788)
            $groups.KAWAII_GEAR_EMBER=@(4027,5056,7104)
            $groups.KAWAII_GEAR_PARCHMENT=@(32786,32798,32906)
            if($row.name -eq 'Tome of Fire (empty)') { $groups.KAWAII_GEAR_PLUM=@(687) }
            else { $groups.KAWAII_GEAR_EMBER += 687 }
        } elseif($row.name -eq 'Ancient cloak') {
            $groups.KAWAII_GEAR_LAVENDER=@(54558,54682)
            $groups.KAWAII_GEAR_PARCHMENT=@(115)
            $groups.KAWAII_GEAR_ROSE=@(6032,6592)
        } elseif($row.name -eq 'Imbued ancient cape (Deadman)') {
            $groups.KAWAII_GEAR_LAVENDER=@(16,18,26,33,37)
            $groups.KAWAII_GEAR_PLUM=@(274,299,664,689,693)
        } elseif($row.name -eq 'Imbued ancient max cape') {
            $groups.KAWAII_GEAR_LAVENDER=@(668,673,675,784,815)
            $groups.KAWAII_GEAR_PLUM=@(4820,5683,5706,5708,5714)
            $groups.KAWAII_GEAR_ROSE=@(522,902,945,972,4300,4316,5437,5458)
        } else {
            $groups.KAWAII_GEAR_LAVENDER=@(16,18)
            $groups.KAWAII_GEAR_PLUM=@(49556,49566,49571,49575,49589)
        }
        $surfaces=@(); $selected=@()
        foreach($material in $groups.Keys) {
            $selected += $groups[$material]
            $surfaces += [ordered]@{material=$material;sourceColors=$groups[$material]}
        }
        foreach($body in $audit|Where-Object id -eq $row.id) {
            $available=@($body.sourceColors.PSObject.Properties.Name|ForEach-Object{[int]$_})
            if(@(Compare-Object ($selected|Sort-Object -Unique) ($available|Sort-Object -Unique)).Count) { throw "Review changed cape/book palette: $($row.id) / $($body.gender)" }
        }
        $new += [pscustomobject]@{id=$row.id;name=$row.name;family=$family;style=$style;paletteMode='authored';surfaces=$surfaces}
    }
    if($new.Count -ne 10) { throw 'Expected ten reviewed cape/book variants' }
    $designs=@($designs|Where-Object{ $_.id -notin $new.id }) + $new
    $designs|Sort-Object id|ConvertTo-Json -Depth 12|Set-Content art/hd/gear-designs.json -Encoding UTF8
    $pack=Get-Content art/hd/pack.json -Raw|ConvertFrom-Json
    $mapping=[ordered]@{KAWAII_GEAR_PLUM='storybook-plum-marble.png';KAWAII_GEAR_PARCHMENT='soft-linen.png';KAWAII_GEAR_EMBER='storybook-ember-lava.png'}
    foreach($material in $mapping.Keys) {
        if($material -notin $pack.customMaterials.name) {$pack.customMaterials += [pscustomobject]@{name=$material}}
        $pack.replacements|Add-Member -NotePropertyName $material -NotePropertyValue $mapping[$material] -Force
    }
    $pack|ConvertTo-Json -Depth 15|Set-Content art/hd/pack.json -Encoding UTF8
    Copy-Item -LiteralPath build/cape-book-audit.json -Destination art/hd/cape-book-evidence.json
    Write-Output "Added ten authored designs; total equipment IDs: $($designs.Count)"
} finally { Pop-Location }
