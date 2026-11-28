# Everyday world surfaces

Version 0.10.0 adds thirteen original images and 25 mapped material roots, on top of the eight images and 30 roots added in 0.9.0. The cumulative family catalogue is `world-surfaces.json`; `tools/Apply-WorldSurfaces.ps1` validates root names and transparency before updating the main pack manifest.

## Dungeons, woodlands and paintings (0.10.0)

- Two distinct Abyssal surfaces replace the cellular wall and folded floor textures. Their inherited flow variants retain the upstream flow maps, strength and timing.
- Two painted spider-silk surfaces cover all three ground-web roots and their dark/light children. These are opaque floor textures; they do not turn ground into transparent geometry.
- Stone-pine and acacia receive separate needle-fan and small-leaflet artwork. Darkwood uses a darker teal/plum leaf canopy in both normal and tiled materials.
- Nine diseased-foliage roots use sparse, curled ochre/olive leaves with mauve blotches and bare twigs. They remain visually unhealthy. A separate snowy wilted asset covers the winter branch.
- Landscape, king and elf wall paintings receive original storybook illustrations. Winter landscapes use a separate snowy mountain scene; winter king/elf variants use the new evergreen portraits, without the original holiday hats.

The thirteen source PNGs and exact built-in imagegen prompts are listed in `prompts/dungeons-and-woodlands.json` and merged into `prompts.json`. Cutout foliage retains transparent gaps and two-sided faces; old shadow silhouettes are cleared so shadows use the replacement artwork. Old normal, displacement and occlusion maps are cleared by the existing pack builder.

## Everyday surfaces (0.9.0)

- Willow and maple receive distinct canopy artwork. Four additional autumn-tree materials use the maple artwork. Autumn willow and winter willow/maple use the existing seasonal foliage assets.
- Moss uses a new cutout surface with transparent gaps between clusters.
- Crates use warm horizontal timber planks in both vanilla and HD material modes. Existing mesh frames and braces remain part of the game model.
- Plaster walls use ivory painted plaster; ropes use diagonal biscuit-colored fibers; green roofs use mint scalloped tiles.
- Dark marble and its HD/low-contrast variants use plum marble. Cam Torum brickwork uses crystal masonry; sandstone uses lotus stone; dark roof tiles use the existing rose roofing.
- Shared metal and fur gain new texture surfaces while retaining model dyes. Additional lava/magma materials use the ember artwork with their original flow, emissive and animation fields.

These are shared material replacements, so objects using the same material change together. They do not establish coverage of every building, tree, NPC or region. Doors, bookcases, procedural water and many untextured models remain future work.

The added images are `storybook-willow.png`, `storybook-maple.png`, `storybook-moss.png`, `storybook-crate-wood.png`, `storybook-plaster.png`, `storybook-rope.png`, `storybook-mint-roof.png` and `storybook-plum-marble.png`. Built-in imagegen prompts and corrections are recorded in `prompts/world-expansion.json` and the main `prompts.json`.

Pack preparation checks image shape and alpha, mapped material names, inherited material behavior and seasonal replacement branches. The local texture gallery links each family to the artwork and a repeated swatch. In-game seams, UV scale, canopy density and lighting remain visual acceptance work.
