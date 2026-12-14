package pathquest.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import pathquest.level.Level;
import pathquest.model.Position;

public class PathFinder {
    public static final String BFS = "BFS";
    public static final String DFS = "DFS";
    public static final String GREEDY = "Greedy";
    public static final String ASTAR = "A*";
    public static final List<String> METHODS = List.of(BFS, DFS, GREEDY, ASTAR);

    private static class Node {
        final Position cell;
        final int priority;
        final int order;

        Node(Position cell, int priority, int order) {
            this.cell = cell;
            this.priority = priority;
            this.order = order;
        }
    }

    private final String method;
    private final boolean found;
    private final List<String> moves;
    private final List<Position> cells;
    private final List<Position> exploredOrder;

    private PathFinder(String method, boolean found, List<String> moves, List<Position> cells, List<Position> exploredOrder) {
        this.method = method;
        this.found = found;
        this.moves = moves;
        this.cells = cells;
        this.exploredOrder = exploredOrder;
    }

    public static PathFinder search(Level level, Position start, String method) {
        Position goal = level.getFlag();
        PriorityQueue<Node> frontier = new PriorityQueue<>(
                Comparator.comparingInt((Node n) -> n.priority).thenComparingInt(n -> n.order));
        Map<Position, Integer> movesSoFar = new HashMap<>();
        Map<Position, Position> cameFrom = new HashMap<>();
        Map<Position, String> moveUsed = new HashMap<>();
        Set<Position> explored = new HashSet<>();
        List<Position> exploredOrder = new ArrayList<>();
        int order = 0;
        movesSoFar.put(start, 0);
        cameFrom.put(start, null);
        frontier.add(new Node(start, priority(method, 0, estimate(start, goal), order), order));
        while (!frontier.isEmpty()) {
            Position current = frontier.poll().cell;
            if (!explored.add(current)) {
                continue;
            }
            exploredOrder.add(current);
            if (current.equals(goal)) {
                return path(method, goal, cameFrom, moveUsed, exploredOrder);
            }
            int g = movesSoFar.get(current) + 1;
            for (String move : MoveRules.MOVES) {
                MoveRules.MoveResult result = MoveRules.apply(level, current, move);
                Position next = result.getCells().contains(goal) ? goal : result.getLanding();
                if (result.isPit() && !next.equals(goal)) {
                    continue;
                }
                boolean cheaper = method.equals(ASTAR) && movesSoFar.containsKey(next) && g < movesSoFar.get(next);
                if (movesSoFar.containsKey(next) && !cheaper) {
                    continue;
                }
                movesSoFar.put(next, g);
                cameFrom.put(next, current);
                moveUsed.put(next, move);
                order++;
                frontier.add(new Node(next, priority(method, g, estimate(next, goal), order), order));
            }
        }
        return new PathFinder(method, false, new ArrayList<>(), new ArrayList<>(), exploredOrder);
    }

    static int priority(String method, int g, int h, int order) {
        switch (method) {
            case BFS:
                return order;
            case DFS:
                return -order;
            case GREEDY:
                return h;
            case ASTAR:
                return g + h;
            default:
                throw new IllegalArgumentException("Unknown search method: " + method);
        }
    }

    static int estimate(Position cell, Position goal) {
        int sideways = Math.abs(goal.getCol() - cell.getCol());
        int up = Math.max(0, cell.getRow() - goal.getRow());
        return Math.max((sideways + 1) / 2, (up + 1) / 2);
    }

    private static PathFinder path(String method, Position goal, Map<Position, Position> cameFrom, Map<Position, String> moveUsed,
                                   List<Position> exploredOrder) {
        List<String> moves = new ArrayList<>();
        List<Position> cells = new ArrayList<>();
        for (Position p = goal; p != null; p = cameFrom.get(p)) {
            cells.add(p);
            if (moveUsed.containsKey(p)) {
                moves.add(moveUsed.get(p));
            }
        }
        Collections.reverse(moves);
        Collections.reverse(cells);
        return new PathFinder(method, true, moves, cells, exploredOrder);
    }

    public static PathFinder best(List<PathFinder> results) {
        int shortest = results.stream().filter(PathFinder::isFound).mapToInt(PathFinder::getLength).min().orElse(-1);
        return results.stream().filter(r -> r.isFound() && r.getLength() == shortest)
                .min(Comparator.comparingInt(PathFinder::getExplored)).orElse(null);
    }

    public static String hint(Level level, Position from) {
        List<PathFinder> results = new ArrayList<>();
        for (String method : METHODS) {
            results.add(search(level, from, method));
        }
        PathFinder best = best(results);
        if (best == null || best.getLength() == 0) {
            return "Hint: no path to the flag from here";
        }
        StringBuilder sb = new StringBuilder("Hint, next move (moves left):");
        for (PathFinder r : results) {
            sb.append("   ").append(r.method).append(" ").append(r.moves.get(0)).append(" (").append(r.getLength()).append(")");
        }
        return sb.append("\nBest: ").append(best.method).append(" says ").append(best.moves.get(0))
                .append(", ").append(best.getLength()).append(" moves to the flag (enemies not counted)").toString();
    }

    public static String compare(List<PathFinder> results) {
        PathFinder best = best(results);
        String row = "%-7s %6s %15s %9s\n";
        StringBuilder sb = new StringBuilder("=== Comparison ===\n");
        sb.append(String.format(row, "Method", "Moves", "Cells explored", "Shortest"));
        for (PathFinder r : results) {
            boolean shortest = best != null && r.isFound() && r.getLength() == best.getLength();
            sb.append(String.format(row, r.method, r.isFound() ? r.getLength() : "-", r.getExplored(), shortest ? "yes" : "no"));
        }
        if (best == null) {
            return sb.append("No method found a path to the flag\n").toString();
        }
        sb.append("Best: ").append(best.method).append(", the shortest path (").append(best.getLength())
                .append(" moves) with the least searching (").append(best.getExplored()).append(" cells)\n");
        PathFinder least = results.stream().min(Comparator.comparingInt(PathFinder::getExplored)).orElse(best);
        if (least != best) {
            sb.append("Least searching: ").append(least.method).append(" (").append(least.getExplored()).append(" cells), but ")
                    .append(least.isFound() ? "its path is " + least.getLength() + " moves" : "it found no path").append('\n');
        }
        return sb.toString();
    }

    public String summary() {
        return found ? method + " reached the flag in " + moves.size() + " moves after exploring " + getExplored() + " cells"
                : method + ": no path to the flag after exploring " + getExplored() + " cells";
    }

    public String getMethod() {
        return method;
    }

    public boolean isFound() {
        return found;
    }

    public List<String> getMoves() {
        return moves;
    }

    public List<Position> getCells() {
        return cells;
    }

    public List<Position> getExploredOrder() {
        return exploredOrder;
    }

    public int getLength() {
        return moves.size();
    }

    public int getExplored() {
        return exploredOrder.size();
    }
}
