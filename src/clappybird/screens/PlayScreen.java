package clappybird.screens;

import clappybird.audio.Sfx;
import clappybird.core.Config;
import clappybird.core.Game;
import clappybird.core.GameState;
import clappybird.ui.Button;
import clappybird.ui.Draw;
import clappybird.world.Bird;
import clappybird.world.Coin;
import clappybird.world.ParticleSystem;
import clappybird.world.Pillar;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** The main game: fly through the pillar gaps, collect coins, survive. */
public class PlayScreen extends BaseScreen {
    private enum Phase { READY, PLAYING, DYING, GAME_OVER, PAUSED }

    private final Bird bird = new Bird(Config.BIRD_X, Config.HEIGHT * 0.42);
    private final List<Pillar> pillars = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();
    private final ParticleSystem particles = new ParticleSystem();
    private final Random rng = new Random();

    private Phase phase = Phase.READY;
    private double phaseTime;
    private int score;
    private int runCoins;
    private double speed;
    private double shake;
    private double flash;
    private double scorePulse;
    private boolean newBest;
    private boolean shieldQueued;
    private boolean superReady;
    private boolean fallSoundPlayed;
    private double lastGapY = Config.HEIGHT * 0.42;

    private final Button pauseBtn;
    private final Button retryBtn;
    private final Button overShopBtn;
    private final Button overMenuBtn;
    private final Button resumeBtn;
    private final Button pauseMenuBtn;

    public PlayScreen(Game game) {
        super(game);
        double cx = Config.WIDTH / 2.0;
        pauseBtn = addButton(new Button(Config.WIDTH - 86, 22, 64, 56, "II", new Color(90, 110, 200), this::pause));
        retryBtn = addButton(Button.centered(cx, 470, 300, 66, "Play Again", new Color(80, 190, 90), this::restart));
        overShopBtn = addButton(new Button(cx - 150, 548, 142, 56, "Shop", new Color(230, 150, 40),
                () -> game.setState(GameState.SHOP)));
        overMenuBtn = addButton(new Button(cx + 8, 548, 142, 56, "Menu", new Color(100, 120, 210),
                () -> game.setState(GameState.MENU)));
        resumeBtn = addButton(Button.centered(cx, 330, 300, 70, "Resume", new Color(80, 190, 90), this::resume));
        pauseMenuBtn = addButton(Button.centered(cx, 420, 300, 62, "Quit to Menu", new Color(200, 80, 80),
                () -> game.setState(GameState.MENU)));
    }

    @Override
    public void onEnter() {
        restart();
    }

    private void restart() {
        bird.reset(Config.BIRD_X, Config.HEIGHT * 0.42);
        pillars.clear();
        coins.clear();
        particles.clear();
        score = 0;
        runCoins = 0;
        speed = Config.SPEED_START;
        shake = 0;
        flash = 0;
        newBest = false;
        fallSoundPlayed = false;
        superReady = true;
        lastGapY = Config.HEIGHT * 0.42;
        shieldQueued = game.save().getShields() > 0;
        bird.setShield(shieldQueued);
        setPhase(Phase.READY);
    }

    private void setPhase(Phase p) {
        phase = p;
        phaseTime = 0;
        pauseBtn.setVisible(p == Phase.PLAYING || p == Phase.READY);
        retryBtn.setVisible(false);      // revealed after the panel slides in
        overShopBtn.setVisible(false);
        overMenuBtn.setVisible(false);
        resumeBtn.setVisible(p == Phase.PAUSED);
        pauseMenuBtn.setVisible(p == Phase.PAUSED);
    }

    private Phase resumeTo = Phase.PLAYING;

    private void pause() {
        if (phase == Phase.PLAYING || phase == Phase.READY) {
            resumeTo = phase;
            setPhase(Phase.PAUSED);
        }
    }

    private void resume() {
        setPhase(resumeTo);
    }

    @Override
    public void onExit() {
        game.save().save();
    }

    // ------------------------------------------------------------------ input

    private void action() {
        switch (phase) {
            case READY:
                if (shieldQueued) {
                    game.save().setShields(game.save().getShields() - 1);
                    shieldQueued = false;
                }
                setPhase(Phase.PLAYING);
                flapNow();
                break;
            case PLAYING:
                flapNow();
                break;
            case GAME_OVER:
                if (phaseTime > 0.8) {
                    game.sound().play(Sfx.CLICK);
                    restart();
                }
                break;
            default:
                break;
        }
    }

