package clappybird.screens;

import clappybird.audio.Sfx;
import clappybird.casino.Reel;
import clappybird.casino.SlotMachine;
import clappybird.casino.SlotSymbol;
import clappybird.core.Config;
import clappybird.core.Game;
import clappybird.core.GameState;
import clappybird.ui.Button;
import clappybird.ui.Draw;
import clappybird.world.ParticleSystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * The "Lucky Feather" casino: a three-reel slot machine played with coins
 * earned in flight, plus an optional double-or-nothing coin flip after a win.
 */
public class CasinoScreen extends BaseScreen {
    private static final double MX = 560;          // machine centre x
    private static final double REEL_W = 160;
    private static final double REEL_GAP = 14;
    private static final double SYMBOL_H = 100;
    private static final double REELS_Y = 184;     // top of the reel window
    private static final double PAYLINE_Y = REELS_Y + SYMBOL_H * 1.5;
    private static final double CAB_X = 250, CAB_Y = 96, CAB_W = 620, CAB_H = 500;
    private static final double LEVER_X = CAB_X + CAB_W + 22;

    private enum FlipState { NONE, FLIPPING, SHOW }

    private final SlotMachine machine = new SlotMachine();
    private final ParticleSystem particles = new ParticleSystem();
    private final Random rng = new Random();

    private final Button spinBtn;
    private final Button minusBtn;
    private final Button plusBtn;
    private final Button maxBtn;
    private final Button doubleBtn;
    private final Button collectBtn;

    private SlotMachine.Result lastResult;
    private String message = "Pick a bet and pull the lever!";
    private Color messageColor = Color.WHITE;
    private double winGlow;        // celebrates a win
    private double leverT;         // lever pull animation 1 -> 0
    private double time;
    private double tickCooldown;

    private int doubleStake;       // amount at risk in double-or-nothing
    private int doubleRounds;
    private FlipState flip = FlipState.NONE;
    private double flipT;
    private boolean flipWon;

    public CasinoScreen(Game game) {
        super(game);
        double y = CAB_Y + CAB_H + 22;
        minusBtn = addButton(new Button(CAB_X + 10, y, 60, 62, "-", new Color(100, 120, 210), () -> changeBet(-1)));
        plusBtn = addButton(new Button(CAB_X + 230, y, 60, 62, "+", new Color(100, 120, 210), () -> changeBet(1)));
        spinBtn = addButton(new Button(CAB_X + 306, y, 190, 62, "SPIN", new Color(220, 60, 90), this::spin));
        maxBtn = addButton(new Button(CAB_X + 510, y, 110, 62, "MAX", new Color(230, 150, 40), this::maxBet));
        doubleBtn = addButton(new Button(960, 522, 280, 56, "Double or Nothing", new Color(150, 80, 210), this::startDouble));
        collectBtn = addButton(new Button(960, 588, 280, 50, "Keep winnings", new Color(80, 190, 90), this::collect));
        doubleBtn.setFontSize(22);
        collectBtn.setFontSize(20);
        spinBtn.setDisabledAction(() -> {
            if (!machine.isSpinning() && flip == FlipState.NONE && doubleStake == 0
                    && game.save().getCoins() < machine.bet()) {
                game.showToast("Not enough coins - go fly and collect some!");
            }
        });
        addButton(new Button(Config.WIDTH - 190, 24, 166, 56, "Back", new Color(100, 120, 210), this::leave));
    }

    @Override
    public void onEnter() {
        particles.clear();
        machine.clampBetTo(game.save().getCoins());
        flip = FlipState.NONE;
        doubleStake = 0;
        doubleRounds = 0;
        message = game.save().getCoins() > 0 ? "Pick a bet and pull the lever!" : "You're broke! Fly to earn coins.";
        messageColor = Color.WHITE;
        syncButtons();
    }

    @Override
    public void onExit() {
        game.save().save();
    }

