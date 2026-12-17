[🇯🇵 日本語](./Readme_jp.md) / [🇺🇸 🇬🇧 English](./README.md)

# Plasmo Peek

Plasmo Peek is a client-side Fabric mod that shows who's speaking in Plasmo Voice along the left or right edge of your Minecraft screen. Show only active speakers, or keep yourself and nearby players visible at lower opacity between conversations.

![BluePen... is speaking above three idle players, including you (Player0), on the left side of the screen](docs/images/left.png)

## Installation

1. Install Fabric Loader, Fabric API, and [Plasmo Voice](https://modrinth.com/mod/plasmo-voice) for your version of Minecraft Java Edition.
2. Put **one** matching Plasmo Peek JAR in your client's `mods` folder. Remove the previous JAR when updating. Files ending in `-sources.jar` are for developers.
3. Join a world with Plasmo Voice enabled. You only need Plasmo Peek on your client.

### Choosing the right JAR

The filename is `plasmo-peek-fabric-<Minecraft version>-<mod version>.jar`. For example, use `plasmo-peek-fabric-1.20.1-0.3.0.jar` for Minecraft 1.20.1. If you used Plasmo Popper, the previous name of this mod, remove its JAR as well.

The table below lists the versions used to build each JAR. Builds use Fabric Loader 0.20.0 for Minecraft 26.4 and 0.19.5 for all other versions. Some Plasmo Voice and Fabric API files support several versions of Minecraft. Check the supported versions on Modrinth when choosing a file.

<details>
<summary>Supported Minecraft versions and dependencies</summary>

| Minecraft Java Edition | Java | Fabric API | Plasmo Voice | Mod Menu (optional) |
| --- | --- | --- | --- | --- |
| 26.4 | 25 | 0.169.4+26.4 | 2.2.1 | 22.0.0-rc.1 |
| 26.3 | 25 | 0.161.0+26.3 | 2.2.1 | 21.0.0 |
| 26.2 | 25 | 0.161.0+26.2 | 2.2.1 | 20.0.3 |
| 26.1.2 | 25 | 0.155.5+26.1.2 | 2.2.1 | 18.0.2 |
| 26.1.1 | 25 | 0.155.5+26.1.2 | 2.2.1 | 18.0.2 |
| 26.1 | 25 | 0.155.5+26.1.2 | 2.2.1 | 18.0.2 |
| 1.21.11 | 21 | 0.141.7+1.21.11 | 2.2.1 | 17.0.1 |
| 1.21.10 | 21 | 0.138.4+1.21.10 | 2.1.8 | 16.0.1 |
| 1.21.9 | 21 | 0.134.1+1.21.9 | 2.1.8 | 16.0.1 |
| 1.21.8 | 21 | 0.136.1+1.21.8 | 2.2.1 | 15.0.2 |
| 1.21.7 | 21 | 0.129.0+1.21.7 | 2.2.1 | 15.0.2 |
| 1.21.6 | 21 | 0.128.2+1.21.6 | 2.2.1 | 15.0.2 |
| 1.21.5 | 21 | 0.128.2+1.21.5 | 2.1.8 | 14.0.2 |
| 1.21.4 | 21 | 0.119.4+1.21.4 | 2.2.1 | 13.0.4 |
| 1.21.3 | 21 | 0.114.1+1.21.3 | 2.1.8 | 12.0.1 |
| 1.21.2 | 21 | 0.106.1+1.21.2 | 2.1.8 | 12.0.1 |
| 1.21.1 | 21 | 0.116.19+1.21.1 | 2.2.1 | 11.0.5 |
| 1.21 | 21 | 0.102.0+1.21 | 2.2.1 | 11.0.5 |
| 1.20.6 | 21 | 0.100.8+1.20.6 | 2.0.10 | 10.0.0 |
| 1.20.5 | 21 | 0.97.8+1.20.5 | 2.0.9 | 10.0.0 |
| 1.20.4 | 17 | 0.97.3+1.20.4 | 2.1.17 | 9.2.0 |
| 1.20.3 | 17 | 0.91.1+1.20.3 | 2.1.17 | 9.0.0 |
| 1.20.2 | 17 | 0.91.6+1.20.2 | 2.0.10 | 8.0.1 |
| 1.20.1 | 17 | 0.92.13+1.20.1 | 2.1.17 | 7.2.2 |
| 1.20 | 17 | 0.83.0+1.20 | 2.1.17 | 7.0.1 |

</details>

## Display settings

Press **K** in game or open **Mod Menu → Plasmo Peek → Configure**. To change the shortcut, look under **Multiplayer** in Minecraft's key bindings.

![Plasmo Peek settings with a live preview in the upper right](docs/images/settings-en.png)

The preview updates as you change the settings. Choose **Done** to save, or use **Cancel** or **Esc** to discard your changes.

| Setting | Options | Default |
| --- | --- | --- |
| Always show speakers | Off, On | Off |
| Display | [Icon + ID](docs/images/right.png), [Icon only](docs/images/icons.png), [ID only](docs/images/ids.png) | Icon + ID |
| Idle opacity | 1–99% in 1% steps | 30% |
| Side | Left, Right | Left |
| Alignment | [Center](docs/images/left.png), [Top](docs/images/left-top.png) | Center |

Turn on **Always show speakers** to use the [idle opacity slider](docs/images/opacity-preview-en.png). It adjusts the player head, ID, and background together. The mod remembers your value when you turn the setting off.

[1% opacity](docs/images/opacity-1.png) · [30% opacity](docs/images/left.png) · [65% opacity](docs/images/opacity-65.png) · [99% opacity](docs/images/opacity-99.png)

Plasmo Peek saves your settings in `config/plasmo_peek.properties`. If that file is missing, it reads `config/plasmo_popper.properties` from the previous version. Choosing **Done** writes the new file and leaves the old one in place. Your key binding carries over too.

The old **Top** position now maps to **Left** with **Top** alignment. The horizontal row across the top of the screen has been retired.

### Always show speakers

- **Off** shows you while you're transmitting and other players while you can hear them.
- **On** also shows you and nearby players connected to Plasmo Voice. [Your row](docs/images/proximity-ended.png) stays visible even when you're alone. [Idle players](docs/images/idle.png) use the opacity you selected. [Active speakers](docs/images/left.png) move to the top at 100% opacity and return to their previous positions when they stop talking.
- **Your proximity chat distance** determines which idle players appear. A player with a shorter transmission range may be on the list even if their voice can't reach you.
- Players with a muted microphone, a server mute, or voice chat disabled are hidden, including you. Players you've muted or turned down to zero are also hidden. Muting the proximity channel or setting its volume to zero hides all idle players, including you.
- Players you hear beyond your proximity range, such as in a group call, appear while speaking. Each player gets one row even if you hear them through several channels. Plasmo Peek does not analyze or record microphone audio.

### How the overlay behaves

- IDs fit in 10 characters. Longer IDs show the first seven characters followed by `...`. For example, `BluePenguin` appears as `BluePen...`. A default skin appears if the player's skin is unavailable.
- The overlay fits as many rows as the screen allows and shows the remaining count as `+N`. It stays in place even when [chat overlaps it](docs/images/overflow-chat.png) or a boss bar or scoreboard appears.
- The overlay hides when you press F1 to hide the HUD or open a menu, the debug screen, or the player list.
- If you see both overlays, you can turn off Plasmo Voice's built-in overlay for the relevant channel in its settings.

## Building and testing

All Minecraft versions share the `main` branch. Each row in [the target list](gradle/targets.csv) represents one Minecraft version. The build generates adapters for differences in rendering, input, and voice APIs from [src/compat](src/compat) into `build/generated/sources/adapters`.

Run Gradle with JDK 25. Gradle toolchains select Java 17, 21, or 25 for compilation based on the target. On Windows, use `gradlew.bat` in place of `./gradlew`.

### Develop for one version

```sh
./gradlew build -PminecraftVersion=1.20.1
./gradlew runClient -PminecraftVersion=1.20.1
```

The default target is 26.3. Find the finished JAR in `build/libs/`. For Minecraft 1.20 through 1.21.11, Fabric Loom's `remapJar` prepares the distribution JAR. Files in `build/devlibs/` are for development.

### Package JARs for distribution

Run the script with Python 3 from the project root. Omit the arguments to build every target, or list the Minecraft versions you need.

```sh
python3 tools/distribute.py
python3 tools/distribute.py 1.20.1
python3 tools/distribute.py 1.21.1 1.21.11 26.4
```

The script runs unit tests and checks JAR metadata, Java versions, and Minecraft class mappings. It puts the JARs and `SHA256SUMS` in a folder under `build/distributions/`. It does not upload files or publish a release.

To ship several Minecraft builds of the same mod version, attach their JARs and `SHA256SUMS` to a GitHub release tagged with the mod version, such as `v0.3.0`. For a single target, you can run `python3 tools/distribute.py 1.20.1` and use a separate tag such as `v0.3.0-mc1.20.1`. In either case, target the commit on `main` used for the build.

### Client game tests

```sh
./gradlew runClientGameTest -PminecraftVersion=26.3 -PvoiceVersion=2.2.1
./gradlew runClientGameTest -PminecraftVersion=26.2 -PvoiceVersion=2.1.17 -PwithoutModMenu
```

Automated client tests cover Minecraft 26.2, 26.3, and 26.4. They start the integrated server and Plasmo Voice, then send silent audio frames locally with you as the sender. They check that you appear once [while receiving proximity audio](docs/images/proximity.png), disappear when muted, and [return to idle](docs/images/proximity-ended.png) after the stream ends and you unmute.

Tests use simulated players, connection data, and speaking states to check distance, connections, disconnections, muting, and speaker order. Calls between separate game clients remain untested. Screenshots go to `build/run/clientGameTest/screenshots/` on each run. The screenshots on this page use Minecraft 26.3 and Plasmo Voice 2.2.1.
