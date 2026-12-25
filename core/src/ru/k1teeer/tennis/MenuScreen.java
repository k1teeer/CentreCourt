package ru.k1teeer.tennis;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

final class MenuScreen extends CourtScreen {
    private static final float MARGIN = 38, CONTENT = 564;
    private static final float BALL_X = MARGIN, BALL_Y = 207, BALL_W = CONTENT / 4, BALL_H = 109;
    private static final float START_Y = 98, START_H = 81;
    private enum Action { NONE, PLAY, APPEARANCE, RULES, SOUND, BACK }
    private boolean rules;
    private final float[] swatchScale = {1, 1, 1, 1};
    private float previewBlend = 1, marker, pressDepth, reveal = 1;
    private int previousBall;
    private int pressedBall = -1;
    private Action pressed = Action.NONE;

    MenuScreen(TennisGame game) { super(game); }

    private int ballAt() {
        if (!inside(BALL_X, BALL_Y, CONTENT, BALL_H)) return -1;
        return Math.min(TennisGame.BALLS.length - 1, (int) ((touch.x - BALL_X) / BALL_W));
    }

    private Action actionAt() {
        if (rules) return inside(MARGIN, 55, CONTENT, 77) ? Action.BACK : Action.NONE;
        if (inside(MARGIN, START_Y, CONTENT, START_H)) return Action.PLAY;
        if (inside(MARGIN, 26, 174, 66)) return Action.RULES;
        if (inside(220, 26, 200, 66)) return Action.APPEARANCE;
        if (inside(428, 26, 174, 66)) return Action.SOUND;
        return Action.NONE;
    }

    private void selectBall(int index) {
        if (game.selectedBall != index) {
            previousBall = game.selectedBall;
            game.saveBall(index);
            previewBlend = game.reduceMotion ? 1 : 0;
            game.playEvents(CourtMatch.BOUNCE);
        }
    }

    @Override public void show() {
        rules = false;
        previousBall = game.selectedBall;
        marker = centerOf(game.selectedBall);
        previewBlend = 1;
        reveal = game.reduceMotion ? 1 : .45f;
        pressedBall = -1;
        pressed = Action.NONE;
        input(new InputAdapter() {
            @Override public boolean touchDown(int x, int y, int pointer, int button) {
                if (pointer != 0) return false;
                touch(x, y);
                pressedBall = rules ? -1 : ballAt();
                pressed = actionAt();
                if (pressedBall >= 0) selectBall(pressedBall);
                return true;
            }

            @Override public boolean touchDragged(int x, int y, int pointer) {
                if (pointer != 0 || pressedBall < 0 || rules) return false;
                touch(x, y);
                int hovered = ballAt();
                if (hovered >= 0) selectBall(hovered);
                return true;
            }

            @Override public boolean touchUp(int x, int y, int pointer, int button) {
                if (pointer != 0) return false;
                touch(x, y);
                Action released = actionAt();
                if (pressedBall < 0 && released == pressed) {
                    switch (released) {
                        case PLAY: game.play(); break;
                        case APPEARANCE: game.appearance(); break;
                        case RULES: showRules(true); break;
                        case SOUND: game.toggleSound(); break;
                        case BACK: showRules(false); break;
                        default: break;
                    }
                }
                pressedBall = -1;
                pressed = Action.NONE;
                return true;
            }

            @Override public boolean touchCancelled(int x, int y, int pointer, int button) {
                pressedBall = -1;
                pressed = Action.NONE;
                return true;
            }

            @Override public boolean keyDown(int key) {
                if (rules && (key == Input.Keys.ESCAPE || key == Input.Keys.BACK)) showRules(false);
                else if (!rules && (key == Input.Keys.SPACE || key == Input.Keys.ENTER)) game.play();
                else if (!rules && key == Input.Keys.C) game.appearance();
                else if (!rules && (key == Input.Keys.LEFT || key == Input.Keys.RIGHT)) {
                    int offset = key == Input.Keys.LEFT ? -1 : 1;
                    selectBall((game.selectedBall + offset + TennisGame.BALLS.length) % TennisGame.BALLS.length);
                } else return false;
                return true;
            }
        });
    }

    private void showRules(boolean shown) {
        rules = shown;
        reveal = game.reduceMotion ? 1 : .64f;
    }

    private float centerOf(int index) { return BALL_X + (index + .5f) * BALL_W; }

    @Override public void render(float delta) {
        clear();
        float dt = Math.min(delta, .075f);
        float response = game.reduceMotion ? 1 : CourtMatch.followFraction(19, dt);
        marker = MathUtils.lerp(marker, centerOf(game.selectedBall), response);
        pressDepth = MathUtils.lerp(pressDepth, pressed == Action.PLAY || pressed == Action.BACK ? 1 : 0, response);
        for (int i = 0; i < swatchScale.length; i++) {
            swatchScale[i] = MathUtils.lerp(swatchScale[i], i == game.selectedBall ? 1.11f : 1f, response);
        }
        reveal = Math.min(1, reveal + dt * 3);
        previewBlend = Math.min(1, previewBlend + dt * 3.8f);
        if (rules) renderRules();
        else renderMenu();
    }

