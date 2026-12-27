/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.ui;

import emam1999.auth.api.AuthConfig;
import emam1999.auth.api.AuthModule;
import emam1999.auth.api.AuthSession;
import emam1999.auth.internal.Lang;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.File;
import java.util.function.Consumer;

/**
 Built-in login window. Modal. Calls onSuccess with a valid AuthSession.
 Does NOT set AuthModule.currentSession — that's the caller's job.

 @author MOHAMMED
 */
public class LoginView {

       private final AuthModule auth;
       private final AuthConfig config;

       private Stage stage;
       private TextField usernameField;
       private PasswordField passwordField;
       private Label errorLabel;
       private Button loginBtn;


       public LoginView(AuthModule auth , AuthConfig config) {
              this.auth = auth;
              this.config = config;
       }


       public void show(Stage owner , Consumer<AuthSession> onSuccess) {
              stage = new Stage();
              stage.setTitle(Lang.t("auth.title") + " — " + config.getAppName());
              stage.initOwner(owner);
              stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
              stage.setResizable(false);

              // RTL for Arabic
              if ( Lang.isRTL() ) {
                     // RTL applies to root once built
              }

              Scene scene = buildScene(onSuccess);
              stage.setScene(scene);
              stage.setWidth(460);
              stage.setHeight(560);

              stage.setOnShown(e -> {
                     Platform.runLater(() -> usernameField.requestFocus());
              });

              stage.showAndWait();
       }


       private Scene buildScene(Consumer<AuthSession> onSuccess) {
              // Root background
              StackPane root = new StackPane();
              root.getStyleClass().add("auth-bg");
              if ( Lang.isRTL() ) {
                     root.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
              }

              // Card
              VBox card = new VBox(14);
              card.getStyleClass().add("auth-card");
              card.setMaxWidth(380);
              card.setMaxHeight(Region.USE_PREF_SIZE);

              // Logo (optional)
              if ( config.getLogoPath() != null ) {
                     try {
                            File f = new File(config.getLogoPath());
                            if ( f.exists() ) {
                                   ImageView logo = new ImageView(new Image(f.toURI().toString()));
                                   logo.setFitWidth(72);
                                   logo.setFitHeight(72);
                                   logo.setPreserveRatio(true);
                                   HBox logoBox = new HBox(logo);
                                   logoBox.setAlignment(Pos.CENTER);
                                   card.getChildren().add(logoBox);
                            }
                     } catch ( Exception ignored ) {
                     }
              }

              // Title
              Label title = new Label(config.getAppName());
              title.getStyleClass().add("auth-title");
              title.setAlignment(Pos.CENTER);
              title.setMaxWidth(Double.MAX_VALUE);

              Label subtitle = new Label(Lang.t("auth.signin.prompt"));
              subtitle.getStyleClass().add("auth-subtitle");
              subtitle.setAlignment(Pos.CENTER);
              subtitle.setMaxWidth(Double.MAX_VALUE);

              // Username
              Label userLbl = new Label(Lang.t("auth.username"));
              userLbl.getStyleClass().add("auth-label");
              usernameField = new TextField();
              usernameField.getStyleClass().add("auth-field");
              usernameField.setPromptText(Lang.t("auth.username"));

              // Password
              Label passLbl = new Label(Lang.t("auth.password"));
              passLbl.getStyleClass().add("auth-label");
              passwordField = new PasswordField();
              passwordField.getStyleClass().add("auth-field");
              passwordField.setPromptText(Lang.t("auth.password"));

              // Error label
              errorLabel = new Label();
              errorLabel.getStyleClass().add("auth-error");

              // Buttons
              loginBtn = new Button(Lang.t("auth.signin"));
              loginBtn.getStyleClass().add("auth-button-primary");
              loginBtn.setMaxWidth(Double.MAX_VALUE);
              loginBtn.setDefaultButton(true);
              loginBtn.setOnAction(e -> doLogin(onSuccess));

              Button exitBtn = new Button(Lang.t("auth.exit"));
              exitBtn.getStyleClass().add("auth-button-secondary");
              exitBtn.setMaxWidth(Double.MAX_VALUE);
              exitBtn.setCancelButton(true);
              exitBtn.setOnAction(e -> stage.close());

              // Press Enter in password -> login
              passwordField.setOnAction(e -> doLogin(onSuccess));

              // Hint about default admin (only helpful on first run)
              Label hint = new Label(Lang.t("auth.default.admin.hint"));
              hint.getStyleClass().add("auth-hint");
              hint.setWrapText(true);

              card.getChildren().addAll(
                      title ,
                      subtitle ,
                      new Region() {
                     {
                            setPrefHeight(6);
                     }
              } ,
                      userLbl , usernameField ,
                      passLbl , passwordField ,
                      errorLabel ,
                      new Region() {
                     {
                            setPrefHeight(4);
                     }
              } ,
                      loginBtn ,
                      exitBtn ,
                      hint
              );

              root.getChildren().add(card);
              StackPane.setAlignment(card , Pos.CENTER);
              StackPane.setMargin(card , new Insets(20));

              Scene scene = new Scene(root);
              try {
                     String css = LoginView.class
                             .getResource("/resources/auth-styles.css")
                             .toExternalForm();
                     scene.getStylesheets().add(css);
              } catch ( Exception e ) {
                     System.err.println("[LoginView] CSS not loaded: " + e.getMessage());
              }
              return scene;
       }


       private void doLogin(Consumer<AuthSession> onSuccess) {
              errorLabel.setText("");

              String username = usernameField.getText();
              char[] password = passwordField.getText().toCharArray();

              if ( username == null || username.trim().isEmpty() ) {
                     errorLabel.setText(Lang.t("auth.username.required"));
                     return;
              }
              if ( password.length == 0 ) {
                     errorLabel.setText(Lang.t("auth.password.required"));
                     return;
              }

              loginBtn.setDisable(true);
              try {
                     AuthSession session = auth.authenticate(username , password);
                     // Success: close window, notify caller
                     stage.close();
                     if ( onSuccess != null ) {
                            // Defer callback so UI thread finishes closing this stage
                            Platform.runLater(() -> onSuccess.accept(session));
                     }
              } catch ( Exception ex ) {
                     // AuthException or unexpected
                     String msg = ex.getMessage();
                     if ( msg == null || msg.isEmpty() ) {
                            msg = Lang.t("auth.invalid.credentials");
                     }
                     errorLabel.setText(msg);
                     passwordField.clear();
                     passwordField.requestFocus();
              } finally {
                     java.util.Arrays.fill(password , '\0');
                     loginBtn.setDisable(false);
              }
       }

}
