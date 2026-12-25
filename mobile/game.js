(() => {
  "use strict";

  const canvas = document.querySelector("#game");
  const ctx = canvas.getContext("2d");
  const $ = selector => document.querySelector(selector);
  const screens = { menu: $("#menu"), shop: $("#shop"), casino: $("#casino"), pause: $("#pause"), over: $("#game-over") };
  const superButton = $("#super-button"), fireButton = $("#fire-button"), fireCount = $("#fire-count");
  const pauseButton = $("#pause-button"), soundButton = $("#sound-button"), fullscreenButton = $("#fullscreen-button");
  const micButton = $("#mic-button"), micStatus = $("#mic-status"), toastBox = $("#toast");
  // Match the Java game's virtual 1280 x 720 landscape stage.
  const W = canvas.width, H = canvas.height, groundY = 630;

  const PIPE_W = PipeArt.WIDTH, LEVEL_PIPES = 15, MAX_FIRE = 3, COINS_PER_FIRE = 10;
  const START_SPEED = 220, MAX_SPEED = 420;
  const PIPE_SPACING = 440, START_GAP = 270, MIN_GAP = 210;
  const WING_POSES = 7, FLAP_FADE = 3;
  const GRAVITY = 1250, MAX_FALL = 520, FLAP_SPEED = 490; // px per second; one flap lifts the bird about 95 px
  const CAP_H = PipeArt.CAP_H, CAP_OVERHANG = PipeArt.OVERHANG, BIRD_R = 21, COIN_R = 15;
  // One world per level; after the last one they start again from the first.
  const THEMES = [
    { name: "SUNNY MEADOW", sky: ["#3b579e", "#8398db", "#ffb994"], sun: "#ffe9a3", cloud: "#ffffff", far: "#7563a9", near: "#4a9c74", grass: "#73c95e", dirt: ["#c68e55", "#815339"], pipe: ["#c9985b", "#f0cc87", "#855737"], stars: 0, flakes: "#ffffff", flakeAlpha: 0 },
    { name: "SUNSET DESERT", sky: ["#7a2f6b", "#ef6a4c", "#ffd07a"], sun: "#fff0b8", cloud: "#ffc9a8", far: "#a8475a", near: "#c9743f", grass: "#e8b45c", dirt: ["#d08a4a", "#8a4a2c"], pipe: ["#b5533c", "#eb9466", "#6d2a24"], stars: 0, flakes: "#ffd890", flakeAlpha: .35 },
    { name: "MOONLIT NIGHT", sky: ["#0a0f33", "#20296b", "#54479b"], sun: "#eef2ff", cloud: "#6d78b8", far: "#262a66", near: "#173f55", grass: "#2c7a68", dirt: ["#3f4270", "#20213f"], pipe: ["#5160a8", "#93a5ee", "#232a5c"], stars: 1, flakes: "#c9ff8a", flakeAlpha: .3 },
    { name: "FROZEN PEAKS", sky: ["#4a8fc7", "#a5d8f0", "#eefaff"], sun: "#ffffff", cloud: "#ffffff", far: "#7fa9cf", near: "#c4e2f2", grass: "#f4fcff", dirt: ["#a9cbe0", "#5f88a8"], pipe: ["#6fb2d6", "#d8f5ff", "#2f6688"], stars: 0, flakes: "#ffffff", flakeAlpha: .9 },
    { name: "VOLCANO", sky: ["#1f0a16", "#6b1620", "#f0622a"], sun: "#ffb14a", cloud: "#5a3038", far: "#3c1420", near: "#5c1f1c", grass: "#e2501f", dirt: ["#4a2220", "#1f0d10"], pipe: ["#51363c", "#94605a", "#1f1014"], stars: .2, flakes: "#ff9a3d", flakeAlpha: .9 },
    { name: "GALAXY", sky: ["#080419", "#3a1066", "#c23a9b"], sun: "#8ff5ff", cloud: "#8a4fc4", far: "#3a1a78", near: "#1b6b8c", grass: "#3fe0c5", dirt: ["#45207a", "#1a0b38"], pipe: ["#7a35c9", "#e59bff", "#2f1160"], stars: 1, flakes: "#8ff5ff", flakeAlpha: .6 }
  ];
  // Each stage has its own Khmer-inspired landmark or landscape.
  const KHMER_SCENES = [
    ["ANGKOR WAT", 0, "temple"], ["TONLE SAP", 3, "stilt"],
    ["RICE FIELDS", 0, "palm"], ["BAYON TEMPLE", 1, "temple"],
    ["KHMER VILLAGE", 0, "stilt"], ["PHNOM PENH RIVERSIDE", 1, "palace"],
    ["LOTUS PONDS", 3, "lotus"], ["KAMPOT COUNTRYSIDE", 0, "palm"],
    ["PREAH VIHEAR", 2, "temple"], ["WATER FESTIVAL", 2, "boat"]
  ];
  const palettes = THEMES.splice(0);
  KHMER_SCENES.forEach(([name, palette, scene]) => THEMES.push({ ...palettes[palette], name, scene }));
  const backgroundImages = THEMES.map((_, index) => {
    const image = new Image();
    image.src = `assets/backgrounds/khmer-${String(index + 1).padStart(2, "0")}.png`;
    return image;
  });

  function drawBackgroundImage(stage, alpha) {
    const image = backgroundImages[THEMES.indexOf(stage)];
    if (!image || !image.complete || !image.naturalWidth || alpha <= 0) return false;
    ctx.save();
    ctx.globalAlpha = alpha;
    ctx.drawImage(image, 0, 0, W, groundY);
    ctx.restore();
    return true;
  }

  const progress = new ClappyData.Progress(window.localStorage);
  const skinImages = new Map(); // loaded when first worn, so the game starts quickly
  let screen = "menu"; // menu, shop, casino, play, pause or over
  let running = false, gameOver = false, last = 0, elapsed = 0, frameId = 0;
  let waiting = false; // hovering until the first clap or tap
  let score = 0, nextPipe = 0, lastCenter = 350, superReady = true, superTimer = 0;
  let fires = 2, level = 0, bannerTimer = 0, theme = THEMES[0], fromTheme = THEMES[0], themeBlend = 1;
  let bird, pipes, coinList, particles, fireballs;
  let safeTimer = 0;      // brief safety after a shield breaks
  let shield = false, runCoins = 0, wasSafe = false;
  let audioContext;
  let micWanted = localStorage.getItem("clappy-mobile-mic") !== "off";
  let micStarting = false, micMessage = "", micStream, micSource, analyser, micBuffer, micTime = 0, detector = null, clapGlow = 0;
  let micRequestId = 0;

  const rand = (min, max) => min + Math.random() * (max - min);
  const clamp = (value, min, max) => Math.max(min, Math.min(max, value));

  // ------------------------------------------------------------------ screens

  function show(name) {
    screen = name;
    for (const [key, element] of Object.entries(screens)) element.hidden = key !== name;
    pauseButton.hidden = name !== "play";
    syncSuper();
    syncMenu();
  }

  function syncMenu() {
    for (const label of document.querySelectorAll("[data-coins]")) label.textContent = progress.coins;
    skinImage();
    $("#skin-name").textContent = progress.skin.name;
    $("#stat-best").textContent = progress.best;
    $("#stat-games").textContent = progress.games;
    $("#stat-earned").textContent = progress.earned;
    $("#stat-jackpot").textContent = progress.jackpot;
    soundButton.textContent = "Sound: " + (progress.sound ? "On" : "Off");
  }

  let toastTimer;
  function toast(text) {
    toastBox.textContent = text;
    toastBox.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastBox.classList.remove("show"), 1900);
  }

  const parts = { progress, beep, toast, onChange: syncMenu };
  const shop = createShop(parts), casino = createCasino(parts);

  function openMenu() { running = gameOver = false; show("menu"); }
  function openShop() { running = gameOver = false; shop.refresh(); show("shop"); }
  function openCasino() { running = gameOver = false; casino.enter(); show("casino"); }
  function goBack() { if (!casino.isBusy()) openMenu(); }
  function pause() { if (screen === "play" && running) show("pause"); }
  function resume() {
    if (screen !== "pause") return;
    show("play");
    ensureAudio();
    if (micWanted) startMic();
  }

  function toggleSound() {
    progress.sound = !progress.sound;
    progress.save();
    syncMenu();
    toast("Sound " + (progress.sound ? "on" : "off"));
    beep(640, .08, "triangle");
  }

  async function toggleFullscreen() {
    try {
      if (document.fullscreenElement) { await document.exitFullscreen(); return; }
      await document.documentElement.requestFullscreen();
      await screenOrientation()?.lock?.("landscape");
    } catch (_) { /* Computers cannot lock the orientation, which is fine. */ }
  }
  const screenOrientation = () => window.screen.orientation;

  function skinImage() {
    const skin = progress.skin;
    if (!skinImages.has(skin.id)) {
      const image = new Image();
      image.src = skin.flapFile;
      skinImages.set(skin.id, image);
    }
    return skinImages.get(skin.id);
  }

  // ---------------------------------------------------------------------- run

  function reset() {
    score = 0;
    runCoins = 0;
    nextPipe = 280;
    lastCenter = 350;
    fires = 2;
    level = 0;
    bannerTimer = 0;
    fromTheme = theme = THEMES[0];
    themeBlend = 1;
    fireballs = [];
    superReady = true;
    superTimer = 0;
    safeTimer = 0;
    shield = progress.shields > 0;
    bird = { x: 340, y: H * .43, vy: 0, angle: 0, flap: 0 };
    pipes = [];
    coinList = [];
    particles = [];
    syncSuper();
  }

  function start() {
    reset();
    running = true;
    waiting = true;
    gameOver = false;
    skinImage();
    show("play");
    ensureAudio();
    if (micWanted) startMic();
  }

  function flap() {
    if (!running || screen !== "play") return;
    if (waiting && shield) { progress.shields--; progress.save(); } // this run uses up one shield
    waiting = false;
    bird.vy = -FLAP_SPEED;
    bird.flap = 1;
    burst(bird.x - 18, bird.y + 8, "#d8fbff", 4, 75);
    beep(470, .045, "triangle");
  }

  function useSuper() {
    if (!running || waiting || screen !== "play" || !superReady) return;
    superReady = false;
    superTimer = 2.15;
    bird.vy = Math.min(bird.vy, -230);
    burst(bird.x, bird.y, "#67f5ff", 26, 255);
    beep(720, .14, "sine");
    syncSuper();
  }

  function shootFire() {
    if (!running || waiting || screen !== "play" || fires <= 0) return;
    fires--;
    fireballs.push({ x: bird.x + 26, y: bird.y });
    burst(bird.x + 26, bird.y, "#ffb02e", 10, 150);
    beep(260, .16, "sawtooth");
    syncSuper();
  }

  function burnPipe(pipe, y) {
    pipe.burned = true;
    for (let i = 0; i < 9; i++) {
      burst(pipe.x + PIPE_W / 2, rand(20, pipe.gapTop), i % 2 ? "#ff7a1f" : "#ffd54a", 4, 260);
      burst(pipe.x + PIPE_W / 2, rand(pipe.gapBottom, groundY), i % 2 ? "#ff4a1f" : (progress.pipeSkin.colors || theme.pipe)[0], 4, 260);
    }
    burst(pipe.x, y, "#fff3b0", 18, 320);
    beep(95, .25, "square");
  }

  /** Every 15 pipes: a new world, more speed and a fresh Super Pass. */
  function levelUp() {
    level++;
    fromTheme = theme;
    theme = THEMES[level % THEMES.length];
    themeBlend = 0;
    bannerTimer = 2.2;
    superReady = true;
    syncSuper();
    beep(523, .3, "triangle"); beep(659, .3, "triangle"); beep(784, .3, "triangle");
  }

  /** Starts gently, creeps up with every pipe and jumps on each new level, up to the Java game's top speed. */
  function currentSpeed() {
    return Math.min(MAX_SPEED, START_SPEED + level * 35 + score % LEVEL_PIPES);
  }

  function syncSuper() {
    fireCount.textContent = fires;
    const visible = screen === "play" && running;
    fireButton.className = "power fire-button" + (visible ? " ready" : "") + (fires > 0 ? "" : " used");
    superButton.className = "power super-button" + (visible ? " ready" : "") + (superReady ? "" : " used");
  }

  function rankFor(points) {
    return points >= 100 ? "Sky Legend" : points >= 50 ? "Thunder Clapper" : points >= 25 ? "Ace"
      : points >= 10 ? "Flyer" : points >= 3 ? "Fledgling" : "Egg";
  }

  function endGame() {
    if (!running) return;
    running = false;
    gameOver = true;
    pauseButton.hidden = true;
    syncSuper();
    burst(bird.x, bird.y, "#fff0a0", 32, 260);
    beep(120, .22, "sawtooth");
    const newBest = progress.finishRun(score);
    $("#final-score").textContent = score;
    $("#final-best").textContent = progress.best;
    $("#final-rank").textContent = rankFor(score);
    $("#final-coins").textContent = runCoins;
    $("#new-best").hidden = !newBest;
    setTimeout(() => {
      if (!gameOver) return;
      show("over");
      if (newBest) { beep(659, .3, "triangle"); beep(880, .4, "triangle"); }
    }, 900);
  }

  const isSafe = () => superTimer > 0 || safeTimer > 0;

  /** A crash ends the run unless a shield takes the hit. */
  function crash() {
    if (!shield) { endGame(); return; }
    shield = false;
    safeTimer = 1.4;
    wasSafe = true;
    burst(bird.x, bird.y, "#96e6ff", 26, 320);
    beep(340, .25, "square");
    toast("Shield!");
  }

  function circleHitsRect(x, y, w, h) {
    const dx = bird.x - clamp(bird.x, x, x + w), dy = bird.y - clamp(bird.y, y, y + h);
    return dx * dx + dy * dy < (BIRD_R - 2) ** 2;
  }

  function touchesPipe(pipe) {
    if (pipe.burned) return false;
    const capX = pipe.x - CAP_OVERHANG / 2, capW = PIPE_W + CAP_OVERHANG;
    return circleHitsRect(pipe.x, -200, PIPE_W, pipe.gapTop + 200)
      || circleHitsRect(pipe.x, pipe.gapBottom, PIPE_W, groundY - pipe.gapBottom)
      || circleHitsRect(capX, pipe.gapTop - CAP_H, capW, CAP_H)
      || circleHitsRect(capX, pipe.gapBottom, capW, CAP_H);
  }

  function addPipe() {
    // One flap lifts the bird about 95 px, so the opening always leaves room for it.
    const gap = Math.max(MIN_GAP, START_GAP - score);
    // From 10 points on, some pipes drift up and down.
    const drifts = score >= 10 && Math.random() < Math.min(.5, (score - 10) * .035);
    const drift = drifts ? rand(35, 65) : 0;
    const highest = 55 + gap / 2 + drift, lowest = groundY - 40 - gap / 2 - drift; // both pipes stay visible
    const center = clamp(clamp(rand(190, 470), lastCenter - 170, lastCenter + 170), highest, lowest); // keep jumps fair
    lastCenter = center;
    const x = W + 55;
    pipes.push({
      x, center, gap, gapTop: center - gap / 2, gapBottom: center + gap / 2, scored: false,
      drift, driftSpeed: rand(1.3, 2.2), phase: rand(0, Math.PI * 2)
    });
    if (Math.random() < .65) addCoin(x + PIPE_W / 2, center);
    if (Math.random() < .35) {
      const middle = x + PIPE_W + (PIPE_SPACING - PIPE_W) / 2;
      const y = clamp(center + rand(-60, 60), 120, groundY - 120);
      for (let i = -1; i <= 1; i++) addCoin(middle + i * 42, y - (1 - Math.abs(i)) * 22);
    }
  }

  function addCoin(x, y) {
    coinList.push({ x, y, baseY: y, spin: rand(0, Math.PI * 2), pulled: false });
  }

  function update(dt) {
    if (screen === "pause") return; // the world is frozen
    elapsed += dt;
    for (const p of particles) { p.x += p.vx * dt; p.y += p.vy * dt; p.vy += 270 * dt; p.life -= dt; }
    particles = particles.filter(p => p.life > 0);
    if (gameOver && bird.y + BIRD_R < groundY) { // the bird drops to the ground after a crash
      bird.vy = Math.min(900, bird.vy + 1900 * dt);
      bird.y = Math.min(groundY - BIRD_R, bird.y + bird.vy * dt);
      bird.angle = Math.min(1.4, bird.angle + dt * 5);
    }
    if (!running) return;

    themeBlend = Math.min(1, themeBlend + dt / 1.4);
    bannerTimer = Math.max(0, bannerTimer - dt);
    if (waiting) {
      bird.y = H * .43 + Math.sin(elapsed * 4) * 8;
      bird.flap = Math.max(0, bird.flap - dt * FLAP_FADE);
      if (bird.flap === 0 && elapsed % .5 < dt * 2) bird.flap = 1;
      return;
    }

    superTimer = Math.max(0, superTimer - dt);
    safeTimer = Math.max(0, safeTimer - dt);
    // never let the protection run out in the middle of a pipe
    if (!isSafe() && wasSafe && pipes.some(touchesPipe)) safeTimer = .05;
    wasSafe = isSafe();
    bird.vy = Math.min(MAX_FALL, bird.vy + GRAVITY * dt);
    bird.y += bird.vy * dt;
    const tilt = Math.PI / 180 * (bird.vy < 0 ? -24 : Math.min(85, -24 + bird.vy * .16));
    bird.angle += (tilt - bird.angle) * Math.min(1, dt * (bird.vy < 0 ? 18 : 5));
    bird.flap = Math.max(0, bird.flap - dt * FLAP_FADE);
    const speed = currentSpeed();
    nextPipe -= speed * dt;
    if (nextPipe <= 0) { addPipe(); nextPipe += PIPE_SPACING; }

    for (const pipe of pipes) {
      pipe.x -= speed * dt;
      if (pipe.drift) {
        pipe.phase += pipe.driftSpeed * dt;
        const y = pipe.center + Math.sin(pipe.phase) * pipe.drift;
        pipe.gapTop = y - pipe.gap / 2;
        pipe.gapBottom = y + pipe.gap / 2;
      }
    }
    pipes = pipes.filter(pipe => pipe.x + PIPE_W + CAP_OVERHANG > 0);

    const reach = ClappyData.MAGNET_RADIUS[progress.magnet];
    for (const coin of coinList) {
      coin.spin += dt * 5;
      const dx = bird.x - coin.x, dy = bird.y - coin.y, distance = Math.hypot(dx, dy);
      if (distance < reach) coin.pulled = true;
      if (coin.pulled) {
        const pull = Math.min(1, 900 * dt / Math.max(1, distance));
        coin.x += dx * pull - speed * dt * .3;
        coin.y += dy * pull;
      } else {
        coin.x -= speed * dt;
        coin.y = coin.baseY + Math.sin(coin.spin * .5) * 5;
      }
    }
    coinList = coinList.filter(coin => coin.x > -40);

    for (const ball of fireballs) {
      ball.x += 560 * dt;
      burst(ball.x - 8, ball.y, Math.random() < .5 ? "#ff7a1f" : "#ffd54a", 1, 60);
      const target = pipes.find(pipe => !pipe.burned && ball.x + 12 > pipe.x && ball.x - 12 < pipe.x + PIPE_W);
      if (target) { burnPipe(target, ball.y); ball.done = true; }
    }
    fireballs = fireballs.filter(ball => !ball.done && ball.x < W + 60);

    for (const pipe of pipes) {
      if (!pipe.scored && pipe.x + PIPE_W < bird.x) {
        pipe.scored = true;
        score++;
        burst(pipe.x + 35, 100, "#fff2a2", 8, 115);
        beep(620 + score * 7, .055, "square");
        if (score % LEVEL_PIPES === 0) levelUp();
      }
      if (!isSafe() && touchesPipe(pipe)) crash();
    }

    for (let i = coinList.length - 1; i >= 0; i--) {
      const coin = coinList[i];
      if (Math.hypot(coin.x - bird.x, coin.y - bird.y) < BIRD_R + COIN_R + 4) {
        coinList.splice(i, 1);
        runCoins++;
        progress.earn(1);
        if (runCoins % COINS_PER_FIRE === 0 && fires < MAX_FIRE) { fires++; syncSuper(); }
        burst(coin.x, coin.y, "#ffe45e", 12, 155);
        beep(830, .045, "sine");
      }
    }
    // The sky is only a soft ceiling; the ground is deadly.
    if (bird.y < -30) { bird.y = -30; bird.vy = Math.max(0, bird.vy); }
    if (bird.y + BIRD_R >= groundY) {
      if (!isSafe()) crash();
      bird.y = groundY - BIRD_R - 1;
      if (running) bird.vy = -500;
    }
    if (superTimer > 0) burst(bird.x + rand(-15, 15), bird.y + rand(-15, 15), "#73f9ff", 1, 35);
  }

  function draw() {
    drawSky();
    drawMountains();
    if (themeBlend < 1) drawBackgroundImage(fromTheme, 1);
    drawBackgroundImage(theme, themeBlend);
    for (const pipe of pipes) if (!pipe.burned) drawPipe(pipe);
    for (const coin of coinList) drawCoin(coin);
    drawGround();
    for (const ball of fireballs) drawFireball(ball);
    if (running || gameOver) drawBird();
    drawParticles();
    if (screen === "menu") drawHero();
    if (running) drawHud();
  }

  /** A theme colour, blended while one world fades into the next. */
  function tint(pick) {
    const to = pick(theme);
    if (themeBlend >= 1) return to;
    const from = pick(fromTheme);
    const channel = i => {
      const a = parseInt(from.slice(i, i + 2), 16), b = parseInt(to.slice(i, i + 2), 16);
      return Math.round(a + (b - a) * themeBlend);
    };
    return `rgb(${channel(1)},${channel(3)},${channel(5)})`;
  }

  const blendNumber = key => fromTheme[key] + (theme[key] - fromTheme[key]) * themeBlend;

  function drawStars() {
    const alpha = blendNumber("stars");
    if (alpha <= 0) return;
    ctx.fillStyle = "#fff";
    for (let i = 0; i < 60; i++) {
      ctx.globalAlpha = alpha * (.45 + .45 * Math.sin(elapsed * 2 + i * 1.7));
      const size = 1 + i % 3 * .7;
      ctx.fillRect((i * 97.3) % W, (i * 53.9) % 400, size, size);
    }
    ctx.globalAlpha = 1;
  }

  /** Snow, embers, dust or fireflies drifting through the world. */
  function drawFlakes() {
    const alpha = blendNumber("flakeAlpha");
    if (alpha <= 0) return;
    ctx.fillStyle = tint(t => t.flakes); ctx.globalAlpha = alpha;
    for (let i = 0; i < 34; i++) {
      const x = W - (i * 71.7 + elapsed * (30 + i % 5 * 9)) % (W + 20);
      const y = (i * 131.3 + elapsed * (18 + i % 4 * 12)) % groundY;
      ctx.beginPath(); ctx.arc(x, y, 1.4 + i % 3 * .7, 0, Math.PI * 2); ctx.fill();
    }
    ctx.globalAlpha = 1;
  }

  function drawFireball(ball) {
    const pulse = 1 + Math.sin(elapsed * 40) * .12;
    for (const [radius, color, offset] of [[17, "#ff4a1f88", -6], [12, "#ff8a1f", -2], [7, "#fff3b0", 1]]) {
      ctx.fillStyle = color; ctx.beginPath(); ctx.ellipse(ball.x + offset, ball.y, radius * 1.3 * pulse, radius * pulse, 0, 0, Math.PI * 2); ctx.fill();
    }
  }

  function drawSky() {
    const sky = ctx.createLinearGradient(0, 0, 0, groundY);
    sky.addColorStop(0, tint(t => t.sky[0])); sky.addColorStop(.5, tint(t => t.sky[1])); sky.addColorStop(1, tint(t => t.sky[2]));
    ctx.fillStyle = sky; ctx.fillRect(0, 0, W, H);
    drawStars();
    const glow = ctx.createRadialGradient(W * .74, 210, 40, W * .74, 210, 190);
    glow.addColorStop(0, "#ffe6a066"); glow.addColorStop(1, "#ffe6a000");
    ctx.fillStyle = glow; ctx.fillRect(W * .74 - 190, 20, 380, 380);
    ctx.fillStyle = tint(t => t.sun); ctx.beginPath(); ctx.arc(W * .74, 210 + Math.sin(elapsed * .25) * 4, 62, 0, Math.PI * 2); ctx.fill();
    ctx.fillStyle = tint(t => t.cloud); ctx.globalAlpha = .85;
    for (let i = 0; i < 5; i++) {
      const span = W + 400, x = ((i * 330 - elapsed * (12 + i)) % span + span) % span - 250;
      cloud(x, 110 + (i * 2 % 5) * 48, 1.2 + (i % 3) * .5);
    }
    ctx.globalAlpha = 1;
  }

  function cloud(x, y, scale) {
    ctx.beginPath();
    ctx.ellipse(x, y, 38 * scale, 18 * scale, 0, 0, Math.PI * 2);
    ctx.ellipse(x + 31 * scale, y - 9 * scale, 34 * scale, 26 * scale, 0, 0, Math.PI * 2);
    ctx.ellipse(x + 66 * scale, y, 42 * scale, 21 * scale, 0, 0, Math.PI * 2);
    ctx.fill();
  }

  function drawMountains() {
    ridge(tint(t => t.far), 370, 75, .10);
    ridge(tint(t => t.near), 500, 45, .2);
    if (themeBlend < 1) drawKhmerScene(fromTheme, 1 - themeBlend);
    drawKhmerScene(theme, themeBlend);
    drawFlakes();
  }

  function drawKhmerScene({ scene, stars }, opacity) {
    const ink = stars >= 1 ? "#7f8fd0" : "#263f45"; // light shapes at night, dark ones by day
    ctx.save(); ctx.globalAlpha = opacity * .72;
    ctx.fillStyle = ink;
    const base = groundY - 8;
    const tower = (x, y, s) => {
      ctx.fillRect(x - 35 * s, y - 70 * s, 70 * s, 70 * s);
      for (let i = 0; i < 4; i++) {
        const width = (32 - i * 6) * s;
        ctx.fillRect(x - width, y - (78 + i * 13) * s, width * 2, 9 * s);
      }
      ctx.beginPath(); ctx.moveTo(x - 8 * s, y - 130 * s); ctx.lineTo(x, y - 160 * s); ctx.lineTo(x + 8 * s, y - 130 * s); ctx.fill();
    };
    const palm = (x, y, s) => {
      ctx.lineWidth = 9 * s; ctx.strokeStyle = ink; ctx.beginPath(); ctx.moveTo(x, y); ctx.quadraticCurveTo(x - 10 * s, y - 80 * s, x + 5 * s, y - 150 * s); ctx.stroke();
      ctx.lineWidth = 5 * s;
      for (let i = -2; i <= 2; i++) { ctx.beginPath(); ctx.moveTo(x + 5 * s, y - 150 * s); ctx.quadraticCurveTo(x + i * 35 * s, y - 180 * s, x + i * 47 * s, y - (125 - Math.abs(i) * 4) * s); ctx.stroke(); }
    };
    const house = (x, y, s) => {
      ctx.fillRect(x - 48 * s, y - 100 * s, 96 * s, 54 * s);
      ctx.fillRect(x - 40 * s, y - 46 * s, 8 * s, 46 * s); ctx.fillRect(x + 32 * s, y - 46 * s, 8 * s, 46 * s);
      ctx.beginPath(); ctx.moveTo(x - 62 * s, y - 100 * s); ctx.lineTo(x, y - 145 * s); ctx.lineTo(x + 62 * s, y - 100 * s); ctx.fill();
    };
    if (scene === "temple" || scene === "palace") {
      ctx.fillRect(720, base - 42, 410, 42);
      tower(925, base - 35, 1.5); tower(810, base - 30, .85); tower(1040, base - 30, .85);
      palm(560, base, .8); palm(1180, base, .8);
    } else if (scene === "stilt") {
      house(650, base, 1); house(960, base, 1.15); house(1200, base, .75); palm(480, base, .8);
    } else if (scene === "palm") {
      for (let i = 0; i < 6; i++) palm(480 + i * 165, base, .65 + i % 2 * .3);
      house(1030, base, .6);
    } else if (scene === "lotus") {
      for (let i = 0; i < 13; i++) { const x = 440 + i * 68, y = base - 15 - i % 3 * 16; ctx.beginPath(); ctx.ellipse(x, y, 25, 6, 0, 0, Math.PI * 2); ctx.fill(); ctx.fillStyle = "#f2a5bb"; ctx.beginPath(); ctx.moveTo(x - 9, y); ctx.quadraticCurveTo(x - 12, y - 20, x, y - 25); ctx.quadraticCurveTo(x + 12, y - 20, x + 9, y); ctx.fill(); ctx.fillStyle = ink; }
    } else if (scene === "boat") {
      for (let i = 0; i < 3; i++) { const x = 550 + i * 270; ctx.beginPath(); ctx.moveTo(x, base - 35); ctx.quadraticCurveTo(x + 100, base + 5, x + 210, base - 38); ctx.quadraticCurveTo(x + 175, base + 15, x + 30, base - 5); ctx.fill(); }
      tower(1060, base - 70, .6);
    }
    ctx.restore();
  }

  function ridge(color, base, amp, pace) {
    ctx.fillStyle = color; ctx.beginPath(); ctx.moveTo(0, H);
    for (let x = 0; x <= W; x += 8) {
      const y = base + Math.sin(x * .0125 + elapsed * pace) * amp + Math.sin(x * .027 + 2 + elapsed * pace) * amp * .5;
      ctx.lineTo(x, y);
    }
    ctx.lineTo(W, H); ctx.closePath(); ctx.fill();
    ctx.strokeStyle = "#ffffff30"; ctx.lineWidth = 4; ctx.stroke();
  }

  function drawPipe(pipe) {
    const stage = [0, 1, 2].map(i => tint(t => t.pipe[i]));
    PipeArt.draw(ctx, progress.pipeSkin, stage, pipe, groundY, elapsed);
  }

  function drawCoin(coin) {
    const squash = .55 + Math.abs(Math.sin(coin.spin)) * .45;
    if (coin.pulled) { ctx.fillStyle = "#fff07846"; ctx.beginPath(); ctx.arc(coin.x, coin.y, COIN_R + 8, 0, Math.PI * 2); ctx.fill(); }
    ctx.save(); ctx.translate(coin.x, coin.y); ctx.scale(squash * COIN_R / 11, COIN_R / 11);
    ctx.fillStyle = "#ffdf4f"; ctx.beginPath(); ctx.arc(0, 0, 11, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = "#bd7c14"; ctx.lineWidth = 2; ctx.stroke();
    ctx.fillStyle = "#fff5ac"; ctx.beginPath(); ctx.arc(-3, -3, 3, 0, Math.PI * 2); ctx.fill(); ctx.restore();
  }

  function drawGround() {
    ctx.fillStyle = tint(t => t.grass); ctx.fillRect(0, groundY - 12, W, 16);
    const dirt = ctx.createLinearGradient(0, groundY, 0, H); dirt.addColorStop(0, tint(t => t.dirt[0])); dirt.addColorStop(1, tint(t => t.dirt[1]));
    ctx.fillStyle = dirt; ctx.fillRect(0, groundY + 4, W, H - groundY);
    ctx.strokeStyle = tint(t => t.dirt[1]); ctx.lineWidth = 3;
    for (let x = -30; x < W + 30; x += 42) { ctx.beginPath(); ctx.moveTo(x, groundY + 20); ctx.lineTo(x + 36, H); ctx.stroke(); }
  }

  const rgb = (color, amount = 0) => { // amount: -1 black, 0 unchanged, 1 white
    const mixed = color.map(c => Math.round(amount < 0 ? c * (1 + amount) : c + (255 - c) * amount));
    return "rgb(" + mixed.join(",") + ")";
  };

  /** 0 to 1 and back while the wings clap; bird.flap runs from 1 to 0. */
  function clapCurve(clap) {
    const t = 1 - clap;
    if (clap <= 0) return 0;
    return t < .3 ? Math.sin(t / .3 * Math.PI / 2) : Math.max(0, 1 - (t - .3) / .7);
  }

  /**
   * Draws the worn skin with its wings at `down` (0 = raised, 1 = fully lowered).
   * Each sheet holds 7 wing poses. A pose is 620 units wide, and the bird's own 480-unit picture starts at (40, 60).
   */
  function drawSkin(c, down, width) {
    const sheet = skinImage(), unit = width / 480;
    if (!sheet.complete || !sheet.naturalWidth) {
      c.fillStyle = rgb(progress.skin.body); c.beginPath(); c.ellipse(0, 0, width * .23, width * .2, 0, 0, Math.PI * 2); c.fill();
      return;
    }
    const cellW = sheet.naturalWidth / WING_POSES, cellH = sheet.naturalHeight;
    const drawnW = 620 * unit, drawnH = drawnW * cellH / cellW;
    const pose = Math.round(clamp(down, 0, 1) * (WING_POSES - 1));
    c.drawImage(sheet, pose * cellW, 0, cellW, cellH, -280 * unit, -drawnH / 2, drawnW, drawnH);
  }

  /** Easy gliding beats; every flap adds one full, fast stroke on top. */
  function drawBird() {
    const glide = gameOver ? .1 : .3 + .3 * Math.sin(elapsed * 11);
    const stroke = clapCurve(bird.flap);
    ctx.save(); ctx.translate(bird.x, bird.y);
    if (shield) drawShield();
    if (superTimer > 0) { ctx.strokeStyle = "#8ffaff"; ctx.lineWidth = 5; ctx.globalAlpha = .65; ctx.beginPath(); ctx.arc(0, 0, 53 + Math.sin(elapsed * 12) * 4, 0, Math.PI * 2); ctx.stroke(); ctx.globalAlpha = 1; }
    if (safeTimer > 0 && Math.floor(safeTimer * 14) % 2 === 0) ctx.globalAlpha = .4;
    ctx.rotate(bird.angle);
    ctx.scale(1 - stroke * .05, 1 + stroke * .07); // a small stretch with each stroke
    drawSkin(ctx, Math.max(glide, stroke), 110);
    ctx.restore();
  }

  const heroCanvas = $("#hero-image"), hero = heroCanvas.getContext("2d");
  const calmMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  function drawHero() {
    hero.clearRect(0, 0, heroCanvas.width, heroCanvas.height);
    hero.save(); hero.translate(280, 300);
    drawSkin(hero, calmMotion.matches ? 0 : .5 - .5 * Math.cos(elapsed * 7), 480);
    hero.restore();
  }

  function drawShield() {
    const radius = 48 + Math.sin(elapsed * 6) * 2;
    const bubble = ctx.createRadialGradient(0, 0, radius * .6, 0, 0, radius);
    bubble.addColorStop(0, "#78dcff00"); bubble.addColorStop(.8, "#78dcff5a"); bubble.addColorStop(1, "#dcfaffc8");
    ctx.fillStyle = bubble; ctx.beginPath(); ctx.arc(0, 0, radius, 0, Math.PI * 2); ctx.fill();
  }

  function burst(x, y, color, count, speed) {
    for (let i = 0; i < count; i++) {
      const angle = Math.random() * Math.PI * 2, force = rand(speed * .3, speed);
      particles.push({ x, y, vx: Math.cos(angle) * force, vy: Math.sin(angle) * force, life: rand(.25, .7), color });
    }
  }

  function drawParticles() {
    for (const p of particles) { ctx.globalAlpha = clamp(p.life * 1.7, 0, 1); ctx.fillStyle = p.color; ctx.fillRect(p.x - 2, p.y - 2, 4, 4); }
    ctx.globalAlpha = 1;
  }

  function drawHud() {
    ctx.fillStyle = "#201744cc"; roundRect(20, 20, 190, 58, 14); ctx.fill();
    ctx.fillStyle = "#fff"; ctx.font = "900 84px system-ui"; ctx.textAlign = "center"; ctx.strokeStyle = "#322850"; ctx.lineWidth = 7; ctx.strokeText(score, W / 2, 92); ctx.fillText(score, W / 2, 92);
    ctx.fillStyle = "#ffe45e"; ctx.font = "900 28px system-ui"; ctx.textAlign = "left"; ctx.fillText("●  " + progress.coins, 38, 58);
    if (superTimer > 0) { ctx.fillStyle = "#8ffaff"; ctx.font = "900 19px system-ui"; ctx.textAlign = "right"; ctx.fillText("SUPER PASS: ACTIVE", W - 28, 112); }
    ctx.fillStyle = "#fff"; ctx.font = "900 18px system-ui"; ctx.textAlign = "right"; ctx.strokeStyle = "#201744"; ctx.lineWidth = 5; ctx.lineJoin = "round"; ctx.strokeText("LEVEL " + (level + 1), W - 108, 46); ctx.fillText("LEVEL " + (level + 1), W - 108, 46);
    const speed = currentSpeed();
    const speedText = speed >= MAX_SPEED ? "MAX SPEED" : "SPEED " + (speed / START_SPEED).toFixed(2) + "x";
    ctx.fillStyle = "#ffe45e"; ctx.strokeText(speedText, W - 108, 72); ctx.fillText(speedText, W - 108, 72);
    if (detector) drawMicMeter();
    if (bannerTimer > 0) {
      ctx.globalAlpha = Math.min(1, bannerTimer * 2);
      caption("LEVEL " + (level + 1), 190, 54, "#ffe45e");
      caption(theme.name, 228, 28, "#fff");
      caption("SPEED UP!", 260, 20, "#fff");
      ctx.globalAlpha = 1;
    }
    if (waiting) {
      caption(detector ? "CLAP TO FLY!" : "TAP TO FLY!", 210, 54, "#ffe45e");
      caption(detector ? "or tap the screen" : micMessage, 250, 24, "#fff");
      if (shield) caption("A shield will protect you from one crash", 560, 24, "#aaebff");
    }
  }

  function caption(text, y, size, color) {
    ctx.font = "900 " + size + "px system-ui"; ctx.textAlign = "center"; ctx.lineJoin = "round";
    ctx.strokeStyle = "#201744"; ctx.lineWidth = size / 5; ctx.strokeText(text, W / 2, y, W - 24);
    ctx.fillStyle = color; ctx.fillText(text, W / 2, y, W - 24);
  }

  /** Shows what the microphone hears; it lights up yellow on every clap. */
  function drawMicMeter() {
    clapGlow = Math.max(0, clapGlow - .06);
    ctx.fillStyle = "#201744cc"; roundRect(20, 88, 190, 30, 10); ctx.fill();
    ctx.font = "17px system-ui"; ctx.textAlign = "left"; ctx.fillStyle = "#fff"; ctx.fillText("\u{1F3A4}", 30, 109);
    ctx.fillStyle = "#ffffff33"; ctx.fillRect(60, 99, 138, 8);
    ctx.fillStyle = clapGlow > 0 ? "#ffe45e" : "#6df0a0"; ctx.fillRect(60, 99, 138 * Math.min(1, Math.sqrt(detector.level)), 8);
  }

  function roundRect(x, y, w, h, r) { ctx.beginPath(); ctx.roundRect(x, y, w, h, r); }

  function ensureAudio() {
    try {
      audioContext ||= new (window.AudioContext || window.webkitAudioContext)();
      if (audioContext.state !== "running") audioContext.resume().catch(() => {});
    } catch (_) { /* Sound is optional. */ }
    return audioContext;
  }

  // ---------------------------------------------------------------- microphone

  function setMicMessage(text) {
    micMessage = text;
    micStatus.textContent = text;
  }

  function syncMicButton() {
    micButton.textContent = "\u{1F3A4} Clap control: " + (micWanted ? "ON" : "OFF");
    micButton.setAttribute("aria-pressed", String(micWanted));
  }

  /** Asks for the microphone. Must be called from a tap or click. */
  async function startMic() {
    if (detector || micStarting || document.hidden) return;
    if (!navigator.mediaDevices?.getUserMedia) {
      setMicMessage("Clapping needs an https:// or localhost address");
      return;
    }
    const context = ensureAudio();
    if (!context) { setMicMessage("This browser cannot listen for claps"); return; }
    micStarting = true;
    const requestId = ++micRequestId;
    setMicMessage("Allow the microphone to fly by clapping");
    try {
      // Voice clean-up treats claps as noise and removes them, so switch it off.
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false }
      });
      if (!micWanted || document.hidden || requestId !== micRequestId) { stream.getTracks().forEach(track => track.stop()); return; }
      micStream = stream;
      micSource = context.createMediaStreamSource(stream);
      analyser = context.createAnalyser();
      analyser.fftSize = 8192;
      micSource.connect(analyser); // not connected to the speakers, so there is no feedback
      micBuffer = new Float32Array(analyser.fftSize);
      micTime = context.currentTime;
      detector = new ClapDetector(context.sampleRate);
      stream.getAudioTracks()[0].addEventListener("ended", () => { stopMic(); setMicMessage("Microphone disconnected"); });
      setMicMessage("");
    } catch (error) {
      setMicMessage(error.name === "NotAllowedError" ? "Microphone blocked: allow it in your browser settings"
        : error.name === "NotFoundError" ? "No microphone found" : "The microphone could not be started");
    } finally {
      micStarting = false;
      if (requestId !== micRequestId && micWanted && !document.hidden && screen === "play") startMic();
    }
  }

  function stopMic() {
    micRequestId++;
    micStream?.getTracks().forEach(track => track.stop());
    micSource?.disconnect();
    micStream = micSource = analyser = detector = null;
  }

  /** Reads the samples recorded since the last frame and flaps on a clap. */
  function listen() {
    if (!detector) return;
    const now = audioContext.currentTime;
    const fresh = Math.min(micBuffer.length, Math.round((now - micTime) * audioContext.sampleRate));
    micTime = now;
    if (fresh <= 0) return;
    analyser.getFloatTimeDomainData(micBuffer);
    if (detector.feed(micBuffer.subarray(micBuffer.length - fresh)) > 0) { clapGlow = 1; flap(); }
  }

  function beep(frequency, duration, type) {
    try {
      if (!progress.sound || !ensureAudio()) return;
      const osc = audioContext.createOscillator(), gain = audioContext.createGain();
      osc.type = type; osc.frequency.value = frequency; gain.gain.setValueAtTime(.045, audioContext.currentTime);
      gain.gain.exponentialRampToValueAtTime(.001, audioContext.currentTime + duration);
      osc.connect(gain).connect(audioContext.destination); osc.start(); osc.stop(audioContext.currentTime + duration);
    } catch (_) { /* Sound is optional on browsers that block audio. */ }
  }

  function frame(now) {
    const dt = Math.min(.034, (now - last) / 1000 || 0); last = now;
    listen(); update(dt); draw(); frameId = requestAnimationFrame(frame);
  }

  canvas.addEventListener("pointerdown", event => { event.preventDefault(); flap(); });
  $("#play-button").addEventListener("click", start);
  $("#retry-button").addEventListener("click", start);
  $("#shop-button").addEventListener("click", openShop);
  $("#over-shop-button").addEventListener("click", openShop);
  $("#casino-button").addEventListener("click", openCasino);
  $("#menu-button").addEventListener("click", openMenu);
  $("#quit-button").addEventListener("click", openMenu);
  $("#resume-button").addEventListener("click", resume);
  for (const button of document.querySelectorAll("[data-back]")) button.addEventListener("click", goBack);
  pauseButton.addEventListener("click", pause);
  soundButton.addEventListener("click", toggleSound);
  fullscreenButton.addEventListener("click", toggleFullscreen);
  fullscreenButton.disabled = !document.fullscreenEnabled; // iPhones do not offer it
  document.addEventListener("visibilitychange", () => {
    if (document.hidden) {
      pause();
      stopMic();
      cancelAnimationFrame(frameId);
      frameId = 0;
      audioContext?.suspend().catch(() => {});
    } else {
      last = 0;
      if (!frameId) frameId = requestAnimationFrame(frame);
    }
  });
  // After a mouse click or tap, let the keyboard shortcuts work instead of the button.
  document.addEventListener("click", event => { if (event.detail > 0) document.activeElement?.blur(); });
  superButton.addEventListener("pointerdown", event => { event.stopPropagation(); event.preventDefault(); useSuper(); });
  fireButton.addEventListener("pointerdown", event => { event.stopPropagation(); event.preventDefault(); shootFire(); });
  micButton.addEventListener("click", () => {
    micWanted = !micWanted;
    localStorage.setItem("clappy-mobile-mic", micWanted ? "on" : "off");
    syncMicButton();
    if (micWanted) startMic(); else { stopMic(); setMicMessage(""); }
  });
  window.addEventListener("pointerdown", () => { if (audioContext) ensureAudio(); });
  const shortcuts = {
    menu: { Space: start, Enter: start, KeyS: openShop, KeyC: openCasino },
    shop: { Escape: goBack },
    casino: { Escape: goBack },
    play: { Space: flap, ArrowUp: flap, KeyW: flap, KeyQ: useSuper, KeyF: shootFire, KeyP: pause, Escape: pause },
    pause: { Space: resume, Enter: resume, KeyP: resume, Escape: resume },
    over: { Space: start, Enter: start, Escape: openMenu }
  };
  window.addEventListener("keydown", event => {
    if (event.repeat || event.ctrlKey || event.altKey || event.metaKey) return;
    const onButton = event.target instanceof HTMLButtonElement;
    if (onButton && (event.code === "Space" || event.code === "Enter")) return; // the button handles it
    if (event.code === "KeyM") toggleSound();
    else if (screen === "casino" && casino.key(event.code)) event.preventDefault();
    else if (shortcuts[screen][event.code]) { event.preventDefault(); shortcuts[screen][event.code](); }
  });

  syncMicButton(); reset(); show("menu"); frameId = requestAnimationFrame(frame);
})();
