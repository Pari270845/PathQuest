package pathquest.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import pathquest.engine.PathFinder;
import pathquest.engine.SearchVideo;
import pathquest.io.Settings;
import pathquest.level.Level;
import pathquest.level.LevelLoader;

public class PathFinderScreen {
    public static void show(Scanner in, String extraLevel, Settings settings) throws IOException {
        while (true) {
            System.out.println();
            System.out.println("=== AI path finder: " + String.join(", ", PathFinder.METHODS) + " ===");
            System.out.println("1 Solve one level   2 Compare on all 9 levels   3 Watch the search like a video   0 Back");
            String choice = Prompt.choose(in);
            if (choice == null || choice.equals("0")) {
                return;
            }
            if (choice.equals("2")) {
                compareAllLevels();
            } else if (choice.equals("1") || choice.equals("3")) {
                solveLevel(in, extraLevel, settings, choice.equals("3"));
            } else {
                System.out.println("Choose a number from 0 to 3");
            }
        }
    }

    private static void solveLevel(Scanner in, String extraLevel, Settings settings, boolean video) throws IOException {
        while (true) {
            String path = LevelMenu.chooseLevel(in, extraLevel, Integer.MAX_VALUE);
            if (path == null) {
                return;
            }
            Level level = LevelMenu.loadLevel(path);
            List<String> methods = PathFinder.METHODS;
            if (video) {
                String which = Prompt.askBack(in, "1 BFS   2 DFS   3 Greedy   4 A*   5 all four, one after the other   0 Back: ");
                if (which.equals("0")) {
                    continue;
                }
                if (which.matches("[1-4]")) {
                    methods = List.of(PathFinder.METHODS.get(Integer.parseInt(which) - 1));
                }
            }
            List<PathFinder> results = new ArrayList<>();
            for (String method : methods) {
                results.add(PathFinder.search(level, level.getStart(), method));
            }
            for (PathFinder result : results) {
                if (video) {
                    if (result != results.get(0)) {
                        String next = Prompt.askBack(in, "Press Enter to watch " + result.getMethod() + ", s = skip to the comparison, 0 = back: ");
                        if (next.equals("0")) {
                            return;
                        }
                        if (next.equalsIgnoreCase("s")) {
                            break;
                        }
                    }
                    Thread animation = new Thread(new SearchVideo(result, level, 40, 250, settings.isOn(Settings.CLEAR_SCREEN)),
                            result.getMethod() + " video");
                    if (Prompt.watchVideo(in, animation)) {
                        System.out.println("Skipped. " + result.summary());
                    }
                } else {
                    System.out.println();
                    System.out.println(result.summary());
                    if (result.isFound()) {
                        System.out.println("Moves: " + String.join(" ", result.getMoves()));
                        System.out.print(SearchVideo.pathOn(level, result));
                    }
                }
            }
            if (!video) {
                System.out.println("* = where each move lands. Enemies are not counted because they move.");
            }
            if (results.size() > 1) {
                System.out.println();
                System.out.print(PathFinder.compare(results));
            }
            return;
        }
    }

    private static void compareAllLevels() throws IOException {
        String row = "%-6s %-7s %9s %9s %9s %9s   %s\n";
        System.out.println("Each column shows moves / cells explored");
        System.out.printf(row, "Level", "Type", "BFS", "DFS", "Greedy", "A*", "Best");
        for (int n : LevelLoader.LEVELS.keySet()) {
            Level level = LevelMenu.loadLevel(LevelLoader.LEVELS.get(n));
            List<PathFinder> results = new ArrayList<>();
            List<String> cells = new ArrayList<>();
            for (String method : PathFinder.METHODS) {
                PathFinder r = PathFinder.search(level, level.getStart(), method);
                results.add(r);
                cells.add((r.isFound() ? r.getLength() : "-") + "/" + r.getExplored());
            }
            PathFinder best = PathFinder.best(results);
            System.out.printf(row, n, LevelLoader.difficulty(n), cells.get(0), cells.get(1), cells.get(2), cells.get(3),
                    best == null ? "-" : best.getMethod());
        }
        System.out.println("Best = the shortest path with the least searching");
    }
}
