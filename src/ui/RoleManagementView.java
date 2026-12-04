package ui;

import api.AuthModule;
import internal.Lang;
import model.Page;
import model.PermissionEntry;
import model.Role;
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

import java.util.*;

public class RoleManagementView {

    private final AuthModule auth;
    private final TableView<Role> table = new TableView<>();
    private final VBox root = new VBox(12);
    private boolean initialized = false;

    public RoleManagementView(AuthModule auth) {
        this.auth = auth;
        buildRoot();
    }

    /** Returns the populated root Pane. Embed anywhere. */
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
        stage.setTitle(Lang.t("roles.title"));
        if (owner != null) stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        Scene scene = new Scene(getPane(), 760, 520);
        try {
            scene.getStylesheets().add(RoleManagementView.class
                    .getResource("/com/auth/resources/auth-styles.css").toExternalForm());
        } catch (Exception ignored) { }

        stage.setScene(scene);
        stage.setOnShown(e -> refresh());
        stage.showAndWait();
    }

    public void show(Stage owner) { showAsWindow(owner); }

    private void buildRoot() {
        root.setPadding(new Insets(16));
        if (Lang.isRTL()) root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label(Lang.t("roles.title"));
        title.getStyleClass().add("auth-page-title");

        Button addBtn = new Button(Lang.t("roles.add"));
        addBtn.getStyleClass().add("auth-button-primary");
        addBtn.setOnAction(e -> openAddOrEditDialog(null));

        Button refreshBtn = new Button(Lang.t("roles.refresh"));
        refreshBtn.getStyleClass().add("auth-button-secondary");
        refreshBtn.setOnAction(e -> refresh());

        HBox toolbar = new HBox(8, addBtn, refreshBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableColumn<Role, Integer> idCol = new TableColumn<>(Lang.t("roles.col.id"));
        idCol.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().id));
        idCol.setPrefWidth(60);

        TableColumn<Role, String> nameCol = new TableColumn<>(Lang.t("roles.col.name"));
        nameCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().name));
        nameCol.setPrefWidth(180);

        TableColumn<Role, String> descCol = new TableColumn<>(Lang.t("roles.col.description"));
        descCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().description == null ? "" : cd.getValue().description));
        descCol.setPrefWidth(280);

        TableColumn<Role, String> sysCol = new TableColumn<>(Lang.t("roles.col.system"));
        sysCol.setCellValueFactory(cd -> new SimpleStringProperty(
                cd.getValue().isSystem ? Lang.t("roles.system.yes") : ""));
        sysCol.setPrefWidth(90);

        table.getColumns().addAll(idCol, nameCol, descCol, sysCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getStyleClass().add("auth-table");
        VBox.setVgrow(table, Priority.ALWAYS);

        table.setRowFactory(tv -> {
            TableRow<Role> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    openAddOrEditDialog(row.getItem());
                }
            });
            return row;
        });

        Button editBtn = new Button(Lang.t("roles.edit"));
        editBtn.getStyleClass().add("auth-button-secondary");
        editBtn.setOnAction(e -> {
            Role r = table.getSelectionModel().getSelectedItem();
            if (r == null) { warn(Lang.t("roles.no.selection")); return; }
            openAddOrEditDialog(r);
        });

        Button editPermsBtn = new Button(Lang.t("roles.edit.permissions"));
        editPermsBtn.getStyleClass().add("auth-button-secondary");
        editPermsBtn.setOnAction(e -> {
            Role r = table.getSelectionModel().getSelectedItem();
            if (r == null) { warn(Lang.t("roles.no.selection")); return; }
            openPermissionGrid(r);
        });

        Button deleteBtn = new Button(Lang.t("roles.delete"));
        deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-cursor: hand;");
        deleteBtn.setOnAction(e -> {
            Role r = table.getSelectionModel().getSelectedItem();
            if (r == null) { warn(Lang.t("roles.no.selection")); return; }
            if (r.isSystem) { warn(Lang.t("roles.cannot.delete.system")); return; }
            if (!auth.roleService().canDelete(r)) {
                warn(Lang.t("roles.cannot.delete.admin"));
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle(Lang.t("common.confirm"));
            confirm.setHeaderText(null);
            confirm.setContentText(Lang.t("roles.delete.confirm", r.name));
            confirm.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
            Optional<ButtonType> res = confirm.showAndWait();
            if (res.isPresent() && res.get() == ButtonType.YES) {
                auth.roleService().delete(r.id);
                refresh();
            }
        });

        HBox actions = new HBox(8, editBtn, editPermsBtn, deleteBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(title, toolbar, table, actions);
    }

    public void refresh() {
        table.getItems().setAll(auth.roleService().getAllRolesOrdered());
        table.refresh();
    }

    // --- Add / Edit Role dialog ---

    private void openAddOrEditDialog(Role existing) {
        boolean isEdit = existing != null;

        Dialog<Void> dlg = new Dialog<>();
        Stage ownerStage = root.getScene() != null
                ? (Stage) root.getScene().getWindow() : null;
        if (ownerStage != null) dlg.initOwner(ownerStage);
        dlg.setTitle(Lang.t(isEdit ? "roles.edit.title" : "roles.add.title"));
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (Lang.isRTL()) dlg.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        TextField nameField = new TextField(isEdit ? existing.name : "");
        TextArea descField = new TextArea(isEdit ? existing.description : "");
        descField.setPrefRowCount(3);

        // System roles cannot be renamed
        if (isEdit && existing.isSystem) {
            nameField.setDisable(true);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.addRow(0, new Label(Lang.t("roles.field.name")), nameField);
        grid.addRow(1, new Label(Lang.t("roles.field.description")), descField);
        dlg.getDialogPane().setContent(grid);

        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            String actor = auth.getCurrentSession() != null
                    ? auth.getCurrentSession().username : "SYSTEM";

            if (isEdit) {
                String err = auth.roleService().updateRole(
                        existing.id, nameField.getText(), descField.getText(), actor);
                if (err == null) {
                    info(Lang.t("roles.updated"));
                    refresh();
                } else {
                    warn(err);
                }
            } else {
                Role r = new Role();
                r.name = nameField.getText();
                r.description = descField.getText();
                r.isSystem = false;
                if (auth.roleService().findByName(r.name) != null) {
                    warn(Lang.t("roles.create.failed"));
                    return null;
                }
                if (auth.roleService().save(r)) {
                    info(Lang.t("roles.created"));
                    refresh();
                } else {
                    warn(Lang.t("roles.create.failed"));
                }
            }
            return null;
        });

        dlg.showAndWait();
    }

    // --- Permission grid ---

    private void openPermissionGrid(Role role) {
        Stage stage = new Stage();
        stage.setTitle(Lang.t("roles.matrix.title", role.name));
        Stage owner = root.getScene() != null
                ? (Stage) root.getScene().getWindow() : null;
        if (owner != null) stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        VBox gridRoot = new VBox(12);
        gridRoot.setPadding(new Insets(16));
        if (Lang.isRTL()) gridRoot.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label(Lang.t("roles.matrix.title", role.name));
        title.getStyleClass().add("auth-page-title");

        List<Page> pages = auth.pageService().getAllPagesOrdered();
        Map<Integer, Map<String, CheckBox>> checksByPage = new LinkedHashMap<>();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));

        grid.add(new Label(Lang.t("roles.matrix.page")), 0, 0);
        String[] std = {"view", "add", "edit", "delete"};
        for (int i = 0; i < std.length; i++) {
            Label h = new Label(Lang.t("roles.matrix." + std[i]));
            h.setStyle("-fx-font-weight: bold;");
            grid.add(h, i + 1, 0);
        }

        Set<Integer> granted = new HashSet<>(
                auth.rolePermissionService().getGrantedPermissionIds(role.id));

        int row = 1;
        for (Page p : pages) {
            Label name = new Label(p.displayName);
            name.setStyle("-fx-font-weight: bold;");
            grid.add(name, 0, row);

            Map<String, CheckBox> rowChecks = new HashMap<>();
            for (PermissionEntry pe : auth.permissionService().getAllForPage(p.id)) {
                int col = indexOfAction(pe.action, std);
                if (col < 0) continue;
                CheckBox cb = new CheckBox();
                cb.setSelected(granted.contains(pe.id));
                if (role.isAdminRole()) { cb.setSelected(true); cb.setDisable(true); }
                grid.add(cb, col + 1, row);
                rowChecks.put(pe.action, cb);
            }
            checksByPage.put(p.id, rowChecks);
            row++;
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button saveBtn = new Button(Lang.t("roles.save"));
        saveBtn.getStyleClass().add("auth-button-primary");
        saveBtn.setDisable(role.isAdminRole());
        saveBtn.setOnAction(e -> {
            Set<Integer> desired = new HashSet<>();
            for (Page p : pages) {
                for (PermissionEntry pe : auth.permissionService().getAllForPage(p.id)) {
                    CheckBox cb = checksByPage.get(p.id).get(pe.action);
                    if (cb != null && cb.isSelected()) desired.add(pe.id);
                }
            }
            try {
                auth.roleService().setGrantedPermissions(role.id, desired);
                info(Lang.t("roles.permissions.updated"));
                stage.close();
            } catch (Exception ex) {
                warn(Lang.t("common.error") + ": " + ex.getMessage());
            }
        });

        Button cancelBtn = new Button(Lang.t("roles.cancel"));
        cancelBtn.getStyleClass().add("auth-button-secondary");
        cancelBtn.setOnAction(e -> stage.close());

        HBox buttons = new HBox(8, cancelBtn, saveBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        gridRoot.getChildren().addAll(title, scroll, buttons);

        Scene scene = new Scene(gridRoot, 680, 520);
        try {
            scene.getStylesheets().add(RoleManagementView.class
                    .getResource("/com/auth/resources/auth-styles.css").toExternalForm());
        } catch (Exception ignored) { }

        stage.setScene(scene);
        stage.showAndWait();
    }

    private int indexOfAction(String action, String[] standards) {
        for (int i = 0; i < standards.length; i++) {
            if (standards[i].equalsIgnoreCase(action)) return i;
        }
        return -1;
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