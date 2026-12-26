package com.edumanage.ui;

import com.edumanage.dao.AuditDAO;
import com.edumanage.model.AuditEntry;
import com.edumanage.model.User;
import com.edumanage.util.Alerts;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

/** Écran administrateur de consultation du journal d'audit. */
public class AuditView {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final Stage stage;
    private final User user;
    private final AuditDAO dao = new AuditDAO();
    private final TextField search = new TextField();
    private final TableView<AuditEntry> table = new TableView<>();

    public AuditView(Stage stage, User user) {
        this.stage = stage;
        this.user = user;
    }

    public Parent build() {
        if (!"ADMINISTRATEUR".equals(user.role())) {
            throw new SecurityException("Le journal d'audit est réservé à l'administrateur.");
        }

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color:#f5f7fb;");

        Button back = new Button("← Retour au tableau de bord");
        back.setOnAction(event -> DashboardNavigation.showHome(stage, user));
        Label title = new Label("Journal d’audit");
        title.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#211b34;");
        HBox heading = new HBox(14, back, title);
        heading.setAlignment(Pos.CENTER_LEFT);

        search.setPromptText("Filtrer par action, table, identifiant ou compte...");
        Button refresh = ActionButtons.neutral(new Button("Actualiser"));
        HBox filters = new HBox(10, search, refresh);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(search, Priority.ALWAYS);
        search.textProperty().addListener((observable, oldValue, newValue) -> load());
        refresh.setOnAction(event -> load());

        table.getColumns().addAll(
                column("Date et heure", entry -> entry.occurredAt() == null ? "" : DATE.format(entry.occurredAt())),
                column("Compte", entry -> entry.actor() == null ? "Système" : entry.actor()),
                column("Action", AuditEntry::operation),
                column("Table", AuditEntry::entityTable),
                column("ID concerné", AuditEntry::entityId));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("Aucune action d’audit enregistrée."));

        VBox top = new VBox(16, heading, filters);
        top.setPadding(new Insets(0, 0, 16, 0));
        root.setTop(top);
        root.setCenter(table);
        load();
        return root;
    }

    private TableColumn<AuditEntry, String> column(String title,
                                                    java.util.function.Function<AuditEntry, String> value) {
        TableColumn<AuditEntry, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                value.apply(cell.getValue())));
        return column;
    }

    private void load() {
        try {
            table.setItems(FXCollections.observableArrayList(dao.recent(search.getText())));
        } catch (Exception ex) {
            Alerts.error("Journal d’audit", ex.getMessage());
        }
    }
}
