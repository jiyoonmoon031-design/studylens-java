import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** 자체 제작 코드형 문제의 실행 결과 검증. 실제 문제 코드와 동일한 스니펫을 사용한다. */
@SuppressWarnings("try")
public final class Stage06CodeTest {
    @FunctionalInterface
    private interface Code { void run() throws Exception; }
    private static int passed;
    private static Map<String, Question> questions;
    // 문항 코드와 검증 스니펫이 나중에 서로 달라지는 것을 탐지한다.
    private static final Map<String, String> CONTENT_SHA = Map.ofEntries(
            Map.entry("Q002", "4562c5613cc6854cd4909dc10def20d6f1391d9ee3a446d4c4ec6a4d4725e8f8"),
            Map.entry("Q003", "c424ef3fbabdcba2f0a17d6ed902c1b172cc244685ed53ce874756bf2569fb35"),
            Map.entry("Q004", "4c3f7833eb3c7bddc579bbff8c09cba72251c3f05656795bbc090d72633cbf21"),
            Map.entry("Q005", "46aa67cee331e3702c10f7c997c83ede5d6ebec2b69942f32bb5168559b3cba2"),
            Map.entry("Q006", "f3d8bfa82ea72b3d9fe043ec42ee99f06bb683bee35176ffd5537a661e4560c3"),
            Map.entry("Q007", "98914f5551d8c9abe45200d826ec338c70f850f91fae287a032d411a042be892"),
            Map.entry("Q009", "bf2a467704737ede4b98695ad2773321481b1225033d6e27e60832f4fcd7fa18"),
            Map.entry("Q010", "499c12dd3c9a17de85dc46e56a1661d787e38d37122275d7f9fdc1697b559346"),
            Map.entry("Q012", "d19cdb0b21893db4425d66973c58921f5a693a904c5c19ff030268c811afcbf0"),
            Map.entry("Q013", "86e9dd453dbd95380bcafd93ecc2bbd6f18aa2741a5ef34839f767d916d8d619"),
            Map.entry("Q014", "a07dfaf193cc8ac42e65904dbb363479f17908b5ca03a9e9f39d3b002549beed"),
            Map.entry("Q015", "7247c8cfffd874fffef1d243b0ab44b8e52cd304d28dc01a896f619fe673a120"),
            Map.entry("Q016", "723ec10ca2ee1c9479bd433dd70851152cb03ba7982b1e5758fec24fe3289be4"),
            Map.entry("Q017", "060db300195cb6c7bdf5d606f7b0d577db02f17abfdc4176704091563b7787c0"),
            Map.entry("Q019", "abb566b065dddd53664373a314011265ec97728c89fe4ed892181df7848d7648"),
            Map.entry("Q020", "8ef1bb7ab17efed4c18a55f34c68e9cdf12f173864ae325746eecf624bae27f9"),
            Map.entry("Q023", "6e0b8ec81af046fd4568baa0cffbc8314648d4b0a16af728e5bbe65860d84202"),
            Map.entry("Q024", "2e3f0eec24049c3e90e044276cf5d94a5aa8352f452553d04df2189d76f8b1da"),
            Map.entry("Q025", "2cb217a1df9460af66e21f72ab452b8b008fed3c6f91717bb11f4714197e50aa"),
            Map.entry("Q027", "c448e7a23e56cee8106761134507062d7fedb5423fceca819e137b4ead83f7f2"),
            Map.entry("Q029", "605121a544f7f8c08e74509ed3aab4e286ca48e14a8a0ba192533e579841f959"),
            Map.entry("Q030", "a43ae912319dee5d1cc90d94fb96c9a8ff1762f2546092bf3d7774822b2ef384"),
            Map.entry("Q033", "19d871e1c26d9388b57985df51d173366489b63a04724398790a3fd377e0bffb"),
            Map.entry("Q034", "ebc062b041ed5eccede7aaf4ccdf3e79dec2156e64ba3c69f13413c88bad1c86"),
            Map.entry("Q037", "5e036af38f2531afde0591325c7f5bf32de595b8d92af4c3b777d936e48b1167"),
            Map.entry("Q039", "5c0a61845b03a6f84eeeebeac0c98ffa42dcd898ff0ccd324b872a851624bc33"),
            Map.entry("Q040", "942b9061550aaa1db6ff704d20b0f538f19f1ec663cef21eaddd42d8411bae7c"),
            Map.entry("Q043", "437b9ddd7deaa7cc034306b0fd31ee0dd9e875703ec7a4d61f4a92b70f79f82b"),
            Map.entry("Q044", "0d759f88aea5216b5234b2e293eb95e6ec194617c2f62dfaeb26747b0938f642"),
            Map.entry("Q045", "3ef9c237c76ffb8bb6df34a24f97e6a71754cd2a458f8e1f678dc422964623f4"),
            Map.entry("Q047", "0c00b2aeb512a61973c154c572bea3c4f7d5e9934eab03d525cd0fb1dcde8849"),
            Map.entry("Q049", "e12ecf20b0a0fcc46f46d82729f2d1c6089dc58b09ce8d56242e7eeede8f8c09"),
            Map.entry("Q050", "47469cb5ac6d936f79c5e4984b3eb47f38e20cc01290335a8327f72ac00cf4cf"),
            Map.entry("Q053", "c91bce81c8126402e6a020e8f81dd2dd1178bf3b762d347a7ed20087c6ec6481"),
            Map.entry("Q054", "a60b99e867ca644c0e762d2e0114be0ebd50eb91e739f2daa39ebf8c5beebc77"),
            Map.entry("Q057", "f2a9fe3c7eae3ae4cdbd99d70012447bf96eb6ce85d9ccd10032977f65909434"),
            Map.entry("Q059", "f8fd02c10c257e766d9f30680351fd1d0404e63e396ba0f011ad42ecb477c998"),
            Map.entry("Q060", "6d3cfe9a356928d9fcd5715a808e28184a1ee92e5c3922c46d1e2a3092951e22"));

