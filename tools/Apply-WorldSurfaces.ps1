$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $pack=Get-Content art/hd/pack.json -Raw | ConvertFrom-Json
    $catalogue=Get-Content art/hd/world-surfaces.json -Raw | ConvertFrom-Json
    $source=Get-Content hd-integration/src/main/resources/com/kawaii/hd/scene/materials.json -Raw | ConvertFrom-Json
    $definitions=@{}; foreach($row in $source) { $definitions[$row.name]=$row }
    $seen=[System.Collections.Generic.HashSet[string]]::new()
    foreach($family in $catalogue.families) {
        foreach($name in $family.materials) {
            if(!$seen.Add($name)) { throw "Duplicate world material: $name" }
            if(!$definitions.ContainsKey($name) -or $definitions[$name].parent) { throw "Missing root material: $name" }
            if($family.cutout -and !$definitions[$name].hasTransparency) { throw "Opaque source cannot become a cutout: $name" }
            $pack.replacements | Add-Member -NotePropertyName $name -NotePropertyValue $family.asset -Force
            if($family.cutout -and $name -notin $pack.alphaCutoutMaterials) { $pack.alphaCutoutMaterials += $name }
            if($family.preserveBaseColors -and $name -notin $pack.preserveBaseColors) { $pack.preserveBaseColors += $name }
        }
    }
    $pack | ConvertTo-Json -Depth 15 | Set-Content art/hd/pack.json -Encoding UTF8
    Write-Output "World expansion roots: $($seen.Count); total roots: $($pack.replacements.PSObject.Properties.Count | Measure-Object -Sum | Select-Object -ExpandProperty Sum)"
} finally { Pop-Location }