    private void renderMenu() {
        game.batch.begin();
        float height = game.viewport.getWorldHeight();
        float offset = game.layoutLift();
        float backgroundWidth = game.menuBackground.getWidth() * height / game.menuBackground.getHeight();
        backgroundWidth = Math.max(TennisGame.WIDTH, backgroundWidth);
        float backgroundHeight = game.menuBackground.getHeight() * backgroundWidth / game.menuBackground.getWidth();
        game.batch.draw(game.menuBackground, (TennisGame.WIDTH - backgroundWidth) / 2,
                (height - backgroundHeight) / 2, backgroundWidth, backgroundHeight);
        game.batch.draw(game.menuShade, 0, 0, TennisGame.WIDTH, 535);
        float ballY = 436 + offset * .46f;
        float mix = Interpolation.sine.apply(previewBlend);
        if (mix < 1) {
            game.batch.setColor(1, 1, 1, 1 - mix);
            game.batch.draw(game.menuBalls[previousBall], 65, ballY - 8 * mix, 105, 105);
        }
        game.batch.setColor(1, 1, 1, mix);
        game.batch.draw(game.menuBalls[game.selectedBall], 65, ballY + (1 - mix) * 13, 105, 105);
        game.batch.setColor(TennisGame.VIOLET);
        game.batch.draw(game.pixel, marker - 25, BALL_Y + 4, 50, 2);
        game.batch.setColor(Color.WHITE);
        for (int i = 0; i < TennisGame.BALLS.length; i++) {
            float center = centerOf(i);
            float size = 39 * swatchScale[i];
            game.batch.draw(game.matchBalls[i], center - size / 2, 276 - size / 2, size, size);
        }
        float down = game.reduceMotion ? 0 : pressDepth * 2;
        primary(MARGIN, START_Y - down, CONTENT, START_H, pressDepth);
        buttonArrow(529, START_Y + 25 - down, false);
        text(game.small, "Настольный теннис", TennisGame.VIOLET, MARGIN, 1081 + offset);
        text(game.title, "Центральный", TennisGame.INK, MARGIN - 3, 1022 + offset);
        text(game.title, "корт", TennisGame.INK, MARGIN - 3, 949 + offset);
        text(game.small, "Цвет мяча", TennisGame.INK, MARGIN, 351);
        for (int i = 0; i < TennisGame.BALLS.length; i++) {
            center(game.tiny, TennisGame.BALL_NAMES[i],
                    i == game.selectedBall ? TennisGame.INK : TennisGame.MUTED, BALL_X + i * BALL_W, 237, BALL_W);
        }
        text(game.medium, "Начать матч", TennisGame.BG, 61, 152 - down);
        text(game.small, "Как играть", TennisGame.INK, MARGIN, 66);
        center(game.small, "Оформление", TennisGame.VIOLET, 220, 66, 200);
        right(game.small, game.soundOn ? "Звук вкл." : "Звук выкл.", TennisGame.MUTED, 428, 66, 174);
        fadeIn();
        game.batch.end();
    }

    private void renderRules() {
        game.batch.begin();
        float offset = game.layoutLift();
        game.batch.setColor(TennisGame.LINE);
        game.batch.draw(game.pixel, MARGIN, 982 + offset, CONTENT, 1);
        game.batch.draw(game.pixel, MARGIN, 800 + offset * .78f, CONTENT, 1);
        game.batch.draw(game.pixel, MARGIN, 569 + offset * .50f, CONTENT, 1);
        game.batch.setColor(Color.WHITE);
        primary(MARGIN, 55, CONTENT, 77, pressDepth);
        buttonArrow(55, 78, true);
        text(game.big, "Как играть", TennisGame.INK, MARGIN, 1085 + offset);
        text(game.medium, "Ракетка", TennisGame.AQUA, MARGIN, 944 + offset);
        lines(892 + offset, "Веди пальцем по своей половине стола.",
                "Ракетка отбивает мяч после отскока.");
        text(game.medium, "Подкрутка", TennisGame.VIOLET, MARGIN, 761 + offset * .78f);
        lines(709 + offset * .78f, "При касании веди ракетку справа налево.",
                "Мяч закрутится влево. Движение слева",
                "направо закрутит мяч вправо.");
        text(game.medium, "Подача и счёт", TennisGame.AQUA, MARGIN, 528 + offset * .50f);
        lines(476 + offset * .50f, "На подаче мяч отскакивает с обеих сторон.",
                "Подающий меняется каждые два очка.",
                "При 10:10 подающий меняется после очка.",
                "Партия до 11 очков с отрывом в два.",
                "Матч до трёх выигранных партий.");
        text(game.medium, "В меню", TennisGame.BG, 104, 107);
        fadeIn();
        game.batch.end();
    }

    private void fadeIn() {
        if (game.reduceMotion || reveal >= 1) return;
        float opacity = 1 - Interpolation.sineOut.apply(reveal);
        game.batch.setColor(TennisGame.BG.r, TennisGame.BG.g, TennisGame.BG.b, opacity);
        game.batch.draw(game.pixel, 0, 0, TennisGame.WIDTH, game.viewport.getWorldHeight());
        game.batch.setColor(Color.WHITE);
    }

    private void lines(float y, String... strings) {
        for (String line : strings) {
            text(game.small, line, TennisGame.INK, MARGIN, y);
            y -= 36;
        }
    }
}
