package emam1999.auth.security;

import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.auth.security.db.Subscription;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Timer;
import java.util.TimerTask;

public class SecurePage extends StackPane {

       private static final long TICK_MS = 60_000L;
       // Ket life_time
       private static final long KEY_MAX_AGE_MS = 24L * 60 * 60 * 1000;

       private final Node content;
       private final VBox secureOverlay = new VBox(20);
       private final PasswordField keyField = new PasswordField();
       private final Label errorLabel = new Label();
       private final Timer timer = new Timer("emam-secure-page" , true);
       private volatile boolean disposed = false;


       public SecurePage(Node content) throws ConnectionException {
              this.content = content;
              initialize();
              startBackgroundValidation();
       }

       // ------------------------------------------------------------------
       // UI
       // ------------------------------------------------------------------

       private void initialize() throws ConnectionException {

              getChildren().add(content);

              secureOverlay.setAlignment(Pos.CENTER);
              secureOverlay.setStyle("-fx-background-color: #123f; -fx-padding: 50;");

              Label lock = new Label("🔒");
              lock.setStyle("-fx-font-size: 80px; -fx-text-fill: #aaa; -fx-font-weight: bold;");

              Label title = new Label("Your subscription is over");
              title.setStyle("-fx-font-size: 26px; -fx-text-fill: white; -fx-font-weight: bold;");

              keyField.setPromptText("Enter new subscription key");
              keyField.setMaxWidth(300);

              Button activateButton = new Button("Activate");
              activateButton.setOnAction(e -> activate());

              errorLabel.setStyle("-fx-text-fill: red;");

              secureOverlay.getChildren().addAll(lock , title , keyField , activateButton , errorLabel);

              validateSubscription();
       }


       // ------------------------------------------------------------------
       // Activation
       // ------------------------------------------------------------------
       private void activate() {
              errorLabel.setText("");
              String raw = keyField.getText();
              keyField.clear();

              if ( raw == null || raw.isEmpty() ) {
                     errorLabel.setText("Enter a key");
                     return;
              }

              try {
                     CryptoUtils.DecodedKey k = CryptoUtils.decode(raw);

                     String current;
                     try {
                            current = DeviceUtils.getDeviceId();
                     } catch ( IllegalStateException e ) {
                            errorLabel.setText("Cannot identify this device");
                            return;
                     }

                     if ( !k.deviceId.equals(current) ) {
                            errorLabel.setText("This key was issued for another device");
                            return;
                     }

                     if ( SubscriptionManager.getInstance().subscriptionService
                             .existsNonce(k.deviceId , k.nonce) ) {
                            errorLabel.setText("Key already used");
                            return;
                     }

                     long age = System.currentTimeMillis() - k.issuedAtMillis;
                     if ( age < 0 || age > KEY_MAX_AGE_MS ) {
                            errorLabel.setText("Key expired");
                            return;
                     }

                     if ( k.minutes <= 0 || k.minutes > 10L * 365 * 24 * 60 ) {
                            errorLabel.setText("Invalid key");
                            return;
                     }

                     Subscription sub = new Subscription(
                             k.deviceId ,
                             k.minutes ,
                             System.currentTimeMillis() ,
                             k.nonce);

                     SubscriptionManager.getInstance().saveSubscription(sub);
                     validateSubscription();

              } catch ( CryptoUtils.InvalidKeyException e ) {
                     errorLabel.setText("Invalid key");
              } catch ( ConnectionException e ) {
                     errorLabel.setText("Activation failed (database)");
              } catch ( RuntimeException e ) {
                     errorLabel.setText("Activation failed");
              }
       }

       // ------------------------------------------------------------------
       // Validation
       // ------------------------------------------------------------------

       private Subscription validateSubscription() throws ConnectionException {
              Subscription data = SubscriptionManager.getInstance().loadSubscription();
              boolean valid = false;

              if ( data != null && !data.isExpired() ) {
                     try {
                            valid = data.deviceId.equals(DeviceUtils.getDeviceId());
                     } catch ( IllegalStateException ignored ) {
                            valid = false;
                     }
              }

              if ( valid ) {
                     getChildren().remove(secureOverlay);
              } else {
                     showSecureOverlay();
              }
              return valid ? data : null;
       }

       // ------------------------------------------------------------------
       // Background monitoring
       // ------------------------------------------------------------------

       private void startBackgroundValidation() {
              timer.scheduleAtFixedRate(new TimerTask() {
                     @Override
                     public void run() {
                            if ( disposed ) {
                                   return;
                            }
                            Platform.runLater(SecurePage.this::tick);
                     }
              } , 0L , TICK_MS);
       }


       private void tick() {
              if ( disposed ) {
                     return;
              }
              try {
                     Subscription data = SubscriptionManager.getInstance().loadSubscription();
                     if ( data == null ) {
                            showSecureOverlay();
                            return;
                     }
                     if ( data.isExpired() ) {
                            showSecureOverlay();
                            return;
                     }
                     data.minusTime(1);
                     SubscriptionManager.getInstance().saveSubscription(data);
              } catch ( ConnectionException | RuntimeException ignored ) {
                     // Transient DB issue; leave the overlay state unchanged.
              }
       }


       private void showSecureOverlay() {
              if ( !getChildren().contains(secureOverlay) ) {
                     getChildren().add(secureOverlay);
              }
       }


       public void dispose() {
              disposed = true;
              timer.cancel();
       }


       public static Subscription getSubscription() throws ConnectionException {
              return SubscriptionManager.getInstance().loadSubscription();
       }

}
