# Bestiary, equipment and contrast pass — 0.12.0

This pass adds 409 worn item IDs (1,935 total, 3,870 body rules) and 653 NPC definitions (779 total). Counts include alternate definitions and states, not 653 distinct species. These are authored material assignments on existing geometry; they do not replace meshes or animations. Logged-in appearance has not been accepted yet.

## Equipment

New families cover skill/achievement and god capes, magic books, spirit/dragon shields, wards, defenders, utility shields, third-age and gilded equipment, skilling weapons, ballistas, wilderness equipment and utility armour. All nine Avernic treads IDs have separate plum panels, mint detailing, lavender soles, cream edges and rose accents; single-stone and max variants have distinct gem materials. Both worn body types are compiled.

The broader gear palette now distinguishes rose dragon equipment, mint adamant/crystal pieces, icy rune/blue gear, ivory steel/white armour, honey bronze/gilded pieces and plum black/abyssal gear. Skill capes use coordinated color groups. Source face masks stay explicit; protected player body colors and existing textured faces are preserved. The earlier Zaros cape and charged/empty Tome of Fire masks remain authored exceptions.

## NPCs

`bestiary-families.json` selects candidates only during offline cache inspection. `bestiary.json` contains exact NPC IDs, gameval symbols, model tuples and post-recolor integer face masks. There is no runtime name matching or scene-wide hue filter.

Coverage includes dragons, demons, giants, undead and slayer creatures; King Black Dragon, Vorkath, all three Zulrah forms, Cerberus, Kraken, the four God Wars generals and their bodyguards, Wilderness bosses, Hydra forms, Obor, Bryophyta, Sarachnis, Hespori, Scurrius, Araxxor, Muspah and Kalphite Queen forms. Boss forms have distinct palette assignments. Attack projectiles and ground mechanics are not selected by these NPC rules.

101 banker definitions and nine Grand Exchange staff definitions receive clothing surfaces. Hair, skin, eyes and their NPC recolors are excluded. NPC garment palettes must not use the equipment compiler's broader player-body exclusions: those include default shirt and trouser colors.

The audit excludes colors shared with existing textured faces or effectively invisible faces. Araxxor's green poison and cyan web-effect palettes embedded in the NPC model are also retained. Small details and explicit exclusions remain unchanged; see `bestiary-exclusions.json`. `bestiary-evidence.json` records the source model/palette evidence, including retained colors and component palettes. Inspection images in `build/bestiary-*.png` show source geometry and selected masks, not final game shading.

Existing HD NPC rules are pinned by behavior. The builder splits selected NPCs out of shared rules, preserves unrelated NPC/object selectors, and copies rendering fixes and area/season restrictions. Existing nested color masks retain first-match priority, including Hydra's shadow mask. A missing or changed pinned behavior stops pack preparation.

## Artwork and fireplaces

Three new original surfaces add mint scales, lilac hide and rose shell. Revised rose enamel and rose masonry have much stronger cream highlights and darker recesses. Files and exact prompts are in `prompts/bestiary-contrast.json`; generated with the built-in image tool. The pack now uses 65 raster surfaces across 213 material roots.

17 fireplace rules cover common brick hearths, Draynor, Meiyerditch, Digsite, Sorceress Garden, Keldagrim, Seers, Blue Moon Inn, Falador Party Room and Castle Drakan variants. Rose masonry, ivory/crystal stone, honey wood and plum metal replace selected structural materials. Existing flame/smoke alpha rules, UVs, animation and depth fixes survive. This is fireplace structure coverage, not a replacement fire animation.

## Rebuild

Use the workspace cache and cached JDK/Gradle settings described in the repository. Run `auditBestiary`, then `tools/Build-BestiaryDesigns.ps1`; run the audit again to refresh mask previews. For gear, run `tools/Expand-BestiaryGear.ps1`, `compileGear -PinspectGear`, `tools/Build-GearVariance.ps1`, then `compileGear`. `tools/Build-ArenaCatalogue.ps1` rebuilds scenery patches. `Start-Kawaii.ps1 -Check` verifies the compiled pack and renderer fixtures.

Live review should cover GE/banker skin boundaries, each boss form's readability, moving Avernic treads, the revised highlight scale under HD lighting, and lit/unlit hearths. The complete game is not yet covered.