    private static void check(String id, String expected, Code code) throws Exception {
        Question question = questions.get(id);
        if (question == null) throw new AssertionError("Missing question: " + id);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(question.getContent().getBytes(StandardCharsets.UTF_8)));
        if (!hash.equals(CONTENT_SHA.get(id))) throw new AssertionError(id + ": question content changed; review test snippet");
        String storedAnswer = question instanceof MultipleChoiceQuestion mcq
                ? mcq.getOptions().get(mcq.getCorrectIndex() - 1)
                : ((ShortAnswerQuestion) question).getCorrectAnswer();
        if (!storedAnswer.equals(expected)) throw new AssertionError(id + ": seed answer differs from expected output");
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            try { code.run(); } finally { System.setOut(original); }
        }
        String actual = bytes.toString(StandardCharsets.UTF_8);
        if (!actual.equals(expected)) throw new AssertionError(id + ": expected=" + expected + ", actual=" + actual);
        passed++;
        System.out.println("PASS " + id + " code output");
    }

    public static void main(String[] args) throws Exception {
        questions = new FileRepository(Path.of("data")).loadQuestions();
        check("Q002", "3", () -> {
            System.out.print(7 / 2);
        });
        check("Q003", "15", () -> {
            System.out.print(2 + 3 * 4 + 7 % 3);
        });
        check("Q004", "false", () -> {
            int a = 0;
            System.out.print(a != 0 && 10 / a > 1);
        });
        check("Q005", "B", () -> {
            int score = 75;
            if (score >= 90) System.out.print("A");
            else if (score >= 70) System.out.print("B");
            else System.out.print("C");
        });
        check("Q006", "2.5", () -> {
            System.out.print((double) 5 / 2);
        });
        check("Q007", "5 8", () -> {
            int x = 3;
            int y = x++ + ++x;
            System.out.print(x + " " + y);
        });
        check("Q009", "12", () -> {
            System.out.print("" + 1 + 2);
        });
        check("Q010", "-128", () -> {
            System.out.print((byte) 128);
        });
        check("Q012", "6", () -> {
            int sum = 0;
            for (int i = 1; i <= 3; i++) sum += i;
            System.out.print(sum);
        });
        check("Q013", "8", () -> {
            int sum = 0;
            for (int i = 1; i <= 4; i++) {
                if (i == 2) continue;
                sum += i;
            }
            System.out.print(sum);
        });
        check("Q014", "1", () -> {
            int n = 0;
            do { n++; } while (n < 0);
            System.out.print(n);
        });
        check("Q015", "3", () -> {
            int[][] a = {{1, 2}, {3, 4, 5}};
            System.out.print(a[1].length);
        });
        check("Q016", "1", () -> {
            int[] a = {1, 2};
            for (int n : a) n += 10;
            System.out.print(a[0]);
        });
        check("Q017", "6", () -> {
            int count = 0;
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 4; j++) {
                    if (j == 2) break;
                    count++;
                }
            }
            System.out.print(count);
        });
        check("Q019", "9", () -> {
            int[] a = {2, 4};
            int[] b = a;
            b[0] = 9;
            System.out.print(a[0]);
        });
        check("Q020", "6", () -> {
            int count = 0;
            for (int i = 0; i < 4; i++) {
                for (int k = 0; k < i; k++) count++;
            }
            System.out.print(count);
        });
        check("Q023", "7", () -> {
            class Box {
                private int n;
                Box(int n) { this.n = n; }
                int get() { return n; }
            }
            System.out.print(new Box(7).get());
        });
        check("Q024", "2", () -> {
            class Counter {
                static int count = 0;
                Counter() { count++; }
            }
            new Counter();
            new Counter();
            System.out.print(Counter.count);
        });
        check("Q025", "int", () -> {
            class Picker {
                String kind(int x) { return "int"; }
                String kind(double x) { return "double"; }
            }
            System.out.print(new Picker().kind(4));
        });
        check("Q027", "8", () -> {
            class Cell {
                int n;
                Cell(int n) { this.n = n; }
            }
            class Editor {
                void change(Cell c) { c.n = 8; c = new Cell(9); }
            }
            Cell x = new Cell(2);
            new Editor().change(x);
            System.out.print(x.n);
        });
        check("Q029", "4", () -> {
            class Item {
                int n;
                Item() { this(4); }
                Item(int n) { this.n = n; }
            }
            System.out.print(new Item().n);
        });
        check("Q030", "3", () -> {
            class Meter { int value = 1; }
            final Meter m = new Meter();
            m.value += 2;
            System.out.print(m.value);
        });
        check("Q033", "child", () -> {
            class Parent { String name() { return "parent"; } }
            class Child extends Parent {
                @Override String name() { return "child"; }
            }
            Parent p = new Child();
            System.out.print(p.name());
        });
        check("Q034", "PC", () -> {
            class P { P() { System.out.print("P"); } }
            class C extends P { C() { System.out.print("C"); } }
            new C();
        });
        check("Q037", "1 2", () -> {
            class Base { int n = 1; int value() { return n; } }
            class Sub extends Base {
                int n = 2;
                @Override int value() { return n; }
            }
            Base b = new Sub();
            System.out.print(b.n + " " + b.value());
        });
        check("Q039", "true", () -> {
            class Base {}
            class Sub extends Base {}
            Object x = new Sub();
            System.out.print(x instanceof Base);
        });
        check("Q040", "Base", () -> {
            class Base {}
            class Sub extends Base {}
            class Printer {
                String name(Base x) { return "Base"; }
                String name(Sub x) { return "Sub"; }
            }
            Base x = new Sub();
            System.out.print(new Printer().name(x));
        });
        check("Q043", "B", () -> {
            ArrayList<String> list = new ArrayList<>(List.of("A", "B", "C"));
            list.remove(0);
            System.out.print(list.get(0));
        });
        check("Q044", "1 3", () -> {
            HashMap<String, Integer> m = new HashMap<>();
            m.put("Q1", 1);
            m.put("Q1", 3);
            System.out.print(m.size() + " " + m.get("Q1"));
        });
        check("Q045", "false 1", () -> {
            HashSet<String> s = new HashSet<>();
            s.add("Java");
            System.out.print(s.add("Java") + " " + s.size());
        });
        check("Q047", "[30]", () -> {
            ArrayList<Integer> xs = new ArrayList<>(List.of(1, 20, 30));
            xs.remove(1);
            xs.remove(Integer.valueOf(1));
            System.out.print(xs);
        });
        check("Q049", "0", () -> {
            HashMap<String, Integer> m = new HashMap<>();
            System.out.print(m.getOrDefault("OOP", 0));
        });
        check("Q050", "[7, 4, 2]", () -> {
            ArrayList<Integer> xs = new ArrayList<>(List.of(4, 2, 7));
            xs.sort(Comparator.reverseOrder());
            System.out.print(xs);
        });
        check("Q053", "error", () -> {
            try {
                System.out.print(Integer.parseInt("abc"));
            } catch (NumberFormatException e) {
                System.out.print("error");
            }
        });
        check("Q054", "CF", () -> {
            int zero = 0;
            try {
                System.out.print(9 / zero);
            } catch (ArithmeticException e) {
                System.out.print("C");
            } finally {
                System.out.print("F");
            }
        });
        check("Q057", "TBA", () -> {
            class R implements AutoCloseable {
                final String name;
                R(String name) { this.name = name; }
                public void close() { System.out.print(name); }
            }
            try (R a = new R("A"); R b = new R("B")) {
                System.out.print("T");
            }
        });
        check("Q059", "2", () -> {
            try (BufferedReader r = new BufferedReader(new StringReader("A\nBC"))) {
                r.readLine();
                System.out.print(r.readLine().length());
            }
        });
        check("Q060", "한글", () -> {
            Path p = Files.createTempFile("study-", ".txt");
            try {
                Files.writeString(p, "한글", StandardCharsets.UTF_8);
                System.out.print(Files.readString(p, StandardCharsets.UTF_8));
            } finally {
                Files.deleteIfExists(p);
            }
        });
        System.out.printf("Stage 06 code questions: %d passed, 0 failed%n", passed);
    }
}
