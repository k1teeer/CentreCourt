package ru.k1teeer.tennis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

final class MatchScreen extends CourtScreen {
    private static final float CX = 320, CY = 549, X_SCALE = 304, Y_SCALE = 258;
    private static final float FIELD_BOTTOM = 149, FIELD_HEIGHT = 800;
    private static final float STEP = 1f / 144;
    private static final Color GUIDE = Color.valueOf("A0B4BA");
    final CourtMatch match;
    private static final int TRAIL = 17;
    private static final float OVERLAY_SECONDS = .20f;
    private final float[] trailX = new float[TRAIL], trailY = new float[TRAIL], trailZ = new float[TRAIL];
    private final int[] shownPoints = new int[2];
    private final float[] pointFlash = new float[2];
    private final String[] pointsText = {"0", "0"};
    private final Pose previous = new Pose(), visual = new Pose();
    private float tick, pageTime, overlayTime, noticeTime;
    private float hitX, hitY, hitHeight, hitAge = 1;
    private int trailHead, trailCount, trailSkip;
    private int finger = -1;
    private int rallies, longest;
    private boolean paused, recorded;

    MatchScreen(TennisGame game, long seed) {
        super(game);
        match = new CourtMatch(seed);
        previous.capture(match);
        visual.capture(match);
    }

    @Override public void show() {
        input(new InputAdapter() {
            @Override public boolean touchDown(int x, int y, int pointer, int button) {
                touch(x, y);
                if (paused || finished()) return true;
                if (inside(506, 1031 + game.layoutLift(), 96, 75)) {
                    pauseMatch();
                    return true;
                }
                if (finger == -1 && inside(0, 68, TennisGame.WIDTH, sy(0) - 68)) {
                    finger = pointer;
                    moveToTouch();
                    return true;
                }
                return false;
            }

            @Override public boolean touchDragged(int x, int y, int pointer) {
                if (pointer != finger || paused || finished()) return false;
                touch(x, y);
                moveToTouch();
                return true;
            }

            @Override public boolean touchUp(int x, int y, int pointer, int button) {
                touch(x, y);
                if (paused || finished()) {
                    if (pointer == 0) panelTap();
                    return true;
                }
                if (pointer == finger) {
                    finger = -1;
                    match.release();
                }
                return true;
            }

            @Override public boolean touchCancelled(int x, int y, int pointer, int button) {
                if (pointer == finger) {
                    finger = -1;
                    match.release();
                }
                return true;
            }

            @Override public boolean keyDown(int key) {
                if (key == Input.Keys.ESCAPE || key == Input.Keys.BACK || key == Input.Keys.P) {
                    if (finished()) game.menu();
                    else if (paused) paused = false;
                    else pauseMatch();
                    return true;
                }
                if (key == Input.Keys.ENTER && paused) { paused = false; return true; }
                return false;
            }
        });
    }

    private void panelTap() {
        float offset = panelOffset();
        if (inside(122, 515 + offset, 396, 65)) {
            if (finished()) game.play();
            else paused = false;
        } else if (inside(122, 443 + offset, 396, 60)) {
            game.menu();
        }
    }

    private boolean finished() { return match.phase == CourtMatch.Phase.FINISHED; }

    private void moveToTouch() {
        float depth = (touch.y + 43 - sy(0)) / (Y_SCALE * fieldScaleY());
        match.target((touch.x - CX) / (X_SCALE * fieldScaleX() * perspective(depth)), depth);
    }

    private void keyboard() {
        if (finger >= 0) return;
        int dx = (Gdx.input.isKeyPressed(Input.Keys.RIGHT) ? 1 : 0) - (Gdx.input.isKeyPressed(Input.Keys.LEFT) ? 1 : 0);
        int dy = (Gdx.input.isKeyPressed(Input.Keys.UP) ? 1 : 0) - (Gdx.input.isKeyPressed(Input.Keys.DOWN) ? 1 : 0);
        if (dx != 0 || dy != 0 || Gdx.input.isKeyPressed(Input.Keys.SPACE))
            match.target(match.playerX + dx * .17f, match.playerY + dy * .17f);
    }

