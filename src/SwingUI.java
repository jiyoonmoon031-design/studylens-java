import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableModel;

/** Swing presentation layer. All data changes use the existing QuizService. */
public final class SwingUI {
    private static final Color INK = new Color(0x19324B);
    private static final Color MUTED = new Color(0x52677A);
    private static final Color BG = new Color(0xF2F5F8);
    private static final Color LINE = new Color(0xD6E0E8);
    private static final Color ACCENT = new Color(0x2563A8);
    private static final Color GOOD = new Color(0x15765A);
    private static final Color ERROR = new Color(0xAA3535);
    private static final String[] CODES = {"BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO"};
    private static final String[] TOPICS = {"Java 기초", "반복문과 배열", "클래스와 객체", "상속과 다형성", "제네릭과 컬렉션", "예외 처리와 파일 I/O"};
    private static final String[] PAGES = {"대시보드", "문제 관리", "퀴즈 풀기", "오답노트", "학습 분석", "복습 추천"};
    private final QuizService quiz;
    private final AnalyticsService analytics;
    private final JFrame frame;
    private final JPanel content = new JPanel(new BorderLayout());
    private final JLabel status = label("준비되었습니다.");
    private final List<JToggleButton> navigation = new ArrayList<>();
    private int page;

    public static void launch(QuizService quiz, AnalyticsService analytics, boolean demo) {
        configureLookAndFeel();
        new SwingUI(quiz, analytics, demo).show();
    }

