$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $designs=@(Get-Content art/hd/gear-designs.json -Raw|ConvertFrom-Json)
    $report=@()
    foreach($item in $designs) {
        if($item.name -notmatch 'Scythe of Vitur|^Tumeken.s shadow|^Ghrazi rapier|^Osmumten.s fang|^Twisted bow$|^Dragon hunter lance$'){continue}
        $groups=[ordered]@{}
        foreach($color in @($item.surfaces.sourceColors|Sort-Object -Unique)) {
            $h=$color -shr 10;$s=($color -shr 7) -band 7;$l=$color -band 127
            $role=switch -Regex ($item.name) {
                '^Holy Scythe' {
                    if($h -eq 58){'ARMOUR_PEARL'}elseif($h -eq 6){'ARMOUR_GOLD'}
                    elseif($h -eq 38){'ROSE'}else{'ARMOUR_LINING'};break
                }
                '^Sanguine Scythe' {
                    if($color -in @(12,16)){'ARMOUR_LINING'}elseif($color -in @(26,41,53)){'ARMOUR_PEARL'}
                    elseif($color -in @(406,427)){'ARMOUR_GOLD'}elseif($color -in @(784,790,796)){'MINT'}else{'ROSE'};break
                }
                '^Scythe' {
                    if($color -in @(16,20)){'ARMOUR_LINING'}elseif($color -in @(24,61,78)){'ARMOUR_PEARL'}
                    elseif($color -in @(28,33,37,41,49,53)){'ARMOUR_GOLD'}
                    elseif($color -in @(784,790,796)){'MINT'}else{'ROSE'};break
                }
                '^Tumeken' {
                    if($h -eq 6){if($l -ge 80){'ARMOUR_PEARL'}else{'ARMOUR_GOLD'}}
                    elseif($h -in @(7,8)){'MINT'}elseif($h -eq 0 -and $s -gt 0){'ROSE'}
                    elseif($h -eq 5){'ARMOUR_PEARL'}else{'ARMOUR_LINING'};break
                }
                '^Ghrazi' {
                    if($h -eq 62){'ROSE'}elseif($l -le 30){'ARMOUR_LINING'}
                    elseif($l -le 60){'ARMOUR_GOLD'}else{'ARMOUR_PEARL'};break
                }
                '^Osmumten' {
                    if($h -eq 21){if($l -ge 48){'ARMOUR_PEARL'}else{'ICE'}}
                    elseif($h -in @(6,7,8)){'ARMOUR_GOLD'}elseif($s -gt 0){'ROSE'}else{'ARMOUR_LINING'};break
                }
                '^Twisted' {
                    if($h -eq 10){'ARMOUR_GOLD'}elseif($h -in @(12,13)){'MINT'}
                    elseif($l -le 16){'ARMOUR_LINING'}elseif($l -ge 33){'ARMOUR_PEARL'}else{'ROSE'};break
                }
                '^Dragon hunter' {
                    if($h -in @(12,13)){'ARMOUR_PEARL'}elseif($h -ge 28){'MINT'}
                    elseif($l -le 20){'ARMOUR_LINING'}elseif($l -ge 33){'ARMOUR_GOLD'}else{'ROSE'};break
                }
            }
            $material='KAWAII_GEAR_'+$role
            if(!$groups.Contains($material)){$groups[$material]=@()};$groups[$material]+=$color
        }
        $item.surfaces=@($groups.Keys|ForEach-Object {[pscustomobject]@{material=$_;sourceColors=@($groups[$_])}})
        $item|Add-Member paletteMode 'authored' -Force
        $item|Add-Member detailProfile 'weapon-0.17' -Force
        $report+=[pscustomobject]@{id=$item.id;name=$item.name;materials=@($groups.Keys)}
    }
    $designs|ConvertTo-Json -Depth 12|Set-Content art/hd/gear-designs.json -Encoding UTF8
    $report|ConvertTo-Json -Depth 6|Set-Content art/hd/weapon-detail-coverage.json -Encoding UTF8
    Write-Output "Detailed weapon variants: $($report.Count)"
}finally{Pop-Location}
