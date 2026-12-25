package ru.k1teeer.tennis;

import java.util.ArrayList;
import java.util.List;

final class MatchScore {
    static final int PLAYER = 0, CPU = 1;
    final int[] points = new int[2];
    final int[] games = new int[2];
    final List<int[]> finishedGames = new ArrayList<>();
    private int firstServer;
    private boolean decidingEndsChanged;
    boolean changedEnds;
    int winner = -1;

    MatchScore(int firstServer) { this.firstServer = firstServer; }

    int server() {
        int total = points[0] + points[1];
        int turn = points[0] >= 10 && points[1] >= 10 ? total - 20 : total / 2;
        return (turn & 1) == 0 ? firstServer : 1 - firstServer;
    }

    String award(int side) {
        if (winner >= 0) return "";
        changedEnds = false;
        int other = 1 - side;
        points[side]++;
        if (games[0] == 2 && games[1] == 2 && points[side] == 5 && !decidingEndsChanged) {
            decidingEndsChanged = changedEnds = true;
        }
        if (points[side] < 11 || points[side] - points[other] < 2) return "";

        finishedGames.add(points.clone());
        if (++games[side] == 3) {
            winner = side;
            return side == PLAYER ? "Вы выиграли матч" : "Компьютер выиграл матч";
        }
        changedEnds = true;
        points[0] = points[1] = 0;
        firstServer = 1 - firstServer;
        return side == PLAYER ? "Ваша партия" : "Партия компьютера";
    }
}
