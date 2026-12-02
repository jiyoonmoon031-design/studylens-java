import java.util.Objects;
import java.util.Scanner;

/** 콘솔 입력 및 출력. 도메인 처리나 파일 저장은 서비스에 위임한다. */
public class ConsoleUI {
    private final Scanner scanner;
    private final QuizService quizService;
    private final AnalyticsService analyticsService;

    public ConsoleUI(Scanner scanner, QuizService quizService, AnalyticsService analyticsService) {
        this.scanner = Objects.requireNonNull(scanner);
        this.quizService = Objects.requireNonNull(quizService);
        this.analyticsService = Objects.requireNonNull(analyticsService);
    }
    public void run() {
        // 초기 단계 smoke check. 미구현 메뉴는 노출하지 않는다.
        System.out.println("StudyLens - Stage 01 initial scaffold");
        System.out.println("Application features are not implemented yet.");
    }
    private void showMenu() { throw new UnsupportedOperationException("TODO: menu"); }
    private int readInt(String prompt, int min, int max) { throw new UnsupportedOperationException("TODO: validated input"); }
    private void showAnalytics() { throw new UnsupportedOperationException("TODO: analytics display"); }
}