    private void flapNow() {
        bird.flap();
        game.sound().play(Sfx.FLAP, 0.9f, 0.92f + rng.nextFloat() * 0.16f);
        particles.emit(ParticleSystem.Kind.SPARK, bird.getX() + 10, bird.getY() - 38, 4,
                new Color(255, 255, 255), 90, 0.25, 5);
    }

    /** One free burst per run: fly safely through a pillar when the gap closes. */
    private void activateSuperPass() {
        if (phase != Phase.PLAYING || !superReady) return;
        superReady = false;
        bird.setInvulnerable(2.4);
        bird.setVy(Math.min(bird.getVy(), -430));
        game.sound().play(Sfx.WIN_SMALL, 0.85f, 1.2f);
        flash = 0.65;
        shake = 0.25;
        particles.emit(ParticleSystem.Kind.CONFETTI, bird.getX(), bird.getY(), 36,
                new Color(90, 235, 255), 390, 0.75, 9);
        particles.text("SUPER PASS!", bird.getX(), bird.getY() - 56, new Color(120, 245, 255), 27);
    }

    @Override
    public void mousePressed(int x, int y, int button) {
        if (button != MouseEvent.BUTTON1) return;
        if (clickButtons(x, y)) return;
        if (phase != Phase.PAUSED) action();
    }

