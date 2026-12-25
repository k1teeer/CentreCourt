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
    static final Color VIOLET = Color.valueOf("CBADFF"), VIOLET_DARK = Color.valueOf("2E2141");
    static final Color[] BALLS = {AQUA, INK, Color.valueOf("A2A9B0"), Color.valueOf("292D34")};
    static final String[] BALL_NAMES = {"Голубой", "Белый", "Серый", "Чёрный"};
    static final String[] SKIN_NAMES = {"Голубой", "Аметист", "Графит"};

    FitViewport viewport;
    SpriteBatch batch;
    BitmapFont tiny, small, medium, big, title;
    Texture menuBackground, menuShade, matchNet, primaryButton, buttonArrow;
    Texture cpuRacket, softDot, bounceRing, pixel;
    final Texture[] tables = new Texture[SKIN_NAMES.length], rackets = new Texture[SKIN_NAMES.length];
    final Texture[] menuBalls = new Texture[BALLS.length];
    final Texture[] matchBalls = new Texture[BALLS.length];
    Preferences prefs;
    int selectedBall, selectedTable, selectedRacket;
    boolean soundOn;
    private Sound hit, bounce, call;
    private MenuScreen menu;
    final boolean reduceMotion;
    private volatile int topInset;

    public TennisGame() { this(false); }

    public TennisGame(boolean reduceMotion) { this.reduceMotion = reduceMotion; }

    @Override public void create() {
        prefs = Gdx.app.getPreferences("centre-court");
        selectedBall = savedIndex("ball", BALLS.length);
        selectedTable = savedIndex("table", tables.length);
        selectedRacket = savedIndex("racket", rackets.length);
        soundOn = prefs.getBoolean("sound", true);
        viewport = new FitViewport(WIDTH, HEIGHT);
        batch = new SpriteBatch();
        menuBackground = texture("interface/menu-studio.jpg");
        menuShade = texture("interface/menu-shade.png");
        tables[0] = texture("interface/match-table.jpg");
        tables[1] = texture("interface/table-amethyst.jpg");
        tables[2] = texture("interface/table-graphite.jpg");
        matchNet = texture("interface/match-net.png");
        rackets[0] = texture("interface/racket-soft-player.png");
        rackets[1] = texture("interface/racket-amethyst.png");
        rackets[2] = texture("interface/racket-graphite.png");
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

    void appearance() {
        setScreen(new AppearanceScreen(this));
    }

    void play() {
        setScreen(new MatchScreen(this, System.nanoTime()));
    }

    void saveBall(int index) {
        selectedBall = index;
        prefs.putInteger("ball", index).flush();
    }

    void saveSkin(boolean table, int index) {
        if (table) selectedTable = index;
        else selectedRacket = index;
        prefs.putInteger(table ? "table" : "racket", index).flush();
    }

    private int savedIndex(String key, int count) {
        return Math.max(0, Math.min(count - 1, prefs.getInteger(key)));
    }

    public void setTopInset(int pixels) {
        topInset = pixels;
    }

    float layoutLift() {
        float safeTop = topInset * viewport.getWorldHeight() / Math.max(1, viewport.getScreenHeight());
        return viewport.getWorldHeight() - HEIGHT - safeTop;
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
        for (Texture table : tables) if (table != null) table.dispose();
        for (Texture racket : rackets) if (racket != null) racket.dispose();
        for (Disposable item : new Disposable[]{batch, menuBackground, menuShade, matchNet, cpuRacket,
                primaryButton, buttonArrow, softDot, bounceRing, pixel, tiny, small, medium, big, title, hit, bounce, call})
            if (item != null) item.dispose();
    }
}
