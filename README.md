[🇯🇵 日本語](./Readme_jp.md) / [🇺🇸 🇬🇧 English](./README.md)

# Plasmo Peek

See who's talking in Plasmo Voice, with player heads and names along the left or right edge of your Minecraft screen. By default, the list appears only while someone is speaking.

[Download Plasmo Peek](https://github.com/YOHEMAL/plasmo-peek/releases/latest) · Minecraft Java Edition 1.20–26.4 (Fabric)

![The speaker is at the top of the list on the left, with three idle players faded below](docs/images/left.png)

## Installation

1. Install Fabric Loader, Fabric API, and [Plasmo Voice](https://modrinth.com/mod/plasmo-voice) for your version of Minecraft.
2. Under **Assets** on the [download page](https://github.com/YOHEMAL/plasmo-peek/releases/latest), choose the file that matches your Minecraft version. If you play on 1.20.1, look for a filename starting with `plasmo-peek-fabric-1.20.1-`.
3. Put the downloaded `.jar` file in your Minecraft `mods` folder and join a world with Plasmo Voice enabled. You only need Plasmo Peek on your own device.

**Updating?** Replace the old file with the new one. Your settings and shortcut carry over from Plasmo Popper, the previous name of this mod.

## Customize the display

Press **K** in game to open settings. If you use Mod Menu, you can also go to **Mod Menu → Plasmo Peek → Configure**.

![Plasmo Peek settings with a live preview in the upper right](docs/images/settings-en.png)

The preview updates at the edge of your screen as you adjust the settings. Each change is saved automatically. Click **Done** or press **Esc** to close the menu.

| Setting | Options | Default |
| --- | --- | --- |
| Always show speakers | Off, On | Off |
| Display | [Icon + ID](docs/images/right.png), [Icon only](docs/images/icons.png), [ID only](docs/images/ids.png) | Icon + ID |
| Idle opacity | 1–99% in 1% steps | 30% |
| Display size | 50–200% in 1% steps | 100% |
| Side | Left, Right | Left |
| Alignment | [Center](docs/images/left.png), [Top](docs/images/left-top.png) | Center |
| Theme | [Dark](docs/images/left.png), [Light](docs/images/theme-light.png), [Minecraft](docs/images/theme-minecraft.png), [No background](docs/images/theme-transparent.png) | Dark |
| Animation | Head bounce, Slide, Fade, Zoom, None | Head bounce |

Drag **Display size** to resize the whole list, including heads and names. At 1–9% idle opacity, names and the extra player count stay at 10% so the text remains visible.

Use **Theme** to change the background and text color. **Minecraft** adds a beveled border like a menu button. **No background** leaves just the heads or names you chose.

The **Animation** you choose plays when you or another player starts talking. Click **Replay animation** to restart the preview.

- **Head bounce** makes [the player's head hop](docs/images/head-bounce.gif) when they start talking and every 1.3 seconds while they keep talking. It has no effect in **ID only** mode.
- **Slide** brings the row in from the screen edge, **Fade** increases its opacity, and **Zoom** grows it to full size. All three play once and work in **ID only** mode.
- Choose **None** to turn animations off. If you previously turned off **Head bounce**, the update selects **None** for you.

### Keep yourself and nearby players visible

Turn on **Always show speakers** to keep yourself and nearby Plasmo Voice users visible at lower opacity between conversations. [Your icon or name](docs/images/proximity-ended.png) stays on screen even when you're alone.

If you mute your microphone or the server mutes you, your entry stays visible with a [crossed-out mic](docs/images/muted-self.png) at the bottom right of your head icon. In **ID only** mode, only your name stays visible.

[Active speakers](docs/images/left.png) move to the top at 100% opacity and return to their previous positions when they stop talking. Use the [idle opacity slider](docs/images/opacity-preview-en.png) to adjust how faded everyone else looks.

Compare idle opacity at [1%](docs/images/opacity-1.png) · [30%](docs/images/idle.png) · [65%](docs/images/opacity-65.png) · [99%](docs/images/opacity-99.png)

## Frequently asked questions

### Why can I see someone on the list but can't hear them?

Your own proximity chat distance in Plasmo Voice determines which idle players appear. If another player has set a shorter range, you may see them on the list even when their voice can't reach you.

If you hear someone outside that range, such as in a group call, they appear while speaking.

### Why is someone missing from the list?

- Other players are hidden if they mute their microphones, the server mutes them, or they disable voice chat. Disabling voice chat on your device hides the whole list.
- If a specific player is missing, check whether you've muted them or set their volume to zero.
- Muting proximity chat or setting its volume to zero hides everyone who isn't speaking, including you.
- The list disappears when you hide the HUD with F1 or open a menu, the debug screen, or the player list.

### What do the dots after a name and the +15 at the bottom mean?

For names longer than 10 characters, you'll see the first seven followed by `...`. For example, `BluePenguin` appears as `BluePen...`.

The number at the bottom counts players who didn't fit on screen. [In this example, +15](docs/images/overflow-chat.png) means there are 15 more players.

### Why do I see two speaker lists?

Open Plasmo Voice settings and turn off its overlay for the channel that appears twice.

### Can I change the settings key?

In Minecraft's key bindings, find **Open Plasmo Peek settings** under **Multiplayer** and choose a new key.

### Does Plasmo Peek record my voice?

Plasmo Peek does not record or analyze audio from your microphone.
