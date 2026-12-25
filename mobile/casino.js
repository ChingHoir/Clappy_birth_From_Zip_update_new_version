/** The Lucky Feather Casino: a three-reel slot machine with double or nothing. Play coins only. */
function createCasino({ progress, beep, toast, onChange }) {
  const { BETS, SYMBOLS, randomSymbol, evaluate } = ClappyData;
  const DURATIONS = [1000, 1450, 1900], MAX_DOUBLES = 5;
  const $ = id => document.querySelector(id);
  const reels = [...document.querySelectorAll(".reel")];
  const message = $("#casino-message"), betLabel = $("#bet");
  const minus = $("#bet-minus"), plus = $("#bet-plus"), max = $("#bet-max"), spinButton = $("#spin-button");
  const doubleBox = $("#double-box"), doubleButton = $("#double-button"), keepButton = $("#keep-button");
  let betIndex = 2, busy = false, stake = 0, doubles = 0;
  let shown = reels.map(() => [randomSymbol(), randomSymbol(), randomSymbol()]);

  $("#paytable").replaceChildren(...[...SYMBOLS].reverse().map(s => {
    const row = document.createElement("tr");
    for (const text of [s.icon, s.triple + "x", s.pair + "x"]) {
      const cell = document.createElement("td");
      cell.textContent = text;
      row.append(cell);
    }
    return row;
  }));

  const wait = ms => new Promise(done => setTimeout(done, ms));
  const say = (text, kind = "") => { message.textContent = text; message.className = "casino-message " + kind; };

  function fill(reel, symbols) {
    const strip = document.createElement("div");
    strip.className = "strip";
    for (const symbol of symbols) {
      const cell = document.createElement("div");
      cell.textContent = symbol.icon;
      strip.append(cell);
    }
    reel.replaceChildren(strip);
    return strip;
  }

  function sync() {
    const idle = !busy && stake === 0;
    betLabel.textContent = BETS[betIndex];
    minus.disabled = !idle || betIndex === 0;
    plus.disabled = !idle || betIndex === BETS.length - 1;
    max.disabled = !idle || progress.coins < 1;
    spinButton.disabled = !idle;
    doubleBox.hidden = stake === 0;
    doubleButton.disabled = keepButton.disabled = busy;
    doubleButton.textContent = "Double " + stake + "?";
  }

  function changeBet(step) {
    if (busy || stake) return;
    betIndex = Math.max(0, Math.min(BETS.length - 1, betIndex + step));
    sync();
  }

  /** The largest bet the player can pay. */
  function affordable() {
    return Math.max(0, BETS.findLastIndex(bet => bet <= progress.coins));
  }

  async function spin() {
    if (busy || stake) return;
    const bet = BETS[betIndex];
    if (!progress.spend(bet)) {
      beep(150, .15, "square");
      toast("Not enough coins - go fly and collect some!");
      return;
    }
    busy = true;
    onChange();
    sync();
    say("Spinning...");
    const outcome = reels.map(randomSymbol);
    await Promise.all(reels.map(async (reel, i) => {
      reel.classList.remove("win");
      // Symbols move down: the new ones are at the top of the strip, the old ones at the bottom.
      const next = [randomSymbol(), outcome[i], randomSymbol()];
      const filler = Array.from({ length: 14 + i * 8 }, randomSymbol);
      const strip = fill(reel, [...next, ...filler, ...shown[i]]);
      const travel = (next.length + filler.length) / (next.length + filler.length + 3) * 100;
      strip.animate([{ transform: `translateY(-${travel}%)` }, { transform: "none" }],
        { duration: DURATIONS[i], easing: "cubic-bezier(.15,.6,.25,1)" });
      await wait(DURATIONS[i]);
      shown[i] = next;
      fill(reel, next);
      beep(300 + i * 60, .07, "square");
    }));
    const result = evaluate(outcome, bet);
    busy = false;
    if (result.payout > 0) {
      progress.casino(result.payout, result.payout);
      stake = result.payout;
      doubles = 0;
      result.winning.forEach((won, i) => reels[i].classList.toggle("win", won));
      say(result.text + "  +" + result.payout, "good");
      for (const note of result.multiplier >= 10 ? [523, 659, 784, 1047] : [659, 880]) beep(note, .35, "triangle");
    } else {
      say(result.text);
      beep(180, .2, "sawtooth");
    }
    onChange();
    sync();
  }

  async function doubleUp() {
    if (busy || !stake) return;
    busy = true;
    sync();
    say("Flipping for " + stake * 2 + "...");
    for (let i = 0; i < 8; i++) { beep(700 + i % 2 * 120, .04, "square"); await wait(160); }
    busy = false;
    if (Math.random() < .5) {
      progress.casino(stake, stake * 2);
      stake *= 2;
      doubles++;
      say("\u{1FAB6} Feather side! Doubled to " + stake, "good");
      beep(659, .3, "triangle"); beep(988, .3, "triangle");
      if (doubles >= MAX_DOUBLES) keep();
    } else {
      progress.casino(-stake);
      say("\u{1F95A} Egg side... lost " + stake, "bad");
      beep(150, .3, "sawtooth");
      stake = 0;
    }
    onChange();
    sync();
  }

  function keep() {
    if (busy || !stake) return;
    say("Kept " + stake + " coins. Nice!", "good");
    stake = 0;
    sync();
  }

  minus.addEventListener("click", () => changeBet(-1));
  plus.addEventListener("click", () => changeBet(1));
  max.addEventListener("click", () => { betIndex = affordable(); sync(); });
  spinButton.addEventListener("click", spin);
  doubleButton.addEventListener("click", doubleUp);
  keepButton.addEventListener("click", keep);
  reels.forEach((reel, i) => fill(reel, shown[i]));

  return {
    enter() {
      betIndex = Math.min(betIndex, affordable());
      stake = 0;
      reels.forEach(reel => reel.classList.remove("win"));
      say(progress.coins > 0 ? "Pick a bet and spin!" : "You're broke! Fly to earn coins.");
      sync();
    },
    isBusy: () => busy,
    key(code) {
      if (code === "Space" || code === "Enter") { if (stake) keep(); else spin(); }
      else if (code === "ArrowRight" || code === "ArrowUp") changeBet(1);
      else if (code === "ArrowLeft" || code === "ArrowDown") changeBet(-1);
      else if (code === "KeyD") doubleUp();
      else return false;
      return true;
    }
  };
}
