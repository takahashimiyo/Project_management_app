import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Properties;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

// Local development only. Never print passwords; hash output is consumed by the script.
class DevCredentials {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Expected mode and local file");
        Path file = Path.of(args[1]);
        String[] users = {"admin", "staff01", "staff02"};
        if (args[0].equals("generate")) {
            SecureRandom random = new SecureRandom();
            Properties values = new Properties();
            for (String user : users) {
                byte[] bytes = new byte[24];
                random.nextBytes(bytes);
                values.setProperty(user, Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
            }
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
                values.store(out, "Local development credentials; never commit or reuse in production");
            }
        } else if (args[0].equals("hash")) {
            Properties values = new Properties();
            try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { values.load(in); }
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
            for (String user : users) {
                String password = values.getProperty(user);
                if (password == null || password.isBlank()) throw new IllegalStateException("Missing development credential");
                System.out.println(encoder.encode(password));
            }
        } else throw new IllegalArgumentException("Unknown mode");
    }
}