    @Override
    public void keyPressed(int key) {
        switch (key) {
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                if (phase == Phase.PAUSED) resume();
                else action();
                break;
            case KeyEvent.VK_ENTER:
                if (phase == Phase.GAME_OVER || phase == Phase.READY) action();
                else if (phase == Phase.PAUSED) resume();
                break;
            case KeyEvent.VK_Q:
                activateSuperPass();
                break;
            case KeyEvent.VK_ESCAPE:
            case KeyEvent.VK_P:
                if (phase == Phase.PLAYING || phase == Phase.READY) {
                    pause();
                } else if (phase == Phase.PAUSED) {
                    resume();
                } else if (phase == Phase.GAME_OVER && key == KeyEvent.VK_ESCAPE) {
                    game.setState(GameState.MENU);
                }
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------------ world

    private void spawnPillar(double x) {
        double gap = Math.max(Config.GAP_MIN, Config.GAP_START - score * 1.6);
        double minY = 95 + gap / 2, maxY = Config.GROUND_Y - 70 - gap / 2;
        double y = minY + rng.nextDouble() * (maxY - minY);
        y = Math.max(lastGapY - 230, Math.min(lastGapY + 230, y)); // keep jumps fair
        lastGapY = y;

        double amp = 0, mspeed = 0;
        double moveChance = Math.min(0.5, (score - 10) * 0.035);
        if (score >= 10 && rng.nextDouble() < moveChance) {
            amp = Math.min(Math.min(y - minY, maxY - y) + 20, 35 + rng.nextDouble() * 30);
            amp = Math.max(0, amp);
            mspeed = 1.3 + rng.nextDouble() * 0.9;
        }
        Pillar p = new Pillar(x, y, gap, amp, mspeed, rng.nextDouble() * Math.PI * 2);
        pillars.add(p);

        if (rng.nextDouble() < Config.COIN_IN_GAP_CHANCE) {
            coins.add(new Coin(x + Config.PILLAR_WIDTH / 2, y));
        }
        if (rng.nextDouble() < Config.COIN_BETWEEN_CHANCE) {
            double mid = x + Config.PILLAR_WIDTH + (Config.PILLAR_SPACING - Config.PILLAR_WIDTH) / 2;
            double cy = Math.max(120, Math.min(Config.GROUND_Y - 120, y + (rng.nextDouble() - 0.5) * 120));
            for (int i = -1; i <= 1; i++) {
                coins.add(new Coin(mid + i * 42, cy - (1 - Math.abs(i)) * 22));
            }
        }
    }

    @Override
    public void update(double dt) {
        phaseTime += dt;
        updateButtons(dt);
        shake = Math.max(0, shake - dt);
        flash = Math.max(0, flash - dt * 3);
        scorePulse = Math.max(0, scorePulse - dt * 4);

        switch (phase) {
            case READY:
                game.background().update(dt, Config.SPEED_START);
                bird.hover(dt, Config.HEIGHT * 0.42);
                break;
            case PLAYING:
                updatePlaying(dt);
                break;
            case DYING:
                updateDying(dt);
                break;
            case GAME_OVER:
                if (phaseTime > 0.45 && !retryBtn.isVisible()) {
                    retryBtn.setVisible(true);
                    overShopBtn.setVisible(true);
                    overMenuBtn.setVisible(true);
                }
                break;
            case PAUSED:
                return; // world frozen
            default:
                break;
        }
        particles.update(dt);
    }

    private void updatePlaying(double dt) {
        speed = Math.min(Config.SPEED_MAX, Config.SPEED_START + score * 4.5);
        game.background().update(dt, speed);
        bird.update(dt);

        if (bird.getY() < -30) {
            bird.setY(-30);
            bird.setVy(Math.max(0, bird.getVy()));
        }

        Pillar last = pillars.isEmpty() ? null : pillars.get(pillars.size() - 1);
        if (last == null || last.getX() < Config.WIDTH - Config.PILLAR_SPACING + 40) {
            spawnPillar(last == null ? Config.WIDTH + 100 : last.getX() + Config.PILLAR_SPACING);
        }

        Iterator<Pillar> pi = pillars.iterator();
        while (pi.hasNext()) {
            Pillar p = pi.next();
            p.update(dt, speed);
            if (!p.isScored() && p.getX() + p.getWidth() < bird.getX() - bird.getRadius()) {
                p.setScored(true);
                score++;
                scorePulse = 1;
                boolean milestone = score % 10 == 0;
                game.sound().play(milestone ? Sfx.WIN_SMALL : Sfx.SCORE, milestone ? 0.7f : 0.6f, 1f);
                if (milestone) {
                    particles.emit(ParticleSystem.Kind.CONFETTI, Config.WIDTH / 2.0, 90, 40, Color.WHITE, 380, 1.4, 12);
                }
            }
            if (p.isOffScreen()) pi.remove();
        }

        double magnet = Config.MAGNET_RADIUS[game.save().getMagnetLevel()];
        Iterator<Coin> ci = coins.iterator();
        while (ci.hasNext()) {
            Coin c = ci.next();
            c.update(dt, speed, bird, magnet);
            if (c.touches(bird)) {
                ci.remove();
                runCoins++;
                game.save().addCoins(1);
                game.sound().play(Sfx.COIN, 0.7f, 0.95f + rng.nextFloat() * 0.1f);
                particles.emit(ParticleSystem.Kind.SPARK, c.getX(), c.getY(), 10, new Color(255, 230, 90), 220, 0.4, 7);
                particles.text("+1", c.getX(), c.getY() - 24, new Color(255, 230, 90), 24);
            } else if (c.isOffScreen()) {
                ci.remove();
            }
        }

        // ground
        if (bird.getY() + bird.getRadius() >= Config.GROUND_Y) {
            if (bird.hasShield()) {
                breakShield();
                bird.setY(Config.GROUND_Y - bird.getRadius() - 1);
                bird.setVy(Config.FLAP_VELOCITY * 0.95);
            } else if (!bird.isInvulnerable()) {
                bird.setY(Config.GROUND_Y - bird.getRadius());
                die(true);
                return;
            } else {
                bird.setY(Config.GROUND_Y - bird.getRadius() - 1);
                bird.setVy(Config.FLAP_VELOCITY * 0.8);
            }
        }

        // pillars
        if (!bird.isInvulnerable()) {
            for (Pillar p : pillars) {
                if (p.collides(bird.getX(), bird.getY(), bird.getRadius() - 2)) {
                    if (bird.hasShield()) {
                        breakShield();
                    } else {
                        die(false);
                    }
                    break;
                }
            }
        }
    }

    private void breakShield() {
        bird.setShield(false);
        bird.setInvulnerable(1.4);
        game.sound().play(Sfx.SHIELD_BREAK);
        shake = 0.2;
        particles.emit(ParticleSystem.Kind.SPARK, bird.getX(), bird.getY(), 26, new Color(150, 230, 255), 320, 0.6, 8);
        particles.text("Shield!", bird.getX(), bird.getY() - 50, new Color(160, 235, 255), 28);
    }

    private void die(boolean onGround) {
        bird.kill();
        game.sound().play(Sfx.HIT);
        shake = 0.4;
        flash = 1;
        particles.emit(ParticleSystem.Kind.FEATHER, bird.getX(), bird.getY(), 14,
                game.save().getSelectedSkin().wing, 260, 1.6, 9);
        particles.emit(ParticleSystem.Kind.SPARK, bird.getX(), bird.getY(), 12, Color.WHITE, 260, 0.35, 8);
        fallSoundPlayed = onGround;
        setPhase(Phase.DYING);
        if (onGround) bird.setVy(0);
    }

    private void updateDying(double dt) {
        if (phaseTime > 0.15 && !fallSoundPlayed) {
            fallSoundPlayed = true;
            game.sound().play(Sfx.FALL, 0.6f, 1f);
        }
        if (bird.getY() + bird.getRadius() < Config.GROUND_Y) {
            bird.update(dt);
            if (bird.getY() + bird.getRadius() >= Config.GROUND_Y) {
                bird.setY(Config.GROUND_Y - bird.getRadius());
            }
        } else if (phaseTime > 0.6) {
            finishRun();
        }
    }

    private void finishRun() {
        newBest = game.save().submitScore(score) && score > 0;
        game.save().save();
        setPhase(Phase.GAME_OVER);
        if (newBest) {
            game.sound().play(Sfx.NEW_BEST);
            particles.emit(ParticleSystem.Kind.CONFETTI, Config.WIDTH / 2.0, 200, 70, Color.WHITE, 480, 1.8, 13);
        } else {
            game.sound().play(Sfx.SWOOSH, 0.6f, 0.8f);
        }
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(Graphics2D g) {
        AffineTransform base = g.getTransform();
        if (shake > 0) {
            double m = shake * 22;
            g.translate((rng.nextDouble() - 0.5) * m, (rng.nextDouble() - 0.5) * m);
        }

        game.background().renderSky(g);
        for (Pillar p : pillars) p.render(g);
        for (Coin c : coins) c.render(g);
        game.background().renderGround(g);
        bird.render(g, game.save().getSelectedSkin());
        particles.render(g);
        g.setTransform(base);

        if (flash > 0) {
            g.setColor(Draw.withAlpha(Color.WHITE, flash * 0.7));
            g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);
        }

        renderHud(g);

        switch (phase) {
            case READY: renderReady(g); break;
            case GAME_OVER: renderGameOver(g); break;
            case PAUSED: renderPaused(g); break;
            default: break;
        }
        renderButtons(g);
    }

    private void renderHud(Graphics2D g) {
        if (phase != Phase.GAME_OVER) {
            int size = (int) (84 + scorePulse * 18);
            g.setFont(Draw.font(size));
            Draw.outlined(g, String.valueOf(score), Config.WIDTH / 2.0, 92, Color.WHITE, new Color(50, 40, 80), 5f);
        }
        Draw.panel(g, 20, 20, 190, 58, new Color(40, 34, 70, 190));
        Draw.coinCounter(g, 36, 49, game.save().getCoins(), 32);

        double ix = 226;
        if (bird.hasShield() || shieldQueued) {
            Draw.panel(g, ix, 20, 58, 58, new Color(40, 34, 70, 190));
            Bird.drawShield(g, ix + 29, 49, game.time());
            ix += 68;
        }
        int mag = game.save().getMagnetLevel();
        if (mag > 0) {
            Draw.panel(g, ix, 20, 58, 58, new Color(40, 34, 70, 190));
            Draw.magnet(g, ix + 29, 49, 0.7);
            g.setFont(Draw.font(16));
            Draw.text(g, String.valueOf(mag), ix + 42, 72, Color.WHITE);
        }

        Draw.panel(g, Config.WIDTH - 252, 94, 232, 48, new Color(40, 34, 70, 205));
        g.setFont(Draw.font(19));
        if (superReady) {
            Draw.textCentered(g, "Q  SUPER PASS: READY", Config.WIDTH - 136, 112, new Color(120, 245, 255));
        } else if (bird.isInvulnerable()) {
            Draw.textCentered(g, "SUPER PASS: ACTIVE", Config.WIDTH - 136, 112, new Color(255, 240, 110));
        } else {
            Draw.textCentered(g, "SUPER PASS: USED", Config.WIDTH - 136, 112, new Color(180, 180, 205));
        }
    }

    private void renderReady(Graphics2D g) {
        double t = phaseTime;
        double bob = Math.sin(t * 4) * 6;
        g.setFont(Draw.font(64));
        Draw.outlined(g, "Get Ready!", Config.WIDTH / 2.0, 220 + bob, new Color(255, 220, 90), new Color(110, 50, 20), 5f);
        g.setFont(Draw.font(28));
        double a = 0.6 + 0.4 * Math.sin(t * 5);
        Draw.textCentered(g, "Click or press SPACE to clap your wings", Config.WIDTH / 2.0, 520,
                Draw.withAlpha(Color.WHITE, a));
        g.setFont(Draw.font(20));
        Draw.textCentered(g, "Q = Super Pass through a pillar    Esc / P = pause    M = mute", Config.WIDTH / 2.0, 565,
                new Color(255, 255, 255, 200));
        if (shieldQueued) {
            Draw.textCentered(g, "A shield will protect you from one crash this run", Config.WIDTH / 2.0, 600,
                    new Color(170, 235, 255));
        }
    }

    private void renderPaused(Graphics2D g) {
        g.setColor(new Color(10, 10, 30, 150));
        g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);
        g.setFont(Draw.font(72));
        Draw.outlined(g, "Paused", Config.WIDTH / 2.0, 230, Color.WHITE, new Color(50, 40, 80), 5f);
    }

    private void renderGameOver(Graphics2D g) {
        double t = Math.min(1, phaseTime / 0.4);
        double ease = 1 - Math.pow(1 - t, 3);
        double offset = (1 - ease) * 500;

        g.setColor(new Color(10, 10, 30, (int) (110 * ease)));
        g.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);

        g.setFont(Draw.font(76));
        Draw.outlined(g, "Game Over", Config.WIDTH / 2.0, 105 - offset * 0.3, new Color(255, 120, 90),
                new Color(90, 30, 20), 6f);

        double px = Config.WIDTH / 2.0 - 280, py = 165 + offset, pw = 560, ph = 280;
        Draw.panel(g, px, py, pw, ph, new Color(250, 232, 190));

        g.setFont(Draw.font(24));
        Draw.textCentered(g, "SCORE", px + 140, py + 46, new Color(150, 100, 60));
        Draw.textCentered(g, "BEST", px + pw - 140, py + 46, new Color(150, 100, 60));
        g.setFont(Draw.font(64));
        Draw.outlined(g, String.valueOf(score), px + 140, py + 108, Color.WHITE, new Color(120, 70, 30), 4f);
        Draw.outlined(g, String.valueOf(game.save().getHighScore()), px + pw - 140, py + 108, Color.WHITE,
                new Color(120, 70, 30), 4f);

        g.setFont(Draw.font(26));
        Draw.textCentered(g, "Rank: " + rankFor(score), px + pw / 2, py + 175, new Color(110, 70, 40));
        Draw.coin(g, px + pw / 2 - 90, py + 228, 16, 1);
        g.setFont(Draw.font(26));
        Draw.text(g, "+" + runCoins + " coins", px + pw / 2 - 64, py + 238, new Color(190, 120, 20));

        if (newBest) {
            double pulse = 1 + Math.sin(phaseTime * 8) * 0.06;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(px + pw - 70, py + 10);
            g2.rotate(0.25);
            g2.scale(pulse, pulse);
            Draw.panel(g2, -70, -22, 140, 44, new Color(230, 60, 60));
            g2.setFont(Draw.font(22));
            Draw.textCentered(g2, "NEW BEST!", 0, 0, Color.WHITE);
            g2.dispose();
        }
    }

    private static String rankFor(int s) {
        if (s >= 100) return "Sky Legend";
        if (s >= 50) return "Thunder Clapper";
        if (s >= 25) return "Ace";
        if (s >= 10) return "Flyer";
        if (s >= 3) return "Fledgling";
        return "Egg";
    }
}
