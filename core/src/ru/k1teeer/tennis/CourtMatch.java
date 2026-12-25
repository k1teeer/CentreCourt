package ru.k1teeer.tennis;

import java.util.Random;

final class CourtMatch {
    static final float HALF_WIDTH = .7625f, TABLE_END = 1.37f, NET_HEIGHT = .1525f;
    static final int PLAYER = MatchScore.PLAYER, CPU = MatchScore.CPU;
    static final int HIT = 1, BOUNCE = 2, CALL = 4;
    private static final float GRAVITY = 9.81f, BALL_RADIUS = .02f;
    private static final float REACH_X = .176f, REACH_Y = .194f;
    private static final float PADDLE_SPEED = 6.25f, SPIN_THRESHOLD = .52f;
    private static final float PADDLE_RESPONSE = 24f;

    enum Phase { READY, TOSS, RALLY, BETWEEN, FINISHED }

    final MatchScore score;
    final Random random;
    Phase phase;
    float playerX, playerY, cpuX, cpuY;
    float x, y, z, vx, vy, vz, spin;
    float landingX, landingY, bounceX, bounceY, bounceTime;
    float playerSwing, cpuSwing, spinNotice, wait, shotAge;
    int bounces, striker, events, lastSpin;
    boolean service, netTouched, farEnd;
    String note = "", pointDetails = "";
    private float serveX, playerDx, targetX, targetY;
    private boolean initialized;
    private float serveFarX, serveFarY, serveSecondTime;
    private float cpuReaction, cpuOffset;
    private boolean hasTouch, readyToServe;

    CourtMatch(long seed) {
        random = new Random(seed);
        score = new MatchScore(random.nextInt(2));
        prepare();
    }

    void target(float x, float y) {
        targetX = clamp(x, -1.03f, 1.03f);
        targetY = clamp(y, -1.72f, -.21f);
        hasTouch = true;
        readyToServe = true;
    }

    void release() {
        hasTouch = false;
        targetX = playerX;
        targetY = playerY;
        playerDx = 0;
    }

    void step(float dt) {
        playerSwing = Math.max(0, playerSwing - dt);
        cpuSwing = Math.max(0, cpuSwing - dt);
        spinNotice = Math.max(0, spinNotice - dt);
        bounceTime = Math.max(0, bounceTime - dt);

        if (phase == Phase.BETWEEN) {
            movePlayer(dt);
            if ((wait -= dt) <= 0) {
                if (score.winner >= 0) phase = Phase.FINISHED;
                else prepare();
            }
            return;
        }
        if (phase == Phase.FINISHED) return;
        movePlayer(dt);
        if (phase == Phase.READY) {
            moveCpuTowards(0, 1.14f, 1.5f, dt);
            if (score.server() == PLAYER) x = clamp(playerX, -.54f, .54f);
            if (score.server() == PLAYER && !readyToServe) {
                if (wait < .25f) wait = .25f;
                return;
            }
            if ((wait -= dt) <= 0) toss();
            return;
        }
        if (phase == Phase.TOSS) {
            z += vz * dt - .5f * GRAVITY * dt * dt;
            vz -= GRAVITY * dt;
            if (vz < 0 && z <= .23f) serve();
            return;
        }

        moveCpu(dt);
        advanceBall(dt);
        if (phase != Phase.RALLY) return;
        int receiver = 1 - striker;
        if (receiver == PLAYER && canHit(playerX, playerY, true)) {
            int turn = spinDirection(playerDx);
            returnBall(PLAYER, turn, playerDx);
        } else if (receiver == CPU && shotAge >= cpuReaction && canHit(cpuX, cpuY, false)) {
            returnBall(CPU, 0, 0);
        }
    }

    static int spinDirection(float racketVelocity) {
        if (racketVelocity < -SPIN_THRESHOLD) return -1;
        if (racketVelocity > SPIN_THRESHOLD) return 1;
        return 0;
    }

