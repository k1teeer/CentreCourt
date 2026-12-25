package ru.k1teeer.tennis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;

abstract class CourtScreen extends ScreenAdapter {
    final TennisGame game;
    final Vector2 touch = new Vector2();

    CourtScreen(TennisGame game) {
        this.game = game;
    }

    void input(InputAdapter adapter) {
        Gdx.input.setInputProcessor(adapter);
    }

    @Override public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        float worldHeight = Math.max(TennisGame.HEIGHT, TennisGame.WIDTH * (float) height / width);
        game.viewport.setWorldSize(TennisGame.WIDTH, worldHeight);
        game.viewport.update(width, height, true);
    }

    void clear() {
        ScreenUtils.clear(TennisGame.BG);
        game.viewport.apply();
        game.batch.setProjectionMatrix(game.viewport.getCamera().combined);
    }

    Vector2 touch(int x, int y) {
        return game.viewport.unproject(touch.set(x, y));
    }

    boolean inside(float x, float y, float w, float h) {
        return touch.x >= x && touch.x <= x + w && touch.y >= y && touch.y <= y + h;
    }

    void primary(float x, float y, float width, float height, float pressed) {
        game.batch.setColor(1 - .15f * pressed, 1 - .06f * pressed, 1 - .05f * pressed, 1);
        game.batch.draw(game.primaryButton, x, y, width, height);
        game.batch.setColor(Color.WHITE);
    }

    void buttonArrow(float x, float y, boolean left) {
        game.batch.draw(game.buttonArrow, x, y, 42, 31.5f, 0, 0,
                game.buttonArrow.getWidth(), game.buttonArrow.getHeight(), left, false);
    }
    void text(BitmapFont font, String str, Color color, float x, float y) {
        font.setColor(color);
        font.draw(game.batch, str, x, y);
    }

    void center(BitmapFont font, String str, Color color, float x, float y, float width) {
        font.setColor(color);
        font.draw(game.batch, str, x, y, width, Align.center, false);
    }

    void right(BitmapFont font, String str, Color color, float x, float y, float width) {
        font.setColor(color);
        font.draw(game.batch, str, x, y, width, Align.right, false);
    }
}
