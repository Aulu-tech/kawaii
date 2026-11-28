# Maggot King and lair — 0.11.0

Six original painted textures give the boss and its lair a shared rose, lilac and ivory style. This is an explicit model/material overhaul; it does not add fog or tint the screen. The existing darkwood canopy artwork also applies to trees using those shared materials.

## Boss family

`maggot-king.json` targets the five definitions present in the pinned game data:

| NPC | ID | Cached model | Selected faces |
| --- | ---: | ---: | ---: |
| Maggot King | 15742 | 61512 | 3,631 / 3,733 |
| Maggot King Corpse | 15741 | 61512 | 3,631 / 3,733 |
| Ur-maggot larvae | 15743 | 61578 | 216 / 223 |
| Maggot marquess | 15740 | 61513 | 3,277 / 3,279 |
| House pet variant | 16293 | 61513 | 3,277 / 3,279 |

Lilac membranes cover the wings; rounded rose carapace covers the red body regions; pearl folds cover pale larval/abdomen sections; ivory striations cover ribs and bony projections. Explicit source-color masks retain small accent regions (boss colors 928/46866, pet 928, larvae 0/262). Models, animation definitions, silhouettes and interaction geometry are unchanged. Face counts describe the inspected cached geometry, not screen pixels or proof of live appearance.

Run `:auditMaggot` against the workspace cache copy to verify the five models and exact selected colors. It writes `build/maggot-audit.json`, the combined model inspection sheet and separate part-mask sheets. `tools/Build-MaggotPalettes.ps1` records the reviewed color groups; never regenerate selectors just to bypass a changed-model failure.

## Lair

The Maggot King zone in `arenas.json` covers 41 explicit scenery object variants:

- 24 floor, hole, corner, end and egg-bed pieces use the silk nest lining. This includes three previously unassigned corner/end variants, bounded to `MAGGOT_KING_ARENA`.
- Five bone-wall pieces and two bony detritus pieces use ivory bone.
- Three detritus and four corpse-pile pieces use the earth surface, with their nested flesh, bone and soil masks assigned matching materials.
- Three dug-up soil props use the earth surface. Their shared HD rules are split so other rocks and soil props keep their original rules.
- The arena's existing dirt underlay rule uses the same earth artwork.

Five whole scenery rules, two shared-rule splits, one new scoped rule and one ground patch are recorded. Each patch retains the exact expected upstream definition. Nested edits replace only a reviewed color override's `baseMaterial`; mask expressions, UVs, shadows, culling and other fields are retained. Split rules preserve all fields except the selected object IDs and their material.

Poisonous/sticky bile, blood objects, the head clickbox, projectiles and debris-shadow indicators receive no new encounter-specific overrides. This does not imply that all combat effects have been visually reviewed. Live instance placement, attack readability, texture scale, animation appearance and seams still need in-game acceptance.

The boss identity and family names were cross-checked with the [Maggot King reference](https://oldschool.runescape.wiki/w/Maggot_King); selectors and palette masks come from the local pinned HD gamevals and copied game cache.

## Artwork and build

Assets in this directory: `maggot-lilac-membrane.png`, `maggot-rose-carapace.png`, `maggot-pearl-belly.png`, `maggot-ivory-bone.png`, `maggot-lair-earth.png`, `maggot-nest-silk.png`. Generated with built-in imagegen; exact prompts are in `prompts/maggot-king.json` and the main `prompts.json`.

The main pack now has 62 unique images, 197 replacement material roots and 126 NPC definitions. Arena coverage is 82 patched rules (including two splits), four added rules (including those split copies), 678 object selectors and 13 ground patches plus four scoped fallbacks. These counts are selectors and definitions, not complete game coverage.

Run `:test :jar :prepareHdPack :previewPack` after changes; use `:auditMaggot` for cache evidence. Restart `Start-Kawaii.cmd` to use the new session pack. The ordinary Plugin Hub version of HD still lacks the local equipment extension.