    private void prepare() {
        if (!initialized) {
            playerY = -1.16f;
            cpuY = 1.14f;
            initialized = true;
        }
        if (!hasTouch) {
            targetX = playerX;
            targetY = playerY;
        }
        serveX = 0f;
        x = serveX; y = score.server() == PLAYER ? -1.48f : 1.48f; z = .17f;
        bounces = 0; service = false; netTouched = false; spin = 0;
        bounceTime = spinNotice = playerDx = 0;
        readyToServe = hasTouch;
        wait = score.server() == CPU ? 1.25f : .52f;
        phase = Phase.READY;
    }

    private void movePlayer(float dt) {
        float old = playerX;
        float dx = targetX - playerX, dy = targetY - playerY;
        float distance = (float) Math.hypot(dx, dy);
        float response = followFraction(PADDLE_RESPONSE, dt);
        float fraction = distance <= .001f ? 1 : Math.min(response, PADDLE_SPEED * dt / distance);
        playerX += dx * fraction;
        playerY += dy * fraction;
        playerDx += followFraction(52, dt) * ((playerX - old) / dt - playerDx);
    }

    private void moveCpu(float dt) {
        boolean receiving = striker == PLAYER;
        float desiredX = 0, desiredY = 1.11f;
        if (receiving && shotAge > cpuReaction) {
            desiredX = landingX + cpuOffset;
            desiredY = landingY + .15f;
            if (bounces >= (service ? 2 : 1)) {
                desiredX = x + vx * .047f + cpuOffset;
                desiredY = y + vy * .047f;
            }
        }
        desiredX = clamp(desiredX, -.94f, .94f);
        desiredY = clamp(desiredY, .27f, 1.61f);
        moveCpuTowards(desiredX, desiredY, receiving ? 1.56f : 1.28f, dt);
    }

    private void moveCpuTowards(float desiredX, float desiredY, float speed, float dt) {
        float dx = desiredX - cpuX, dy = desiredY - cpuY;
        float distance = (float) Math.hypot(dx, dy);
        float fraction = distance <= .001f ? 1 : Math.min(followFraction(15, dt), speed * dt / distance);
        cpuX += dx * fraction;
        cpuY += dy * fraction;
    }

    private boolean canHit(float px, float py, boolean player) {
        if (bounces < (service ? 2 : 1) || z < .018f || z > .54f) return false;
        if (player ? y > -.19f : y < .19f) return false;
        float dx = (x - px) / REACH_X, dy = (y - py) / REACH_Y;
        return dx * dx + dy * dy <= (player ? 1.0f : .68f);
    }

    private void toss() {
        int side = score.server();
        if (side == PLAYER) serveX = clamp(playerX, -.54f, .54f);
        else serveX = (random.nextFloat() - .5f) * .55f;
        x = serveX; y = side == PLAYER ? -1.48f : 1.48f;
        z = .17f; vz = 2.28f;
        phase = Phase.TOSS;
    }

    private void serve() {
        int side = score.server();
        float direction = side == PLAYER ? 1f : -1f;
        serveFarX = side == PLAYER ? clamp(serveX * .70f, -.54f, .54f)
                : (random.nextFloat() - .5f) * 1.10f;
        serveFarY = direction * (side == PLAYER ? 1.00f : 1.07f);
        serveSecondTime = .63f;
        float firstY = -direction * .84f;
        float firstX = serveX + (serveFarX - serveX) * .25f;
        beginStroke(side, true, 0, serveFarX, serveFarY);
        flyTo(firstX, firstY, .26f);
    }

    private void returnBall(int side, int turn, float racketSpeed) {
        float direction = side == PLAYER ? 1f : -1f;
        float tx, ty;
        if (side == PLAYER) {
            tx = turn == 0 ? clamp(-x * .35f, -.4f, .4f) : turn * .51f;
            ty = direction * (turn == 0 ? 1.02f : 1.10f);
        } else {
            tx = (random.nextFloat() - .5f) * 1.28f;
            ty = direction * (.83f + random.nextFloat() * .34f);
            if (random.nextFloat() < .08f) tx = Math.copySign(.89f, tx);
        }
        float curve = turn == 0 ? 0 : turn * (1.55f + Math.min(1.05f, Math.abs(racketSpeed) * .30f));
        float duration = clamp(.45f + Math.abs(ty - y) * .091f, .52f, .70f);
        beginStroke(side, false, curve, tx, ty);
        flyTo(tx, ty, duration);
        if (turn != 0) {
            lastSpin = turn;
            spinNotice = .94f;
        }
    }

