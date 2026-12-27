package emam1999.auth.ui;

import emam1999.auth.api.AuthModule;
import emam1999.auth.api.Permission;
import emam1999.auth.internal.Icons;
import emam1999.auth.internal.Lang;
import java.sql.SQLException;
import emam1999.auth.model.Page;
import emam1999.auth.model.PermissionEntry;
import emam1999.auth.model.Role;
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


       public Pane getPane() {
              if ( !initialized ) {
                     refresh();
                     initialized = true;
              }
              return root;
       }


       public void showAsWindow(Stage owner) {
              Stage stage = new Stage();
              stage.setTitle(Lang.t("roles.title"));
              if ( owner != null ) {
                     stage.initOwner(owner);
              }
              stage.initModality(Modality.WINDOW_MODAL);

              Scene scene = new Scene(getPane() , 820 , 540);
              try {
                     scene.getStylesheets().add(RoleManagementView.class
                             .getResource("/resources/auth-styles.css").toExternalForm());
              } catch ( Exception ignored ) {
              }

              stage.setScene(scene);
              stage.setOnShown(e -> refresh());
              stage.showAndWait();
       }


       public void show(Stage owner) {
              showAsWindow(owner);
       }

       // ---- permission helpers ----

       private boolean can(String action) {
              return auth.can("roles" , action);
       }


       private void buildRoot() {
              root.setPadding(new Insets(16));
              if ( Lang.isRTL() ) {
                     root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }

              Label title = new Label(Lang.t("roles.title"));
              title.getStyleClass().add("auth-page-title");

              Button addBtn = new Button(Lang.t("roles.add"));
              addBtn.getStyleClass().add("auth-button-primary");
              addBtn.setOnAction(e -> openAddOrEditDialog(null));
              addBtn.setVisible(can(Permission.ADD));
              addBtn.setManaged(can(Permission.ADD));

              Button refreshBtn = new Button(Lang.t("roles.refresh"));
              refreshBtn.getStyleClass().add("auth-button-secondary");
              refreshBtn.setOnAction(e -> refresh());

              HBox toolbar = new HBox(8 , addBtn , refreshBtn);
              toolbar.setAlignment(Pos.CENTER_LEFT);

              TableColumn<Role , Integer> idCol = new TableColumn<>(Lang.t("roles.col.id"));
              idCol.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue().id));
              idCol.setPrefWidth(50);

              TableColumn<Role , String> nameCol = new TableColumn<>(Lang.t("roles.col.name"));
              nameCol.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().name));
              nameCol.setPrefWidth(160);

              TableColumn<Role , String> descCol = new TableColumn<>(Lang.t("roles.col.description"));
              descCol.setCellValueFactory(cd -> new SimpleStringProperty(
                      cd.getValue().description == null ? "" : cd.getValue().description));
              descCol.setPrefWidth(260);

              TableColumn<Role , String> sysCol = new TableColumn<>(Lang.t("roles.col.system"));
              sysCol.setCellValueFactory(cd -> new SimpleStringProperty(
                      cd.getValue().isSystem ? Lang.t("roles.system.yes") : ""));
              sysCol.setPrefWidth(80);

              TableColumn<Role , Void> actionCol = new TableColumn<>(Lang.t("roles.action"));
              actionCol.setPrefWidth(120);
              actionCol.setSortable(false);
              actionCol.setCellFactory(col -> new TableCell<Role , Void>() {
                     @Override
                     protected void updateItem(Void item , boolean empty) {
                            super.updateItem(item , empty);
                            if ( empty || getTableRow() == null || getTableRow().getItem() == null ) {
                                   setGraphic(null);
                                   return;
                            }
                            setGraphic(buildActionButtons((Role) getTableRow().getItem()));
                     }
              });

              table.getColumns().addAll(idCol , nameCol , descCol , sysCol , actionCol);
              table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
              table.getStyleClass().add("auth-table");
              VBox.setVgrow(table , Priority.ALWAYS);

              table.setRowFactory(tv -> {
                     TableRow<Role> row = new TableRow<>();
                     row.setOnMouseClicked(ev -> {
                            if ( ev.getClickCount() == 2 && !row.isEmpty() && can(Permission.EDIT) ) {
                                   openAddOrEditDialog(row.getItem());
                            }
                     });
                     return row;
              });

              root.getChildren().addAll(title , toolbar , table);
       }


       private HBox buildActionButtons(Role r) {
              boolean canEdit = can(Permission.EDIT);
              boolean canDelete = can(Permission.DELETE);

              HBox box = new HBox(4);
              box.setAlignment(Pos.CENTER);

              if ( canEdit ) {
                     Button editBtn = iconOnly("edit" , Lang.t("tip.edit"));
                     editBtn.setOnAction(e -> openAddOrEditDialog(r));
                     box.getChildren().add(editBtn);
              }

              Button permsBtn = iconOnly("permissions" , Lang.t("tip.permissions"));
              permsBtn.setOnAction(e -> openPermissionGrid(r));
              box.getChildren().addAll(permsBtn);

              if ( canDelete ) {
                     Button deleteBtn = iconOnly("delete" , Lang.t("tip.delete"));
                     deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-background-radius: 4; -fx-padding: 4;");
                     deleteBtn.setDisable(r.isSystem || !auth.roleService().canDelete(r));
                     deleteBtn.setOnAction(e -> {
                            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                            confirm.setTitle(Lang.t("common.confirm"));
                            confirm.setHeaderText(null);
                            confirm.setContentText(Lang.t("roles.delete.confirm" , r.name));
                            confirm.getButtonTypes().setAll(ButtonType.YES , ButtonType.NO);
                            Optional<ButtonType> res = confirm.showAndWait();
                            if ( res.isPresent() && res.get() == ButtonType.YES ) {
                                   auth.roleService().delete(r.id);
                                   refresh();
                            }
                     });
                     box.getChildren().add(deleteBtn);
              }

              box.setVisible(!box.getChildren().isEmpty());
              box.setManaged(!box.getChildren().isEmpty());
              return box;
       }


       private Button iconOnly(String iconName , String tooltip) {
              Button b = new Button();
              b.getStyleClass().add("auth-button-secondary");
              b.setTooltip(new Tooltip(tooltip));
              b.setFocusTraversable(false);
              b.setPadding(new Insets(3 , 6 , 3 , 6));
              b.setGraphic(Icons.load(iconName , 16));
              return b;
       }


       public void refresh() {
              table.getItems().setAll(auth.roleService().getAllRolesOrdered());
              table.refresh();
       }


       private void openAddOrEditDialog(Role existing) {
              boolean isEdit = existing != null;
              if ( isEdit && !can(Permission.EDIT) ) {
                     return;
              }
              if ( !isEdit && !can(Permission.ADD) ) {
                     return;
              }

              Dialog<Void> dlg = new Dialog<>();
              Stage ownerStage = root.getScene() != null
                      ? (Stage) root.getScene().getWindow() : null;
              if ( ownerStage != null ) {
                     dlg.initOwner(ownerStage);
              }
              dlg.setTitle(Lang.t(isEdit ? "roles.edit.title" : "roles.add.title"));
              dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK , ButtonType.CANCEL);
              if ( Lang.isRTL() ) {
                     dlg.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }

              TextField nameField = new TextField(isEdit ? existing.name : "");
              TextArea descField = new TextArea(isEdit ? existing.description : "");
              descField.setPrefRowCount(3);

              if ( isEdit && existing.isSystem ) {
                     nameField.setDisable(true);
              }

              GridPane grid = new GridPane();
              grid.setHgap(10);
              grid.setVgap(10);
              grid.setPadding(new Insets(20));
              grid.addRow(0 , new Label(Lang.t("roles.field.name")) , nameField);
              grid.addRow(1 , new Label(Lang.t("roles.field.description")) , descField);
              dlg.getDialogPane().setContent(grid);

              dlg.setResultConverter(bt -> {
                     if ( bt != ButtonType.OK ) {
                            return null;
                     }
                     String actor = auth.getCurrentSession() != null
                             ? auth.getCurrentSession().username : "SYSTEM";

                     if ( isEdit ) {
                            String err = auth.roleService().updateRole(
                                    existing.id , nameField.getText() , descField.getText() , actor);
                            if ( err == null ) {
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
                            if ( auth.roleService().findByName(r.name) != null ) {
                                   warn(Lang.t("roles.create.failed"));
                                   return null;
                            }
                            if ( auth.roleService().save(r) ) {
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


       private void openPermissionGrid(Role role) {
              if ( !can(Permission.VIEW) ) {
                     return;
              }

              Stage stage = new Stage();
              stage.setTitle(Lang.t("roles.matrix.title" , role.name));
              Stage owner = root.getScene() != null
                      ? (Stage) root.getScene().getWindow() : null;
              if ( owner != null ) {
                     stage.initOwner(owner);
              }
              stage.initModality(Modality.WINDOW_MODAL);

              VBox gridRoot = new VBox(12);
              gridRoot.setPadding(new Insets(16));
              if ( Lang.isRTL() ) {
                     gridRoot.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }

              Label title = new Label(Lang.t("roles.matrix.title" , role.name));
              title.getStyleClass().add("auth-page-title");

              List<Page> pages = auth.pageService().getAllPagesOrdered();
              Map<Integer , Map<String , CheckBox>> checksByPage = new LinkedHashMap<>();

              GridPane grid = new GridPane();
              grid.setHgap(12);
              grid.setVgap(8);
              grid.setPadding(new Insets(10));

              grid.add(new Label(Lang.t("roles.matrix.page")) , 0 , 0);
              String[] std = { "view" , "add" , "edit" , "delete" };
              for ( int i = 0 ; i < std.length ; i++ ) {
                     Label h = new Label(Lang.t("roles.matrix." + std[i]));
                     h.setStyle("-fx-font-weight: bold;");
                     grid.add(h , i + 1 , 0);
              }

              Set<Integer> granted = new HashSet<>(
                      auth.rolePermissionService().getGrantedPermissionIds(role.id));

              int row = 1;
              for ( Page p : pages ) {
                     Label name = new Label(p.displayName);
                     name.setStyle("-fx-font-weight: bold;");
                     grid.add(name , 0 , row);

                     Map<String , CheckBox> rowChecks = new HashMap<>();
                     for ( PermissionEntry pe : auth.permissionService().getAllForPage(p.id) ) {
                            int col = indexOfAction(pe.action , std);
                            if ( col < 0 ) {
                                   continue;
                            }
                            CheckBox cb = new CheckBox();
                            cb.setSelected(granted.contains(pe.id));
                            if ( role.isAdminRole() ) {
                                   cb.setSelected(true);
                                   cb.setDisable(true);
                            }
                            grid.add(cb , col + 1 , row);
                            rowChecks.put(pe.action , cb);
                     }
                     checksByPage.put(p.id , rowChecks);
                     row++;
              }

              ScrollPane scroll = new ScrollPane(grid);
              scroll.setFitToWidth(true);
              VBox.setVgrow(scroll , Priority.ALWAYS);

              Button saveBtn = new Button(Lang.t("roles.save"));
              saveBtn.getStyleClass().add("auth-button-primary");
              saveBtn.setDisable(role.isAdminRole());
              saveBtn.setOnAction(e -> {
                     Set<Integer> desired = new HashSet<>();
                     for ( Page p : pages ) {
                            for ( PermissionEntry pe : auth.permissionService().getAllForPage(p.id) ) {
                                   CheckBox cb = checksByPage.get(p.id).get(pe.action);
                                   if ( cb != null && cb.isSelected() ) {
                                          desired.add(pe.id);
                                   }
                            }
                     }
                     try {
                            auth.roleService().setGrantedPermissions(role.id , desired);
                            info(Lang.t("roles.permissions.updated"));
                            stage.close();
                     } catch ( SQLException ex ) {
                            warn(Lang.t("common.error") + ": " + ex.getMessage());
                     }
              });

              Button cancelBtn = new Button(Lang.t("roles.cancel"));
              cancelBtn.getStyleClass().add("auth-button-secondary");
              cancelBtn.setOnAction(e -> stage.close());

              HBox buttons = new HBox(8 , cancelBtn , saveBtn);
              buttons.setAlignment(Pos.CENTER_RIGHT);

              gridRoot.getChildren().addAll(title , scroll);
              if ( can(Permission.EDIT) ) {
                     gridRoot.getChildren().add(buttons);
              }

              Scene scene = new Scene(gridRoot , 680 , 520);
              try {
                     scene.getStylesheets().add(RoleManagementView.class
                             .getResource("/resources/auth-styles.css").toExternalForm());
              } catch ( Exception ignored ) {
              }

              stage.setScene(scene);
              stage.showAndWait();
       }


       private int indexOfAction(String action , String[] standards) {
              for ( int i = 0 ; i < standards.length ; i++ ) {
                     if ( standards[i].equalsIgnoreCase(action) ) {
                            return i;
                     }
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