    private void pauseMatch() {
        paused = true;
        finger = -1;
        match.release();
    }

    @Override public void pause() {
        if (!finished()) pauseMatch();
    }

    @Override public void render(float delta) {
        float frame = Math.min(delta, .075f);
        pageTime += frame;
        boolean modal = paused || finished();
        overlayTime = modal ? Math.min(OVERLAY_SECONDS, overlayTime + frame) : 0;
        if (!modal) {
            keyboard();
            tick += frame;
            while (tick >= STEP) {
                step();
                tick -= STEP;
            }
        }
        updateScore(frame);
        if (finished() && !recorded) {
            recorded = true;
            game.saveResult(match.score.winner == CourtMatch.PLAYER, longest);
        }

        visual.interpolate(previous, match, tick / STEP);
        clear();
        game.batch.begin();
        float fieldWidth = TennisGame.WIDTH * fieldScaleX();
        game.batch.draw(game.tables[game.selectedTable], CX - fieldWidth / 2, FIELD_BOTTOM,
                fieldWidth, FIELD_HEIGHT * fieldScaleY());
        guides();
        drawRacket(visual.cpuX, visual.cpuY, false, visual.cpuSwing);
        float netWidth = 510 * fieldScaleX();
        game.batch.draw(game.matchNet, CX - netWidth / 2, fieldY(CY - 23), netWidth, 40 * fieldScaleY());
        drawRacket(visual.playerX, visual.playerY, true, visual.playerSwing);
        if (!finished() && (match.phase != CourtMatch.Phase.BETWEEN || noticeTime < .15f)) drawBall();
        scoreboard();
        if (match.phase == CourtMatch.Phase.BETWEEN && !paused) pointNotice();

        if (paused || finished()) panel();
        if (!game.reduceMotion && pageTime < .19f)
            shade(1 - Interpolation.sineOut.apply(pageTime / .19f));
        game.batch.end();
    }

    private void step() {
        previous.capture(match);
        CourtMatch.Phase phase = match.phase;
        match.step(STEP);
        hitAge += STEP;
        if (match.phase != phase && (match.phase == CourtMatch.Phase.READY || match.phase == CourtMatch.Phase.TOSS)) {
            previous.capture(match);
            trailCount = 0;
        }
        if ((match.events & CourtMatch.HIT) != 0) {
            hitX = match.x;
            hitY = match.y;
            hitHeight = match.z;
            hitAge = 0;
            if (match.service) rallies = 0;
            else longest = Math.max(longest, ++rallies);
        }
        if (match.phase == CourtMatch.Phase.RALLY && ++trailSkip % 2 == 0) {
            trailX[trailHead] = match.x;
            trailY[trailHead] = match.y;
            trailZ[trailHead] = match.z;
            trailHead = (trailHead + 1) % TRAIL;
            trailCount = Math.min(TRAIL, trailCount + 1);
        }
        if ((match.events & CourtMatch.CALL) != 0) noticeTime = 0;
        if (match.phase == CourtMatch.Phase.BETWEEN) noticeTime += STEP;
        game.playEvents(match.events);
        match.events = 0;
    }

    private void updateScore(float frame) {
        for (int side = 0; side < 2; side++) {
            if (shownPoints[side] != match.score.points[side]) {
                shownPoints[side] = match.score.points[side];
                pointsText[side] = Integer.toString(shownPoints[side]);
                pointFlash[side] = 1;
            } else {
                pointFlash[side] = Math.max(0, pointFlash[side] - frame * 3);
            }
        }
    }

