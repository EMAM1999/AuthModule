package emam1999.auth.ui;

import emam1999.auth.api.AuthModule;
import emam1999.auth.api.AuthSession;
import emam1999.auth.internal.Lang;
import emam1999.auth.model.Role;
import emam1999.auth.model.User;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

/**
 Profile page for the currently logged-in user.
 Read-only account details + "Change Password" action (requires current password).
 Embeddable via getPane(), or showAsWindow(owner).

 @author MOHAMMED
 */
public class ProfileView {

       private static final DateTimeFormatter FMT
               = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

       private final AuthModule auth;
       private final VBox root = new VBox(16);
       private boolean initialized = false;


       public ProfileView(AuthModule auth) {
              this.auth = auth;
              buildRoot();
       }


       /** Embeddable root pane. Refreshes data each time it is requested. */
       public Pane getPane() {
              refresh();
              initialized = true;
              return root;
       }


       /** Opens the profile in its own modal window. */
       public void showAsWindow(Stage owner) {
              Stage stage = new Stage();
              stage.setTitle(Lang.t("profile.title"));
              if ( owner != null ) {
                     stage.initOwner(owner);
              }
              stage.initModality(Modality.WINDOW_MODAL);

              Scene scene = new Scene(getPane() , 520 , 460);
              try {
                     scene.getStylesheets().add(ProfileView.class
                             .getResource("/resources/auth-styles.css").toExternalForm());
              } catch ( Exception ignored ) {
              }

              stage.setScene(scene);
              stage.setOnShown(e -> refresh());
              stage.showAndWait();
       }


       private void buildRoot() {
              root.setPadding(new Insets(20));
              if ( Lang.isRTL() ) {
                     root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }
       }


       private void refresh() {
              root.getChildren().clear();

              AuthSession s = auth.getCurrentSession();
              if ( s == null ) {
                     root.getChildren().add(new Label("Not logged in"));
                     return;
              }

              // Reload fresh data from DB
              User user = auth.userService().get(s.userId);
              if ( user == null ) {
                     root.getChildren().add(new Label("User not found"));
                     return;
              }
              Role role = auth.roleService().get(user.roleId);

              Label title = new Label(Lang.t("profile.title"));
              title.getStyleClass().add("auth-page-title");

              GridPane grid = new GridPane();
              grid.setHgap(16);
              grid.setVgap(10);
              grid.setPadding(new Insets(16 , 0 , 0 , 0));
//              grid.getColumnConstraints().addAll(
//                      new ColumnConstraints().constrained(150) ,
//                      new ColumnConstraints().hgrow(Priority.ALWAYS)
//              );

              int row = 0;
              addRow(grid , row++ , Lang.t("profile.username") , user.username);
              addRow(grid , row++ , Lang.t("profile.fullname") , user.fullName);
              addRow(grid , row++ , Lang.t("profile.role") ,
                      role != null ? role.name : "—");
              addRow(grid , row++ , Lang.t("profile.active") ,
                      user.isActive ? Lang.t("common.yes") : Lang.t("common.no"));
              addRow(grid , row++ , Lang.t("profile.lastlogin") ,
                      user.lastLogin != null ? user.lastLogin.format(FMT) : Lang.t("users.never"));
              addRow(grid , row++ , Lang.t("profile.createdat") ,
                      user.createdAt != null ? user.createdAt.format(FMT) : "—");

              Region spacer = new Region();
              HBox.setHgrow(spacer , Priority.ALWAYS);

              Button changePwdBtn = new Button(Lang.t("profile.change.password"));
              changePwdBtn.getStyleClass().add("auth-button-primary");
              changePwdBtn.setOnAction(e -> onChangePassword(user , s));

              HBox actions = new HBox(8 , spacer , changePwdBtn);
              actions.setAlignment(Pos.CENTER_RIGHT);

              root.getChildren().addAll(title , grid , actions);
       }


       private void addRow(GridPane grid , int row , String label , String value) {
              Label l = new Label(label);
              l.getStyleClass().add("auth-label");
              Label v = new Label(value == null || value.isEmpty() ? "—" : value);
              grid.addRow(row , l , v);
       }


       private void onChangePassword(User user , AuthSession session) {
              ChangePasswordDialog dlg = new ChangePasswordDialog(
                      auth , user , true , session.username);
              Stage owner = root.getScene() != null
                      ? (Stage) root.getScene().getWindow() : null;
              boolean changed = dlg.show(owner);
              if ( changed ) {
                     Alert a = new Alert(Alert.AlertType.INFORMATION);
                     a.setTitle(Lang.t("common.success"));
                     a.setHeaderText(null);
                     a.setContentText(Lang.t("changepwd.success"));
                     a.showAndWait();
                     refresh();
              }
       }

}
