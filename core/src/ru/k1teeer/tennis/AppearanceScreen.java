package ru.k1teeer.tennis;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;

final class AppearanceScreen extends CourtScreen {
    private static final float MARGIN = 38, CONTENT = 564;
    private static final float CARD_WIDTH = 180, CARD_HEIGHT = 96, CARD_STEP = 192;
    private static final float TABLE_Y = 282, RACKET_Y = 144, BACK_Y = 49;
    private static final int NONE = -1, BACK = -2;
    private int pressed = NONE;

    AppearanceScreen(TennisGame game) {
        super(game);
    }

    @Override public void show() {
        input(new InputAdapter() {
            @Override public boolean touchDown(int x, int y, int pointer, int button) {
                if (pointer != 0) return false;
                touch(x, y);
                pressed = optionAt();
                return pressed != NONE;
            }

            @Override public boolean touchUp(int x, int y, int pointer, int button) {
                if (pointer != 0) return false;
                touch(x, y);
                int released = optionAt();
                if (released == pressed) {
                    if (released == BACK) game.menu();
                    else if (released >= 0) {
                        int count = TennisGame.SKIN_NAMES.length;
                        game.saveSkin(released < count, released % count);
                    }
                }
                pressed = NONE;
                return true;
            }

            @Override public boolean touchCancelled(int x, int y, int pointer, int button) {
                pressed = NONE;
                return pointer == 0;
            }

            @Override public boolean keyDown(int key) {
                if (key != Input.Keys.ESCAPE && key != Input.Keys.BACK) return false;
                game.menu();
                return true;
            }
        });
    }

    private int optionAt() {
        if (inside(MARGIN, BACK_Y, CONTENT, 72)) return BACK;
        int count = TennisGame.SKIN_NAMES.length;
        for (int i = 0; i < count; i++) {
            float x = MARGIN + CARD_STEP * i;
            if (inside(x, TABLE_Y, CARD_WIDTH, CARD_HEIGHT)) return i;
            if (inside(x, RACKET_Y, CARD_WIDTH, CARD_HEIGHT)) return count + i;
        }
        return NONE;
    }

    @Override public void render(float delta) {
        clear();
        game.batch.begin();
        float offset = game.layoutLift();
        text(game.big, "Оформление", TennisGame.INK, MARGIN, 1085 + offset);
        drawPreview(428, 575 + offset);
        drawRow("Стол", TABLE_Y, game.tables, game.selectedTable, true);
        drawRow("Ракетка", RACKET_Y, game.rackets, game.selectedRacket, false);

        primary(MARGIN, BACK_Y, CONTENT, 72, pressed == BACK ? 1 : 0);
        buttonArrow(57, BACK_Y + 20, true);
        text(game.medium, "В меню", TennisGame.BG, 111, BACK_Y + 47);
        game.batch.end();
    }

    private void drawPreview(float y, float height) {
        game.batch.draw(game.tables[game.selectedTable], MARGIN, y, CONTENT, height);
        game.batch.draw(game.matchNet, 95, y + height * .47f, 450, height * .05f);
        Texture racket = game.rackets[game.selectedRacket];
        float racketHeight = 145f * racket.getHeight() / racket.getWidth();
        game.batch.draw(racket, 341, y + height * .14f, 145, racketHeight);
        game.batch.draw(game.matchBalls[game.selectedBall], 215, y + height * .34f, 28, 28);
        rect(MARGIN, y + height, CONTENT, 1, TennisGame.LINE);
        rect(MARGIN, y, CONTENT, 1, TennisGame.LINE);
    }

    private void drawRow(String label, float y, Texture[] skins, int selected, boolean table) {
        text(game.small, label, TennisGame.INK, MARGIN, y + 124);
        for (int i = 0; i < skins.length; i++) {
            float x = MARGIN + CARD_STEP * i;
            boolean active = i == selected;
            rect(x, y, CARD_WIDTH, CARD_HEIGHT, active ? TennisGame.VIOLET_DARK : TennisGame.DARK);
            if (active) rect(x, y, CARD_WIDTH, 2, TennisGame.VIOLET);
            Texture skin = skins[i];
            if (table) {
                int sampleWidth = skin.getWidth() / 2;
                int sampleHeight = skin.getHeight() / 4;
                game.batch.draw(skin, x + 47, y + 40, 86, 39,
                        (skin.getWidth() - sampleWidth) / 2, skin.getHeight() / 6,
                        sampleWidth, sampleHeight, false, false);
            } else {
                float height = 49;
                float width = height * skin.getWidth() / skin.getHeight();
                game.batch.draw(skin, x + (CARD_WIDTH - width) / 2, y + 38, width, height);
            }
            center(game.tiny, TennisGame.SKIN_NAMES[i], active ? TennisGame.VIOLET : TennisGame.INK,
                    x, y + 25, CARD_WIDTH);
        }
    }

    private void rect(float x, float y, float width, float height, Color color) {
        game.batch.setColor(color);
        game.batch.draw(game.pixel, x, y, width, height);
        game.batch.setColor(Color.WHITE);
    }
}