    private void guides() {
        if (match.phase == CourtMatch.Phase.RALLY && match.striker == CourtMatch.CPU
                && match.bounces < (match.service ? 2 : 1)) {
            float x = sx(match.landingX, match.landingY), y = sy(match.landingY);
            float alpha = Math.min(1, match.shotAge * 5);
            game.batch.setColor(GUIDE.r, GUIDE.g, GUIDE.b, .58f * alpha);
            game.batch.draw(game.bounceRing, x - 12, y - 7, 24, 14);
        }
        if (match.bounceTime > 0) {
            float life = 1 - match.bounceTime / .31f;
            float size = game.reduceMotion ? 24 : MathUtils.lerp(18, 60, Interpolation.sineOut.apply(life));
            float x = sx(match.bounceX, match.bounceY), y = sy(match.bounceY);
            game.batch.setColor(TennisGame.AQUA.r, TennisGame.AQUA.g, TennisGame.AQUA.b, .65f * (1 - life));
            game.batch.draw(game.bounceRing, x - size / 2, y - size * .29f, size, size * .58f);
        }
        if (match.phase != CourtMatch.Phase.BETWEEN && !finished()) {
            float x = sx(visual.x, visual.y), y = sy(visual.y);
            if (x >= 19 && x <= 621 && y >= fieldY(150) && y <= fieldY(942)) {
                float width = 21 + Math.min(14, visual.z * 26);
                game.batch.setColor(.02f, .05f, .065f, .80f - Math.min(.38f, visual.z * .59f));
                game.batch.draw(game.softDot, x - width / 2, y - width * .30f, width, width * .60f);
            }
        }
        game.batch.setColor(Color.WHITE);
    }
    private void drawRacket(float x, float y, boolean player, float swing) {
        Texture sprite = player ? game.rackets[game.selectedRacket] : game.cpuRacket;
        float width = 105 * perspective(y);
        float height = width * sprite.getHeight() / sprite.getWidth();
        float anchorX = width * .50f;
        float anchorY = height * (player ? .643f : .385f);
        float turn = game.reduceMotion ? 0 : Interpolation.sineOut.apply(swing / .19f);
        float angle = (player ? -1 : 1) * turn * 14;
        game.batch.draw(sprite, sx(x, y) - anchorX, sy(y) - anchorY, anchorX, anchorY,
                width, height, 1, 1, angle, 0, 0, sprite.getWidth(), sprite.getHeight(), false, false);
    }

    private void drawBall() {
        float x = sx(visual.x, visual.y), y = sy(visual.y);
        if (x < 19 || x > 621 || y < fieldY(150) || y > fieldY(942)) return;
        float ballY = lift(y, visual.z);
        float alpha = match.phase == CourtMatch.Phase.BETWEEN ? Math.max(0, 1 - noticeTime / .15f) : 1;
        if (!game.reduceMotion && match.phase == CourtMatch.Phase.RALLY) {
            trail(x, ballY);
            if (hitAge < .19f) {
                float life = hitAge / .19f;
                float px = sx(hitX, hitY), py = lift(sy(hitY), hitHeight);
                float size = MathUtils.lerp(15, 42, Interpolation.sineOut.apply(life));
                game.batch.setColor(TennisGame.AQUA.r, TennisGame.AQUA.g, TennisGame.AQUA.b, (1 - life) * .52f);
                game.batch.draw(game.bounceRing, px - size / 2, py - size / 2, size, size);
            }
        }
        float diameter = 16 + visual.z * 5;
        game.batch.setColor(1, 1, 1, alpha);
        game.batch.draw(game.matchBalls[game.selectedBall], x - diameter / 2, ballY - diameter / 2, diameter, diameter);
        game.batch.setColor(Color.WHITE);
    }

