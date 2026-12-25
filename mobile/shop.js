/** The shop: bird and pipe skins, Coin Magnet and Crash Shield. */
function createShop({ progress, beep, toast, onChange }) {
  const { SKINS, PIPES, SHIELD_PRICE, MAGNET_PRICES } = ClappyData;
  const grid = document.querySelector("#skin-grid");
  const pipeGrid = document.querySelector("#pipe-grid");
  const birdTab = document.querySelector("#bird-tab"), pipeTab = document.querySelector("#pipe-tab");
  const magnetButton = document.querySelector("#magnet-button");
  const magnetLevel = document.querySelector("#magnet-level");
  const shieldButton = document.querySelector("#shield-button");
  const shieldCount = document.querySelector("#shield-count");

  function result(bought, price, message) {
    if (bought) {
      beep(660, .12, "triangle"); beep(990, .22, "triangle");
      toast(message);
    } else {
      beep(150, .15, "square");
      toast("You need " + (price - progress.coins) + " more coins");
    }
    onChange();
    refresh();
  }

  function birdPicture(skin) {
    const image = document.createElement("img");
    image.src = skin.file;
    image.alt = "";
    return image;
  }

  function pipePicture(skin) {
    const canvas = document.createElement("canvas");
    canvas.width = 260; canvas.height = 240;
    const c = canvas.getContext("2d");
    c.translate(78, 0);
    PipeArt.draw(c, skin, ["#c9985b", "#f0cc87", "#855737"], { x: 0, gapTop: 90, gapBottom: 140 }, 240, 1);
    return canvas;
  }

  const cards = [...SKINS, ...PIPES].map(skin => {
    const isPipe = PIPES.includes(skin);
    const card = document.createElement("button");
    card.type = "button";
    const name = document.createElement("span");
    name.textContent = skin.name;
    const price = document.createElement("b");
    card.append(isPipe ? pipePicture(skin) : birdPicture(skin), name, price);
    card.addEventListener("click", () => {
      const owned = progress.owned.includes(skin.id);
      const done = progress.wear(skin.id);
      if (owned) { beep(640, .08, "triangle"); onChange(); refresh(); }
      else result(done, skin.price, skin.name + " unlocked!");
    });
    (isPipe ? pipeGrid : grid).append(card);
    return { skin, card, price };
  });

  function showTab(pipes) {
    grid.hidden = pipes;
    pipeGrid.hidden = !pipes;
    birdTab.setAttribute("aria-pressed", String(!pipes));
    pipeTab.setAttribute("aria-pressed", String(pipes));
  }
  birdTab.addEventListener("click", () => showTab(false));
  pipeTab.addEventListener("click", () => showTab(true));

  magnetButton.addEventListener("click", () => {
    const price = MAGNET_PRICES[progress.magnet];
    const bought = progress.buyMagnet();
    result(bought, price, "Coin Magnet level " + progress.magnet);
  });
  shieldButton.addEventListener("click", () => {
    const bought = progress.buyShield();
    result(bought, SHIELD_PRICE, "Shield bought (" + progress.shields + " owned)");
  });

  function refresh() {
    for (const { skin, card, price } of cards) {
      const owned = progress.owned.includes(skin.id), worn = progress.selected === skin.id || progress.pipe === skin.id;
      card.className = "skin-card" + (worn ? " selected" : "") + (owned ? "" : progress.coins >= skin.price ? " buy" : " locked");
      price.textContent = worn ? "Equipped" : owned ? "Equip" : "\u25CF " + skin.price;
    }
    const maxed = progress.magnet >= MAGNET_PRICES.length;
    magnetLevel.textContent = "Level " + progress.magnet + "/" + MAGNET_PRICES.length;
    magnetButton.textContent = maxed ? "Maxed out" : (progress.magnet ? "Upgrade " : "Buy ") + MAGNET_PRICES[progress.magnet];
    magnetButton.disabled = maxed;
    shieldCount.textContent = "Owned: " + progress.shields;
    shieldButton.textContent = "Buy " + SHIELD_PRICE;
  }

  return { refresh };
}
