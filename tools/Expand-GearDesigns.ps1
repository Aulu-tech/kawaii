param([switch]$ApplyMasks, [switch]$OnlyMissing)
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $designs = @(Get-Content art/hd/gear-designs.json -Raw | ConvertFrom-Json)
    # Unstrung crafting intermediates can retain worn model references in the cache.
    $designs = @($designs | Where-Object { $_.name -notmatch '(shortbow|longbow) \(u\)$' })
    if (!$ApplyMasks) {
        $existing = @{}; foreach ($item in $designs) { $existing[[int]$item.id] = $item }
        $families = Get-Content art/hd/gear-families.json -Raw | ConvertFrom-Json
        $evidence = Get-Content build/equipment-audit.json -Raw | ConvertFrom-Json
        foreach ($item in $evidence) {
            if ($item.name -match '(shortbow|longbow) \(u\)$') { continue }
            $family = $families | Where-Object { $item.name -match $_.pattern } | Select-Object -First 1
            if (!$family -or !$item.male.models.Count -or !$item.female.models.Count) { continue }
            if ($item.male.missingModels.Count -or $item.female.missingModels.Count) { throw "Missing models: $($item.id)" }
            if (!$existing.ContainsKey([int]$item.id)) {
                $entry = [pscustomobject]@{id=[int]$item.id; name=$item.name; surfaces=@()}
                $designs += $entry; $existing[[int]$item.id] = $entry
            }
            $existing[[int]$item.id] | Add-Member family $family.family -Force
            $existing[[int]$item.id] | Add-Member style $family.style -Force
        }
    } else {
        $audit = Get-Content build/player-gear-audit.json -Raw | ConvertFrom-Json
        $byId = @{}; foreach ($row in $audit) {
            if (!$byId.ContainsKey([int]$row.id)) { $byId[[int]$row.id] = @{} }
            foreach ($color in $row.sourceColors.PSObject.Properties) {
                $key = [int]$color.Name
                $byId[[int]$row.id][$key] += [int]$color.Value
            }
        }
        $protected = @(0,6798,8741,25238,4626,4550,9104,10275,7595,3610,7975)
        $excluded = @()
        foreach ($item in $designs) {
            if ($OnlyMissing -and $item.surfaces.Count -gt 0) { continue }
            if ($item.paletteMode -eq 'authored') { continue }
            if (!$item.PSObject.Properties['style']) { continue }
            $colors = @($byId[[int]$item.id].Keys | Where-Object { $_ -notin $protected } | Sort-Object)
            if (!$colors.Count) { $excluded += $item; continue }
            $primary = switch ($item.style) {
                'cloth' {'KAWAII_GEAR_LAVENDER'}
                'leather' {'KAWAII_GEAR_MINT'}
                'crystal' {'KAWAII_GEAR_MINT'}
                default {'KAWAII_GEAR_ROSE'}
            }
            $accent = if ($item.style -eq 'metal') {'KAWAII_GEAR_LAVENDER'} else {'KAWAII_GEAR_ROSE'}
            # Keep the dominant source palette as the main surface; selected smaller,
            # lighter regions become contrasting trim. Explicit masks are persisted.
            $dominant = ($colors | Sort-Object { $byId[[int]$item.id][$_] } -Descending | Select-Object -First 1)
            $trim = @($colors | Where-Object { $_ -ne $dominant -and ($_ -band 127) -ge 65 })
            $base = @($colors | Where-Object { $_ -notin $trim })
            $item.surfaces = @([pscustomobject]@{material=$primary; sourceColors=$base})
            if ($trim.Count) { $item.surfaces += [pscustomobject]@{material=$accent; sourceColors=$trim} }
        }
        $excluded | Select-Object id,name | ConvertTo-Json -Depth 4 | Set-Content art/hd/gear-exclusions.json -Encoding UTF8
        $designs = @($designs | Where-Object { $_.id -notin $excluded.id })
    }
    $designs | Sort-Object id | ConvertTo-Json -Depth 12 | Set-Content art/hd/gear-designs.json -Encoding UTF8
    $designs | Group-Object family | Select-Object Name,Count | Format-Table -AutoSize
    Write-Output "Gear item IDs: $($designs.Count)"
} finally { Pop-Location }
