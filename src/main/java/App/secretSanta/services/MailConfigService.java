package App.secretSanta.services;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class MailConfigService {

    private static final Path CONFIG_FILE = Paths.get(System.getProperty("user.dir"), "mail-config.properties");

    private String email = "";
    private String appPassword = "";

    public MailConfigService() {
        load();
    }

    public boolean isConfigured() {
        return !email.isBlank() && !appPassword.isBlank();
    }

    public String getEmail() {
        return email;
    }

    public String getAppPassword() {
        return appPassword;
    }

    public void save(String email, String appPassword) throws IOException {
        this.email = email.trim();
        this.appPassword = appPassword.trim();

        Properties props = new Properties();
        props.setProperty("mail.email", this.email);
        props.setProperty("mail.password", this.appPassword);

        try (OutputStream out = Files.newOutputStream(CONFIG_FILE)) {
            props.store(out, "Secret Santa Mail Configuration");
        }
    }

    public void reset() throws IOException {
        this.email = "";
        this.appPassword = "";
        Files.deleteIfExists(CONFIG_FILE);
    }

    private void load() {
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                Properties props = new Properties();
                props.load(in);
                this.email = props.getProperty("mail.email", "");
                this.appPassword = props.getProperty("mail.password", "");
            } catch (IOException ignored) {
            }
        }
    }
}
