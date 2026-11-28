# Kawaii

A more girly-looking OSRS, just for fun.

Pastel textures, detailed armour and weapons, and a matching interface, made by **Siss**.

Kawaii gives buildings, creatures, gear and boss rooms a softer look, with rose, lavender, mint, pearl and plum surfaces. It includes its own renderer based on 117 HD.

## Features

- World textures for buildings, terrain, foliage, dungeons and selected raid and boss areas.
- New surfaces for NPCs and bosses, including town staff, common creatures, Araxxor and the Royal Titans.
- Armour and weapon materials with contrasting plates, fabric, trim and ornaments.
- Matching chatbox, inventory, bank, tabs, buttons and minimap frames.

This is an early version of Kawaii. More textures, items, NPCs and areas are on the way, and the existing artwork will keep getting prettier, more detailed and more polished. Some parts of the game still have their original appearance.

## Installation

Kawaii is being submitted for Plugin Hub review and is not approved or available there yet. Until it is accepted, the source launcher below is the development route. Copying a JAR into regular RuneLite does not install it.

1. Download the project source, including the `hd-integration` directory.
2. Install a Java 11 JDK and set `JAVA_HOME` to its directory.
3. On Windows, double-click **Start-Kawaii.cmd**. The first build needs an internet connection to download dependencies.
4. Enable **Kawaii** in RuneLite's plugin list.

The launcher builds Kawaii with its renderer and artwork, then opens the development client. Keep its console window open while playing.

To run from a terminal instead:

```powershell
.\gradlew.bat run
```

On macOS or Linux, use `bash ./gradlew run`.

### Jagex Accounts

Open the development client's **Jagex Accounts** sidebar panel, choose **Add Jagex Account**, complete the login, then select your character and **Play Now**. See RuneLite's [Jagex Account setup guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

## Using Kawaii

Enable Kawaii to load its renderer, world textures, equipment surfaces and interface. Turning it off stops the renderer and restores the interface.

Kawaii and **117 HD** or **GPU** cannot run together. RuneLite switches off the conflicting renderer when you enable one of them. Disabling Kawaii returns to the normal software renderer; you can enable 117 HD or GPU yourself. Their settings remain separate.

The artwork is included in the plugin JAR. Rebuild and restart the development client after changing it.

Other interface themes, such as Resource Packs or Interface Styles, may replace the same sprites. Disable those themes when using Kawaii's interface. Kawaii's ground-texture settings also affect which world textures are visible.

## Feedback and development

When reporting a visual problem, include the item, NPC or location, a screenshot, and your Kawaii graphics settings. Lighting, missing detail and unreadable interface elements are especially useful to flag.

Build instructions and artwork tools are in [DEVELOPMENT.md](DEVELOPMENT.md).

## Credits and license

Founded and created by **Siss**.

Built on [RuneLite](https://runelite.net/) and [117 HD](https://github.com/117HD/RLHD).

Kawaii code is licensed under [BSD 2-Clause](LICENSE). The included 117 HD source retains its [BSD 2-Clause license](hd-integration/LICENSE). Artwork provenance and third-party texture notices are described in the [development guide](DEVELOPMENT.md#artwork-and-licenses).

Created using intellectual property belonging to Jagex Limited under the terms of Jagex's Fan Content Policy. This content is not endorsed by or affiliated with Jagex.

See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) for license scope and sharing notes.
