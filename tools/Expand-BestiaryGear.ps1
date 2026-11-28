$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $families = @(Get-Content art/hd/gear-families.json -Raw | ConvertFrom-Json)
    $additions = @(
        @{family='Capes: skill and achievement'; pattern='^(Attack|Strength|Defence|Ranging|Prayer|Magic|Runecraft|Construction|Hitpoints|Agility|Herblore|Thieving|Crafting|Fletching|Slayer|Hunter|Mining|Smithing|Fishing|Cooking|Firemaking|Woodcutting|Woodcut\.|Farming|Sailing|Music|Quest point|Achievement diary|Max) cape(\(t\)| \(.*\))?$'; style='cloth'},
        @{family='Capes: gods and combat'; pattern='^((Imbued )?(Saradomin|Guthix|Zamorak)( max)? cape|Mythical( max)? cape|Obsidian cape|Soul cape|Ardougne cloak [1-4]|Ava.s (accumulator|attractor|assembler)|Masori assembler|Dizana.s quiver)( \(.*\))?$'; style='cloth'},
        @{family='Offhands: magic books'; pattern='^(Tome of (water|earth)|Mage.s book|Holy book|Unholy book|Book of (balance|darkness|law|war)|Necromancy book)( \(.*\))?$'; style='cloth'},
        @{family='Offhands: spirit and dragon'; pattern='^((Blessed |Arcane |Spectral |Elysian )?Spirit shield|Dragonfire shield|Dragonfire ward|Ancient wyvern shield|Anti-dragon shield|Elidinis. ward|Malediction ward|Odium ward|Dinh.s (blazing )?bulwark)( \(.*\))?$'; style='metal'},
        @{family='Offhands: defenders'; pattern='^((Bronze|Iron|Steel|Black|Mithril|Adamant|Rune) defender|Ghommal.s avernic defender [56])(\(.*\)| \(.*\))?$'; style='metal'},
        @{family='Offhands: utility'; pattern='^(Mirror shield|Elemental shield|Mind shield|Granite shield|Toktz-ket-xil|Falador shield [1-4]|V.s shield|Neitiznot shield|Hard leather shield|Oak shield|Willow shield|Maple shield|Yew shield|Magic shield|Redwood shield)$'; style='leather'},
        @{family='Third age and gilded'; pattern='^(3rd age (full helmet|platebody|platelegs|plateskirt|kiteshield|range coif|range top|range legs|vambraces|mage hat|robe top|robe|amulet|cloak|druidic robe top|druidic robe bottoms|druidic cloak|druidic staff|longsword|wand)|Gilded (full helm|platebody|platelegs|plateskirt|kiteshield|sq shield|med helm|chainbody|boots|scimitar|2h sword))$'; style='metal'},
        @{family='Weapons: skilling tools'; pattern='^(Bronze|Iron|Steel|Black|Mithril|Adamant|Rune|Dragon|Crystal|Infernal|Gilded|3rd age) (axe|felling axe|pickaxe|harpoon)( \(.*\))?$'; style='metal'},
        @{family='Weapons: ballista and thrown'; pattern='^((Light|Heavy) ballista|Tonalztics of Ralos|Zombie axe|Excalibur|Ancient mace|Brine sabre|Granite hammer|Colossal blade|Barronite mace|Hill giant club|Sulphur blades|Dual macuahuitl|Dharok.s greataxe)( \(.*\))?$'; style='metal'},
        @{family='Armour: wilderness'; pattern='^((Corrupted )?(Vesta.s|Statius.s|Morrigan.s|Zuriel.s) .+|Sanguine torva (full helm|platebody|platelegs))( \(.*\))?$'; style='metal'},
        @{family='Armour: utility and ranged'; pattern='^(Mixed hide (cape|top|legs|boots)|Frog-leather (body|chaps|boots)|Spined (helm|body|chaps|boots|gloves)|Rock-shell (helm|plate|legs|boots|gloves)|Skeletal (helm|top|bottoms|boots|gloves)|Yak-hide armour|Fremennik (helm|shield)|White (full helm|med helm|platebody|platelegs|plateskirt|chainbody|kiteshield|sq shield|boots|gloves))( \(.*\))?$'; style='leather'}
    )
    foreach ($family in $additions) { if ($family.family -notin $families.family) { $families += [pscustomobject]$family } }
    $families | ConvertTo-Json -Depth 6 | Set-Content art/hd/gear-families.json -Encoding UTF8
    & ./tools/Expand-GearDesigns.ps1
    $count = @(Get-Content art/hd/gear-designs.json -Raw | ConvertFrom-Json).Count
    if ($count -gt 2048) { throw "Equipment renderer capacity exceeded: $count" }
} finally { Pop-Location }
