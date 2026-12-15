package pathquest.ui;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import pathquest.model.Player;
import pathquest.model.Score;
import pathquest.report.StatsService;
import pathquest.store.ScoreStore;

public class HistoryScreen {
    public static void show(Scanner in, Player account, ScoreStore scores) throws IOException {
        List<Score> all = scores.findAll();
        List<Integer> levels = StatsService.levelsPlayed(StatsService.history(all, account.getUsername(), false, false));
        boolean wonOnly = false;
        boolean byTimeLeft = false;
        int page = 0;
        while (true) {
            List<Score> mine = StatsService.history(all, account.getUsername(), wonOnly, byTimeLeft);
            int pages = StatsService.pageCount(mine);
            page = Math.min(page, pages - 1);
            System.out.println();
            System.out.println("=== My history (" + (wonOnly ? "won only" : "all games") + ", "
                    + (byTimeLeft ? "most time left first" : "newest first") + ") ===   Levels played: " + levels);
            System.out.print(StatsService.historyTable(StatsService.page(mine, page)));
            System.out.println("Page " + (page + 1) + " of " + pages
                    + "   n next   p previous   w won only on/off   t sort by time left on/off   0 Back");
            String choice = Prompt.choose(in);
            if (choice == null || choice.equals("0") || choice.equalsIgnoreCase("q")) {
                return;
            }
            switch (choice) {
                case "n":
                    page = Math.min(page + 1, pages - 1);
                    break;
                case "p":
                    page = Math.max(page - 1, 0);
                    break;
                case "w":
                    wonOnly = !wonOnly;
                    page = 0;
                    break;
                case "t":
                    byTimeLeft = !byTimeLeft;
                    page = 0;
                    break;
                default:
                    System.out.println("Choose n, p, w, t or 0");
            }
        }
    }
}
