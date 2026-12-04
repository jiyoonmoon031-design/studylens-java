import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Launch Main in a disposable working directory; never use this directly on user runtime data. */
public final class Stage065LaunchTest {
    public static void main(String[] args) throws Exception {
        if (!Files.isRegularFile(Path.of(".stage065-isolated"))) {
            throw new IllegalStateException("Run via tests/stage065-smoke.sh in a temporary directory");
        }
        boolean demo = Arrays.asList(args).contains("--demo");
        Main.main(args);
        try {
            SwingUtilities.invokeAndWait(() -> {
                String title = "StudyLens — " + (demo ? "DEMO" : "LIVE");
                boolean visible = Arrays.stream(Window.getWindows()).anyMatch(w -> w instanceof JFrame f
                        && title.equals(f.getTitle()) && f.isShowing());
                if (!visible) throw new AssertionError("Expected GUI window: " + title);
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (Window w : Window.getWindows()) w.dispose(); });
        }
        Path mode = Path.of("runtime", demo ? "demo" : "live");
        FileRepository repo = new FileRepository(mode);
        var questions = repo.loadQuestions();
        if (questions.size() != 60 || repo.loadAttempts(questions).size() != (demo ? 200 : 0)) {
            throw new AssertionError("Unexpected initial mode data");
        }
    }
}
