package emam1999.auth.ui;

import emam1999.auth.api.AuthModule;
import emam1999.auth.internal.Lang;
import emam1999.auth.model.User;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 Modal dialog to change a user's password.
 If requireCurrent == true, the user must enter their existing password first
 (used when a user changes their own password).
 If requireCurrent == false, an admin can reset anyone's password.
 */
public class ChangePasswordDialog {

       private final AuthModule auth;
       private final User targetUser;
       private final boolean requireCurrent;
       private final String actor;


       public ChangePasswordDialog(AuthModule auth , User targetUser ,
               boolean requireCurrent , String actor) {
              this.auth = auth;
              this.targetUser = targetUser;
              this.requireCurrent = requireCurrent;
              this.actor = actor;
       }


       /** Returns true if the password was changed. */
       public boolean show(Stage owner) {
              Stage stage = new Stage();
              stage.setTitle(Lang.t("changepwd.title"));
              if ( owner != null ) {
                     stage.initOwner(owner);
              }
              stage.initModality(Modality.APPLICATION_MODAL);
              stage.setResizable(false);

              VBox root = new VBox(12);
              root.setPadding(new Insets(24));
              root.setStyle("-fx-background-color: white;");
              if ( Lang.isRTL() ) {
                     root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }

              Label title = new Label(Lang.t("changepwd.for" , targetUser.username));
              title.getStyleClass().add("auth-title");

              PasswordField oldField = new PasswordField();
              PasswordField newField = new PasswordField();
              PasswordField confirmField = new PasswordField();
              oldField.getStyleClass().add("auth-field");
              newField.getStyleClass().add("auth-field");
              confirmField.getStyleClass().add("auth-field");

              Label err = new Label();
              err.getStyleClass().add("auth-error");

              boolean[] saved = { false };

              Button saveBtn = new Button(Lang.t("common.save"));
              saveBtn.getStyleClass().add("auth-button-primary");
              saveBtn.setDefaultButton(true);

              Button cancelBtn = new Button(Lang.t("common.cancel"));
              cancelBtn.getStyleClass().add("auth-button-secondary");
              cancelBtn.setCancelButton(true);
              cancelBtn.setOnAction(e -> stage.close());

              saveBtn.setOnAction(e -> {
                     err.setText("");

                     if ( requireCurrent ) {
                            char[] oldPw = oldField.getText().toCharArray();
                            if ( oldPw.length == 0 ) {
                                   err.setText(Lang.t("changepwd.old.required"));
                                   return;
                            }
                            boolean ok = auth.userService().verifyPassword(targetUser.id , oldPw);
                            java.util.Arrays.fill(oldPw , '\0');
                            if ( !ok ) {
                                   err.setText(Lang.t("changepwd.old.invalid"));
                                   return;
                            }
                     }

                     String p1 = newField.getText();
                     String p2 = confirmField.getText();
                     if ( !p1.equals(p2) ) {
                            err.setText(Lang.t("changepwd.mismatch"));
                            return;
                     }

                     String policyError = auth.validatePassword(p1.toCharArray());
                     if ( policyError != null ) {
                            err.setText(policyError);
                            return;
                     }

                     boolean changed = auth.userService()
                             .changePassword(targetUser.id , p1.toCharArray() , actor);
                     if ( changed ) {
                            saved[0] = true;
                            stage.close();
                     } else {
                            err.setText(Lang.t("common.error"));
                     }
              });

              VBox form = new VBox(8);
              if ( requireCurrent ) {
                     form.getChildren().addAll(
                             new Label(Lang.t("changepwd.old")) , oldField);
              }
              form.getChildren().addAll(
                      new Label(Lang.t("changepwd.new")) , newField ,
                      new Label(Lang.t("changepwd.confirm")) , confirmField
              );

              HBox buttons = new HBox(10 , cancelBtn , saveBtn);
              buttons.setAlignment(Pos.CENTER_RIGHT);

              root.getChildren().addAll(title , form , err , buttons);

              Scene scene = new Scene(root , 420 , Region.USE_COMPUTED_SIZE);
              try {
                     scene.getStylesheets().add(ChangePasswordDialog.class
                             .getResource("/resources/auth-styles.css").toExternalForm());
              } catch ( Exception ignored ) {
              }

              stage.setScene(scene);
              stage.showAndWait();
              return saved[0];
       }

}