    /** Use a platform-available Korean font; keep all components on the EDT. */
    static void configureLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignored) {
            // The installed platform look and feel is a valid fallback.
        }
        String family = "Dialog";
        List<String> available = List.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String candidate : List.of("Apple SD Gothic Neo", "Malgun Gothic", "Noto Sans CJK KR", "NanumGothic")) {
            if (available.contains(candidate)) { family = candidate; break; }
        }
        Font font = new Font(family, Font.PLAIN, 14);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) UIManager.put(key, new FontUIResource(font));
        }
        UIManager.put("Button.focus", ACCENT);
        UIManager.put("Table.selectionBackground", new Color(0xDCEAF9));
        UIManager.put("Table.selectionForeground", INK);
    }

    SwingUI(QuizService quiz, AnalyticsService analytics, boolean demo) {
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Swing UI must run on EDT");
        this.quiz = quiz;
        this.analytics = analytics;
        frame = new JFrame("StudyLens — " + (demo ? "DEMO" : "LIVE"));
        frame.setName("studylens.window");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setMinimumSize(new Dimension(860, 620));
        frame.setSize(1100, 780);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(INK);
        header.setBorder(new EmptyBorder(15, 22, 15, 22));
        JLabel brand = label("StudyLens  |  Java 학습 관리");
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 22f));
        header.add(brand, BorderLayout.WEST);
        JLabel mode = named(label(demo ? "DEMO · 합성 이력 및 시연 풀이" : "LIVE · 개인 학습 기록"), "app.mode");
        mode.setForeground(Color.WHITE);
        header.add(mode, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Color.WHITE);
        side.setBorder(new EmptyBorder(18, 12, 18, 12));
        side.setPreferredSize(new Dimension(162, 0));
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < PAGES.length; i++) {
            final int destination = i;
            JToggleButton item = named(new JToggleButton(PAGES[i]), "nav." + i);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            item.setMargin(new Insets(8, 12, 8, 12));
            item.setBackground(Color.WHITE);
            item.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), new EmptyBorder(8, 12, 8, 12)));
            item.setFocusPainted(true);
            item.addActionListener(e -> navigate(destination));
            group.add(item);
            navigation.add(item);
            side.add(item);
            side.add(Box.createVerticalStrut(7));
        }
        side.add(Box.createVerticalGlue());
        root.add(side, BorderLayout.WEST);
        content.setBackground(BG);
        root.add(content, BorderLayout.CENTER);
        status.setName("app.status");
        status.setBorder(new EmptyBorder(8, 20, 8, 20));
        status.setForeground(MUTED);
        root.add(status, BorderLayout.SOUTH);
        frame.setContentPane(root);
        navigate(0);
    }

    void show() { frame.setVisible(true); }
    JFrame window() { return frame; }

    private void navigate(int destination) {
        page = destination;
        navigation.get(page).setSelected(true);
        for (int i = 0; i < navigation.size(); i++) {
            JToggleButton item = navigation.get(i);
            item.setBackground(i == page ? new Color(0xDCEAF9) : Color.WHITE);
            item.setForeground(i == page ? ACCENT : INK);
        }
        refresh();
    }

    private void refresh() {
        content.removeAll();
        JPanel view = switch (page) {
            case 0 -> dashboard();
            case 1 -> management();
            case 2 -> quizSetup();
            case 3 -> wrongNotes();
            case 4 -> analysisPage();
            case 5 -> recommendationPage();
            default -> throw new IllegalStateException("Unknown page");
        };
        content.add(view, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    private JPanel dashboard() {
        JPanel body = vertical();
        body.add(metrics());
        body.add(Box.createVerticalStrut(18));
        body.add(topicChart());
        body.add(Box.createVerticalStrut(18));
        JPanel review = card();
        review.add(heading("지금 복습할 문제"));
        List<AnalyticsService.ReviewItem> items = recommendations();
        if (items.isEmpty()) review.add(label("추천할 미해결 오답이 없습니다."));
        for (AnalyticsService.ReviewItem item : items) {
            JPanel row = whiteRow();
            row.add(label(item.questionId() + "  ·  " + topicName(item.topic()) + "  ·  누적 오답 " + item.wrongCount() + "회"));
            row.add(button("재도전", "dashboard.retry." + item.questionId(), () -> retry(item.questionId())));
            review.add(row);
        }
        review.add(button("복습 추천 전체 보기", "dashboard.recommendations", () -> navigate(5)));
        body.add(review);
        return page("학습 대시보드", "오늘의 학습 상황을 확인하고 필요한 문제를 복습하세요.", scroll(body));
    }

    private JPanel metrics() {
        AnalyticsService.Summary summary = analytics.summarize(quiz.getAttemptsSnapshot());
        long active = quiz.getQuestionsSnapshot().values().stream().filter(Question::isActive).count();
        JPanel metrics = new JPanel(new GridLayout(1, 4, 10, 0));
        metrics.setOpaque(false);
        metrics.setAlignmentX(Component.LEFT_ALIGNMENT);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        metrics.add(metric("활성 문제", String.valueOf(active), "metric.questions"));
        metrics.add(metric("전체 풀이", String.valueOf(summary.attempts()), "metric.attempts"));
        metrics.add(metric("정답률", percent(summary), "metric.accuracy"));
        metrics.add(metric("미해결 오답", String.valueOf(quiz.getUnresolved().size()), "metric.wrong"));
        return metrics;
    }

    private JPanel metric(String caption, String value, String name) {
        JPanel p = card();
        p.add(label(caption));
        JLabel number = named(label(value), name);
        number.setFont(number.getFont().deriveFont(Font.BOLD, 27f));
        number.setForeground(ACCENT);
        p.add(number);
        return p;
    }

    private JPanel topicChart() {
        List<Attempt> attempts = quiz.getAttemptsSnapshot();
        List<String> weakest = analytics.weakestTopics(attempts);
        JPanel chart = card();
        chart.add(heading("개념별 정답률"));
        for (var entry : analytics.topicStats(attempts).entrySet()) {
            AnalyticsService.Summary stat = entry.getValue();
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            row.setBorder(new EmptyBorder(5, 0, 5, 0));
            JLabel topic = label(topicName(entry.getKey()));
            topic.setPreferredSize(new Dimension(158, 23));
            row.add(topic, BorderLayout.WEST);
            JProgressBar bar = named(new JProgressBar(0, 1000), "chart." + entry.getKey());
            bar.setPreferredSize(new Dimension(200, 20));
            bar.setForeground(weakest.contains(entry.getKey()) ? ERROR : ACCENT);
            bar.setBackground(new Color(0xE7EDF3));
            bar.setBorderPainted(false);
            bar.setValue((int) Math.round(stat.accuracyPercent().orElse(0) * 10));
            bar.getAccessibleContext().setAccessibleName(topicName(entry.getKey()) + " 정답률 " + percent(stat));
            row.add(bar, BorderLayout.CENTER);
            JLabel number = named(label(stat.correct() + "/" + stat.attempts() + "   " + percent(stat)), "chart.value." + entry.getKey());
            number.setHorizontalAlignment(SwingConstants.RIGHT);
            number.setPreferredSize(new Dimension(118, 23));
            row.add(number, BorderLayout.EAST);
            chart.add(row);
        }
        String weakness = weakest.isEmpty() ? "N/A · 풀이 기록이 필요합니다." : String.join(", ", weakest.stream().map(SwingUI::topicName).toList());
        JLabel weakestLabel = named(label("취약 개념: " + weakness), "chart.weakest");
        weakestLabel.setForeground(weakest.isEmpty() ? MUTED : ERROR);
        chart.add(Box.createVerticalStrut(7));
        chart.add(weakestLabel);
        return chart;
    }

    private JPanel analysisPage() {
        JPanel body = vertical();
        body.add(metrics());
        body.add(Box.createVerticalStrut(18));
        body.add(topicChart());
        body.add(Box.createVerticalStrut(14));
        AnalyticsService.Summary summary = analytics.summarize(quiz.getAttemptsSnapshot());
        body.add(label("총 정답 " + summary.correct() + "건 · 총 오답 " + (summary.attempts() - summary.correct()) + "건"));
        body.add(label("정답률은 누적 풀이 기준이며 비활성 문제의 과거 기록도 포함합니다."));
        return page("학습 분석", "전체·개념별 정답률과 취약 개념을 비교합니다.", scroll(body));
    }

    private JPanel management() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        JTextField id = named(new JTextField(7), "manage.id");
        JTextField keyword = named(new JTextField(13), "manage.keyword");
        JComboBox<String> topic = named(topicBox(true), "manage.topic");
        JComboBox<String> difficulty = named(new JComboBox<>(new String[]{"전체 난이도", "1", "2", "3"}), "manage.difficulty");
        JCheckBox inactive = named(new JCheckBox("비활성 포함"), "manage.inactive");
        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);
        JPanel first = flow();
        first.add(forLabel("ID", id)); first.add(id);
        first.add(forLabel("키워드", keyword)); first.add(keyword);
        JPanel second = flow();
        second.add(topic); second.add(difficulty); second.add(inactive);
        controls.add(first, BorderLayout.NORTH);
        controls.add(second, BorderLayout.SOUTH);
        panel.add(controls, BorderLayout.NORTH);
        JTable table = table("manage.table", "ID", "유형", "개념", "난이도", "상태", "문제 내용");
        table.getColumnModel().getColumn(5).setPreferredWidth(320);
        JTextArea detail = area("", 6, false);
        detail.setName("manage.detail");
        JLabel count = named(label(""), "manage.count");
        Runnable search = () -> {
            List<Question> result = quiz.search(id.getText(), keyword.getText(), topicCode(topic, true),
                    difficulty.getSelectedIndex() == 0 ? null : difficulty.getSelectedIndex(), inactive.isSelected());
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            model.setRowCount(0);
            for (Question q : result) model.addRow(new Object[]{q.getId(), q instanceof MultipleChoiceQuestion ? "객관식" : "단답형",
                    topicName(q.getTopic()), q.getDifficulty(), q.isActive() ? "활성" : "비활성", preview(q.getContent())});
            count.setText("검색 결과: " + result.size() + "개");
            detail.setText(result.isEmpty() ? "조건에 맞는 문제가 없습니다." : "문제를 선택하면 내용과 정답을 확인할 수 있습니다.");
        };
        first.add(button("검색", "manage.search", search));
        second.add(button("필터 초기화", "manage.reset", () -> {
            id.setText(""); keyword.setText(""); topic.setSelectedIndex(0); difficulty.setSelectedIndex(0); inactive.setSelected(false); search.run();
        }));
        id.addActionListener(e -> search.run()); keyword.addActionListener(e -> search.run());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Question q = selectedQuestion(table);
                if (q != null) { detail.setText(questionDetail(q)); detail.setCaretPosition(0); }
            }
        });
        JScrollPane tableScroll = new JScrollPane(table);
        JScrollPane detailScroll = new JScrollPane(detail);
        detailScroll.setPreferredSize(new Dimension(0, 156));
        JPanel center = new JPanel(new BorderLayout(0, 8)); center.setOpaque(false);
        center.add(tableScroll, BorderLayout.CENTER);
        center.add(detailScroll, BorderLayout.SOUTH);
        panel.add(center, BorderLayout.CENTER);
        JPanel actions = flow();
        actions.add(count);
        actions.add(button("문제 등록", "manage.add", () -> { if (editDialog(null)) search.run(); }));
        actions.add(button("수정", "manage.edit", () -> {
            Question q = selectedQuestion(table);
            if (q == null) { setStatus("수정할 문제를 선택하세요.", false); return; }
            if (editDialog(q)) search.run();
        }));
        actions.add(button("비활성화", "manage.remove", () -> {
            Question q = selectedQuestion(table);
            if (q == null || !q.isActive()) { setStatus("활성 문제를 선택하세요.", false); return; }
            if (JOptionPane.showConfirmDialog(frame, q.getId() + "를 비활성화할까요? 과거 이력은 보존됩니다.",
                    "비활성화 확인", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try { quiz.remove(q.getId()); setStatus("비활성화 완료: " + q.getId(), true); search.run(); }
            catch (IOException | IllegalArgumentException | IllegalStateException ex) { setStatus("변경 실패: " + ex.getMessage(), false); }
        }));
        panel.add(actions, BorderLayout.SOUTH);
        search.run();
        return page("문제 관리", "ID, 키워드, 개념 및 난이도로 검색하고 문제를 관리합니다.", panel);
    }

    private boolean editDialog(Question existing) {
        boolean protectedFields = existing != null && quiz.getAttemptsSnapshot().stream().anyMatch(a -> a.getQuestionId().equals(existing.getId()));
        JDialog dialog = dialog(existing == null ? "문제 등록" : "문제 수정 · " + existing.getId(), "question.dialog");
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(14, 14, 14, 14));
        JComboBox<String> type = named(new JComboBox<>(new String[]{"객관식 (MCQ)", "단답형 (SHORT)"}), "question.type");
        JComboBox<String> topic = named(topicBox(false), "question.topic");
        JComboBox<String> difficulty = named(new JComboBox<>(new String[]{"1", "2", "3"}), "question.difficulty");
        JTextArea text = named(area(existing == null ? "" : existing.getContent(), 4, true), "question.content");
        JTextArea[] options = new JTextArea[4];
        for (int i = 0; i < options.length; i++) options[i] = named(area("", 1, true), "question.option." + (i + 1));
        JComboBox<String> key = named(new JComboBox<>(new String[]{"1", "2", "3", "4"}), "question.mcqAnswer");
        JTextArea shortKey = named(area("", 2, true), "question.shortAnswer");
        JTextArea explanation = named(area(existing == null ? "" : existing.getExplanation(), 3, true), "question.explanation");
        JTextArea source = named(area(existing == null ? "자체 제작" : existing.getSource(), 2, true), "question.source");
        if (existing != null) {
            topic.setSelectedIndex(List.of(CODES).indexOf(existing.getTopic()));
            difficulty.setSelectedIndex(existing.getDifficulty() - 1);
            if (existing instanceof MultipleChoiceQuestion q) {
                for (int i = 0; i < 4; i++) options[i].setText(q.getOptions().get(i));
                key.setSelectedIndex(q.getCorrectIndex() - 1);
            } else if (existing instanceof ShortAnswerQuestion q) {
                type.setSelectedIndex(1); shortKey.setText(q.getCorrectAnswer());
            }
        }
        int r = 0;
        addField(form, r++, "문제 유형", type); addField(form, r++, "개념", topic);
        addField(form, r++, "난이도", difficulty); addField(form, r++, "문제 내용", new JScrollPane(text));
        JPanel mcq = new JPanel(new GridBagLayout());
        for (int i = 0; i < 4; i++) addField(mcq, i, "선지 " + (i + 1), new JScrollPane(options[i]));
        addField(mcq, 4, "정답 번호", key);
        JPanel shortPanel = new JPanel(new GridBagLayout());
        addField(shortPanel, 0, "단답형 정답", new JScrollPane(shortKey));
        java.awt.CardLayout answerLayout = new java.awt.CardLayout();
        JPanel answers = new JPanel(answerLayout);
        answers.add(mcq, "mcq"); answers.add(shortPanel, "short");
        Runnable switchType = () -> answerLayout.show(answers, type.getSelectedIndex() == 0 ? "mcq" : "short");
        type.addActionListener(e -> switchType.run()); switchType.run();
        addField(form, r++, "답안 설정", answers);
        addField(form, r++, "해설", new JScrollPane(explanation)); addField(form, r, "출처", new JScrollPane(source));
        if (protectedFields) {
            type.setEnabled(false); topic.setEnabled(false); difficulty.setEnabled(false); text.setEditable(false);
            for (JTextArea option : options) option.setEditable(false);
            key.setEnabled(false); shortKey.setEditable(false);
        }
        JLabel notice = label(protectedFields ? "풀이 이력이 있어 해설·출처만 수정할 수 있습니다." : "필수 항목을 입력한 후 저장하세요.");
        notice.setBorder(new EmptyBorder(8, 12, 0, 12));
        JLabel error = named(label(" "), "question.error"); error.setForeground(ERROR);
        boolean[] saved = {false};
        JButton save = button("저장", "question.save", () -> {
            try {
                Question q;
                if (protectedFields) q = existing.editMetadata(explanation.getText(), source.getText());
                else {
                    String newId = existing == null ? quiz.nextQuestionId() : existing.getId();
                    boolean active = existing == null || existing.isActive();
                    String code = topicCode(topic, false);
                    int level = difficulty.getSelectedIndex() + 1;
                    if (type.getSelectedIndex() == 0) {
                        List<String> values = new ArrayList<>();
                        for (JTextArea option : options) values.add(option.getText());
                        q = new MultipleChoiceQuestion(newId, code, level, text.getText(), explanation.getText(), source.getText(), active, values, key.getSelectedIndex() + 1);
                    } else q = new ShortAnswerQuestion(newId, code, level, text.getText(), explanation.getText(), source.getText(), active, shortKey.getText());
                }
                if (existing == null) quiz.addQuestion(q); else quiz.edit(existing.getId(), q);
                saved[0] = true;
                setStatus((existing == null ? "등록 완료: " : "수정 완료: ") + q.getId(), true);
                dialog.dispose();
            } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
                error.setText("저장하지 못했습니다: " + ex.getMessage());
                error.setToolTipText(ex.getMessage());
            }
        });
        JPanel buttons = flow(); buttons.add(save); buttons.add(button("취소", "question.cancel", dialog::dispose));
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setBorder(new EmptyBorder(0, 12, 10, 12));
        bottom.add(error, BorderLayout.CENTER); bottom.add(buttons, BorderLayout.SOUTH);
        dialog.add(notice, BorderLayout.NORTH); dialog.add(scroll(form), BorderLayout.CENTER); dialog.add(bottom, BorderLayout.SOUTH);
        dialog.setSize(720, 670); dialog.setLocationRelativeTo(frame); dialog.setVisible(true);
        return saved[0];
    }

    private JPanel quizSetup() {
        JPanel body = vertical();
        JPanel setup = card();
        setup.add(heading("새 퀴즈 시작"));
        setup.add(label("선택한 개념의 활성 문제를 무작위로 출제합니다."));
        JComboBox<String> topic = named(topicBox(true), "quiz.topic");
        JSpinner count = named(new JSpinner(new SpinnerNumberModel(1, 1, 1, 1)), "quiz.count");
        JLabel available = named(label(""), "quiz.available");
        JButton start = button("퀴즈 시작", "quiz.start", () -> {
            try {
                count.commitEdit();
                List<Question> selected = quiz.selectQuestions(topicCode(topic, true), (Integer) count.getValue());
                quizDialog(selected);
            } catch (java.text.ParseException | IllegalArgumentException | IllegalStateException ex) { setStatus("출제 실패: " + ex.getMessage(), false); }
        });
        Runnable update = () -> {
            int n = quiz.search(null, null, topicCode(topic, true), null, false).size();
            count.setModel(new SpinnerNumberModel(n == 0 ? 0 : Math.min(5, n), n == 0 ? 0 : 1, n, 1));
            count.setEnabled(n > 0); start.setEnabled(n > 0); available.setText("출제 가능한 문제 " + n + "개");
        };
        topic.addActionListener(e -> update.run()); update.run();
        JPanel row = whiteRow(); row.add(forLabel("개념", topic)); row.add(topic); row.add(forLabel("문항 수", count)); row.add(count); setup.add(row);
        setup.add(available); setup.add(Box.createVerticalStrut(12)); setup.add(start);
        body.add(setup);
        return page("퀴즈 풀기", "개념과 문항 수를 선택해 학습을 시작합니다.", scroll(body));
    }

    private void retry(String id) {
        Question question = quiz.getQuestionsSnapshot().get(id);
        if (question == null || !question.isActive() || quiz.getUnresolved().stream().noneMatch(q -> q.getId().equals(id))) {
            setStatus("현재 미해결 오답이 아닙니다.", false); refresh(); return;
        }
        quizDialog(List.of(question));
    }

    /** A modal session prevents concurrent edits and duplicate submissions. */
    private void quizDialog(List<Question> questions) {
        JDialog dialog = dialog("퀴즈 · " + questions.size() + "문제", "quiz.dialog");
        JPanel shell = new JPanel(new BorderLayout(0, 8)); shell.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel progress = named(heading(""), "quiz.progress");
        JPanel questionPanel = vertical();
        JTextArea feedback = named(area("", 4, false), "quiz.feedback");
        feedback.setBorder(new EmptyBorder(7, 7, 7, 7));
        JScrollPane feedbackScroll = new JScrollPane(feedback);
        feedbackScroll.setPreferredSize(new Dimension(0, 112));
        JPanel footer = new JPanel(new BorderLayout()); footer.add(feedbackScroll, BorderLayout.CENTER);
        JPanel actions = flow(); footer.add(actions, BorderLayout.SOUTH);
        int[] index = {0}; int[] correct = {0}; int[] submitted = {0};
        boolean[] graded = {false}; long[] started = {0};
        ButtonGroup[] choices = {new ButtonGroup()};
        JTextArea[] written = {area("", 2, true)};
        JButton submit = named(new JButton("답안 제출"), "quiz.submit");
        JButton next = named(new JButton("다음 문제"), "quiz.next");
        actions.add(submit); actions.add(next); actions.add(button("종료", "quiz.cancel", dialog::dispose));
        Runnable render = () -> {
            Question q = questions.get(index[0]);
            progress.setText((index[0] + 1) + " / " + questions.size() + "  ·  " + q.getId() + "  ·  " + topicName(q.getTopic()));
            questionPanel.removeAll();
            JTextArea questionText = named(area(q.getContent(), 8, false), "quiz.question");
            questionText.setFont(questionText.getFont().deriveFont(15f));
            JScrollPane qScroll = new JScrollPane(questionText); qScroll.setAlignmentX(Component.LEFT_ALIGNMENT); qScroll.setPreferredSize(new Dimension(580, 190));
            questionPanel.add(qScroll); questionPanel.add(Box.createVerticalStrut(10));
            choices[0] = new ButtonGroup(); written[0] = named(area("", 2, true), "quiz.answer");
            if (q instanceof MultipleChoiceQuestion mcq) {
                for (int i = 0; i < 4; i++) {
                    JRadioButton choice = named(new JRadioButton("<html>" + (i + 1) + ". " + html(mcq.getOptions().get(i)) + "</html>"), "quiz.option." + (i + 1));
                    choice.setActionCommand(String.valueOf(i + 1)); choice.setOpaque(false); choice.setAlignmentX(Component.LEFT_ALIGNMENT);
                    choices[0].add(choice); questionPanel.add(choice);
                }
            } else {
                questionPanel.add(forLabel("단답형 답안", written[0])); questionPanel.add(new JScrollPane(written[0]));
            }
            graded[0] = false; feedback.setText("답안을 선택하거나 입력한 후 제출하세요."); feedback.setForeground(MUTED);
            submit.setEnabled(true); next.setEnabled(false);
            next.setText(index[0] + 1 == questions.size() ? "완료" : "다음 문제");
            questionPanel.revalidate(); questionPanel.repaint();
            started[0] = System.nanoTime();
        };
        submit.addActionListener(e -> {
            if (graded[0]) return;
            Question q = questions.get(index[0]);
            ButtonModel selected = choices[0].getSelection();
            String answer = q instanceof MultipleChoiceQuestion ? selected == null ? "" : selected.getActionCommand() : written[0].getText();
            if (!q.isValidAnswer(answer)) { feedback.setForeground(ERROR); feedback.setText("유효한 답안을 입력하세요. 아직 저장되지 않았습니다."); return; }
            submit.setEnabled(false);
            try {
                long duration = Math.max(0, (System.nanoTime() - started[0]) / 1_000_000_000L);
                Attempt attempt = quiz.submitAnswer(q.getId(), answer, duration);
                graded[0] = true; submitted[0]++; if (attempt.isCorrect()) correct[0]++;
                Enumeration<AbstractButton> buttons = choices[0].getElements();
                while (buttons.hasMoreElements()) buttons.nextElement().setEnabled(false);
                written[0].setEditable(false);
                feedback.setForeground(attempt.isCorrect() ? GOOD : ERROR);
                feedback.setText((attempt.isCorrect() ? "정답입니다." : "오답입니다.") + "\n정답: " + correctAnswer(q)
                        + "\n해설: " + q.getExplanation() + "\n현재 세션: " + correct[0] + "/" + submitted[0] + " · 저장 완료");
                feedback.setCaretPosition(0); next.setEnabled(true);
            } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
                feedback.setForeground(ERROR); feedback.setText("저장 실패: " + ex.getMessage() + "\n기록을 추가하지 않았습니다. 다시 시도할 수 있습니다.");
                submit.setEnabled(true);
            }
        });
        next.addActionListener(e -> {
            if (!graded[0]) return;
            if (index[0] + 1 == questions.size()) dialog.dispose();
            else { index[0]++; render.run(); }
        });
        shell.add(progress, BorderLayout.NORTH); shell.add(scroll(questionPanel), BorderLayout.CENTER); shell.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(shell); dialog.setSize(740, 680); dialog.setLocationRelativeTo(frame);
        render.run(); dialog.setVisible(true);
        setStatus("세션 종료: " + submitted[0] + "/" + questions.size() + "문제 저장 · 정답 " + correct[0] + "건", submitted[0] == questions.size());
        if (submitted[0] < questions.size()) status.setForeground(MUTED);
        refresh();
    }

    private JPanel wrongNotes() {
        List<Question> wrong = quiz.getUnresolved();
        Map<String, Long> counts = new HashMap<>();
        for (Attempt a : quiz.getAttemptsSnapshot()) if (!a.isCorrect()) counts.merge(a.getQuestionId(), 1L, Long::sum);
        JTable table = table("wrong.table", "ID", "개념", "누적 오답", "문제 내용");
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        for (Question q : wrong) model.addRow(new Object[]{q.getId(), topicName(q.getTopic()), counts.getOrDefault(q.getId(), 0L), preview(q.getContent())});
        JPanel panel = new JPanel(new BorderLayout(0, 12)); panel.setOpaque(false);
        panel.add(label(wrong.isEmpty() ? "현재 미해결 오답이 없습니다." : "미해결 오답 " + wrong.size() + "개"), BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = flow();
        JButton retry = button("선택한 문제 재도전", "wrong.retry", () -> {
            String id = selectedId(table); if (id != null) retry(id); else setStatus("문제를 선택하세요.", false);
        });
        retry.setEnabled(!wrong.isEmpty()); actions.add(retry); panel.add(actions, BorderLayout.SOUTH);
        return page("오답노트", "가장 최근 풀이가 오답인 활성 문제입니다. 정답으로 해결해도 이전 이력은 보존됩니다.", panel);
    }

    private List<AnalyticsService.ReviewItem> recommendations() {
        return analytics.recommend(quiz.getQuestionsSnapshot(), quiz.getAttemptsSnapshot(), 3);
    }

    private JPanel recommendationPage() {
        JPanel body = vertical();
        List<AnalyticsService.ReviewItem> items = recommendations();
        if (items.isEmpty()) { JPanel empty = card(); empty.add(label("추천할 미해결 오답이 없습니다.")); body.add(empty); }
        for (int i = 0; i < items.size(); i++) {
            AnalyticsService.ReviewItem item = items.get(i);
            Question q = quiz.getQuestionsSnapshot().get(item.questionId());
            JPanel card = card();
            card.add(heading((i + 1) + "위  ·  " + item.questionId() + "  ·  " + topicName(item.topic())));
            card.add(label("누적 오답 " + item.wrongCount() + "회  |  최근 오답(UTC) " + item.latestWrongAt()));
            JTextArea text = area(q.getContent(), 3, false); JScrollPane textScroll = new JScrollPane(text); textScroll.setAlignmentX(Component.LEFT_ALIGNMENT); card.add(textScroll);
            card.add(button("이 문제 재도전", "recommend.retry." + item.questionId(), () -> retry(item.questionId())));
            body.add(card); body.add(Box.createVerticalStrut(12));
        }
        return page("맞춤형 복습 추천", "누적 오답 횟수 → 최근 오답 시각 → 문제 ID 순으로 최대 3개를 추천합니다.", scroll(body));
    }

    private void setStatus(String text, boolean success) { status.setForeground(success ? GOOD : ERROR); status.setText(text); status.setToolTipText(text); }
    private Question selectedQuestion(JTable table) { String id = selectedId(table); return id == null ? null : quiz.getQuestionsSnapshot().get(id); }
    private static String selectedId(JTable table) {
        int row = table.getSelectedRow(); return row < 0 ? null : table.getModel().getValueAt(table.convertRowIndexToModel(row), 0).toString();
    }
    private static String questionDetail(Question q) {
        StringBuilder text = new StringBuilder(q.getId() + " · " + topicName(q.getTopic()) + "\n" + q.getContent() + "\n");
        if (q instanceof MultipleChoiceQuestion mcq) for (int i = 0; i < 4; i++) text.append(i + 1).append(". ").append(mcq.getOptions().get(i)).append('\n');
        return text.append("정답: ").append(correctAnswer(q)).append("\n해설: ").append(q.getExplanation()).append("\n출처: ").append(q.getSource()).toString();
    }
    private static String correctAnswer(Question q) { return q instanceof MultipleChoiceQuestion mcq ? String.valueOf(mcq.getCorrectIndex()) : ((ShortAnswerQuestion) q).getCorrectAnswer(); }
    private static String preview(String s) { return s.replace('\n', ' '); }
    private static String percent(AnalyticsService.Summary s) { return s.accuracyPercent().isPresent() ? String.format(Locale.ROOT, "%.1f%%", s.accuracyPercent().getAsDouble()) : "N/A"; }
    private static String topicName(String code) { int i = List.of(CODES).indexOf(code); return i < 0 ? code : TOPICS[i]; }
    private static JComboBox<String> topicBox(boolean all) {
        List<String> values = new ArrayList<>(); if (all) values.add("전체 개념");
        for (int i = 0; i < CODES.length; i++) values.add(TOPICS[i] + " (" + CODES[i] + ")");
        return new JComboBox<>(values.toArray(String[]::new));
    }
    private static String topicCode(JComboBox<String> box, boolean all) { int i = box.getSelectedIndex() - (all ? 1 : 0); return i < 0 ? null : CODES[i]; }
    private JDialog dialog(String title, String name) {
        JDialog d = new JDialog(frame, title, true); d.setName(name); d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.setMinimumSize(new Dimension(540, 470)); return d;
    }
    private static JPanel page(String title, String subtitle, Component main) {
        JPanel p = new JPanel(new BorderLayout(0, 14)); p.setBackground(BG); p.setBorder(new EmptyBorder(21, 22, 12, 22));
        JPanel header = vertical(); JLabel h = heading(title); h.setFont(h.getFont().deriveFont(Font.BOLD, 24f)); header.add(h);
        JLabel sub = label(subtitle); sub.setForeground(MUTED); header.add(Box.createVerticalStrut(5)); header.add(sub);
        p.add(header, BorderLayout.NORTH); p.add(main, BorderLayout.CENTER); return p;
    }
    private static JPanel vertical() { JPanel p = new JPanel(); p.setOpaque(false); p.setAlignmentX(Component.LEFT_ALIGNMENT); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); return p; }
    private static JPanel card() {
        JPanel p = vertical(); p.setOpaque(true); p.setBackground(Color.WHITE); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), new EmptyBorder(13, 15, 13, 15))); p.setAlignmentX(Component.LEFT_ALIGNMENT); return p;
    }
    private static JPanel flow() { JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4)); p.setOpaque(false); return p; }
    private static JPanel whiteRow() { JPanel p = flow(); p.setAlignmentX(Component.LEFT_ALIGNMENT); return p; }
    private static JScrollPane scroll(Component c) { JScrollPane pane = new JScrollPane(c); pane.setBorder(null); pane.setAlignmentX(Component.LEFT_ALIGNMENT); pane.getViewport().setOpaque(false); pane.setOpaque(false); pane.getVerticalScrollBar().setUnitIncrement(20); return pane; }
    private static JLabel label(String value) { JLabel l = new JLabel(value); l.putClientProperty("html.disable", true); l.setForeground(INK); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l; }
    private static JLabel heading(String value) { JLabel l = label(value); l.setFont(l.getFont().deriveFont(Font.BOLD, 17f)); return l; }
    private static JLabel forLabel(String text, JComponent target) { JLabel l = label(text); l.setLabelFor(target); target.getAccessibleContext().setAccessibleName(text); return l; }
    private static JTextArea area(String value, int rows, boolean editable) {
        JTextArea a = new JTextArea(value, rows, 30); a.setLineWrap(true); a.setWrapStyleWord(true); a.setEditable(editable); a.setMargin(new Insets(5, 7, 5, 7)); a.setCaretPosition(0); return a;
    }
    private static <T extends JComponent> T named(T c, String name) { c.setName(name); return c; }
    private static JButton button(String title, String name, Runnable action) {
        JButton b = named(new JButton(title), name);
        boolean primary = name.contains("retry") || name.endsWith(".save") || name.endsWith(".start") || name.endsWith(".add") || name.endsWith(".search");
        b.setForeground(primary ? Color.WHITE : INK);
        b.setBackground(primary ? ACCENT : Color.WHITE);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary ? ACCENT : LINE), new EmptyBorder(7, 12, 7, 12)));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addActionListener(e -> action.run()); return b;
    }
    private static JTable table(String name, String... headers) {
        DefaultTableModel model = new DefaultTableModel(headers, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable t = named(new JTable(model), name); t.setRowHeight(27); t.setAutoCreateRowSorter(true); t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); t.setFillsViewportHeight(true); return t;
    }
    private static void addField(JPanel form, int row, String caption, JComponent field) {
        GridBagConstraints left = new GridBagConstraints(); left.gridx = 0; left.gridy = row; left.anchor = GridBagConstraints.NORTHWEST; left.insets = new Insets(5, 4, 5, 10);
        JComponent target = field;
        if (field instanceof JScrollPane pane && pane.getViewport().getView() instanceof JComponent view) target = view;
        form.add(forLabel(caption, target), left);
        GridBagConstraints right = new GridBagConstraints(); right.gridx = 1; right.gridy = row; right.weightx = 1; right.fill = GridBagConstraints.HORIZONTAL; right.insets = new Insets(5, 0, 5, 4);
        form.add(field, right);
    }
    private static String html(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>"); }
}
