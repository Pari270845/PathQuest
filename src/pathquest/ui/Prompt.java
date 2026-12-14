package pathquest.ui;

import java.io.IOException;
import java.util.Scanner;

public class Prompt {
    public static String choose(Scanner in) {
        System.out.print("Choose: ");
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    public static String askBack(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "0";
    }

    public static String ask(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }

    public static boolean watchVideo(Scanner in, Thread video) throws IOException {
        video.start();
        boolean skipped = false;
        try {
            while (video.isAlive()) {
                if (!skipped && System.in.available() > 0) {
                    in.nextLine();
                    video.interrupt();
                    skipped = true;
                }
                video.join(100);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return skipped;
    }

    public static String readable(Exception e) {
        return e.getMessage();
    }
}
