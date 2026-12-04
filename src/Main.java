import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;
import javax.swing.SwingUtilities;

/** 프로그램 진입점. 유효한 데이터를 검증한 뒤 콘솔 또는 Swing UI를 실행한다. */
public class Main {
    public static void main(String[] args) {
        boolean demo = false;
        boolean gui = false;
        for (String arg : args) {
            if ("--demo".equals(arg) && !demo) demo = true;
            else if ("--gui".equals(arg) && !gui) gui = true;
            else {
                System.err.println("Usage: java -cp out Main [--demo] [--gui]");
                System.exit(2);
                return;
            }
        }
        if (gui && GraphicsEnvironment.isHeadless()) {
            System.err.println("GUI requires a graphical desktop. (GUI는 그래픽 데스크톱 환경에서만 실행할 수 있습니다.)");
            System.exit(1);
            return;
        }
        Path dataDir = Path.of("runtime", demo ? "demo" : "live");
        FileRepository repository = new FileRepository(dataDir);
        QuizService quizService = new QuizService(repository);
        AnalyticsService analyticsService = new AnalyticsService();
        System.out.println("Mode: " + (demo ? "DEMO" : "LIVE"));
        System.out.println("Runtime directory: " + dataDir);
        // 초기화와 두 파일 검증이 모두 성공한 경우에만 UI를 시작한다.
        try {
            repository.initialize(Path.of("data", "questions.tsv"),
                    demo ? Path.of("examples", "demo-attempts.tsv") : null);
            quizService.load();
        } catch (IOException | SecurityException error) {
            System.err.println("시작 실패: " + error.getMessage());
            System.err.println("저장된 데이터를 자동으로 초기화하거나 덮어쓰지 않습니다.");
            System.exit(1);
            return;
        }
        System.out.println("Loaded: " + quizService.getQuestionsSnapshot().size()
                + " questions, " + quizService.getAttemptsSnapshot().size() + " attempts");
        if (gui) {
            boolean demoMode = demo;
            // 초기 로드 이후 Swing과 서비스 상태 변경은 EDT 한 스레드에서 처리한다.
            SwingUtilities.invokeLater(() -> SwingUI.launch(quizService, analyticsService, demoMode));
            return;
        }
        // UTF-8 입력과 EOF 정상 종료를 기존 ConsoleUI에 위임한다.
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            new ConsoleUI(scanner, quizService, analyticsService).run();
        }
    }
}
