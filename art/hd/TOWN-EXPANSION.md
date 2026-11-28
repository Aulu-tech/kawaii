# Town surfaces and NPC rendering — 0.13.0

This pass adds 512 NPC definitions: 112 merchants and shop staff, 329 guard/warrior/knight variants, and 71 monks, priests, druids and wizards. The combined NPC catalogue now contains 1,291 definitions. Variants and quest states count separately; these are material assignments on existing meshes, not new character models.

Merchants receive mint clothing and cream trim, guards lavender armour with rose details, and temple NPCs cream garments with lavender trim. Existing banker lavender/cream and GE staff mint/honey designs remain. Exact post-recolor cache masks protect skin, hair, eyes, existing textures and hidden faces. Existing town designs are excluded from candidate selection to avoid duplicate claims. All new candidates have saved model and palette evidence in `bestiary-evidence.json`; twelve candidates remain excluded in `bestiary-exclusions.json`.

## Rendering correction

The prior exact NPC masks were compared with lit colors in the legacy renderer and dynamic zone uploads. Lighting changes the low seven color bits, so a covered clerk's uniform could fail to select its material. NPC surfaces now opt into `matchUnlitFaceColors`, using the original model palette while preserving each upstream alpha/color mask's priority. Missing source colors fail closed. The launcher already requests unlit colors for the equipment extension.

Source masks survive disabled or unavailable legacy UV caching. UV cache keys now include the source palette, geometry, connectivity and orientation for these rules, and the zone uploader avoids reusing a lit-color match across different source colors. Other HD masks retain their existing color-matching behavior. Pack preparation requires the new field in the compiled HD JAR.

## Scenery

Seventy additional HD scenery rules explicitly cover GE floor pieces, counters, central pillars, arches, banners, canopies and clan fixtures; bank booths; market stalls; benches and a lamp post. Honey counters, ivory pillars, rose stone details, mint fabric and lavender trim use existing original Kawaii artwork. The GE floor rule is split so its unrelated fairy-ring object retains its prior rule.

Town scenery and the existing seventeen fireplace rules now force their selected structural material changes even when ordinary HD model textures are disabled. Explicitly selected nested surfaces receive the same flag; unselected alpha, glass, foliage, animation and rendering fixes are retained. Flame animations remain unchanged. Herb-stall foliage is excluded from the structural pass.

The cumulative scenery catalogue patches 169 rules, adds five rules (including three splits), and addresses 974 distinct symbolic object selectors across nine groups. These are selected fixtures and variants, not fully redesigned towns. The pack uses 65 raster surfaces mapped to 216 material roots. Equipment coverage remains 1,935 item IDs / 3,870 body rules.

## Rebuild and review

Run `auditBestiary`, `tools/Build-BestiaryDesigns.ps1`, then `auditBestiary` again for mask previews. `tools/Build-ArenaCatalogue.ps1` now also invokes `tools/Extend-TownScenery.ps1`; the latter can be run independently. `Start-Kawaii.ps1 -Check` runs plugin checks and the focused HD equipment, source-color and legacy upload regressions, then prepares the artifacts.

Regression checks exercise lighting variation, different source colors with identical lit values, alpha-mask precedence, missing source data, cache identity, and actual legacy material-buffer output without a UV cache. Scenery checks preserve untargeted rules and the fairy ring. Generated model previews show source geometry and selected faces, not final HD shading. Logged-in appearance and busy-scene performance still need review.

Restart through `Start-Kawaii.cmd` to load both the updated renderer and artwork. No running client is replaced by the build.