    private void beginStroke(int side, boolean serving, float curve, float tx, float ty) {
        striker = side; service = serving; spin = curve;
        landingX = tx; landingY = ty;
        netTouched = false; bounces = 0; shotAge = 0;
        cpuReaction = .15f + random.nextFloat() * .12f;
        cpuOffset = (random.nextFloat() - .5f) * .102f;
        if (side == PLAYER) playerSwing = .19f;
        else cpuSwing = .19f;
        phase = Phase.RALLY;
        events |= HIT;
    }

    private void flyTo(float tx, float ty, float duration) {
        vx = (tx - x) / duration - .5f * spin * duration;
        vy = (ty - y) / duration;
        vz = .5f * GRAVITY * duration - z / duration;
    }

    private void advanceBall(float dt) {
        float oldX = x, oldY = y, oldZ = z;
        x += vx * dt + .5f * spin * dt * dt;
        y += vy * dt;
        z += vz * dt - .5f * GRAVITY * dt * dt;
        vx += spin * dt;
        vz -= GRAVITY * dt;
        shotAge += dt;
        if (oldY < 0 && y >= 0 || oldY > 0 && y <= 0) {
            float fraction = oldY / (oldY - y);
            float across = oldX + (x - oldX) * fraction;
            float altitude = oldZ + (z - oldZ) * fraction;
            if (Math.abs(across) <= HALF_WIDTH + .1525f && altitude - BALL_RADIUS <= NET_HEIGHT) {
                netTouched = true;
                if (altitude < NET_HEIGHT - .025f) {
                    award(1 - striker, "Мяч в сетке");
                    return;
                }
            }
        }
        if (z <= 0) {
            float fraction = oldZ / (oldZ - z);
            x = oldX + (x - oldX) * fraction;
            y = oldY + (y - oldY) * fraction;
            z = 0;
            bounce();
        } else if (Math.abs(x) > 1.9f || Math.abs(y) > 2.35f) {
            boolean landed = bounces >= (service ? 2 : 1);
            award(landed ? striker : 1 - striker, landed ? "Мяч не принят" : "Мяч за столом");
        }
    }

    private void bounce() {
        bounces++;
        boolean in = Math.abs(x) <= HALF_WIDTH + BALL_RADIUS && Math.abs(y) <= TABLE_END + BALL_RADIUS;
        boolean opponent = striker == PLAYER ? y > 0 : y < 0;
        boolean firstServeBounce = service && bounces == 1;
        if (bounces > (service ? 2 : 1)) {
            award(striker, in ? "Два отскока" : "Мяч не принят");
            return;
        }
        if (!in || firstServeBounce == opponent) {
            award(1 - striker, service ? "Ошибка подачи" : "Мяч за столом");
            return;
        }
        if (service && !firstServeBounce && netTouched) {
            intermission("Переигровка", "Подача задела сетку", .88f);
            return;
        }

        bounceX = x; bounceY = y; bounceTime = .31f;
        events |= BOUNCE;
        if (firstServeBounce) {
            flyTo(serveFarX, serveFarY, serveSecondTime);
        } else {
            vx *= .76f;
            vy *= .54f;
            vz = 1.74f;
            spin *= .78f;
        }
    }

    private void award(int wonBy, String reason) {
        String headline = score.award(wonBy);
        if (score.changedEnds) farEnd = !farEnd;
        intermission(headline.isEmpty() ? (wonBy == PLAYER ? "Ваше очко" : "Очко компьютера") : headline,
                reason + (score.changedEnds ? "   Смена сторон" : ""), 1.03f);
    }

    private void intermission(String headline, String detail, float seconds) {
        note = headline; pointDetails = detail; wait = seconds;
        phase = Phase.BETWEEN; events |= CALL;
    }

    static float followFraction(float response, float seconds) {
        return 1f - (float) Math.exp(-response * seconds);
    }

    static float clamp(float value, float low, float high) {
        return Math.max(low, Math.min(high, value));
    }
}
