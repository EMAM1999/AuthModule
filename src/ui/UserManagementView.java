package ui;

import api.AuthModule;
import internal.Lang;
import model.Role;
import model.User;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class UserManagementView {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AuthModule auth;
    private final TableView<User> table = new TableView<>();
    private final VBox root = new VBox(12);
    private boolean initialized = false;

    public UserManagementView(AuthModule auth) {
        this.auth = auth;
        buildRoot();
    }

    /** Returns the fully-populated root Pane. Embed anywhere. */
    public Pane getPane() {
        if (!initialized) {
            refresh();
            initialized = true;
        }
        return root;
    }

    /** Opens this view in its own modal Stage. */
    public void showAsWindow(Stage owner) {
        Stage stage = new Stage();
        stage.setTitle(Lang.t("users.title"));
        if (owner != null) stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        Scene scene = new Scene(getPane(), 820, 540);
        try {
            scene.getStylesheets().add(UserManagementView.class
                    .getResource("/com/auth/resources/auth-styles.css").toExternalForm());
        } catch (Exception ignored) { }

        stage.setScene(scene);
        stage.setOnShown(e -> refresh());
        stage.showAndWait();
    }

    /** Backward-compatible alias. */
    public void show(Stage owner) {
        showAsWindow(owner);
    }

    // --- Build UI once ---

    private void buildRoot() {
        root.setPadding(new Insets(16));
        if (Lang.isRTL()) root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label(Lang.t("users.title"));
        title.getStyleClass().add("auth-page-title");

        Button addBtn = new Button(Lang.t("users.add"));
        addBtn.getStyleClass().add("auth-button-primary");
        addBtn.setOnAction(e -> openAddOrEditDialog(null));

        Button refreshBtn = new Button(Lang.t("users.refresh"));
        refreshBtn.getStyleClass().add("auth-button-secondary");
        refreshBtn.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox toolbar = new HBox(8, addBtn, refreshBtn, spacer);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Explicit cellValueFactories (fixes public-field binding issues)
        TableColumn<User, Integer> idCol = new TableColumn<>(Lang.t("users.col.id"));
        idCol.setCellValueFactory(cd ->
                new SimpleObjectProperty<>(cd.getValue().id));
        idCol.setPrefWidth(60);

        TableColumn<User, String> userCol = new TableColumn<>(Lang.t("users.col.username"));
        userCol.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().username));
        userCol.setPrefWidth(140);

        TableColumn<User, String> nameCol = new TableColumn<>(Lang.t("users.col.fullname"));
        nameCol.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().fullName));
        nameCol.setPrefWidth(200);

        TableColumn<User, String> roleCol = new TableColumn<>(Lang.t("users.col.role"));
        roleCol.setCellValueFactory(cd -> {
            Integer rid = cd.getValue().roleId;
            Role r = rid != null ? auth.roleService().get(rid) : null;
            return new SimpleStringProperty(r != null ? r.name : "—");
        });
        roleCol.setPrefWidth(120);

        TableColumn<User, String> activeCol = new TableColumn<>(Lang.t("users.col.active"));
        activeCol.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().isActive
                        ? Lang.t("common.yes") : Lang.t("common.no")));
        activeCol.setPrefWidth(80);

        TableColumn<User, String> lastLoginCol = new TableColumn<>(Lang.t("users.col.lastlogin"));
        lastLoginCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().lastLogin == null
                        ? Lang.t("users.never")
                        : cd.getValue().lastLogin.format(FMT)
        ));
        lastLoginCol.setPrefWidth(160);

        table.getColumns().addAll(idCol, userCol, nameCol, roleCol, activeCol, lastLoginCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getStyleClass().add("auth-table");
        VBox.setVgrow(table, Priority.ALWAYS);

        // Double-click row → edit
        table.setRowFactory(tv -> {
            TableRow<User> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    openAddOrEditDialog(row.getItem());
                }
            });
            return row;
        });

        Button editBtn = new Button(Lang.t("users.edit"));
        editBtn.getStyleClass().add("auth-button-secondary");
        editBtn.setOnAction(e -> {
            User u = table.getSelectionModel().getSelectedItem();
            if (u == null) { warn(Lang.t("users.no.selection")); return; }
            openAddOrEditDialog(u);
        });

        Button changePwdBtn = new Button(Lang.t("users.change.password"));
        changePwdBtn.getStyleClass().add("auth-button-secondary");
        changePwdBtn.setOnAction(e -> {
            User u = table.getSelectionModel().getSelectedItem();
            if (u == null) { warn(Lang.t("users.no.selection")); return; }
            boolean self = auth.getCurrentSession() != null
                    && auth.getCurrentSession().userId == u.id;
            ChangePasswordDialog dlg = new ChangePasswordDialog(
                    auth, u, self,
                    auth.getCurrentSession() != null
                            ? auth.getCurrentSession().username : "SYSTEM");
            if (dlg.show(root.getScene() != null
                    ? (Stage) root.getScene().getWindow() : null)) {
                info(Lang.t("users.password.changed"));
            }
        });

        Button toggleBtn = new Button(Lang.t("users.toggle.active"));
        toggleBtn.getStyleClass().add("auth-button-secondary");
        toggleBtn.setOnAction(e -> {
            User u = table.getSelectionModel().getSelectedItem();
            if (u == null) { warn(Lang.t("users.no.selection")); return; }
            if (auth.getCurrentSession() != null
                    && auth.getCurrentSession().userId == u.id) {
                warn(Lang.t("users.cannot.self"));
                return;
            }
            String actor = auth.getCurrentSession() != null
                    ? auth.getCurrentSession().username : "SYSTEM";
            boolean ok = auth.userService().setActive(u.id, !u.isActive, actor);
            if (ok) {
                info(u.isActive ? Lang.t("users.deactivated") : Lang.t("users.activated"));
                refresh();
            }
        });

        Button deleteBtn = new Button(Lang.t("users.delete"));
        deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> {
            User u = table.getSelectionModel().getSelectedItem();
            if (u == null) { warn(Lang.t("users.no.selection")); return; }
            if (auth.getCurrentSession() != null
                    && auth.getCurrentSession().userId == u.id) {
                warn(Lang.t("users.cannot.self"));
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle(Lang.t("common.confirm"));
            confirm.setHeaderText(null);
            confirm.setContentText(Lang.t("users.delete.confirm", u.username));
            confirm.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
            Optional<ButtonType> r = confirm.showAndWait();
            if (r.isPresent() && r.get() == ButtonType.YES) {
                auth.userService().delete(u.id);
                refresh();
            }
        });

        HBox actions = new HBox(8, editBtn, changePwdBtn, toggleBtn, deleteBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, toolbar, table, actions);
    }

    public void refresh() {
        List<User> users = auth.userService().getAllUsersOrdered();
        table.getItems().setAll(users);
        table.refresh();
    }

    // --- Add / Edit User dialog ---

    private void openAddOrEditDialog(User existing) {
        boolean isEdit = existing != null;

        Dialog<Void> dlg = new Dialog<>();
        Stage ownerStage = root.getScene() != null
                ? (Stage) root.getScene().getWindow() : null;
        if (ownerStage != null) dlg.initOwner(ownerStage);
        dlg.setTitle(Lang.t(isEdit ? "users.edit.title" : "users.add.title"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (Lang.isRTL()) dlg.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        TextField usernameField = new TextField(isEdit ? existing.username : "");
        TextField fullNameField = new TextField(isEdit ? existing.fullName : "");
        PasswordField pwdField = new PasswordField();
        PasswordField confirmField = new PasswordField();
        CheckBox activeBox = new CheckBox(Lang.t("users.col.active"));
        activeBox.setSelected(!isEdit || existing.isActive);

        ComboBox<Role> roleCombo = new ComboBox<>();
        roleCombo.getItems().setAll(auth.roleService().getAllRolesOrdered());
        roleCombo.setMaxWidth(Double.MAX_VALUE);
        if (isEdit) {
            for (Role r : roleCombo.getItems()) {
                if (r.id.equals(existing.roleId)) { roleCombo.setValue(r); break; }
            }
        } else if (!roleCombo.getItems().isEmpty()) {
            for (Role r : roleCombo.getItems()) {
                if (!r.isAdminRole()) { roleCombo.setValue(r); break; }
            }
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        int row = 0;
        grid.addRow(row++, new Label(Lang.t("users.col.username")), usernameField);
        grid.addRow(row++, new Label(Lang.t("users.field.fullname")), fullNameField);
        if (!isEdit) {
            grid.addRow(row++, new Label(Lang.t("users.field.password")), pwdField);
            grid.addRow(row++, new Label(Lang.t("users.field.confirm")), confirmField);
        }
        grid.addRow(row++, new Label(Lang.t("users.field.role")), roleCombo);
        grid.addRow(row++, new Label(""), activeBox);

        dlg.getDialogPane().setContent(grid);

        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;

            if (roleCombo.getValue() == null) {
                warn(Lang.t("users.create.failed"));
                return null;
            }
            String actor = auth.getCurrentSession() != null
                    ? auth.getCurrentSession().username : "SYSTEM";

            if (isEdit) {
                String err = auth.userService().updateUser(
                        existing.id,
                        usernameField.getText(),
                        fullNameField.getText(),
                        roleCombo.getValue().id,
                        activeBox.isSelected(),
                        actor);
                if (err == null) {
                    info(Lang.t("users.updated"));
                    refresh();
                } else {
                    warn(err);
                }
            } else {
                String p1 = pwdField.getText();
                String p2 = confirmField.getText();
                if (!p1.equals(p2)) {
                    warn(Lang.t("users.password.mismatch"));
                    return null;
                }
                String policyErr = auth.validatePassword(p1.toCharArray());
                if (policyErr != null) {
                    warn(policyErr);
                    return null;
                }
                boolean ok = auth.userService().createUser(
                        usernameField.getText(), p1.toCharArray(),
                        fullNameField.getText(), roleCombo.getValue().id, actor);
                if (ok) { info(Lang.t("users.created")); refresh(); }
                else    { warn(Lang.t("users.create.failed")); }
            }
            return null;
        });

        dlg.showAndWait();
    }

    // --- Alerts ---

    private void info(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(Lang.t("common.success"));
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void warn(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(Lang.t("common.warning"));
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}