    private void trail(float x, float y) {
        boolean spin = Math.abs(match.spin) > .3f;
        Color tint = spin ? TennisGame.VIOLET : TennisGame.INK;
        int length = Math.min(spin ? 16 : 9, trailCount);
        for (int i = 0; i < length; i++) {
            int index = (trailHead - 1 - i + TRAIL) % TRAIL;
            float px = sx(trailX[index], trailY[index]), py = lift(sy(trailY[index]), trailZ[index]);
            if (px < 32 || px > 608 || py < fieldY(151) || py > fieldY(939)) break;
            float distance = (float) Math.hypot(px - x, py - y);
            float fresh = 1 - i / (float) (length + 1);
            if (distance > 68 || distance < .1f) { x = px; y = py; continue; }

            float angle = MathUtils.atan2(py - y, px - x) * MathUtils.radiansToDegrees;
            float w = (spin ? 12 : 8) * (.30f + fresh * .70f);
            game.batch.setColor(tint.r, tint.g, tint.b, fresh * fresh * (spin ? .36f : .18f));
            game.batch.draw(game.softDot, x - 3, y - w / 2, 3, w / 2, distance + 6, w, 1, 1, angle,
                    0, 0, game.softDot.getWidth(), game.softDot.getHeight(), false, false);
            x = px;
            y = py;
        }
    }

    private float lift(float y, float height) { return Math.min(fieldY(936), y + 77 * height); }

    private void scoreboard() {
        float offset = game.layoutLift();
        game.batch.setColor(TennisGame.LINE);
        game.batch.draw(game.pixel, 319.5f, 956 + offset, 1, 64);
        game.batch.draw(game.pixel, 38, 1047 + offset, 564, 1);
        if (!paused && !finished()) {
            boolean player = match.score.server() == CourtMatch.PLAYER;
            float x = player ? 173 : 467;
            game.batch.setColor(player ? TennisGame.AQUA : TennisGame.VIOLET);
            game.batch.draw(game.pixel, x - 13, 946 + offset, 26, 2);
        }
        game.batch.setColor(TennisGame.INK);
        game.batch.draw(game.pixel, 553, 1061 + offset, 4, 17);
        game.batch.draw(game.pixel, 562, 1061 + offset, 4, 17);
        game.batch.setColor(Color.WHITE);

        int gameNumber = Math.min(5, match.score.finishedGames.size() + (match.score.winner < 0 ? 1 : 0));
        text(game.tiny, "Партия " + gameNumber, TennisGame.MUTED, 38, 1084 + offset);
        center(game.small, match.score.games[0] + " — " + match.score.games[1],
                TennisGame.INK, 231, 1084 + offset, 178);
        center(game.tiny, "ВЫ", TennisGame.AQUA, 42, 1029 + offset, 262);
        center(game.tiny, "КОМПЬЮТЕР", TennisGame.VIOLET, 336, 1029 + offset, 262);
        for (int side = 0; side < 2; side++) {
            float flash = game.reduceMotion ? 0 : pointFlash[side] * pointFlash[side];
            center(game.title, pointsText[side], flash > .32f ? TennisGame.AQUA : TennisGame.INK,
                    side == 0 ? 42 : 336, 1008 + offset - flash * 8, 262);
        }
        if (paused || finished() || match.phase == CourtMatch.Phase.BETWEEN) return;
        String guide = "";
        if (match.spinNotice > 0) guide = match.lastSpin > 0 ? "Подкрутка вправо" : "Подкрутка влево";
        else if (match.phase == CourtMatch.Phase.READY && match.score.server() == CourtMatch.PLAYER)
            guide = finger < 0 ? "Коснись стола для подачи" : "Ваша подача";
        else if (match.phase == CourtMatch.Phase.READY || match.phase == CourtMatch.Phase.TOSS)
            guide = match.score.server() == CourtMatch.PLAYER ? "Ваша подача" : "Подаёт компьютер";
        center(game.small, guide, match.spinNotice > 0 ? TennisGame.VIOLET : TennisGame.INK, 73, 132, 494);
    }