    private void leave() {
        if (machine.isSpinning() || flip == FlipState.FLIPPING) return;
        game.setState(GameState.MENU);
    }

    private boolean busy() {
        return machine.isSpinning() || flip == FlipState.FLIPPING;
    }

    private void syncButtons() {
        boolean idle = !busy() && doubleStake == 0;
        spinBtn.setEnabled(idle && game.save().getCoins() >= machine.bet());
        minusBtn.setEnabled(idle);
        plusBtn.setEnabled(idle);
        maxBtn.setEnabled(idle && game.save().getCoins() > 0);
        boolean offerDouble = doubleStake > 0 && flip != FlipState.FLIPPING;
        doubleBtn.setVisible(offerDouble && doubleRounds < 5);
        collectBtn.setVisible(offerDouble);
        doubleBtn.setLabel("Double " + doubleStake + "?");
    }

    private void changeBet(int d) {
        machine.changeBet(d);
        syncButtons();
    }

    private void maxBet() {
        machine.setMaxBet(game.save().getCoins());
        syncButtons();
    }

    private void spin() {
        if (busy() || doubleStake > 0) return;
        if (!game.save().spend(machine.bet())) {
            game.sound().play(Sfx.DENY);
            game.showToast("Not enough coins - go fly and collect some!");
            return;
        }
        lastResult = null;
        flip = FlipState.NONE;
        machine.spin();
        leverT = 1;
        winGlow = 0;
        message = "Spinning...";
        messageColor = new Color(255, 240, 200);
        game.sound().play(Sfx.SWOOSH, 0.5f, 1.3f);
        syncButtons();
    }

    private void onSpinFinished(SlotMachine.Result r) {
        lastResult = r;
        if (r.payout > 0) {
            game.save().adjustCoins(r.payout);
            game.save().recordWin(r.payout);
            message = r.description + "  +" + r.payout;
            messageColor = new Color(255, 230, 90);
            winGlow = r.multiplier >= 10 ? 3.0 : 1.5;
            doubleStake = r.payout;
            doubleRounds = 0;
            if (r.multiplier >= 10) {
                game.sound().play(Sfx.WIN_BIG);
                particles.emit(ParticleSystem.Kind.COIN, MX, PAYLINE_Y, Math.min(60, 20 + r.multiplier), Color.WHITE, 620, 2.0, 14);
                particles.emit(ParticleSystem.Kind.CONFETTI, MX, 150, 60, Color.WHITE, 520, 2.0, 12);
            } else {
                game.sound().play(Sfx.WIN_SMALL);
                particles.emit(ParticleSystem.Kind.COIN, MX, PAYLINE_Y, 10, Color.WHITE, 420, 1.4, 12);
            }
        } else {
            message = r.description;
            messageColor = new Color(220, 210, 240);
            game.sound().play(Sfx.LOSE, 0.5f, 1f);
        }
        game.save().save();
        syncButtons();
    }

    private void startDouble() {
        if (doubleStake <= 0 || flip == FlipState.FLIPPING) return;
        flip = FlipState.FLIPPING;
        flipT = 0;
        flipWon = rng.nextBoolean();
        message = "Flipping for " + (doubleStake * 2) + "...";
        messageColor = new Color(220, 190, 255);
        game.sound().play(Sfx.SWOOSH, 0.6f, 1.6f);
        syncButtons();
    }

    private void finishFlip() {
        flip = FlipState.SHOW;
        flipT = 0;
        if (flipWon) {
            game.save().adjustCoins(doubleStake);
            doubleStake *= 2;
            doubleRounds++;
            game.save().recordWin(doubleStake);
            message = "Feather side! Doubled to " + doubleStake;
            messageColor = new Color(255, 230, 90);
            game.sound().play(Sfx.WIN_SMALL);
            particles.emit(ParticleSystem.Kind.COIN, 1100, 380, 14, Color.WHITE, 420, 1.4, 12);
            if (doubleRounds >= 5) collect();
        } else {
            game.save().adjustCoins(-doubleStake);
            message = "Egg side... lost " + doubleStake;
            messageColor = new Color(255, 140, 140);
            game.sound().play(Sfx.LOSE, 0.6f, 1f);
            doubleStake = 0;
        }
        game.save().save();
        syncButtons();
    }

