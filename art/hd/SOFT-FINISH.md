# Softer environments and weapon details — 0.17.0

Replaced world and arena surfaces now use a 0.62 diffuse brightness multiplier and a maximum specular strength of 0.035. Their inherited HD variants keep darker values, but brightness boosts are capped at 1.06 before applying that multiplier. This removes cases such as the 3.25x brick variant overpowering the pale artwork. Texture patterns and colour distinctions remain; the adjustment is in material lighting, not a screen overlay. Dedicated character and gear materials retain their brightness. Unmapped materials and emissive fire/cape effects retain their behaviour.

The source masks for 16 weapon item IDs now separate structural regions using the existing engraved pearl metal, champagne filigree, plum lining and coloured surfaces. Coverage includes standard, Holy and Sanguine Scythes of Vitur and their mapped charged/uncharged variants, Tumeken's shadow, Ghrazi rapier, Osmumten's fang including the ornamented form, Twisted bow and Dragon hunter lance. The Holy scythe now separates its pearl blade, dark shaft and gold ornament instead of applying pale linen across them. No new material definitions were added.

`tools/Build-WeaponDetails.ps1` regenerates the exact source-colour masks; `Build-GearVariance.ps1` invokes it after the armour pass. `compileGear -PpreviewGear` builds both worn body rules and offline previews, including the three scythe styles, at `build/previews/armour/index.html`. [Coverage](weapon-detail-coverage.json) records each item ID and its materials. Skin/hair, existing textured faces, meshes and animations retain their existing handling.

Regression checks exercise inherited brightness and specular limits, protected emissive/unmapped surfaces, and contrasting weapon regions on both worn body types. The existing GPU material consolidation remains enabled. In-game lighting and the appearance of these changes at gameplay distance still need visual acceptance.

Validation: all 98 root tests passed, all 3,870 worn body rules compiled, and the pack prepared successfully. Material consolidation retains 715 definitions after merging 13 duplicates; environment and character definitions with different brightness remain separate. This pass did not run a new logged-in visual check.

Both the RuneLite plugin annotation and Plugin Hub metadata use the exact description `Kawaii`. Restart through `Start-Kawaii.cmd` to load the rebuilt plugin and pack.
