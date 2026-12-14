package pathquest.engine;

import java.util.List;
import pathquest.level.Level;
import pathquest.model.Position;

public class SearchVideo implements Runnable {
    private final PathFinder result;
    private final Level level;
    private final long cellDelay;
    private final long moveDelay;
    private final boolean clearScreen;

    public SearchVideo(PathFinder result, Level level, long cellDelay, long moveDelay, boolean clearScreen) {
        this.result = result;
        this.level = level;
        this.cellDelay = cellDelay;
        this.moveDelay = moveDelay;
        this.clearScreen = clearScreen;
    }

    @Override
    public void run() {
        List<Position> explored = result.getExploredOrder();
        List<Position> cells = result.getCells();
        List<String> moves = result.getMoves();
        try {
            for (int i = 1; i <= explored.size(); i++) {
                Position at = explored.get(i - 1);
                show(clearScreen, draw(level, explored.subList(0, i), List.of(), at, 'X'),
                        result.getMethod() + " searching: cell " + i + " of " + explored.size() + " " + at + "   (X = now, . = explored)");
                Thread.sleep(cellDelay);
            }
            for (int i = 0; i < cells.size(); i++) {
                show(clearScreen, draw(level, List.of(), cells.subList(0, i + 1), cells.get(i), '@'),
                        result.getMethod() + " path: move " + i + " of " + moves.size() + (i > 0 ? ": " + moves.get(i - 1) : ""));
                Thread.sleep(moveDelay);
            }
            System.out.println(result.summary());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static String pathOn(Level level, PathFinder result) {
        return draw(level, List.of(), result.getCells(), level.getStart(), '@');
    }

    private static void show(boolean clearScreen, String frame, String status) {
        if (clearScreen) {
            Renderer.clear();
        }
        System.out.print(frame);
        System.out.println(status + "   [Enter = skip]");
    }

    private static String draw(Level level, List<Position> dots, List<Position> stars, Position current, char mark) {
        char[][] canvas = new char[level.getHeight()][];
        for (int r = 0; r < canvas.length; r++) {
            canvas[r] = level.getGrid()[r].clone();
        }
        for (Position p : dots) {
            canvas[p.getRow()][p.getCol()] = '.';
        }
        for (Position p : stars) {
            canvas[p.getRow()][p.getCol()] = '*';
        }
        canvas[level.getFlag().getRow()][level.getFlag().getCol()] = 'F';
        canvas[current.getRow()][current.getCol()] = mark;
        StringBuilder sb = new StringBuilder();
        for (char[] row : canvas) {
            sb.append(row).append('\n');
        }
        return sb.toString();
    }
}
