<div align="center">

<img src="assets/neon-falcon.png" alt="Neon Falcon, a Clappy Bird skin" width="230" />

# CLAPPY BIRD

### Clap your wings. Dodge the pillars. Get rich.

[![Java](https://img.shields.io/badge/JAVA-17%2B-ff8a3d?style=for-the-badge&logo=openjdk&logoColor=white)](#-start-playing)
[![Game](https://img.shields.io/badge/ARCADE-FLYER-43b581?style=for-the-badge)](#-play-the-game)
[![UI](https://img.shields.io/badge/BUILT%20WITH-SWING-4f8ef7?style=for-the-badge)](#-under-the-hood)
[![Dependencies](https://img.shields.io/badge/DEPENDENCIES-NONE-2dbb78?style=for-the-badge)](#-start-playing)

**A one-button Java arcade game with collectible skins, upgrades, and a casino.**

<sub>Want a browser build for phones? See the [mobile web edition](mobile/README.md).</sub>

</div>

<table>
  <tr>
    <td align="center" width="25%"><a href="#-play-the-game"><strong>&#127918;<br>PLAY</strong></a><br><sub>Fly between pillars</sub></td>
    <td align="center" width="25%"><a href="#-skin-shop"><strong>&#128717;<br>SHOP</strong></a><br><sub>Unlock 10 skins</sub></td>
    <td align="center" width="25%"><a href="#-lucky-feather-casino"><strong>&#127922;<br>CASINO</strong></a><br><sub>Risk your coins</sub></td>
    <td align="center" width="25%"><a href="#-start-playing"><strong>&#128640;<br>START</strong></a><br><sub>Build and launch</sub></td>
  </tr>
</table>

---

## &#127775; Your mission

Stay airborne, take the gap, collect every coin you can, and beat your best score. Every run earns progress: use it to unlock illustrated birds, improve your coin magnet, carry a Crash Shield, or gamble at the **Lucky Feather Casino**.

> **One button. One more run. One very determined bird.**

## &#128247; Game preview

<table>
  <tr>
    <td width="50%" align="center"><strong>&#127968; Start menu</strong><br><img src="assets/readme/menu.png" alt="Clappy Bird start menu" width="100%" /></td>
    <td width="50%" align="center"><strong>&#128038; Arcade flight</strong><br><img src="assets/readme/play.png" alt="Neon Falcon flying toward sandstone pillars" width="100%" /></td>
  </tr>
  <tr>
    <td width="50%" align="center"><strong>&#128717; Skin shop</strong><br><img src="assets/readme/shop.png" alt="Shop with ten illustrated bird skins" width="100%" /></td>
    <td width="50%" align="center"><strong>&#127922; Lucky Feather Casino</strong><br><img src="assets/readme/casino.png" alt="Three-reel Lucky Feather Casino screen" width="100%" /></td>
  </tr>
</table>

## &#128640; Start playing

> **You need:** JDK 17 or newer. That is all - there are no packages to install.

```sh
# Windows
build.bat

# macOS / Linux
./build.sh

# Launch the game
java -jar ClappyBird.jar
```

<details>
<summary><strong>Launch options</strong></summary>

```sh
# Start game windows in windowed mode
java -jar ClappyBird.jar --windowed

# Skip the launcher and open the all-in-one game window
java -jar ClappyBird.jar --no-launcher
```

On Windows, `run.bat` will build the game when needed, then launch it.

</details>

## &#127918; Play the game

| Control | Action |
| :-- | :-- |
| `Left click` / `Space` / `W` / `Up Arrow` | **Clap** - fly upward or start a run |
| `Q` | **Super Pass** - one safe burst through pillars per run |
| `Esc` / `P` | Pause or resume; return from menus |
| `M` | Mute or unmute |
| `F11` | Toggle full screen |

### &#9889; Super Pass

Every run includes one emergency escape. Press `Q` to become invulnerable briefly and pass cleanly through an obstacle. The HUD tells you when it is **READY**, **ACTIVE**, or **USED**.

## &#128717; Skin shop

Your coins unlock ten original illustrated birds. Each skin is visible in the shop and included in the packaged game.

| &#128142; Neon Falcon | &#128293; Ember Phoenix | &#10052; Frostbite Owl | &#129302; Cyber Raven | &#127807; Jungle Parrot |
| :-- | :-- | :-- | :-- | :-- |
| &#128081; Royal Peacock | &#127852; Bubblegum Flamingo | &#9728; Solar Eagle | &#127769; Shadow Batbird | &#127756; Galaxy Comet |

<table>
  <tr>
    <td align="center" width="33%"><strong>&#129522; Coin Magnet</strong><br><sub>Three upgrade levels pull in nearby coins.</sub></td>
    <td align="center" width="33%"><strong>&#128737; Crash Shield</strong><br><sub>Survive one crash on your next run.</sub></td>
    <td align="center" width="33%"><strong>&#127942; High score</strong><br><sub>Ranks, milestones, confetti, and a reason to fly again.</sub></td>
  </tr>
</table>

## &#127922; Lucky Feather Casino

Turn flight coins into a bigger stack with a three-reel slot machine. Choose a bet from **1 to 100**, pull the lever, then take your winnings or press your luck with **double-or-nothing**.

| Casino control | Action |
| :-- | :-- |
| `Space` / `Enter` | Spin or keep winnings |
| `Left` / `Right` | Change bet |
| `D` | Double or nothing after a win |

## &#128190; Your progress

<table>
  <tr>
    <td align="center" width="25%"><strong>&#129689;<br>BEST SCORE</strong><br><sub>Your highest flight.</sub></td>
    <td align="center" width="25%"><strong>&#129689;<br>COINS</strong><br><sub>Spend them in shop or casino.</sub></td>
    <td align="center" width="25%"><strong>&#128274;<br>UNLOCKS</strong><br><sub>Skins and upgrades stay yours.</sub></td>
    <td align="center" width="25%"><strong>&#9881;<br>SETTINGS</strong><br><sub>Sound and display preferences.</sub></td>
  </tr>
</table>

Everything is saved locally at:

```text
~/.clappybird/save.properties
```

Delete that file if you want to start fresh.

## &#128295; Under the hood

```text
src/clappybird/
|-- Main.java          application entry point
|-- audio/             synthesized music, effects, and software mixer
|-- casino/            reel, symbol, and slot-machine logic
|-- core/              game loop, window, input, state, and configuration
|-- data/              save data and bird skins
|-- launcher/          Swing launcher and optional asset loading
|-- screens/           menu, play, shop, and casino screens
|-- ui/                reusable buttons and drawing helpers
`-- world/             bird, pillars, coins, backdrop, and particles
```

The game renders to a **1280 x 720** virtual canvas and scales to fit the display. It uses plain **Swing** and **Java Sound** with no external dependencies.

<details>
<summary><strong>Optional launcher assets</strong></summary>

Add any of these to the project root, `assets/`, or the `/assets/` classpath to customize the launcher. The game works without them.

| File | Used for | Without it |
| :-- | :-- | :-- |
| `bg.gif` | Menu background | Blue gradient |
| `bird2.gif` | Bird beside the title | Animated selected skin |
| `retro.wav` | Looping menu music | Built-in chiptune loop |

</details>

---

<div align="center">

### Fly smart. Spend wisely. Don't hit the pillars.

<sub>Built with Java, feathers, and questionable casino decisions.</sub>

</div>
