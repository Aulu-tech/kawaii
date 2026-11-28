# Zaros capes and Tome of Fire — 0.11.1

The photographed imbued ancient cape and the Tome of Fire had no worn-mesh designs. Their worn models contain colored faces without vanilla textures, so world texture replacements could not change them.

Ten explicit item IDs now have authored surfaces for both body types (20 additional compiled rules):

| Item | IDs |
| --- | --- |
| Ancient cloak | 12197 |
| Imbued ancient cape | 34633, 34635 (broken), 34637 (locked), 34639 (alternate recolor) |
| Imbued ancient cape (Deadman) | 34607 |
| Imbued ancient max cape | 34625 |
| Tome of Fire | 20714, 27358 |
| Tome of Fire (empty) | 20716 |

The imbued cape's dark fabric gets lavender quilt artwork. Its existing Zaros emblem, collar and trim geometry receives contrasting plum material. The ancient cloak and max/Deadman forms have their own explicit masks; they are not assumed to use the same source colors as the pictured cape.

The Tome uses rose covers, coral ember surfaces and cream page edges. The source-color 687 detail switches to plum for the empty book, preserving a visible difference from the loaded form. Source colors, recolored values and male/female model IDs are recorded in `cape-book-evidence.json`. These are worn-item changes; inventory item icons are not redrawn by this fix.

Existing Kawaii artwork is reused through three new material bindings: `KAWAII_GEAR_PLUM` → `storybook-plum-marble.png`, `KAWAII_GEAR_PARCHMENT` → `soft-linen.png`, `KAWAII_GEAR_EMBER` → `storybook-ember-lava.png`. They replace the original base colors, so dark cloth does not darken the new art. The Tome's ember surface is static; it does not inherit world-lava animation.

Run `:auditCapeBook`, then `tools/Build-CapeBookDesigns.ps1`, then `:compileGear`. The authored designs are protected from the generic mask assignment in `Expand-GearDesigns.ps1 -ApplyMasks`. The compiler checks the selected palettes against the cache and bakes rest-pose UVs as for existing gear. Both HD renderers consume these rules.

Regression checks assert that the pictured cape's black fabric actually receives a material, the emblem uses a different material, both body types and all ten variants exist, and the empty book retains a separate state detail. Existing HD mesh-binding and UV tests exercise the complete compiled pack. Appearance, animation and texture scale still need logged-in acceptance.
