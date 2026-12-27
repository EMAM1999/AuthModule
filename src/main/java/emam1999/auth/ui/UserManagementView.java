package emam1999.auth.ui;

import emam1999.auth.api.AuthModule;
import emam1999.auth.api.Permission;
import emam1999.auth.internal.Icons;
import emam1999.auth.internal.Lang;
import emam1999.auth.model.Role;
import emam1999.auth.model.User;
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

    public Pane getPane() {
        if (!initialized) {
            refresh();
            initialized = true;
        }
        return root;
    }

    public void showAsWindow(Stage owner) {
        Stage stage = new Stage();
        stage.setTitle(Lang.t("users.title"));
        if (owner != null) stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        Scene scene = new Scene(getPane(), 900, 560);
        try {
            scene.getStylesheets().add(UserManagementView.class
                    .getResource("/resources/auth-styles.css").toExternalForm());
        } catch (Exception ignored) { }

        stage.setScene(scene);
        stage.setOnShown(e -> refresh());
        stage.showAndWait();
    }

    public void show(Stage owner) { showAsWindow(owner); }


    // ---- permission helpers ----
    private boolean can(String action) {
        return auth.can("users", action);
    }

    private void buildRoot() {
        root.setPadding(new Insets(16));
        if (Lang.isRTL()) root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label(Lang.t("users.title"));
        title.getStyleClass().add("auth-page-title");

        Button addBtn = new Button(Lang.t("users.add"));
        addBtn.getStyleClass().add("auth-button-primary");
        addBtn.setOnAction(e -> openAddOrEditDialog(null));
        // Gate: hide entirely if user cannot add
        addBtn.setVisible(can(Permission.ADD));
        addBtn.setManaged(can(Permission.ADD));

        Button refreshBtn = new Button(Lang.t("users.refresh"));
        refreshBtn.getStyleClass().add("auth-button-secondary");
        refreshBtn.setOnAction(e -> refresh());

        HBox toolbar = new HBox(8, addBtn, refreshBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableColumn<User, Integer> idCol = new TableColumn<>(Lang.t("users.col.id"));
        idCol.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().id));
        idCol.setPrefWidth(50);

        TableColumn<User, String> userCol = new TableColumn<>(Lang.t("users.col.username"));
        userCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().username));
        userCol.setPrefWidth(130);

        TableColumn<User, String> nameCol = new TableColumn<>(Lang.t("users.col.fullname"));
        nameCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().fullName));
        nameCol.setPrefWidth(180);

        TableColumn<User, String> roleCol = new TableColumn<>(Lang.t("users.col.role"));
        roleCol.setCellValueFactory(cd -> {
            Integer rid = cd.getValue().roleId;
            Role r = rid != null ? auth.roleService().get(rid) : null;
            return new SimpleStringProperty(r != null ? r.name : "—");
        });
        roleCol.setPrefWidth(110);

        TableColumn<User, String> activeCol = new TableColumn<>(Lang.t("users.col.active"));
        activeCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().isActive ? Lang.t("common.yes") : Lang.t("common.no")));
        activeCol.setPrefWidth(70);

        TableColumn<User, String> lastLoginCol = new TableColumn<>(Lang.t("users.col.lastlogin"));
        lastLoginCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().lastLogin == null
                        ? Lang.t("users.never")
                        : cd.getValue().lastLogin.format(FMT)));
        lastLoginCol.setPrefWidth(150);

        TableColumn<User, Void> actionCol = new TableColumn<>(Lang.t("users.action"));
        actionCol.setPrefWidth(140);
        actionCol.setSortable(false);
        actionCol.setCellFactory(col -> new TableCell<User, Void>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                setGraphic(buildActionButtons((User) getTableRow().getItem()));
            }
        });

        table.getColumns().addAll(idCol, userCol, nameCol, roleCol, activeCol, lastLoginCol, actionCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getStyleClass().add("auth-table");
        VBox.setVgrow(table, Priority.ALWAYS);

        table.setRowFactory(tv -> {
            TableRow<User> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty() && can(Permission.EDIT)) {
                    openAddOrEditDialog(row.getItem());
                }
            });
            return row;
        });

        root.getChildren().addAll(title, toolbar, table);
    }

    private HBox buildActionButtons(User u) {
        boolean self = auth.getCurrentSession() != null
                && auth.getCurrentSession().userId == u.id;
        String actor = auth.getCurrentSession() != null
                ? auth.getCurrentSession().username : "SYSTEM";

        boolean canEdit   = can(Permission.EDIT);
        boolean canDelete = can(Permission.DELETE);

        HBox box = new HBox(4);
        box.setAlignment(Pos.CENTER);

        if (canEdit) {
            // Toggle
            String toggleIcon = u.isActive ? "active" : "inactive";
            String toggleTip = u.isActive
                    ? Lang.t("users.deactivate", "Deactivate")
                    : Lang.t("users.activate", "Activate");
            Button toggleBtn = iconOnly(toggleIcon, toggleTip);
            toggleBtn.setDisable(self);
            toggleBtn.setOnAction(e -> {
                boolean ok = auth.userService().setActive(u.id, !u.isActive, actor);
                if (ok) {
                    info(u.isActive ? Lang.t("users.deactivated") : Lang.t("users.activated"));
                    refresh();
                }
            });

            // Reset password
            Button resetBtn = iconOnly("reset", Lang.t("tip.reset"));
            resetBtn.setDisable(self);
            resetBtn.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle(Lang.t("common.confirm"));
                confirm.setHeaderText(null);
                confirm.setContentText(Lang.t("users.reset.confirm", u.username));
                confirm.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
                Optional<ButtonType> r = confirm.showAndWait();
                if (r.isPresent() && r.get() == ButtonType.YES) {
                    boolean ok = auth.userService().resetPasswordToDefault(
                            u.id, auth.getDefaultResetPassword(), actor);
                    if (ok) info(Lang.t("users.password.reset"));
                    else    warn(Lang.t("common.error"));
                }
            });

            // Edit
            Button editBtn = iconOnly("edit", Lang.t("tip.edit"));
            editBtn.setOnAction(e -> openAddOrEditDialog(u));

            box.getChildren().addAll(toggleBtn, resetBtn, editBtn);
        }

        if (canDelete) {
            Button deleteBtn = iconOnly("delete", Lang.t("tip.delete"));
            deleteBtn.setDisable(self);
            deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-background-radius: 4; -fx-padding: 4;");
            deleteBtn.setOnAction(e -> {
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
            box.getChildren().add(deleteBtn);
        }

        // Hide the column content if nothing can be done
        box.setVisible(!box.getChildren().isEmpty());
        box.setManaged(!box.getChildren().isEmpty());
        return box;
    }

    private Button iconOnly(String iconName, String tooltip) {
        Button b = new Button();
        b.getStyleClass().add("auth-button-secondary");
        b.setTooltip(new Tooltip(tooltip));
        b.setFocusTraversable(false);
        b.setPadding(new Insets(3, 6, 3, 6));
        b.setGraphic(Icons.load(iconName, 16));
        return b;
    }

    public void refresh() {
        List<User> users = auth.userService().getAllUsersOrdered();
        table.getItems().setAll(users);
        table.refresh();
    }

    private void openAddOrEditDialog(User existing) {
        boolean isEdit = existing != null;

        // Defensive: refuse to open if the user isn't allowed
        if (isEdit && !can(Permission.EDIT)) return;
        if (!isEdit && !can(Permission.ADD)) return;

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