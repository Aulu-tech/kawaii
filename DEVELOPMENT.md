# Development

Kawaii targets Java 11 and RuneLite `1.13.8`. The included `hd-integration` project is an embedded renderer, relocated to `com.kawaii.hd`. It is compiled into Kawaii, not loaded as a separate plugin.

## Build and check

Run from the project directory with a Java 11 JDK in `JAVA_HOME`:

```powershell
.\gradlew.bat :test :jar :preview :prepareHdPack
```

On Windows, `Start-Kawaii.ps1 -Check` also runs the renderer extension test suites and builds the texture gallery. The launcher can use a JDK and Gradle cache from a sibling `.kawaii-tools` directory when present; otherwise it uses your environment.

Useful outputs:

| Output | Location |
| --- | --- |
| Plugin JAR | `build/libs/` |
| Test report | `build/reports/tests/test/index.html` |
| Interface artwork sheet | `build/previews/kawaii.png` |
| Texture gallery (`previewPack`) | `build/previews/textures.html` |
| Prepared pack location | `build/hd-pack/last-pack.txt` |

The previews show source artwork and model inspections, rather than screenshots of the HD renderer. Check the result in game before treating an art change as finished.

## Project layout

- `src/main`: plugin lifecycle, interface artwork and widget styling.
- `src/test`: tests, development launcher and previews. These tools are excluded from the plugin JAR.
- `src/packTools`: build-time texture and model pack compiler, also excluded from the plugin JAR.
- `src/assetTools`: offline cache inspection and equipment compilation tools.
- `art/hd`: source textures, mappings, gear designs and coverage records.
- `hd-integration`: modified 117 HD source. See [KAWAII-EXTENSION.md](hd-integration/KAWAII-EXTENSION.md) for renderer details.
- `tools`: artwork and catalogue generation scripts.

The pack builder combines the source artwork with the compiled HD JAR. It validates mappings, preserves upstream rendering rules and compacts duplicate materials to stay within GPU limits. `coverage.json` in the prepared pack records the source JAR hash and the resulting coverage.

## Working on equipment

Use a workspace copy of the game cache. The tools default to `../.kawaii-tools/game-cache`; pass `-PgameCache=../game-cache` to use another copy.

```powershell
.\gradlew.bat compileGear -PinspectGear
.\gradlew.bat compileGear
.\gradlew.bat compileGear -PpreviewGear
```

`gear-families.json` lists the item families. `gear-designs.json` holds explicit face-colour masks, and `player-equipment.json` contains the compiled rules. The compiler checks item definitions, both worn body models, missing colours and overlapping masks.

For a catalogue expansion, run `tools/Expand-GearDesigns.ps1`, inspect with `compileGear -PinspectGear`, apply the reviewed masks with `tools/Expand-GearDesigns.ps1 -ApplyMasks`, then run `compileGear`. Keep protected skin and hair faces intact, and check trim and fabric contrast in game.

The `auditGoblins`, `auditCreatures` and `auditEquipment` tasks produce cache-based coverage reports. Renderer logs report loaded equipment rules, successful bindings and palette or mesh mismatches.

## Review status

The standalone build is being submitted for Plugin Hub review. It has no dependency on an installed 117 HD plugin. `build=gradle` preserves the multi-project build and pack compiler. Only the root project produces the Hub artifact.

`smokePackaged` opens the assembled JAR in a client with an isolated home directory, enables and disables Kawaii twice at the login screen, and checks renderer cleanup. It uses no game account. Logged-in appearance and performance still need manual checks.

Before sharing source, run `python tools/check_privacy.py`. It checks source and binary assets for embedded home-directory paths and common local account files, without printing matched values. It excludes build/cache directories and does not inspect Git history. Never share the entire working directory or a prepared fallback texture pack without reviewing its contents and licenses.

## Artwork and licenses

The surface PNGs under `art/hd` were generated with image-generation tools. Prompts and source records are kept in [prompts.json](art/hd/prompts.json) and the adjacent asset metadata. The interface sprites are drawn by the Java artwork routines.

Kawaii code is covered by the root [BSD 2-Clause license](LICENSE). The modified 117 HD source retains its [BSD 2-Clause license](hd-integration/LICENSE), and the Gradle wrapper retains its upstream notices.

The JAR includes fallback HD textures and their `000_licenses.txt`, both BSD notices and the third-party notices. Identical PNG data is stored once, with explicit texture references preserving each material's rendering properties. Source images remain unchanged.
