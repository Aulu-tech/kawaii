# Kawaii equipment rendering extension

Based on 117 HD commit `e69c97e2a852b0dde68a8fc1fd985193cd0e00c3` (upstream 1.6.0).
Local build: `1.6.0-kawaii.4`, RuneLite API/client pinned to `1.13.8`.
The upstream LICENSE and source notices remain in this directory. This is a local
development extension, not an approved or published upstream release.

## Connection

`KawaiiPlugin` is the only RuneLite plugin entry point. It installs `HdPlugin` as
an owned Guice module, registers its events, and starts and stops its renderer.
All classes and resources use `com.kawaii.hd`; settings use the `kawaii` group.
RuneLite's plugin conflicts make Kawaii mutually exclusive with 117 HD and GPU.

The plugin JAR includes the prepared world pack and equipment rules. Runtime
loading uses classpath streams, without an external texture folder or installed HD
JAR. `PlayerEquipmentOverrides` shares the owner's injector. Disabling Kawaii
cancels delayed startup, tears down OpenGL and scene overrides, restores client
GPU flags and restores Kawaii's UI changes. Shader restarts remain owned by the
same enabled plugin.

## Mesh binding

Each item/body rule contains up to three worn components: ordered unlit face colors,
texture IDs, vertex connectivity, baked UVs and explicit painted face indices.
The mesh compiler applies item recolors/retextures before writing signatures.
Faces reserved for player-body recolors use a wildcard and cannot be painted.
Full face-sequence and connectivity matching permits vertex renumbering when
RuneLite combines equipment with the player body. It does not depend on a player
index or assume a fixed position in the combined face array.

A missing component, duplicate mesh occurrence, overlapping equipment claim or
changed signature leaves that item unchanged. NPC transformations and non-player
renderables bypass the extension. Unselected faces retain the previous override;
vanilla textured faces are never assigned a gear surface.

UVs are projected onto the dominant face axis in the source mesh and baked into
each triangle. Both the legacy pusher and zone uploader read those UVs from the
per-face override, preserving their attachment through animation instead of
projecting a texture over moving world coordinates. The original client model,
animations, lighting inputs and clickbox are not rewritten.

The 64-entry bounded cache includes equipment, gender, face colors, textures,
connectivity and the base override identity. Stored keys copy client arrays so
later mutation cannot return stale bindings. The resolved override identity also
participates in HD's existing vertex/normal/UV cache hashes. No player index is
used, so separate world views cannot collide by index.

## Data and checks

`../art/hd/gear-designs.json` contains 1,935 explicit item IDs. `compileGear` creates
3,870 body-specific rules in `player-equipment.json` from a workspace cache copy.
The family catalogue includes degraded, locked, imbued and recolored variants.
New gear materials replace selected surface base colors with rose enamel,
lavender quilt and mint leather. The source-color masks are cache-derived;
they have not all been visually reviewed. Excluded candidates are recorded in
`gear-exclusions.json`, including Ahrim's hood whose palette is protected.
Skin, hair, unmapped faces and unsupported item variants retain their appearance.

Each surface shares a normalized material across its faces. Sparse per-face UV
references on the combined override point into the component's original UV array,
avoiding a full material copy per triangle. Both renderers prefer these UVs while
unselected faces retain their existing UV path. Development logs report pack load
counts and the first binding success or mismatch, without player identities.

Tests cover mesh matching, connectivity changes, protected colors, duplicate and
overlapping matches, partial components, existing overrides, equipment changes,
gender, transformations, mutable cache arrays, rest-pose UVs and disable/reload.
A legacy pusher regression checks the UV values written to its staging buffer
before and after animation. Lifecycle tests check cancellation of delayed startup and Kawaii shutdown.
The packaged-client smoke check exercises real injection and two renderer
enable/disable cycles at the login screen.
The pack builder rejects an HD JAR without the extension and validates the same
schema used by the renderer before writing a session pack.

Logged-in GPU appearance, representative animations, busy-scene performance and
interaction with other cosmetic plugins remain acceptance work. Shader compilation is covered by the packaged smoke check; a real player draw
is not established by headless tests or the login-screen check. Changes to the
cache or RuneLite model assembly may require recompiling the gear signatures.
The embedded renderer does not require an upstream API change. No claim of
Plugin Hub approval is made.



## NPC source-color masks

The Kawaii.3 extension also supports opt-in `matchUnlitFaceColors` on nested model color rules. Both renderers match those masks against source model colors while retaining upstream lit-color and alpha-mask precedence. Source masks survive unavailable legacy UV caching, and their UV cache keys include source colors and geometry. See [town expansion notes](../art/hd/TOWN-EXPANSION.md) for coverage and regression checks.


