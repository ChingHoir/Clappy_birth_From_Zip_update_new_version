# Clappy Bird Mobile

A touch-first browser edition of Clappy Bird. It is separate from the Java Swing desktop game and has no build step or npm dependencies.

## Run locally

Serve this folder with any static web server, for example `npx serve mobile`, and open the `localhost` address.

Browsers only allow the microphone on `https://` or `localhost`. To play by clapping on a phone, use the deployed Vercel address; a plain `http://192.168...` address works with taps only.

## Deploy to Vercel

1. Push this repository to GitHub.
2. In Vercel, select **Add New Project** and import the repository.
3. Set **Root Directory** to `mobile`.
4. Choose **Other** as the framework preset. Leave the build command empty.
5. Click **Deploy**.

Vercel serves `index.html` as the game. No server, database, or environment variables are required.

## Controls

- **Clap your hands** or tap the game area to flap. Allow the microphone when the browser asks. Sound is analysed on the device and never recorded or sent anywhere.
- Tap the **fire** button to shoot a fireball that burns the next pipe. You start with 2 shots; every 10 coins in a run adds one, up to 3.
- Tap **SUPER** to fly through pipes safely for about two seconds. It refills on every new level.
- Desktop: `Space` flaps, `F` shoots fire, `Q` uses Super Pass, `P` pauses, `M` mutes, `S` opens the shop and `C` the casino.

## Shop and casino

Coins, skins, upgrades and statistics are kept between visits. Prices, payouts and odds match the Java game: ten bird skins, a three-level Coin Magnet, the Crash Shield, and the Lucky Feather slot machine with double or nothing. Coins are play money only.

The browser game also has ten pipe skins, from Bamboo and Angkor Stone to Pure Gold. They only change how pipes look.

## Levels

Pipes stand 440 px apart. The opening between them starts at 270 px and narrows by 1 px per point, down to 210 px.

The game starts slowly (220), gains a little speed with every pipe and jumps by 35 per level, up to 420. Every 15 pipes it transitions to the next Khmer-inspired scene: Angkor Wat, Tonle Sap, Rice Fields, Bayon Temple, Khmer Village, Phnom Penh Riverside, Lotus Ponds, Kampot Countryside, Preah Vihear, and Water Festival. After the tenth scene, the sequence repeats.

Progress is stored only in the player's browser with `localStorage`. It is separate from the Java game's save file.

## Files

`data.js` holds skins, prices, saved progress and slot rules; `clap.js` detects claps; `pipes.js` draws the pipe skins; `shop.js` and `casino.js` run those screens; `game.js` is the game itself. The bird pictures are small copies of the ones in the main `assets` folder; `assets/flap` holds the seven wing poses of each bird, made from the same pictures.
