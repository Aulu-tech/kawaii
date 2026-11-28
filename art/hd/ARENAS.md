# Raid and arena scenery

Version 0.12.0 adds 17 fireplace structure patches covering 39 object selectors, preserving flame/smoke masks. Rose masonry now uses `raid-rose-masonry-v2.png` with stronger cream bevel highlights. See [the expansion notes](BESTIARY-EXPANSION.md).

Version 0.11.0 adds the [Maggot King encounter](MAGGOT-KING.md): five whole scenery patches, two shared-rule splits, one scoped floor rule and one ground patch, covering 41 object variants. Its boss-family NPC surfaces are maintained separately in `maggot-king.json`.

Kawaii 0.8.0 adds three original masonry surfaces and an explicit scenery catalogue for the included HD revision. These are texture/material replacements on selected architecture and terrain, not fog or a screen filter. Coverage is partial; bosses and every room prop have not been redesigned.

| Area | Existing model rules patched | New model rules | Ground rules | Artwork |
| --- | ---: | ---: | ---: | --- |
| Chambers of Xeric | 4 | 1 (eight wall object IDs) | 4 scoped fallback categories | Pearl/periwinkle stone with mint crystal insets |
| Theatre of Blood | 18 | 0 | 0 | Rose gothic masonry |
| Tombs of Amascut | 30 | 0 | 12 | Lotus sandstone, with rose and periwinkle floor accents |
| God Wars Dungeon | 13 | 0 | 0 | Crystal masonry |
| Vorkath / Ungael | 7 | 0 | 0 | Crystal masonry |
| Nightmare | 3 | 0 | 0 | Rose masonry |
| Maggot King | 5 whole rules + 2 shared-rule splits | 1 scoped floor rule + 2 split copies | 1 | Silk nest, ivory bones, rose tissue and mauve earth |

ToB includes mapped Verzik floor/walls, walkways, Nylocas platform/pillars, treasure walls and Xarpus buildings. ToA includes selected lobby/nexus architecture, Apmeken and Ba-Ba walls/floors, Kephri walls/pillars, Crondis/Zebak walls, Het/Akkha walls and burial-chamber architecture. God Wars includes mapped walls, broken pillars/tiles and altars. Counts describe rules and object variants, not distinct rooms or complete arenas.

`arenas.json` saves the entire expected upstream rule beside each selected material. Pack preparation requires an exact match and changes `baseMaterial` for model patches or `groundMaterial` for floor patches. Maggot King patches can also replace explicitly indexed nested color overrides' `baseMaterial`; their mask expressions and other fields remain intact. Shared-rule splits move only reviewed object IDs into a copy with the new material. UV projection, alpha, culling, depth bias, area restrictions and shadow fixes are preserved. A shared object ID can also use its new artwork outside a raid when its existing HD rule has no area restriction.

New Chambers walls are area-restricted and checked for gameval existence and competing model claims. The four Chambers ground rules copy HD's existing global stone/grunge/dirt selectors and are inserted immediately before those fallbacks. Earlier room-specific rules retain priority. HD's existing instance-coordinate conversion handles area lookup.

Water tiles, invisible terrain, attack effects, the Sotetseg maze, Akkha's dedicated tile rule, Kephri hint objects and Bloat's floor-brightness fix are not patched. Boss NPCs are handled separately by the NPC catalogue. Maggot nest floor meshes replace their former water-surface material with opaque silk artwork. Live readability is still unverified.

The launcher writes isolated `model_overrides.json`, `tile_overrides.json` and `ground_materials.json` files into its session pack. `arena-coverage.json` reports the assembled counts. Restart the development client to apply changes. Arena artwork shares the existing session-long world-pack lifetime.

Artwork files: `raid-crystal-masonry.png`, `raid-rose-masonry.png`, `raid-lotus-masonry.png`. Generated with built-in imagegen; prompts are recorded in `prompts/raid-masonry.json` and the main `prompts.json`. The texture gallery includes repeated swatches and per-area rule counts. It is not an in-game preview.

To revise the catalogue, review the selectors in `tools/Build-ArenaCatalogue.ps1`, regenerate it, and run the tests and pack builder. Do not regenerate expected rules just to bypass a changed-HD failure. Logged-in checks still needed: instance placement, UV scale/seams, lighting, combat readability and normal/hard/challenge raid variants.
