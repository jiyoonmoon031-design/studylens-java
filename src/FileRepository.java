import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** UTF-8 TSV 영속성 및 원자적 파일 교체 계약. */
public class FileRepository {
    private final Path dataDir;
    public FileRepository(Path dataDir) { this.dataDir = Objects.requireNonNull(dataDir); }
    public Path getDataDir() { return dataDir; }

    public void initialize(Path questionSeed, Path attemptSeed) throws IOException {
        throw new UnsupportedOperationException("TODO: F08 initialization; null attemptSeed = live empty history");
    }
    public Map<String, Question> loadQuestions() throws IOException { throw new UnsupportedOperationException("TODO: F08 questions load"); }
    public List<Attempt> loadAttempts(Map<String, Question> questions) throws IOException { throw new UnsupportedOperationException("TODO: F08 attempts load"); }
    public void saveQuestions(Map<String, Question> questions) throws IOException { throw new UnsupportedOperationException("TODO: F08 safe questions save"); }
    public void saveAttempts(List<Attempt> attempts) throws IOException { throw new UnsupportedOperationException("TODO: F08 safe attempts save"); }
    public String encodeField(String field) { throw new UnsupportedOperationException("TODO: TSV encoder"); }
    public String decodeField(String field) { throw new UnsupportedOperationException("TODO: TSV decoder"); }
}
