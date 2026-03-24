package App.secretSanta;

import App.secretSanta.model.Participant;
import App.secretSanta.services.EmailService;
import App.secretSanta.services.MailConfigService;
import App.secretSanta.services.SecretSantaService;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SecretSantaApp extends Application {

    private static final String RED = "#e74c3c";
    private static final String GREEN = "#2ecc71";

    private final List<Participant> participants = new ArrayList<>();
    private final MailConfigService mailConfig = new MailConfigService();
    private final EmailService emailService = new EmailService(mailConfig);
    private final SecretSantaService santaService = new SecretSantaService(emailService);

    private VBox participantsBox;
    private Region mailStatusDot;
    private Label mailStatusText;
    private Button mailConfigBtn;
    private Label feedbackLabel;
    private Label countLabel;
    private Button drawButton;
    private Button addBtn;
    private TextField nameField;
    private TextField emailField;

    private Image appIcon;

    @Override
    public void start(Stage stage) {
        appIcon = loadAppIcon();

        VBox root = new VBox(16);
        root.setPadding(new Insets(30));

        root.getChildren().addAll(
                buildHeader(),
                buildMailStatusBar(),
                buildFeedback(),
                buildAddForm(),
                buildParticipantCard(),
                buildDrawButton()
        );

        updateMailStatus();
        refreshList();

        Scene scene = new Scene(root, 650, 780);
        scene.setFill(Color.web("#1a1a2e"));
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        stage.setTitle("Secret Santa");
        stage.getIcons().add(appIcon);
        stage.setScene(scene);
        stage.setMinWidth(500);
        stage.setMinHeight(600);
        stage.show();
    }

    // ========== ICON ==========

    private Image loadAppIcon() {
        var url = getClass().getResource("/santaclaus.png");
        if (url != null) {
            return new Image(url.toExternalForm());
        }
        // Fallback: icona generata
        int s = 64;
        Canvas c = new Canvas(s, s);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(Color.web("#1a1a2e"));
        g.fillRoundRect(0, 0, s, s, 14, 14);
        g.setFill(Color.web("#2ecc71"));
        g.fillPolygon(new double[]{32, 22, 42}, new double[]{12, 26, 26}, 3);
        g.fillPolygon(new double[]{32, 18, 46}, new double[]{20, 38, 38}, 3);
        g.fillPolygon(new double[]{32, 14, 50}, new double[]{30, 50, 50}, 3);
        g.setFill(Color.web("#8B4513"));
        g.fillRect(28, 50, 8, 8);
        g.setFill(Color.web("#f1c40f"));
        g.fillOval(28, 6, 8, 8);
        SnapshotParameters sp = new SnapshotParameters();
        sp.setFill(Color.TRANSPARENT);
        return c.snapshot(sp, null);
    }

    // ========== UI BUILDERS ==========

    private VBox buildHeader() {
        Label icon = new Label("\uD83C\uDF84");
        icon.setStyle("-fx-font-size: 42;");

        Label title = new Label("Secret Santa");
        title.getStyleClass().add("title");

        Label subtitle = new Label("Aggiungi i partecipanti e lancia il sorteggio!");
        subtitle.getStyleClass().add("subtitle");

        VBox box = new VBox(4, icon, title, subtitle);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private HBox buildMailStatusBar() {
        mailStatusDot = new Region();
        mailStatusDot.setPrefSize(8, 8);
        mailStatusDot.setMaxSize(8, 8);

        mailStatusText = new Label();

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        mailConfigBtn = new Button();
        mailConfigBtn.getStyleClass().add("btn-link");
        mailConfigBtn.setOnAction(e -> openSettings());

        HBox bar = new HBox(8, mailStatusDot, mailStatusText, spacer, mailConfigBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private Label buildFeedback() {
        feedbackLabel = new Label();
        feedbackLabel.setMaxWidth(Double.MAX_VALUE);
        feedbackLabel.setWrapText(true);
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false);
        return feedbackLabel;
    }

    private VBox buildAddForm() {
        Label heading = new Label("\uD83C\uDF81 Aggiungi Partecipante");
        heading.getStyleClass().add("heading-green");

        nameField = new TextField();
        nameField.setPromptText("Nome (es. Mario)");
        nameField.getStyleClass().add("dark-input");
        nameField.setOnAction(e -> emailField.requestFocus());
        HBox.setHgrow(nameField, Priority.SOMETIMES);

        emailField = new TextField();
        emailField.setPromptText("Email (es. mario@email.com)");
        emailField.getStyleClass().add("dark-input");
        emailField.setOnAction(e -> addParticipant());
        HBox.setHgrow(emailField, Priority.ALWAYS);

        addBtn = new Button("Aggiungi");
        addBtn.getStyleClass().add("btn-green");
        addBtn.setOnAction(e -> addParticipant());

        HBox form = new HBox(10, nameField, emailField, addBtn);
        form.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(14, heading, form);
        card.getStyleClass().add("card");
        return card;
    }

    private VBox buildParticipantCard() {
        Label heading = new Label("\uD83C\uDF85 Partecipanti");
        heading.getStyleClass().add("heading-green");

        countLabel = new Label();
        countLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 13;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox headerRow = new HBox(8, heading, countLabel, spacer);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        participantsBox = new VBox(6);

        ScrollPane scroll = new ScrollPane(participantsBox);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-dark");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button clearBtn = new Button("Svuota lista");
        clearBtn.getStyleClass().add("btn-clear");
        clearBtn.setOnAction(e -> clearAll());

        HBox footer = new HBox(clearBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(12, headerRow, scroll, footer);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    private Button buildDrawButton() {
        drawButton = new Button("\uD83C\uDF84 Sorteggia e Invia Email!");
        drawButton.getStyleClass().add("btn-draw");
        drawButton.setMaxWidth(Double.MAX_VALUE);
        drawButton.setOnAction(e -> doDraw());
        return drawButton;
    }

    // ========== ACTIONS ==========

    private void addParticipant() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();

        if (name.isEmpty() || email.isEmpty()) {
            showFeedback("Nome e email sono obbligatori!", false);
            return;
        }

        boolean dup = participants.stream()
                .anyMatch(p -> p.name().equalsIgnoreCase(name) || p.email().equalsIgnoreCase(email));
        if (dup) {
            showFeedback("Partecipante o email gia' presente!", false);
            return;
        }

        participants.add(new Participant(name, email));
        nameField.clear();
        emailField.clear();
        nameField.requestFocus();
        showFeedback(name + " aggiunto!", true);
        refreshList();
    }

    private void removeParticipant(int index) {
        if (index >= 0 && index < participants.size()) {
            String name = participants.remove(index).name();
            showFeedback(name + " rimosso!", true);
            refreshList();
        }
    }

    private void clearAll() {
        if (participants.isEmpty()) return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Tutti i partecipanti verranno rimossi.", ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Conferma");
        alert.setHeaderText("Svuotare la lista?");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            participants.clear();
            showFeedback("Lista svuotata!", true);
            refreshList();
        }
    }

    private void doDraw() {
        if (!mailConfig.isConfigured()) {
            showFeedback("Configura prima le credenziali Gmail nelle Impostazioni!", false);
            return;
        }
        if (participants.size() < 2) {
            showFeedback("Servono almeno 2 partecipanti!", false);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Verranno inviate " + participants.size() + " email.", ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Conferma sorteggio");
        confirm.setHeaderText("Avviare il sorteggio e inviare le email?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) return;

        drawButton.setDisable(true);
        showFeedback("Invio in corso...", true);

        List<Participant> toSend = new ArrayList<>(participants);

        Task<Map<String, String>> task = new Task<>() {
            @Override
            protected Map<String, String> call() throws Exception {
                return santaService.assignAndSend(toSend,
                        msg -> Platform.runLater(() -> showFeedback(msg, true)));
            }
        };

        task.setOnSucceeded(e -> {
            drawButton.setDisable(false);
            int count = task.getValue().size();
            showFeedback("Sorteggio completato! " + count + " email inviate!", true);
        });

        task.setOnFailed(e -> {
            drawButton.setDisable(false);
            Throwable ex = task.getException();
            showFeedback("Errore: " + ex.getMessage(), false);
        });

        Thread thread = new Thread(task, "email-sender");
        thread.setDaemon(true);
        thread.start();
    }

    // ========== SETTINGS ==========

    private void openSettings() {
        Stage settings = new Stage();
        settings.initModality(Modality.APPLICATION_MODAL);
        settings.setTitle("Impostazioni Email");
        settings.getIcons().add(appIcon);
        settings.setResizable(false);

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #1a1a2e, #16213e, #0f3460);");

        // Title
        Label title = new Label("\u2699 Impostazioni Email");
        title.setStyle("-fx-text-fill: " + GREEN + "; -fx-font-size: 22; -fx-font-weight: bold;");

        // Guide
        Label guideTitle = new Label("Come ottenere la Password per le App:");
        guideTitle.setStyle("-fx-text-fill: #f39c12; -fx-font-size: 14; -fx-font-weight: bold;");

        String[] steps = {
                "1.  Attiva la Verifica in due passaggi su Google",
                "2.  Vai su myaccount.google.com/apppasswords",
                "3.  Scrivi 'Secret Santa' come nome app e clicca Crea",
                "4.  Copia la password di 16 caratteri generata",
                "5.  Incollala nel campo qui sotto"
        };

        VBox stepsBox = new VBox(4);
        for (String step : steps) {
            Label l = new Label(step);
            l.setStyle("-fx-text-fill: #c0c0c0; -fx-font-size: 13;");
            l.setWrapText(true);
            stepsBox.getChildren().add(l);
        }

        Hyperlink link = new Hyperlink("\u27A1 Apri pagina Password per le App di Google");
        link.setStyle("-fx-text-fill: #3498db; -fx-font-size: 13; -fx-border-color: transparent;");
        link.setOnAction(e -> {
            try {
                java.awt.Desktop.getDesktop().browse(new java.net.URI("https://myaccount.google.com/apppasswords"));
            } catch (Exception ignored) {}
        });

        // Note
        Label note = new Label("Nota: la password per le app e' diversa dalla tua password Google. "
                + "Puoi revocarla in qualsiasi momento.");
        note.setWrapText(true);
        note.setStyle("-fx-text-fill: #f39c12; -fx-font-size: 12; -fx-background-color: #3a2a10; "
                + "-fx-border-color: #5a4a20; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10;");

        // Separator
        Region sep = new Region();
        sep.setStyle("-fx-border-color: #2a3a50; -fx-border-width: 1 0 0 0;");
        sep.setPrefHeight(1);

        // Form
        Label emailLabel = new Label("Email Gmail");
        emailLabel.setStyle("-fx-text-fill: #ccc; -fx-font-size: 13; -fx-font-weight: bold;");

        TextField emailInput = new TextField(mailConfig.getEmail());
        emailInput.setPromptText("la-tua-email@gmail.com");
        emailInput.getStyleClass().add("dark-input");

        Label pwLabel = new Label("Password per le App (16 caratteri)");
        pwLabel.setStyle("-fx-text-fill: #ccc; -fx-font-size: 13; -fx-font-weight: bold;");

        PasswordField pwHidden = new PasswordField();
        pwHidden.setPromptText("abcdefghijklmnop");
        pwHidden.getStyleClass().add("dark-input");
        HBox.setHgrow(pwHidden, Priority.ALWAYS);

        TextField pwVisible = new TextField();
        pwVisible.setPromptText("abcdefghijklmnop");
        pwVisible.getStyleClass().add("dark-input");
        pwVisible.setVisible(false);
        pwVisible.setManaged(false);
        HBox.setHgrow(pwVisible, Priority.ALWAYS);

        pwHidden.textProperty().bindBidirectional(pwVisible.textProperty());

        Button toggleBtn = new Button("\uD83D\uDC41");
        toggleBtn.getStyleClass().add("btn-toggle");
        toggleBtn.setOnAction(e -> {
            if (pwHidden.isVisible()) {
                pwHidden.setVisible(false);
                pwHidden.setManaged(false);
                pwVisible.setVisible(true);
                pwVisible.setManaged(true);
                toggleBtn.setText("\uD83D\uDD12");
            } else {
                pwVisible.setVisible(false);
                pwVisible.setManaged(false);
                pwHidden.setVisible(true);
                pwHidden.setManaged(true);
                toggleBtn.setText("\uD83D\uDC41");
            }
        });

        Button stripBtn = new Button("Rimuovi spazi");
        stripBtn.getStyleClass().add("btn-strip");
        stripBtn.setVisible(false);
        stripBtn.setManaged(false);

        pwHidden.textProperty().addListener((o, old, val) -> {
            boolean show = val != null && val.contains(" ");
            stripBtn.setVisible(show);
            stripBtn.setManaged(show);
        });

        stripBtn.setOnAction(e -> pwHidden.setText(pwHidden.getText().replace(" ", "")));

        HBox pwRow = new HBox(8, pwHidden, pwVisible, toggleBtn, stripBtn);
        pwRow.setAlignment(Pos.CENTER_LEFT);

        // Save
        Button saveBtn = new Button("Salva Configurazione");
        saveBtn.getStyleClass().add("btn-green");
        saveBtn.setMaxWidth(Double.MAX_VALUE);

        // Reset
        Button resetBtn = new Button("\uD83D\uDDD1 Rimuovi configurazione");
        resetBtn.getStyleClass().add("btn-reset");
        resetBtn.setMaxWidth(Double.MAX_VALUE);
        resetBtn.setVisible(mailConfig.isConfigured());
        resetBtn.setManaged(mailConfig.isConfigured());

        Label statusLabel = new Label();
        statusLabel.setWrapText(true);

        saveBtn.setOnAction(e -> {
            String em = emailInput.getText().trim();
            String pw = pwHidden.getText().trim();
            if (em.isEmpty() || pw.isEmpty()) {
                statusLabel.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 13;");
                statusLabel.setText("Email e password sono obbligatori!");
                return;
            }
            try {
                mailConfig.save(em, pw);
                statusLabel.setStyle("-fx-text-fill: " + GREEN + "; -fx-font-size: 13;");
                statusLabel.setText("Configurazione salvata!");
                resetBtn.setVisible(true);
                resetBtn.setManaged(true);
                updateMailStatus();
                refreshList();
            } catch (IOException ex) {
                statusLabel.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 13;");
                statusLabel.setText("Errore: " + ex.getMessage());
            }
        });

        resetBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Le credenziali verranno eliminate.", ButtonType.OK, ButtonType.CANCEL);
            confirm.setTitle("Conferma");
            confirm.setHeaderText("Rimuovere la configurazione email?");

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                try {
                    mailConfig.reset();
                    emailInput.clear();
                    pwHidden.clear();
                    statusLabel.setStyle("-fx-text-fill: " + GREEN + "; -fx-font-size: 13;");
                    statusLabel.setText("Configurazione rimossa!");
                    resetBtn.setVisible(false);
                    resetBtn.setManaged(false);
                    updateMailStatus();
                    refreshList();
                } catch (IOException ex) {
                    statusLabel.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 13;");
                    statusLabel.setText("Errore: " + ex.getMessage());
                }
            }
        });

        root.getChildren().addAll(title, guideTitle, stepsBox, link, note,
                sep, emailLabel, emailInput, pwLabel, pwRow, saveBtn, resetBtn, statusLabel);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background: #1a1a2e; -fx-background-color: #1a1a2e;");

        Scene scene = new Scene(scroll, 520, 660);
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        settings.setScene(scene);
        settings.showAndWait();
    }

    // ========== HELPERS ==========

    private void refreshList() {
        participantsBox.getChildren().clear();
        boolean configured = mailConfig.isConfigured();

        if (!configured) {
            Label warn = new Label("\u26A0  Configura l'email nelle Impostazioni per poter utilizzare l'app");
            warn.setWrapText(true);
            warn.setMaxWidth(Double.MAX_VALUE);
            warn.setAlignment(Pos.CENTER);
            warn.setStyle("-fx-text-fill: #f39c12; -fx-font-size: 13; -fx-font-style: italic; -fx-padding: 20; "
                    + "-fx-background-color: #3a2a10; -fx-border-color: #5a4a20; "
                    + "-fx-background-radius: 10; -fx-border-radius: 10;");
            participantsBox.getChildren().add(warn);
            countLabel.setText("");
        } else if (participants.isEmpty()) {
            Label empty = new Label("Nessun partecipante ancora. Aggiungine almeno 2!");
            empty.setStyle("-fx-text-fill: #666; -fx-font-style: italic; -fx-padding: 20;");
            empty.setMaxWidth(Double.MAX_VALUE);
            empty.setAlignment(Pos.CENTER);
            participantsBox.getChildren().add(empty);
            countLabel.setText("");
        } else {
            for (int i = 0; i < participants.size(); i++) {
                participantsBox.getChildren().add(buildParticipantItem(i));
            }
            countLabel.setText("(" + participants.size() + ")");
        }

        // Disable form when not configured
        nameField.setDisable(!configured);
        emailField.setDisable(!configured);
        addBtn.setDisable(!configured);
        drawButton.setDisable(!configured || participants.size() < 2);
    }

    private HBox buildParticipantItem(int index) {
        Participant p = participants.get(index);

        Circle circle = new Circle(14, Color.web(RED));
        Label num = new Label(String.valueOf(index + 1));
        num.setStyle("-fx-text-fill: white; -fx-font-size: 11; -fx-font-weight: bold;");
        StackPane badge = new StackPane(circle, num);

        Label name = new Label(p.name());
        name.setStyle("-fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold;");

        Label email = new Label("(" + p.email() + ")");
        email.setStyle("-fx-text-fill: #888; -fx-font-size: 12;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button removeBtn = new Button("Rimuovi");
        removeBtn.getStyleClass().add("btn-remove");
        final int idx = index;
        removeBtn.setOnAction(e -> removeParticipant(idx));

        HBox item = new HBox(12, badge, name, email, spacer, removeBtn);
        item.setAlignment(Pos.CENTER_LEFT);
        item.getStyleClass().add("participant-item");
        return item;
    }

    private void updateMailStatus() {
        if (mailConfig.isConfigured()) {
            mailStatusDot.setStyle("-fx-background-color: " + GREEN + "; -fx-background-radius: 4;");
            mailStatusText.setStyle("-fx-text-fill: " + GREEN + "; -fx-font-size: 13;");
            mailStatusText.setText("Email: " + mailConfig.getEmail());
            mailConfigBtn.setText("\u2699 Modifica");
        } else {
            mailStatusDot.setStyle("-fx-background-color: " + RED + "; -fx-background-radius: 4;");
            mailStatusText.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 13;");
            mailStatusText.setText("Email non configurata");
            mailConfigBtn.setText("\u2699 Configura ora");
        }
    }

    private void showFeedback(String message, boolean success) {
        String color = success ? GREEN : RED;
        String bgColor = success ? "#1a3a2a" : "#3a1a1a";
        String borderColor = success ? "#2a5a3a" : "#5a2a2a";
        String prefix = success ? "\u2713 " : "\u2717 ";

        feedbackLabel.setText(prefix + message);
        feedbackLabel.setStyle(
                "-fx-text-fill: " + color + "; -fx-font-size: 13; "
                        + "-fx-background-color: " + bgColor + "; -fx-border-color: " + borderColor + "; "
                        + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-padding: 12 16;");
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);

        if (!message.startsWith("Invio")) {
            PauseTransition pause = new PauseTransition(Duration.seconds(5));
            pause.setOnFinished(e -> {
                feedbackLabel.setVisible(false);
                feedbackLabel.setManaged(false);
            });
            pause.play();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
