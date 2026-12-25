/** Draws a pair of pipes in any pipe skin. Used by the game and by the shop's pictures. */
const PipeArt = (() => {
  "use strict";
  const WIDTH = 104, CAP_H = 34, OVERHANG = 12;

  function line(c, points) {
    c.beginPath();
    points.forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y));
    c.stroke();
  }

  function diamond(c, x, y, w, h) {
    c.beginPath(); c.moveTo(x - w, y); c.lineTo(x, y - h); c.lineTo(x + w, y); c.lineTo(x, y + h); c.closePath();
  }

  // Each pattern covers a column from v = 0 (at the cap) to v = h. It is mirrored for the top pipe.
  const patterns = {
    stone(c, h, [, , dark]) {
      c.fillStyle = dark; c.globalAlpha = .4;
      for (let i = 1; i < 5; i++) c.fillRect(i * WIDTH / 5 - 2, 0, 3, h);
      for (let v = 60; v < h; v += 90) c.fillRect(0, v, WIDTH, 3);
    },
    bamboo(c, h, [, light, dark]) {
      for (let v = 55; v < h; v += 75) {
        c.fillStyle = dark; c.fillRect(0, v, WIDTH, 5);
        c.fillStyle = light; c.fillRect(0, v + 5, WIDTH, 5);
        c.fillStyle = "#3f9e35"; c.beginPath(); c.ellipse(76, v + 24, 20, 6, .6, 0, Math.PI * 2); c.fill();
      }
      c.fillStyle = dark; c.globalAlpha = .3;
      for (const x of [35, 70]) c.fillRect(x, 0, 2, h);
    },
    temple(c, h, [, light, dark]) {
      c.strokeStyle = dark; c.lineWidth = 2.5;
      for (let row = 0, v = 0; v < h; row++, v += 38) {
        line(c, [[0, v], [WIDTH, v]]);
        for (const x of row % 2 ? [WIDTH / 2] : [26, 78]) line(c, [[x, v], [x, v + 38]]);
        if (row % 4 === 2) { // a carved lotus
          for (const turn of [-.8, 0, .8]) {
            c.save(); c.translate(52, v + 34); c.rotate(turn);
            c.fillStyle = light; c.beginPath(); c.ellipse(0, -13, 6, 14, 0, 0, Math.PI * 2); c.fill(); c.stroke(); c.restore();
          }
        }
      }
    },
    ice(c, h) {
      c.fillStyle = "#ffffff70";
      for (let v = -40; v < h; v += 120) {
        c.beginPath(); c.moveTo(0, v + 80); c.lineTo(WIDTH, v); c.lineTo(WIDTH, v + 26); c.lineTo(0, v + 106); c.fill();
      }
      c.strokeStyle = "#ffffffc0"; c.lineWidth = 2;
      for (let v = 40; v < h; v += 130) line(c, [[20, v], [38, v + 18], [30, v + 38], [52, v + 56]]);
      c.fillStyle = "#f4fdff"; // icicles below the cap
      for (let x = 0; x < WIDTH; x += 13) { c.beginPath(); c.moveTo(x, 0); c.lineTo(x + 6.5, 14 + x * 7 % 16); c.lineTo(x + 13, 0); c.fill(); }
    },
    candy(c, h) {
      c.fillStyle = "#f0386b"; c.globalAlpha = .85;
      for (let v = -80; v < h; v += 64) { c.beginPath(); c.moveTo(0, v + 80); c.lineTo(WIDTH, v); c.lineTo(WIDTH, v + 32); c.lineTo(0, v + 112); c.fill(); }
    },
    lava(c, h, colors, time) {
      const glow = .7 + Math.sin(time * 4) * .3;
      for (const [width, color] of [[9, "#ff5a1f"], [3, "#ffe27a"]]) {
        c.strokeStyle = color; c.lineWidth = width; c.globalAlpha = width === 9 ? glow * .7 : glow;
        for (let v = 0; v < h; v += 110) {
          line(c, [[30, v], [52, v + 28], [34, v + 60], [60, v + 85], [30, v + 110]]);
          line(c, [[52, v + 28], [WIDTH, v + 44]]); line(c, [[34, v + 60], [0, v + 74]]);
        }
      }
    },
    neon(c, h, colors, time) {
      for (const [width, alpha] of [[8, .25], [2.5, 1]]) {
        c.lineWidth = width; c.globalAlpha = alpha;
        c.strokeStyle = "#19f0ff"; for (const x of [14, WIDTH - 14]) line(c, [[x, 0], [x, h]]);
        c.strokeStyle = "#ff3fd0";
        for (let v = 20 + time * 40 % 50; v < h; v += 50) line(c, [[24, v], [52, v + 18], [80, v]]);
      }
    },
    royal(c, h, [, light]) {
      c.strokeStyle = "#ffd650"; c.lineWidth = 3;
      for (let v = 35; v < h + 35; v += 70) {
        diamond(c, 52, v, 50, 35); c.stroke();
        c.fillStyle = light; diamond(c, 52, v, 14, 11); c.fill(); c.stroke();
      }
    },
    gold(c, h, [, , dark], time) {
      c.fillStyle = "#fffbe0"; c.globalAlpha = .6;
      const shine = time * 130 % (h + 500) - 120;
      c.beginPath(); c.moveTo(0, shine + 60); c.lineTo(WIDTH, shine); c.lineTo(WIDTH, shine + 36); c.lineTo(0, shine + 96); c.fill();
      c.globalAlpha = 1;
      for (let v = 20; v < h; v += 70) {
        c.fillStyle = dark; c.fillRect(0, v + 22, WIDTH, 4);
        for (const x of [16, 52, 88]) { c.beginPath(); c.arc(x, v, 5, 0, Math.PI * 2); c.fill(); }
      }
    },
    galaxy(c, h, colors, time) {
      for (let v = 60; v < h + 60; v += 170) {
        c.globalAlpha = .45; c.fillStyle = "#e052d0"; c.beginPath(); c.ellipse(40, v, 58, 24, -.5, 0, Math.PI * 2); c.fill();
        c.fillStyle = "#4fd8ff"; c.beginPath(); c.ellipse(72, v + 70, 46, 18, .5, 0, Math.PI * 2); c.fill();
      }
      c.fillStyle = "#fff";
      for (let i = 0; i * 13 < h; i++) {
        c.globalAlpha = .55 + .45 * Math.sin(time * 3 + i * 1.9);
        const size = 2 + i % 3; c.fillRect(6 + i * 37 % 92, i * 13, size, size);
      }
    }
  };

  /**
   * pipe: { x, gapTop, gapBottom, drift }. stageColors are [base, light, dark] of the current
   * scene, used by the skin that has no colours of its own.
   */
  function draw(c, skin, stageColors, pipe, ground, time) {
    const colors = skin.colors || stageColors, [base, light, dark] = colors;
    c.save(); c.translate(pipe.x, 0); c.lineJoin = "round";
    const shade = c.createLinearGradient(0, 0, WIDTH, 0);
    shade.addColorStop(0, base); shade.addColorStop(.35, light); shade.addColorStop(1, base);

    for (const [edge, direction, height] of [[pipe.gapTop - CAP_H, -1, pipe.gapTop - CAP_H], [pipe.gapBottom + CAP_H, 1, ground - pipe.gapBottom - CAP_H]]) {
      if (height <= 0) continue;
      c.save(); c.translate(0, edge); c.scale(1, direction);
      c.beginPath(); c.rect(0, 0, WIDTH, height); c.clip();
      c.fillStyle = shade; c.fillRect(0, 0, WIDTH, height);
      patterns[skin.pattern](c, height, colors, time);
      c.globalAlpha = 1; c.strokeStyle = dark; c.lineWidth = 3; c.strokeRect(1.5, -3, WIDTH - 3, height + 6);
      c.restore();
    }
    for (const y of [pipe.gapTop - CAP_H, pipe.gapBottom]) {
      c.fillStyle = shade; c.beginPath(); c.roundRect(-OVERHANG / 2 + 1.5, y + 1.5, WIDTH + OVERHANG - 3, CAP_H - 3, 5); c.fill();
      c.strokeStyle = pipe.drift ? "#8ce6ff" : dark; c.lineWidth = 3; c.stroke();
      c.fillStyle = "#ffffff66"; c.fillRect(0, y + 6, WIDTH, 4);
      c.fillStyle = skin.gem || "#be3c3c"; diamond(c, WIDTH / 2, y + 17, 9, 8); c.fill();
    }
    c.restore();
  }

  return { WIDTH, CAP_H, OVERHANG, draw };
})();
