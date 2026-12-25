/** Skins, prices, saved progress and slot machine rules. The numbers match the Java game. */
const ClappyData = (() => {
  "use strict";

  const skin = (id, name, price, body, wing) => ({ id, name, price, body, wing, file: "assets/" + id + ".png", flapFile: "assets/flap/" + id + ".png" });
  const SKINS = [
    skin("neon-falcon", "Neon Falcon", 0, [20, 220, 235], [54, 35, 150]),
    skin("ember-phoenix", "Ember Phoenix", 80, [245, 55, 35], [215, 50, 20]),
    skin("frostbite-owl", "Frostbite Owl", 130, [100, 190, 250], [30, 75, 155]),
    skin("cyber-raven", "Cyber Raven", 190, [48, 48, 60], [24, 26, 36]),
    skin("jungle-parrot", "Jungle Parrot", 250, [30, 190, 75], [10, 165, 170]),
    skin("royal-peacock", "Royal Peacock", 330, [125, 45, 210], [25, 65, 190]),
    skin("bubblegum-flamingo", "Bubblegum Flamingo", 420, [255, 85, 165], [225, 20, 115]),
    skin("solar-eagle", "Solar Eagle", 540, [255, 205, 35], [255, 160, 20]),
    skin("shadow-batbird", "Shadow Batbird", 680, [46, 25, 70], [75, 35, 110]),
    skin("galaxy-comet", "Galaxy Comet", 850, [45, 45, 175], [65, 25, 140])
  ];
  // colors: base, light, dark. The free skin takes its colours from the current scene.
  const PIPES = [
    { id: "pipe-stage", name: "Classic Stone", price: 0, pattern: "stone", colors: null },
    { id: "pipe-bamboo", name: "Bamboo", price: 60, pattern: "bamboo", colors: ["#6aa83c", "#b9e070", "#33601d"], gem: "#ffe27a" },
    { id: "pipe-angkor", name: "Angkor Stone", price: 120, pattern: "temple", colors: ["#8d8570", "#c9bf9f", "#4a4437"], gem: "#e0a83a" },
    { id: "pipe-ice", name: "Ice Crystal", price: 180, pattern: "ice", colors: ["#62b4e0", "#c4efff", "#2a6a96"], gem: "#ffffff" },
    { id: "pipe-candy", name: "Candy Cane", price: 240, pattern: "candy", colors: ["#f3dce2", "#ffffff", "#a8234a"], gem: "#4fd08a" },
    { id: "pipe-lava", name: "Lava Rock", price: 320, pattern: "lava", colors: ["#33262a", "#5b464a", "#140c0e"], gem: "#ff7a1f" },
    { id: "pipe-neon", name: "Neon City", price: 400, pattern: "neon", colors: ["#120f2e", "#2a2358", "#19f0ff"], gem: "#ff3fd0" },
    { id: "pipe-royal", name: "Royal Silk", price: 500, pattern: "royal", colors: ["#5b2396", "#9a55dc", "#2f0f57"], gem: "#ffd650" },
    { id: "pipe-gold", name: "Pure Gold", price: 650, pattern: "gold", colors: ["#d99a1c", "#ffe680", "#8a5a0a"], gem: "#e23b4e" },
    { id: "pipe-galaxy", name: "Galaxy", price: 800, pattern: "galaxy", colors: ["#1a1250", "#3c2a96", "#8ff5ff"], gem: "#8ff5ff" }
  ];
  const SHIELD_PRICE = 40;
  const MAGNET_PRICES = [100, 250, 500];
  const MAGNET_RADIUS = [0, 110, 170, 240];

  // ------------------------------------------------------------------ progress

  const KEY = "clappy-save";
  const count = (value, fallback, max = 1e9) =>
    Number.isFinite(value) && value >= 0 ? Math.min(max, Math.floor(value)) : fallback;

  class Progress {
    constructor(storage) {
      this.storage = storage;
      let old = {};
      try { old = JSON.parse(storage.getItem(KEY)) || {}; } catch (_) { /* unreadable save: start fresh */ }
      let earlierBest = 0;
      try { earlierBest = Number(storage.getItem("clappy-mobile-best")); } catch (_) { /* storage blocked */ }
      this.coins = count(old.coins, 25);
      this.best = count(old.best, count(earlierBest, 0));
      this.games = count(old.games, 0);
      this.earned = count(old.earned, 0);
      this.jackpot = count(old.jackpot, 0);
      this.magnet = count(old.magnet, 0, MAGNET_PRICES.length);
      this.shields = count(old.shields, 0);
      this.sound = old.sound !== false;
      this.owned = [...SKINS, ...PIPES].filter(s => s.price === 0 || (Array.isArray(old.owned) && old.owned.includes(s.id))).map(s => s.id);
      this.selected = this.owned.includes(old.selected) ? old.selected : SKINS[0].id;
      this.pipe = this.owned.includes(old.pipe) ? old.pipe : PIPES[0].id;
    }

    save() {
      const { storage, ...values } = this;
      try { storage.setItem(KEY, JSON.stringify(values)); } catch (_) { /* private mode: play without saving */ }
    }

    get skin() { return SKINS.find(s => s.id === this.selected) || SKINS[0]; }
    get pipeSkin() { return PIPES.find(s => s.id === this.pipe) || PIPES[0]; }

    earn(amount) { this.coins += amount; this.earned += amount; this.save(); }

    spend(amount) {
      if (amount > this.coins) return false;
      this.coins -= amount;
      this.save();
      return true;
    }

    /** Buys the bird or pipe skin if needed and uses it. Returns false when it costs too much. */
    wear(id) {
      if (!this.owned.includes(id)) {
        if (!this.spend([...SKINS, ...PIPES].find(s => s.id === id).price)) return false;
        this.owned.push(id);
      }
      if (PIPES.some(s => s.id === id)) this.pipe = id; else this.selected = id;
      this.save();
      return true;
    }

    buyMagnet() {
      if (this.magnet >= MAGNET_PRICES.length || !this.spend(MAGNET_PRICES[this.magnet])) return false;
      this.magnet++;
      this.save();
      return true;
    }

    buyShield() {
      if (!this.spend(SHIELD_PRICE)) return false;
      this.shields++;
      this.save();
      return true;
    }

    /** Records a finished run. Returns true for a new best score. */
    finishRun(score) {
      this.games++;
      const newBest = score > this.best;
      if (newBest) this.best = score;
      this.save();
      return newBest;
    }

    /** Casino wins and losses do not count as earned coins. */
    casino(change, win = 0) {
      this.coins = Math.max(0, this.coins + change);
      this.jackpot = Math.max(this.jackpot, win);
      this.save();
    }
  }

  // -------------------------------------------------------------- slot machine

  const BETS = [1, 2, 5, 10, 25, 50, 100];
  const SYMBOLS = [
    { icon: "\u{1F352}", plural: "Cherries", weight: 30, pair: 1, triple: 3 },
    { icon: "\u{1F34B}", plural: "Lemons", weight: 25, pair: 1, triple: 5 },
    { icon: "\u{1F514}", plural: "Bells", weight: 18, pair: 2, triple: 10 },
    { icon: "\u2B50", plural: "Stars", weight: 12, pair: 2, triple: 15 },
    { icon: "\u{1F48E}", plural: "Gems", weight: 9, pair: 3, triple: 25 },
    { icon: "\u{1F95A}", plural: "Golden Eggs", weight: 6, pair: 3, triple: 50 }
  ];
  const TOTAL_WEIGHT = SYMBOLS.reduce((sum, s) => sum + s.weight, 0);

  function randomSymbol() {
    let r = Math.random() * TOTAL_WEIGHT;
    return SYMBOLS.find(s => (r -= s.weight) < 0) || SYMBOLS[0];
  }

  /** Works out what three symbols pay for a bet. */
  function evaluate(reels, bet) {
    const [a, b, c] = reels;
    if (a === b && b === c) {
      const text = a.triple === 50 ? "JACKPOT! Three Golden Eggs!" : "Three " + a.plural + "!";
      return { multiplier: a.triple, payout: a.triple * bet, winning: [true, true, true], text };
    }
    for (const [i, j] of [[0, 1], [0, 2], [1, 2]]) {
      if (reels[i] === reels[j]) {
        const winning = [0, 1, 2].map(k => k === i || k === j);
        return { multiplier: reels[i].pair, payout: reels[i].pair * bet, winning, text: "Pair of " + reels[i].plural };
      }
    }
    return { multiplier: 0, payout: 0, winning: [false, false, false], text: "No luck this time" };
  }

  return { SKINS, PIPES, SHIELD_PRICE, MAGNET_PRICES, MAGNET_RADIUS, Progress, BETS, SYMBOLS, randomSymbol, evaluate };
})();

if (typeof module !== "undefined") module.exports = ClappyData;
