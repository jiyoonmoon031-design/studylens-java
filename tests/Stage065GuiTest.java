import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Real Swing components and the real TSV repository, isolated from user runtime data. */
public final class Stage065GuiTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static Path temp;
    private static FileRepository repository;
    private static QuizService service;
    private static SwingUI ui;
    private static JFrame frame;
    private static int passed;
    private static int failed;

    @FunctionalInterface private interface Checked { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) throw new IllegalStateException("Stage065GuiTest requires a desktop or Xvfb");
        temp = Files.createTempDirectory("studylens-swing-test-");
        try {
            repository = new FileRepository(temp.resolve("demo"));
            repository.initialize(ROOT.resolve("data/questions.tsv"), ROOT.resolve("examples/demo-attempts.tsv"));
            service = new QuizService(repository);
            service.load();
            SwingUtilities.invokeAndWait(() -> {
                SwingUI.configureLookAndFeel();
                ui = new SwingUI(service, new AnalyticsService(), true);
                ui.show(); frame = ui.window();
            });
            run("G651 DEMO dashboard initial metrics and six topic bars", () -> {
                check(frame.getTitle().contains("DEMO"));
                check(text(frame, "metric.questions").equals("60"));
                check(text(frame, "metric.attempts").equals("200"));
                check(text(frame, "metric.accuracy").equals("68.0%"));
                check(text(frame, "chart.weakest").contains("예외 처리"));
                check(text(frame, "chart.value.EXCEPTION_IO").contains("23.3%"));
                if (args.length == 1) capture(Path.of(args[0]));
            });
            run("G652 management composite filters and selected details", () -> {
                click(frame, "nav.1");
                JTable table = get(frame, "manage.table", JTable.class);
                check(table.getRowCount() == 60);
                set(frame, "manage.id", "Q051");
                combo(frame, "manage.topic", 6); combo(frame, "manage.difficulty", 1);
                click(frame, "manage.search"); check(table.getRowCount() == 1);
                table.setRowSelectionInterval(0, 0);
                check(text(frame, "manage.detail").contains("정답: 2"));
                set(frame, "manage.id", "Q999"); click(frame, "manage.search"); check(table.getRowCount() == 0);
                click(frame, "manage.reset"); check(table.getRowCount() == 60);
            });
            run("G653 invalid form, cancel, then valid MCQ registration", () -> {
                modal("question.dialog", () -> click(frame, "manage.add"), d -> {
                    click(d, "question.save"); check(text(d, "question.error").contains("저장하지 못했습니다"));
                    check(service.getQuestionsSnapshot().size() == 60);
                    click(d, "question.cancel");
                });
                modal("question.dialog", () -> click(frame, "manage.add"), d -> {
                    set(d, "question.content", "새 테스트 객관식 문제");
                    for (int i = 1; i <= 4; i++) set(d, "question.option." + i, "선택지 " + i);
                    combo(d, "question.mcqAnswer", 1); set(d, "question.explanation", "두 번째 선지가 정답입니다.");
                    click(d, "question.save");
                });
                check(service.getQuestionsSnapshot().size() == 61);
                check(repository.loadQuestions().containsKey("Q061"));
            });
            run("G654 SHORT registration and multiline unattempted editing", () -> {
                modal("question.dialog", () -> click(frame, "manage.add"), d -> {
                    combo(d, "question.type", 1); set(d, "question.content", "짧은 질문");
                    set(d, "question.shortAnswer", "Dog"); set(d, "question.explanation", "설명"); click(d, "question.save");
                });
                check(service.getQuestionsSnapshot().get("Q062") instanceof ShortAnswerQuestion);
                selectById("Q062");
                modal("question.dialog", () -> click(frame, "manage.edit"), d -> {
                    set(d, "question.content", "수정된 질문\n두 번째 줄"); click(d, "question.save");
                });
                check(repository.loadQuestions().get("Q062").getContent().equals("수정된 질문\n두 번째 줄"));
            });
            run("G655 attempted question protects core and allows metadata", () -> {
                selectById("Q051");
                String original = service.getQuestionsSnapshot().get("Q051").getContent();
                modal("question.dialog", () -> click(frame, "manage.edit"), d -> {
                    check(!get(d, "question.type", JComboBox.class).isEnabled());
                    check(!get(d, "question.content", JTextArea.class).isEditable());
                    check(!get(d, "question.mcqAnswer", JComboBox.class).isEnabled());
                    set(d, "question.explanation", "수정된 설명"); click(d, "question.save");
                });
                check(service.getQuestionsSnapshot().get("Q051").getContent().equals(original));
                check(repository.loadQuestions().get("Q051").getExplanation().equals("수정된 설명"));
            });
            run("G656 recommendation correct retry and no duplicate submission", () -> {
                click(frame, "nav.5"); check(find(frame, "recommend.retry.Q051") != null);
                modal("quiz.dialog", () -> click(frame, "recommend.retry.Q051"), d -> {
                    click(d, "quiz.submit"); check(text(d, "quiz.feedback").contains("유효한 답안"));
                    check(service.getAttemptsSnapshot().size() == 200);
                    click(d, "quiz.option.2"); click(d, "quiz.submit");
                    check(text(d, "quiz.feedback").contains("정답입니다."));
                    check(!get(d, "quiz.submit", JButton.class).isEnabled());
                    click(d, "quiz.submit"); check(service.getAttemptsSnapshot().size() == 201);
                    click(d, "quiz.next");
                });
                check(find(frame, "recommend.retry.Q051") == null);
                check(find(frame, "recommend.retry.Q059") != null);
                check(service.getAttemptsSnapshot().stream().filter(a -> a.getQuestionId().equals("Q051") && !a.isCorrect()).count() == 3);
            });
            run("G657 analytics refresh and session restart persistence", () -> {
                click(frame, "nav.4"); check(text(frame, "metric.attempts").equals("201"));
                check(text(frame, "metric.accuracy").equals("68.2%"));
                QuizService reload = new QuizService(repository); reload.load();
                check(reload.getQuestionsSnapshot().size() == 62 && reload.getAttemptsSnapshot().size() == 201);
                check(reload.getUnresolved().stream().noneMatch(q -> q.getId().equals("Q051")));
            });
            run("G658 logical delete confirm and historical attempts preserved", () -> {
                click(frame, "nav.1"); selectById("Q054");
                modal(null, () -> click(frame, "manage.remove"), d -> {
                    JOptionPane pane = findType(d, JOptionPane.class); check(pane != null);
                    pane.setValue(JOptionPane.NO_OPTION);
                });
                check(service.getQuestionsSnapshot().get("Q054").isActive());
                selectById("Q054");
                modal(null, () -> click(frame, "manage.remove"), d -> {
                    JOptionPane pane = findType(d, JOptionPane.class); check(pane != null); pane.setValue(JOptionPane.YES_OPTION);
                });
                check(!repository.loadQuestions().get("Q054").isActive());
                check(service.getUnresolved().stream().noneMatch(q -> q.getId().equals("Q054")));
                check(repository.loadAttempts(repository.loadQuestions()).stream().anyMatch(a -> a.getQuestionId().equals("Q054")));
                click(frame, "manage.inactive"); click(frame, "manage.search");
                check(get(frame, "manage.table", JTable.class).getRowCount() == 62);
            });
            run("G659 quiz topic selector, bounds and cancelled unsubmitted question", () -> {
                click(frame, "nav.2"); combo(frame, "quiz.topic", 2);
                JSpinner spinner = get(frame, "quiz.count", JSpinner.class);
                check(((SpinnerNumberModel) spinner.getModel()).getMaximum().equals(10)); spinner.setValue(1);
                modal("quiz.dialog", () -> click(frame, "quiz.start"), d -> {
                    check(text(d, "quiz.progress").contains("반복문과 배열")); click(d, "quiz.cancel");
                });
                check(service.getAttemptsSnapshot().size() == 201);
            });
            run("G660 wrong note retry and window close without submission", () -> {
                click(frame, "nav.3"); JTable t = get(frame, "wrong.table", JTable.class);
                check(t.getRowCount() > 0);
                t.setRowSelectionInterval(0, 0);
                modal("quiz.dialog", () -> click(frame, "wrong.retry"), Window::dispose);
                check(service.getAttemptsSnapshot().size() == 201);
            });
            run("G661 real storage failure shows error and preserves memory", () -> {
                click(frame, "nav.5");
                Path attempts = repository.getDataDir().resolve("attempts.tsv"); byte[] original = Files.readAllBytes(attempts);
                byte[] corrupt = "bad header\n".getBytes(StandardCharsets.UTF_8);
                Files.write(attempts, corrupt);
                try {
                    modal("quiz.dialog", () -> click(frame, "recommend.retry.Q056"), d -> {
                        click(d, "quiz.option.3"); click(d, "quiz.submit");
                        check(text(d, "quiz.feedback").contains("저장 실패"));
                        check(get(d, "quiz.submit", JButton.class).isEnabled());
                        check(!get(d, "quiz.next", JButton.class).isEnabled());
                        check(service.getAttemptsSnapshot().size() == 201); click(d, "quiz.cancel");
                    });
                    check(java.util.Arrays.equals(Files.readAllBytes(attempts), corrupt));
                } finally { Files.write(attempts, original); }
            });
            run("G662 LIVE empty analytics and isolation from DEMO and public seed", () -> {
                FileRepository live = new FileRepository(temp.resolve("live"));
                live.initialize(ROOT.resolve("data/questions.tsv"), null); QuizService q = new QuizService(live); q.load();
                SwingUI liveUi = new SwingUI(q, new AnalyticsService(), false); liveUi.show();
                try {
                    check(liveUi.window().getTitle().contains("LIVE"));
                    check(text(liveUi.window(), "metric.attempts").equals("0"));
                    check(text(liveUi.window(), "metric.accuracy").equals("N/A"));
                    check(text(liveUi.window(), "chart.weakest").contains("N/A"));
                    check(service.getAttemptsSnapshot().size() == 201);
                } finally { liveUi.window().dispose(); }
            });
            run("G663 SHORT answer grading and cancel/next session", () -> {
                // Only one active BASIC question in an independent small repository, for deterministic SHORT selection.
                FileRepository local = new FileRepository(temp.resolve("short"));
                local.initialize(ROOT.resolve("data/questions.tsv"), null);
                QuizService q = new QuizService(local); q.load();
                for (Question question : q.getQuestionsSnapshot().values()) if (question.isActive()) q.remove(question.getId());
                q.addQuestion(new ShortAnswerQuestion(q.nextQuestionId(), "BASIC", 1, "Name?", "Dog is correct.", "Fixture", true, "Dog"));
                SwingUI localUi = new SwingUI(q, new AnalyticsService(), false); localUi.show();
                JFrame prior = frame; frame = localUi.window();
                try {
                    click(frame, "nav.2");
                    modal("quiz.dialog", () -> click(frame, "quiz.start"), d -> {
                        set(d, "quiz.answer", "dog"); click(d, "quiz.submit");
                        check(text(d, "quiz.feedback").contains("오답입니다.")); click(d, "quiz.next");
                    });
                    check(q.getAttemptsSnapshot().size() == 1 && !q.getAttemptsSnapshot().get(0).isCorrect());
                    click(frame, "nav.5");
                    modal("quiz.dialog", () -> click(frame, "recommend.retry.Q061"), d -> {
                        set(d, "quiz.answer", " Dog "); click(d, "quiz.submit");
                        check(text(d, "quiz.feedback").contains("정답입니다.")); click(d, "quiz.next");
                    });
                    check(q.getAttemptsSnapshot().size() == 2 && q.getAttemptsSnapshot().get(1).isCorrect());
                    check(q.getUnresolved().isEmpty());
                } finally { frame = prior; localUi.window().dispose(); }
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (Window window : Window.getWindows()) window.dispose(); });
            try (var paths = Files.walk(temp)) { for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p); }
        }
        System.out.printf("Stage 06.5 GUI tests: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void run(String name, Checked test) throws Exception {
        AtomicReference<Throwable> problem = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { test.run(); } catch (Throwable error) { problem.set(error); } });
        if (problem.get() == null) { passed++; System.out.println("PASS " + name); }
        else { failed++; System.out.println("FAIL " + name); problem.get().printStackTrace(System.out); }
    }

    @FunctionalInterface private interface DialogAction { void run(JDialog dialog) throws Exception; }
    private static void modal(String name, Runnable open, DialogAction action) throws Exception {
        AtomicReference<Throwable> problem = new AtomicReference<>();
        Timer timer = new Timer(100, e -> {
            JDialog dialog = null;
            try {
                for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isShowing() && (name == null || name.equals(d.getName()))) { dialog = d; break; }
                if (dialog == null) throw new AssertionError("Modal not found: " + name);
                action.run(dialog);
            } catch (Throwable error) { problem.set(error); if (dialog != null) dialog.dispose(); }
            finally { ((Timer) e.getSource()).stop(); }
        });
        timer.setRepeats(false); timer.start();
        open.run(); timer.stop();
        if (problem.get() != null) throw new AssertionError("Dialog interaction failed", problem.get());
    }
    private static Component find(Component parent, String name) {
        if (name.equals(parent.getName())) return parent;
        if (parent instanceof Container container) for (Component child : container.getComponents()) { Component f = find(child, name); if (f != null) return f; }
        return null;
    }
    private static <T> T findType(Component parent, Class<T> type) {
        if (type.isInstance(parent)) return type.cast(parent);
        if (parent instanceof Container container) for (Component child : container.getComponents()) { T f = findType(child, type); if (f != null) return f; }
        return null;
    }
    private static <T> T get(Component parent, String name, Class<T> type) {
        Component c = find(parent, name); if (c == null) throw new AssertionError("Missing component: " + name); return type.cast(c);
    }
    private static void click(Component root, String name) { get(root, name, AbstractButton.class).doClick(); }
    private static void set(Component root, String name, String value) { get(root, name, JTextComponent.class).setText(value); }
    private static void combo(Component root, String name, int index) { get(root, name, JComboBox.class).setSelectedIndex(index); }
    private static String text(Component root, String name) {
        Component c = find(root, name); if (c instanceof JLabel l) return l.getText(); if (c instanceof JTextComponent t) return t.getText(); throw new AssertionError("No text: " + name);
    }
    private static void selectById(String id) {
        click(frame, "manage.reset"); JTable table = get(frame, "manage.table", JTable.class);
        for (int i = 0; i < table.getRowCount(); i++) if (table.getValueAt(i, 0).equals(id)) { table.setRowSelectionInterval(i, i); return; }
        throw new AssertionError("ID missing in table: " + id);
    }
    private static void capture(Path path) throws IOException {
        BufferedImage image = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics(); frame.printAll(graphics); graphics.dispose(); ImageIO.write(image, "png", path.toFile());
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError("Assertion failed"); }
}