    private void collect() {
        if (doubleStake > 0) {
            message = "Banked " + doubleStake + " coins. Nice!";
            messageColor = new Color(160, 240, 160);
        }
        doubleStake = 0;
        flip = FlipState.NONE;
        syncButtons();
    }

    // ------------------------------------------------------------------ update

    @Override
    public void update(double dt) {
        time += dt;
        tickCooldown -= dt;
        leverT = Math.max(0, leverT - dt * 2.5);
        winGlow = Math.max(0, winGlow - dt);
        game.background().update(dt, 20);
        particles.update(dt);
        updateButtons(dt);

        int ev = machine.update(dt);
        if ((ev & 1) != 0 && tickCooldown <= 0) {
            game.sound().play(Sfx.REEL_TICK, 0.5f, 0.9f + rng.nextFloat() * 0.2f);
            tickCooldown = 0.05;
        }
        for (int i = 0; i < 3; i++) {
            if ((ev & (1 << (i + 1))) != 0) game.sound().play(Sfx.REEL_STOP, 0.8f, 1f + i * 0.08f);
        }
        SlotMachine.Result r = machine.collectResult();
        if (r != null) onSpinFinished(r);

        if (flip == FlipState.FLIPPING) {
            flipT += dt;
            if (((int) (flipT * 14)) != ((int) ((flipT - dt) * 14))) game.sound().play(Sfx.REEL_TICK, 0.35f, 1.4f);
            if (flipT >= 1.3) finishFlip();
        } else if (flip == FlipState.SHOW) {
            flipT += dt;
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public void mousePressed(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1) return;
        if (clickButtons(x, y)) return;
        // the lever also spins
        if (x >= LEVER_X - 30 && x <= LEVER_X + 40 && y >= CAB_Y + 80 && y <= CAB_Y + 360) {
            if (spinBtn.isEnabled()) {
                game.sound().play(Sfx.CLICK);
                spin();
            } else if (!busy()) {
                game.sound().play(Sfx.DENY);
            }
        }
    }

    @Override
    public void keyPressed(int key) {
        switch (key) {
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_ENTER:
                if (doubleStake > 0 && flip != FlipState.FLIPPING) collect();
                else if (spinBtn.isEnabled()) spin();
                break;
            case KeyEvent.VK_UP:
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_PLUS:
            case KeyEvent.VK_EQUALS:
            case KeyEvent.VK_ADD:
                if (plusBtn.isEnabled()) changeBet(1);
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_MINUS:
            case KeyEvent.VK_SUBTRACT:
                if (minusBtn.isEnabled()) changeBet(-1);
                break;
            case KeyEvent.VK_D:
                if (doubleBtn.isVisible()) startDouble();
                break;
            case KeyEvent.VK_ESCAPE:
            case KeyEvent.VK_BACK_SPACE:
                leave();
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(Graphics2D g) {
        // dim, warm casino backdrop over the shared scenery
        game.background().renderSky(g);
        game.background().renderGround(g);
        g.setPaint(new GradientPaint(0, 0, new Color(40, 10, 50, 225), 0, Config.HEIGHT, new Color(80, 20, 40, 235)));
        g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        g.setFont(Draw.font(50));
        Draw.outlined(g, "Lucky Feather Casino", Config.WIDTH / 2.0, 50, new Color(255, 214, 80), new Color(110, 30, 40), 5f);
        Draw.panel(g, 20, 24, 210, 56, new Color(40, 34, 70, 220));
        Draw.coinCounter(g, 36, 52, game.save().getCoins(), 32);

        renderCabinet(g);
        renderLever(g);
        renderPaytable(g);
        renderBetDisplay(g);
        renderButtons(g);
        if (flip != FlipState.NONE) renderFlip(g);
        particles.render(g);
    }

    private void renderCabinet(Graphics2D g) {
        RoundRectangle2D cab = new RoundRectangle2D.Double(CAB_X, CAB_Y, CAB_W, CAB_H, 40, 40);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Double(CAB_X + 6, CAB_Y + 10, CAB_W, CAB_H, 40, 40));
        g.setPaint(new GradientPaint(0, (float) CAB_Y, new Color(200, 40, 70), 0, (float) (CAB_Y + CAB_H), new Color(110, 10, 40)));
        g.fill(cab);
        g.setStroke(new BasicStroke(6f));
        g.setColor(new Color(255, 200, 80));
        g.draw(cab);

        // chase lights around the cabinet
        int bulbs = 0;
        int step = (int) (time * (winGlow > 0 ? 18 : 7));
        for (double bx = CAB_X + 24; bx <= CAB_X + CAB_W - 20; bx += 34) {
            bulb(g, bx, CAB_Y + 14, bulbs++, step);
            bulb(g, bx, CAB_Y + CAB_H - 14, bulbs++, step);
        }
        for (double by = CAB_Y + 48; by <= CAB_Y + CAB_H - 40; by += 34) {
            bulb(g, CAB_X + 14, by, bulbs++, step);
            bulb(g, CAB_X + CAB_W - 14, by, bulbs++, step);
        }

        // marquee
        RoundRectangle2D marquee = new RoundRectangle2D.Double(MX - 220, CAB_Y + 28, 440, 40, 20, 20);
        g.setColor(new Color(40, 10, 30));
        g.fill(marquee);
        g.setFont(Draw.font(24));
        Color mc = winGlow > 0 && ((int) (time * 8)) % 2 == 0 ? Color.WHITE : new Color(255, 220, 90);
        Draw.textCentered(g, "3 GOLDEN EGGS PAY x50", MX, CAB_Y + 48, mc);

        // reel window
        double totalW = REEL_W * 3 + REEL_GAP * 2;
        double wx = MX - totalW / 2;
        g.setColor(new Color(30, 8, 24));
        g.fill(new RoundRectangle2D.Double(wx - 14, REELS_Y - 14, totalW + 28, SYMBOL_H * 3 + 28, 24, 24));

        Reel[] reels = machine.reels();
        for (int i = 0; i < 3; i++) {
            double rx = wx + i * (REEL_W + REEL_GAP);
            RoundRectangle2D win = new RoundRectangle2D.Double(rx, REELS_Y, REEL_W, SYMBOL_H * 3, 16, 16);
            g.setPaint(new GradientPaint(0, (float) REELS_Y, new Color(200, 196, 210), 0, (float) PAYLINE_Y, Color.WHITE, true));
            g.fill(win);

            boolean lit = lastResult != null && lastResult.winning[i] && !machine.isSpinning();
            if (lit) {
                float a = (float) (0.35 + 0.25 * Math.sin(time * 10));
                g.setColor(Draw.withAlpha(new Color(255, 220, 60), a));
                g.fill(new RoundRectangle2D.Double(rx + 6, PAYLINE_Y - SYMBOL_H / 2 + 4, REEL_W - 12, SYMBOL_H - 8, 14, 14));
            }

            Shape oldClip = g.getClip();
            g.clip(win);
            reels[i].render(g, rx + REEL_W / 2, PAYLINE_Y, SYMBOL_H);
            // shading at top and bottom for a curved-drum look
            g.setPaint(new GradientPaint(0, (float) REELS_Y, new Color(0, 0, 0, 120), 0, (float) (REELS_Y + 70), new Color(0, 0, 0, 0)));
            g.fillRect((int) rx, (int) REELS_Y, (int) REEL_W, 70);
            double bottom = REELS_Y + SYMBOL_H * 3;
            g.setPaint(new GradientPaint(0, (float) (bottom - 70), new Color(0, 0, 0, 0), 0, (float) bottom, new Color(0, 0, 0, 120)));
            g.fillRect((int) rx, (int) (bottom - 70), (int) REEL_W, 70);
            g.setClip(oldClip);

            g.setStroke(new BasicStroke(3f));
            g.setColor(new Color(120, 90, 40));
            g.draw(win);
        }

        // payline
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{12f, 8f}, (float) (time * 30)));
        g.setColor(new Color(255, 60, 80, 200));
        g.drawLine((int) (wx - 8), (int) PAYLINE_Y, (int) (wx + totalW + 8), (int) PAYLINE_Y);
        g.setStroke(new BasicStroke(1f));
        drawArrow(g, wx - 22, PAYLINE_Y, 1);
        drawArrow(g, wx + totalW + 22, PAYLINE_Y, -1);

        // message bar
        RoundRectangle2D bar = new RoundRectangle2D.Double(MX - 270, CAB_Y + CAB_H - 96, 540, 56, 20, 20);
        g.setColor(new Color(30, 8, 24));
        g.fill(bar);
        g.setColor(new Color(255, 200, 80, 140));
        g.setStroke(new BasicStroke(2f));
        g.draw(bar);
        double scale = winGlow > 0 ? 1 + Math.sin(time * 12) * 0.04 : 1;
        g.setFont(Draw.font((int) (26 * scale)));
        Draw.textCentered(g, message, MX, CAB_Y + CAB_H - 68, messageColor);
    }

