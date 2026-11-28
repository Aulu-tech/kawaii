# Araxxor and silk pass — 0.14.0

Araxxor's live (`13668`) and dead (`13669`) models now use dedicated rose carapace, lavender legs, pearl spikes/details and dark plum joint surfaces. The dominant body palette (138, 142, 148, 154) uses the new carapace texture instead of muted marble. Both model tuples and every selected source color are checked against the cache evidence. The green venom and cyan web-effect palettes remain unchanged. Minion and egg NPC combat colors are not repainted by this pass.

## Why the boss could look unchanged

The latest local client startup recorded during this pass still referenced `1.6.0-kawaii.2`. The source-color matching correction is in the included `1.6.0-kawaii.3` renderer: earlier rendering paths compared exact source masks against colors altered by lighting, and could discard the masks when legacy model caching was unavailable. This pass keeps that correction and tests the actual generated Araxxor masks through HD normalization and source-color selection at multiple lighting values, including protected effect colors.

Restart with `Start-Kawaii.cmd` to load the current renderer and rebuilt artwork. Rebuilding files does not replace classes inside an already running client. The client log provides evidence of the older build, not proof that it was the only visual issue.

## Arena and surrounding caves

Sixteen explicit scenery patches cover 81 symbolic object selectors: cave entry/exit, tunnels, wall and ceiling pieces, webbed stalagmites, floor-web props, decorative eggs and egg sacks, bones, the scoreboard structure, webbed trees and rocks beside the venom pool. Four ground rules cover the arena's floor and web overlay and both araxyte-cave web categories.

The floor uses quiet grey-lilac earth with sparse fine silk. Cave walls use a separate lilac rock texture. Hanging webs use a transparent, double-sided material with real gaps; they no longer use an opaque purple floor painting. The old dense web paintings are retired from all three shared `GROUND_WEB` material roots, so shared uses elsewhere also receive the quieter opaque surface. Only the selected Araxxor scenery rules use the new transparent silk material.

The ground-web and bone rules are split to retain unrelated objects. Existing UV mappings, alpha conditions, wind behavior and rendering fixes remain. Black cave boundaries, hidden web backing, grass details, venom water, ripples and effect colors retain their rules. HD ground-texture and blending conditions remain respected; conditional packed-earth fallbacks are unchanged.

## Artwork

Generated with the built-in imagegen tool; no API/CLI fallback was used. Final project assets:

- [Sparse floor silk](araxxor-silk-floor-v2.png)
- [Transparent hanging silk](araxxor-hanging-silk.png)
- [Rose carapace](araxxor-rose-carapace.png)
- [Lilac cavern rock](araxxor-lilac-cavern.png)
- [Exact prompts, source paths and selected silk revision](prompts/araxxor.json)

The first hanging-silk candidate was rejected for thick bands. The selected revision has about 2.3% of pixels at alpha 128 or higher, about 31.2% fully transparent pixels, and mostly faint antialiasing elsewhere. The web regression requires visible strands and open gaps while rejecting opaque sheets. Generated source art and model-mask previews are not screenshots of the logged-in game.

## Rebuild and verification

`tools/Build-AraxxorPass.ps1` applies the authored boss palettes, custom materials and pinned scenery rules. `Build-BestiaryDesigns.ps1` invokes its boss pass; `Build-ArenaCatalogue.ps1` invokes its scenery pass, so regeneration retains this work. The existing audit checks model palettes and protects effect colors. `KawaiiAraxxorPackTest` exercises generated boss masks through the HD matcher, transparent versus opaque material handling, and selected scenery boundaries. The broader suite checks all preserved HD fields and unrelated rules.

Final HD lighting, web visibility at gameplay distance, boss animations and frame rate still need logged-in review. This pass changes materials on existing geometry; it does not replace Araxxor's mesh or animations.