    private void pointNotice() {
        float dy = game.reduceMotion ? 0 : 7 * (1 - Interpolation.sineOut.apply(Math.min(1, noticeTime * 6)));
        center(game.medium, match.note, TennisGame.INK, 38, 137 - dy, 564);
        center(game.tiny, match.pointDetails, TennisGame.MUTED, 38, 96 - dy, 564);
    }

    private void shade(float opacity) {
        game.batch.setColor(TennisGame.BG.r, TennisGame.BG.g, TennisGame.BG.b, opacity);
        game.batch.draw(game.pixel, 0, 0, TennisGame.WIDTH, game.viewport.getWorldHeight());
        game.batch.setColor(Color.WHITE);
    }

    private void panel() {
        float progress = game.reduceMotion ? 1 : Interpolation.sineOut.apply(Math.min(1, overlayTime / OVERLAY_SECONDS));
        float y = panelOffset();
        shade(.72f * progress);
        game.batch.setColor(TennisGame.DARK);
        game.batch.draw(game.pixel, 74, 420 + y, 492, 291);
        game.batch.setColor(TennisGame.LINE);
        game.batch.draw(game.pixel, 74, 710 + y, 492, 1);
        game.batch.setColor(Color.WHITE);

        String title = paused ? "Пауза" : match.score.winner == CourtMatch.PLAYER ? "Победа" : "Матч окончен";
        text(game.big, title, TennisGame.INK, 122, 670 + y);
        if (finished()) {
            String result = "Партии  " + match.score.games[0] + " — " + match.score.games[1];
            text(game.small, result, TennisGame.MUTED, 122, 613 + y);
        }
        primary(122, 515 + y, 396, 65, 0);
        buttonArrow(460, 531 + y, false);
        text(game.small, paused ? "Продолжить" : "Новый матч", TennisGame.BG, 147, 559 + y);
        text(game.small, "В главное меню", TennisGame.INK, 122, 487 + y);
    }

    private float panelOffset() {
        float progress = game.reduceMotion ? 1 : Interpolation.sineOut.apply(Math.min(1, overlayTime / OVERLAY_SECONDS));
        return game.layoutLift() * .5f - (1 - progress) * 13;
    }

    private static final class Pose {
        float x, y, z, playerX, playerY, cpuX, cpuY, playerSwing, cpuSwing;

        void capture(CourtMatch match) {
            x = match.x; y = match.y; z = match.z;
            playerX = match.playerX; playerY = match.playerY;
            cpuX = match.cpuX; cpuY = match.cpuY;
            playerSwing = match.playerSwing; cpuSwing = match.cpuSwing;
        }

        void interpolate(Pose from, CourtMatch to, float t) {
            x = MathUtils.lerp(from.x, to.x, t);
            y = MathUtils.lerp(from.y, to.y, t);
            z = MathUtils.lerp(from.z, to.z, t);
            playerX = MathUtils.lerp(from.playerX, to.playerX, t);
            playerY = MathUtils.lerp(from.playerY, to.playerY, t);
            cpuX = MathUtils.lerp(from.cpuX, to.cpuX, t);
            cpuY = MathUtils.lerp(from.cpuY, to.cpuY, t);
            playerSwing = MathUtils.lerp(from.playerSwing, to.playerSwing, t);
            cpuSwing = MathUtils.lerp(from.cpuSwing, to.cpuSwing, t);
        }
    }
    private float perspective(float depth) {
        return .99f - .10f * depth / CourtMatch.TABLE_END;
    }

    private float fieldScaleX() {
        return 1 + .11f * MathUtils.clamp(game.layoutLift() / 160, 0, 1);
    }

    private float fieldScaleY() { return 1 + game.layoutLift() / FIELD_HEIGHT; }
    private float fieldY(float y) { return FIELD_BOTTOM + (y - FIELD_BOTTOM) * fieldScaleY(); }
    private float sx(float x, float y) { return CX + x * X_SCALE * fieldScaleX() * perspective(y); }
    private float sy(float y) { return fieldY(CY + y * Y_SCALE); }
}
