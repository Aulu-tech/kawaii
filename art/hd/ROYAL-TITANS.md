# Royal Titans and Ice Dungeon approach — 0.15.0

Branda now receives rose enamel armour, warm raspberry volcanic stone and pearl trim. Eldric receives pale blue and seafoam ice, lavender details and ivory frost highlights. Separate materials keep the two bosses visually distinct. This pass adds 17 NPC definitions, bringing the combined NPC catalogue to 1,308 definitions.

## Bosses and nearby creatures

The exact Royal Titans selectors cover Branda active/inactive (`12596`, `14148`), Eldric active/inactive (`14147`, `14149`), fire/ice elementals (`14150`, `14151`), and both ordinary and POH pet forms (`10476`, `12592`, `12593`, `12595`). Nearby ice warriors (`2841`, `2842`, `2851`) and skeletal wyverns (`465`–`468`) also receive frost and pearl surfaces. The fully excluded ice-warrior variant `13802` remains recorded in the exclusion catalogue.

Cache inspection verifies exact model tuples and source face masks. The active Branda masks cover 2,174 of 2,485 visible model faces; active Eldric covers 3,050 of 3,071. Eldric's translucent body remains translucent: rejecting every face with alpha would leave much of him unchanged. Hidden/textured surfaces remain protected; Branda also preserves translucent source colors. Combat attack objects and timer NPCs are outside this catalogue. These figures establish mapped coverage, not final visual quality.

## Arena and approach

Twenty-three scenery patches cover 87 symbolic object selectors across the Royal Titans arena and Asgarnia Ice Dungeon approach. Selected surfaces include entrance/exit pieces, cave walls, ice formations, snow piles, lantern walls, the east shortcut, wyvern shortcut, throne, scoreboard, trapdoor, ice floes, and volcanic trim. Ice, pearl snow, lilac rock and mauve earth provide contrasting surfaces rather than one shared tint. Lava surfaces and water retain HD behavior.

Seven shared object rules are split so unrelated objects retain their existing materials. One upstream rule only supplied a shadow fix; the merger now supports explicitly adding a base material and box UVs to a declared subset. Six large approach props use this path while retaining their shadow threshold. All other objects in that shared rule retain the original rendering fix.

Five existing ground rules receive explicit replacements. Seven additional ground categories are copied into the `ASGARNIA_ICE_DUNGEON` area before the global fallbacks, after HD's more specific room rules. This covers ordinary approach ground as well as the boss room. Existing conditions, blending, water definitions and global fallback rules remain intact. Unlisted objects and unrelated areas are not claimed as complete.

## Artwork

Generated with the built-in imagegen tool; no API/CLI fallback was used. Final assets and exact prompts:

- [Pearl frost](royal-titans-pearl-frost.png)
- [Rose basalt](royal-titans-rose-basalt.png)
- [Exact prompts and generated source paths](prompts/royal-titans.json)

The pass also uses existing pearl, rose enamel, lavender, snow, cave-rock and earth artwork. Source swatches and static mask previews are inspection aids, not logged-in screenshots.

## Rebuild and verification

`auditBestiary` refreshes model evidence from the workspace cache. `tools/Build-BestiaryDesigns.ps1` builds the exact NPC masks from that evidence. The Royal Titans families use explicit gameval lists so similarly named effects are not selected accidentally. `tools/Build-RoyalTitansPass.ps1` rebuilds the scenery and ground mappings; `tools/Build-ArenaCatalogue.ps1` invokes it during catalogue regeneration.

Validation passed: 92 root tests and 14 targeted HD tests, plus pack preparation, texture-gallery generation and a 1,195-definition bestiary audit. The new regression checks exercise generated boss masks through HD normalization and source-color matching at multiple lighting values, retained alpha, protected colors, approach floor scope, untouched water, and the split shadow-fix rule.

Launch with `Start-Kawaii.cmd` after closing the old development client to load Kawaii 0.15.0-dev and the included HD 1.6.0-kawaii.3 renderer. An already running client does not reload newly compiled classes. Logged-in boss animations, texture scale, lighting, combat readability and performance still need visual acceptance. Existing meshes and animations remain unchanged.
