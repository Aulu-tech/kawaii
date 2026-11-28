$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $pack = Get-Content art/hd/pack.json -Raw | ConvertFrom-Json
    $assets = [ordered]@{
        KAWAII_GEAR_ARMOUR_PEARL='armour-pearl-engraving.png'
        KAWAII_GEAR_ARMOUR_GOLD='armour-champagne-filigree.png'
        KAWAII_GEAR_ARMOUR_LINING='armour-plum-stitch.png'
    }
    foreach ($name in $assets.Keys) {
        if ($name -notin $pack.customMaterials.name) { $pack.customMaterials += [pscustomobject]@{name=$name} }
        $pack.replacements | Add-Member $name $assets[$name] -Force
    }
    $designs = @(Get-Content art/hd/gear-designs.json -Raw | ConvertFrom-Json)
    $families = @('Torva','Bandos and Armadyl','Masori','Ancestral','Justiciar','Inquisitor',
        'Metal armour','God rune','Crystal','Blood Moon','Blue Moon','Eclipse Moon',
        'Barrows plate','Barrows leather','Barrows cloth','Void','Oathplate','Dragonhide','Mystic')
    $report = @()
    # Offline design decisions only. The output keeps exact source-color masks; runtime never guesses by hue.
    foreach ($item in $designs) {
        if ($item.family -notin $families -and $item.name -notmatch '^Virtus ') { continue }
        if ($item.paletteMode -eq 'authored' -and !$item.detailProfile) { continue }
        $colors = @($item.surfaces.sourceColors | Sort-Object -Unique)
        $groups = [ordered]@{}
        $metalMain = switch -Regex ($item.name) {
            '^Bronze ' {'gold';break} '^(Iron|Rune) ' {'ice';break}
            '^Steel ' {'pearl';break} '^Black ' {'rose';break}
            '^Adamant ' {'mint';break} default {'lavender'}
        }
        foreach ($color in $colors) {
            $h=$color -shr 10; $s=($color -shr 7) -band 7; $l=$color -band 127
            $role = switch ($item.family) {
                'Torva' {
                    if ($h -ge 47) {'mint'} elseif ($s -gt 0) {'gold'}
                    elseif ($l -lt 18) {'lining'} elseif ($l -ge 65) {'gold'}
                    elseif ($l -ge 38) {'pearl'} elseif ($l -ge 28) {'lavender'} else {'rose'}; break
                }
                'Bandos and Armadyl' {
                    if ($item.name -like 'Bandos*') {
                        if ($h -eq 10 -and $s -eq 0) {'mint'} elseif ($h -eq 8) {'pearl'}
                        elseif ($h -eq 9) {'gold'} elseif ($h -eq 0) {'lining'}
                        elseif ($h -eq 5) {'rose'} else {'lining'}
                    } else {
                        if ($h -eq 42) { if ($l -ge 76) {'pearl'} elseif ($l -lt 50) {'lining'} else {'ice'} }
                        elseif ($h -in @(8,6)) {'gold'} else {'rose'}
                    }; break
                }
                'Masori' {
                    if ($h -eq 6) {'gold'} elseif ($h -eq 32) {'mint'}
                    elseif ($h -in @(26,37) -or ($h -eq 0 -and $s -eq 0)) {'lining'}
                    elseif ($h -eq 42) {'pearl'} else {'rose'}; break
                }
                'Ancestral' {
                    if ($h -eq 6 -and $s -ge 6) {'gold'} elseif ($h -in @(6,10)) {'linen'}
                    elseif ($h -eq 42) {'lavender'} elseif ($h -eq 48) {'rose'}
                    elseif ($h -eq 0 -or $h -eq 5) {'lining'} else {'mint'}; break
                }
                'Justiciar' {
                    if ($h -eq 58) {'pearl'} elseif ($h -eq 6) {'gold'}
                    elseif ($h -in @(42,53)) {'lavender'} else {'lining'}; break
                }
                'Inquisitor' {
                    if ($h -in @(3,5)) {'gold'} elseif ($s -gt 0) {'rose'}
                    elseif ($l -le 20) {'lining'} elseif ($l -ge 37) {'pearl'} else {'lavender'}; break
                }
                'Metal armour' {
                    if ($item.name -like 'Dragon *') {
                        if ($h -eq 42 -or $l -ge 85) {'pearl'} elseif ($l -le 8) {'lining'}
                        elseif ($l -le 18) {'lavender'} elseif ($l -ge 28) {'gold'} else {'rose'}
                    } elseif ($s -gt 0 -and $h -gt 0) {
                        if ($h -eq 5 -and $l -le 30) {'lining'}
                        elseif ($h -ge 16) {if ($h -lt 30) {'mint'} elseif ($h -lt 45) {'ice'} else {'rose'}}
                        elseif ($metalMain -eq 'gold') {'rose'} else {'gold'}
                    } elseif ($s -gt 0) {if ($metalMain -eq 'gold') {'rose'} else {'gold'}}
                    elseif ($l -le 16) {'lining'} elseif ($l -le 30) {'lavender'}
                    elseif ($l -le 37) {'lining'} elseif ($l -le 45) {'pearl'}
                    elseif ($metalMain -eq 'pearl' -and $l -lt 60) {'lavender'} else {$metalMain}; break
                }
                'God rune' {
                    if ($s -gt 0) {
                        switch -Regex ($item.name) {
                            '^Saradomin' {'ice';break} '^Guthix' {'mint';break}
                            '^Ancient' {'lavender';break} default {'rose'}
                        }
                    } elseif ($l -le 16) {'lining'} elseif ($l -le 30) {'lavender'}
                    elseif ($l -le 50) {'gold'} else {'pearl'}; break
                }
                'Crystal' {
                    if ($h -eq 37) {if ($l -ge 100) {'pearl'} else {'ice'}}
                    elseif ($h -eq 32) {if ($l -le 30) {'lining'} else {'mint'}}
                    elseif ($s -gt 0) {'rose'} else {'lining'}; break
                }
                'Blood Moon' {
                    if ($h -eq 5) {'pearl'} elseif ($h -eq 6) {'gold'}
                    elseif ($h -eq 3 -and $l -ge 22) {'rose'} else {'lining'}; break
                }
                'Blue Moon' {
                    if ($h -in @(35,37,42)) {'pearl'} elseif ($h -eq 45) {'gold'}
                    elseif ($l -ge 60) {'ice'} elseif ($l -ge 45) {'lavender'} else {'lining'}; break
                }
                'Eclipse Moon' {
                    if ($h -eq 26) {'mint'} elseif ($h -eq 6) {'gold'}
                    elseif ($l -ge 20) {'rose'} else {'lining'}; break
                }
                'Barrows plate' {
                    if ($h -eq 8 -or $h -eq 6) {'gold'} elseif ($h -eq 4 -or $h -eq 7) {'rose'}
                    elseif ($l -le 16) {'lining'} elseif ($s -eq 0 -or $l -ge 38) {'pearl'}
                    else {'lavender'}; break
                }
                'Barrows leather' {
                    if ($h -eq 7) {'gold'} elseif ($h -eq 14) {'mint'}
                    elseif ($h -eq 8) {'rose'} elseif ($l -le 14) {'lining'}
                    elseif ($l -ge 60) {'pearl'} else {'lavender'}; break
                }
                'Barrows cloth' {
                    if ($h -eq 14) {'rose'} elseif ($h -eq 16) {'gold'}
                    elseif ($l -le 16) {'lining'} else {'lavender'}; break
                }
                'Void' {
                    if ($h -eq 0) {if ($l -ge 90) {'linen'} elseif ($l -ge 30) {'lavender'} else {'lining'}}
                    elseif ($h -eq 7) {'rose'} elseif ($h -in @(3,4,6,9)) {'gold'}
                    elseif ($h -eq 42) {'pearl'} else {'mint'}; break
                }
                'Oathplate' {
                    if ($s -ge 5) {'gold'} elseif ($s -eq 1) {'pearl'}
                    elseif ($l -le 18) {'lining'} elseif ($l -ge 35) {'lavender'} else {'rose'}; break
                }
                'Dragonhide' {
                    if ($h -eq 21) {
                        if ($l -gt 16) {'pearl'} else {
                            switch -Regex ($item.name) {
                                '^Blue ' {'ice';break} '^Red ' {'rose';break}
                                '^Black ' {'lavender';break} default {'mint'}
                            }
                        }
                    } elseif ($h -in @(7,8)) {'gold'}
                    elseif ($h -eq 10) {'rose'} elseif ($l -ge 50) {'pearl'} else {'lining'}; break
                }
                'Mystic' {
                    if ($h -eq 28 -or $h -eq 42) {'pearl'} elseif ($h -eq 4) {'gold'}
                    elseif ($h -eq 38) {'lavender'} elseif ($h -eq 39) {
                        if ($s -eq 0) {'pearl'} elseif ($s -ge 6) {'gold'} else {'rose'}
                    }
                    elseif ($l -ge 100) {'linen'} else {'lining'}; break
                }
                default { # Selected Virtus robes only.
                    if ($h -eq 48) {'lavender'} elseif ($h -eq 10) {'gold'}
                    elseif ($s -gt 0) {'rose'} elseif ($l -ge 30) {'pearl'} else {'lining'}
                }
            }
            $material = switch ($role) {
                'pearl' {'KAWAII_GEAR_ARMOUR_PEARL'} 'gold' {'KAWAII_GEAR_ARMOUR_GOLD'}
                'lining' {'KAWAII_GEAR_ARMOUR_LINING'} 'linen' {'KAWAII_GEAR_PARCHMENT'}
                default { 'KAWAII_GEAR_' + $role.ToUpperInvariant() }
            }
            if (!$groups.Contains($material)) { $groups[$material]=@() }
            $groups[$material]+=$color
        }
        $item.surfaces = @($groups.Keys | ForEach-Object { [pscustomobject]@{material=$_;sourceColors=@($groups[$_])} })
        $item | Add-Member paletteMode 'authored' -Force
        $item | Add-Member detailProfile 'armour-0.16' -Force
        $report += [pscustomobject]@{id=$item.id;name=$item.name;family=$item.family;materials=@($groups.Keys)}
    }
    $pack | ConvertTo-Json -Depth 30 | Set-Content art/hd/pack.json -Encoding UTF8
    $designs | ConvertTo-Json -Depth 12 | Set-Content art/hd/gear-designs.json -Encoding UTF8
    $report | ConvertTo-Json -Depth 6 | Set-Content art/hd/armour-detail-coverage.json -Encoding UTF8
    Write-Output "Detailed armour item IDs: $($report.Count); three or more materials: $(@($report|Where-Object {$_.materials.Count -ge 3}).Count)"
} finally { Pop-Location }