    private static void drawArrow(Graphics2D g, double x, double y, int dir) {
        int[] xs = {(int) (x - 10 * dir), (int) (x + 10 * dir), (int) (x - 10 * dir)};
        int[] ys = {(int) (y - 12), (int) y, (int) (y + 12)};
        g.setColor(new Color(255, 80, 90));
        g.fillPolygon(xs, ys, 3);
    }

    private void bulb(Graphics2D g, double x, double y, int index, int step) {
        boolean on = winGlow > 0 ? (index + step) % 2 == 0 : (index + step) % 3 == 0;
        g.setColor(on ? new Color(255, 245, 170) : new Color(140, 90, 40));
        g.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
        if (on) {
            g.setColor(new Color(255, 240, 150, 80));
            g.fill(new Ellipse2D.Double(x - 11, y - 11, 22, 22));
        }
    }

    private void renderLever(Graphics2D g) {
        double pull = leverT > 0 ? Math.sin(leverT * Math.PI) : 0;
        double baseY = CAB_Y + 300;
        double knobY = CAB_Y + 110 + pull * 170;
        g.setColor(new Color(90, 90, 100));
        g.fill(new RoundRectangle2D.Double(LEVER_X - 14, baseY - 30, 28, 70, 12, 12));
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(200, 200, 210));
        g.drawLine((int) LEVER_X, (int) baseY, (int) LEVER_X, (int) knobY);
        g.setPaint(new GradientPaint((float) LEVER_X - 18, (float) knobY - 18, new Color(255, 120, 120),
                (float) LEVER_X + 18, (float) knobY + 18, new Color(170, 20, 40)));
        g.fill(new Ellipse2D.Double(LEVER_X - 20, knobY - 20, 40, 40));
        g.setColor(new Color(255, 255, 255, 160));
        g.fill(new Ellipse2D.Double(LEVER_X - 10, knobY - 13, 12, 8));
        g.setStroke(new BasicStroke(1f));
    }

    private void renderPaytable(Graphics2D g) {
        double x = 950, y = 96, w = 300, h = doubleStake > 0 || flip != FlipState.NONE ? 300 : 540;
        Draw.panel(g, x, y, w, h, new Color(50, 20, 60, 235));
        g.setFont(Draw.font(26));
        Draw.textCentered(g, "Payouts", x + w / 2, y + 30, new Color(255, 220, 120));
        g.setFont(Draw.font(16));
        Draw.text(g, "x3", x + 150, y + 64, new Color(220, 210, 240));
        Draw.text(g, "x2", x + 228, y + 64, new Color(220, 210, 240));
        SlotSymbol[] syms = SlotSymbol.values();
        double rowH = doubleStake > 0 || flip != FlipState.NONE ? 36 : 58;
        for (int i = 0; i < syms.length; i++) {
            SlotSymbol s = syms[syms.length - 1 - i];
            double ry = y + 98 + i * rowH;
            s.draw(g, x + 46, ry, rowH * 0.8);
            g.setFont(Draw.font(22));
            Draw.text(g, s.triple + "x", x + 146, ry + 8, new Color(255, 230, 90));
            Draw.text(g, s.pair + "x", x + 226, ry + 8, Color.WHITE);
        }
        if (h > 500) {
            g.setFont(Draw.font(14));
            Draw.textCentered(g, "x3 = three on the line", x + w / 2, y + h - 52, new Color(210, 200, 230));
            Draw.textCentered(g, "x2 = any two matching", x + w / 2, y + h - 30, new Color(210, 200, 230));
        }
    }

    private void renderBetDisplay(Graphics2D g) {
        double y = CAB_Y + CAB_H + 22;
        double x = CAB_X + 80;
        RoundRectangle2D box = new RoundRectangle2D.Double(x, y, 140, 62, 18, 18);
        g.setColor(new Color(30, 8, 24));
        g.fill(box);
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(255, 200, 80));
        g.draw(box);
        g.setFont(Draw.font(14));
        Draw.textCentered(g, "BET", x + 70, y + 14, new Color(220, 200, 160));
        Draw.coin(g, x + 34, y + 40, 11, 1);
        g.setFont(Draw.font(28));
        Draw.textCentered(g, String.valueOf(machine.bet()), x + 82, y + 40, new Color(255, 230, 120));
    }

    private void renderFlip(Graphics2D g) {
        double cx = 1100, cy = 445;
        double squash;
        boolean featherSide;
        double lift = 0;
        if (flip == FlipState.FLIPPING) {
            double spins = flipT * 18;
            squash = Math.cos(spins);
            featherSide = squash >= 0;
            lift = Math.sin(Math.min(1, flipT / 1.3) * Math.PI) * 30;
        } else {
            squash = 1;
            featherSide = flipWon;
        }
        double r = 38;
        double y = cy - lift;
        Draw.coin(g, cx, y, r, squash);
        if (Math.abs(squash) > 0.4) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(cx, y);
            g2.scale(Math.abs(squash), 1);
            if (featherSide) {
                g2.setColor(new Color(150, 90, 10));
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                java.awt.geom.Path2D f = new java.awt.geom.Path2D.Double();
                f.moveTo(-14, 18);
                f.quadTo(-12, -14, 14, -22);
                f.quadTo(8, 6, -14, 18);
                g2.draw(f);
                g2.drawLine(-14, 18, 6, -8);
            } else {
                g2.setColor(new Color(150, 90, 10));
                g2.setStroke(new BasicStroke(3f));
                g2.draw(new Ellipse2D.Double(-12, -18, 24, 32));
            }
            g2.dispose();
        }
        if (flip == FlipState.SHOW) {
            g.setFont(Draw.font(16));
            Draw.textCentered(g, flipWon ? "Feather - you win!" : "Egg - you lose", cx, cy + 54,
                    flipWon ? new Color(255, 230, 90) : new Color(255, 150, 150));
        } else {
            g.setFont(Draw.font(16));
            Draw.textCentered(g, "Feather wins, egg loses", cx, cy + 54, new Color(220, 200, 240));
        }
    }
}
