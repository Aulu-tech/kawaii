# Armour details — 0.16.0

The old gear generator often reduced an entire source palette to one material: Bandos chestplate, Masori body and Inquisitor's hauberk were examples. This pass reassigns their existing face regions to contrasting surfaces and adds three original textures. It changes 628 item variants, including degraded, ornamented and recoloured variants already present in the catalogue. The equipment catalogue remains 1,935 item IDs / 3,870 worn body rules.

## Design choices

| Sets | Treatment |
| --- | --- |
| Bandos | Mint plates, pearl spikes, gold fittings, plum stitched body |
| Armadyl | Ice-blue and pearl metal with gold accents and dark recesses |
| Torva | Rose plates, pearl sections, gold edges, mint details and dark lining |
| Masori | Mint panels, rose fabric, gold ornament and plum backing |
| Ancestral / Virtus | Separate cloth panels, contrasting sleeves, gold fittings and darker belts |
| Justiciar | Pearl engraved plates, gold borders and lavender undercloth |
| Inquisitor / Oathplate | Rose, pearl and gold regions with dark joints |
| Crystal | Ice and pearl facets with mint panels and dark backing |
| Barrows / Moon armour | Separate family palettes for metal, cloth, leather, pale details and ornament |
| Metal / god armour | Contrasting plate regions, darker seams and coloured or gold details |
| Void / Mystic | Separate robes, edging, belts and brighter ornament |
| Dragonhide | Mint, ice, rose or lavender panels by original set colour, with pearl detail regions |

The final mappings give 414 item variants three or more materials, 203 two materials, and 11 one material. The masks preserve existing model boundaries. Small pieces that have only one eligible source colour can still use one material. This is a material and surface-detail pass, not new geometry or a hand-unwrapped texture atlas per item. Body skin/hair palettes, existing textured faces, animations and interaction bounds retain their original treatment. Authored Avernic treads, Zaros capes and Tome of Fire mappings are preserved.

## Artwork and inspection

Generated with the built-in imagegen tool; no CLI/API fallback:

- [Pearl metal with lavender engraving](armour-pearl-engraving.png)
- [Champagne-gold filigree](armour-champagne-filigree.png)
- [Dark plum stitched lining](armour-plum-stitch.png)
- [Exact prompts and source paths](prompts/armour-detail.json)

Open `build/previews/armour/index.html` for 21 representative items on both worn body types. Each sheet shows source colours and the new front/rear surfaces using actual cache geometry and compiled UVs. These are flat albedo inspection renders without HD lighting, player animation or camera effects; they are not logged-in screenshots. Protected body faces are grey in the sheets.

## Rebuild and validation

Run `tools/Build-ArmourDetails.ps1`, then `gradlew.bat compileGear -PpreviewGear`. The existing `Build-GearVariance.ps1` also invokes the detail pass, and general mask expansion preserves its authored masks. The offline script selects exact source colours and persists them in `gear-designs.json`; runtime does not classify faces by hue. [Coverage](armour-detail-coverage.json) lists each selected item and its materials.

The compiler validates item identity, both body meshes, source-colour availability and mask overlap against the workspace cache. Regression checks require substantial contrasting areas on 17 representative armour bodies, check specific plate/trim/lining masks, and retain differences between the four dragonhide sets. The broader suite validates all compiled equipment rules and existing cape/book/treads details.

Restart through `Start-Kawaii.cmd` to load Kawaii 0.16.0-dev. Logged-in lighting, pattern scale, seams during animation and readability at gameplay distance still need visual acceptance.

## Startup fix

The local 117 HD startup log showed a material uniform buffer exceeding 65,536 bytes, followed by a shader link failure. Pack preparation now consolidates custom materials only when their source artwork and complete rendering properties match. It remaps NPC, scenery, worn-gear and ground surface references while preserving ground-category names and upstream definitions. The current pack removes 23 duplicate definitions. A regression check protects different transparency properties and ground identifiers from accidental merging. The armour suite passed 95 tests before this startup fix; the targeted pack tests also pass with consolidation enabled.

Live startup verified on 2026-11-17 at 14:03 CET: the corrected development client loaded all 1,935 equipment IDs / 3,870 body rules, and the RTX 3060 Ti renderer logged `117 HD started successfully!`. The client was left open. This verifies startup on the affected GPU; logged-in art acceptance remains pending.
