package ru.k1teeer.tennis;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.FitViewport;

public final class TennisGame extends Game {
    static final int WIDTH = 640, HEIGHT = 1120;
    static final Color BG = Color.valueOf("0C0D0F"), DARK = Color.valueOf("15181C");
    static final Color PANEL = Color.valueOf("191D21"), LINE = Color.valueOf("353B40");
    static final Color INK = Color.valueOf("F3F4F4"), MUTED = Color.valueOf("B3B7BD");
    static final Color AQUA = Color.valueOf("85CED1"), SILVER = Color.valueOf("B3B7BD");
    static final Color[] BALLS = {AQUA, INK, Color.valueOf("A2A9B0"), Color.valueOf("292D34")};
    static final String[] BALL_NAMES = {"Голубой", "Белый", "Серый", "Чёрный"};

    FitViewport viewport;
    SpriteBatch batch;
    BitmapFont tiny, small, medium, big, title;
    Texture menuRacket, matchTable, matchNet, primaryButton, buttonArrow;
    Texture playerRacket, cpuRacket, softDot, bounceRing, pixel;
    final Texture[] menuBalls = new Texture[BALLS.length];
    final Texture[] matchBalls = new Texture[BALLS.length];
    Preferences prefs;
    int selectedBall;
    boolean soundOn;
    private Sound hit, bounce, call;
    private MenuScreen menu;
    final boolean reduceMotion;

    public TennisGame() { this(false); }

    public TennisGame(boolean reduceMotion) { this.reduceMotion = reduceMotion; }

    @Override public void create() {
        prefs = Gdx.app.getPreferences("centre-court");
        selectedBall = Math.max(0, Math.min(BALLS.length - 1, prefs.getInteger("ball", 0)));
        soundOn = prefs.getBoolean("sound", true);
        viewport = new FitViewport(WIDTH, HEIGHT);
        batch = new SpriteBatch();
        menuRacket = texture("interface/hero-racket.png");
        matchTable = texture("interface/match-table.jpg");
        matchNet = texture("interface/match-net.png");
        playerRacket = texture("interface/racket-soft-player.png");
        cpuRacket = texture("interface/racket-soft-cpu.png");
        primaryButton = texture("interface/primary-button.png");
        buttonArrow = texture("interface/arrow.png");
        softDot = texture("interface/soft-dot.png");
        bounceRing = texture("interface/bounce-ring.png");
        pixel = texture("interface/pixel.png");
        for (int i = 0; i < menuBalls.length; i++) {
            menuBalls[i] = texture("interface/ball-" + i + ".png");
            matchBalls[i] = texture("interface/play-ball-" + i + ".png");
        }
        FreeTypeFontGenerator font = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Montserrat-Bold.ttf"));
        tiny = font(font, 15);
        small = font(font, 21);
        medium = font(font, 27);
        big = font(font, 44);
        title = font(font, 72);
        font.dispose();
        hit = Gdx.audio.newSound(Gdx.files.internal("sfx/hit.wav"));
        bounce = Gdx.audio.newSound(Gdx.files.internal("sfx/bounce.wav"));
        call = Gdx.audio.newSound(Gdx.files.internal("sfx/call.wav"));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        menu = new MenuScreen(this);
        setScreen(menu);
    }

    private Texture texture(String file) {
        boolean mipmaps = Gdx.app.getType() == Application.ApplicationType.Desktop
                || Gdx.graphics.isGL30Available() || Gdx.graphics.supportsExtension("GL_OES_texture_npot");
        Texture texture = new Texture(Gdx.files.internal(file), mipmaps);
        texture.setFilter(mipmaps ? Texture.TextureFilter.MipMapLinearLinear : Texture.TextureFilter.Linear,
                Texture.TextureFilter.Linear);
        return texture;
    }
    private BitmapFont font(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter style = new FreeTypeFontGenerator.FreeTypeFontParameter();
        style.size = size * 2;
        style.minFilter = style.magFilter = Texture.TextureFilter.Linear;
        style.characters = FreeTypeFontGenerator.DEFAULT_CHARS
                + "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя—•×↔";
        BitmapFont font = generator.generateFont(style);
        font.getData().setScale(.5f);
        return font;
    }

    void menu() {
        setScreen(menu);
    }

    void play() {
        setScreen(new MatchScreen(this, System.nanoTime()));
    }

    void saveBall(int index) {
        selectedBall = index;
        prefs.putInteger("ball", index).flush();
    }

    void toggleSound() {
        soundOn = !soundOn;
        prefs.putBoolean("sound", soundOn).flush();
        if (soundOn) hit.play(.57f);
    }

    void playEvents(int events) {
        if (!soundOn) return;
        if ((events & CourtMatch.HIT) != 0) hit.play(.58f);
        if ((events & CourtMatch.BOUNCE) != 0) bounce.play(.46f);
        if ((events & CourtMatch.CALL) != 0) call.play(.24f);
    }

    void saveResult(boolean win, int longestRally) {
        String key = win ? "wins" : "losses";
        prefs.putInteger(key, prefs.getInteger(key) + 1);
        if (longestRally > prefs.getInteger("longestRally")) prefs.putInteger("longestRally", longestRally);
        prefs.flush();
    }

    @Override public void dispose() {
        for (Texture preview : menuBalls) if (preview != null) preview.dispose();
        for (Texture ball : matchBalls) if (ball != null) ball.dispose();
        for (Disposable item : new Disposable[]{batch, menuRacket, matchTable, matchNet, playerRacket, cpuRacket,
                primaryButton, buttonArrow, softDot, bounceRing, pixel, tiny, small, medium, big, title, hit, bounce, call})
            if (item != null) item.dispose();
    }
}
