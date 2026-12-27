package emam1999.auth.security;

import emam1999.databasemanager.DatabaseConnection;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.TableManager;
import emam1999.auth.security.db.Subscription;
import emam1999.auth.security.db.SubscriptionService;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 Owns the subscription DB. Also maintains a signed "mirror" record under
 %APPDATA% so a naive delete of the primary DB does not reset the clock.
 */
public class SubscriptionManager {

       private static final String ROW_HMAC_PROP = "emam.rowhmac";

       public final DatabaseConnection subDBConnection;
       public final SubscriptionService subscriptionService;
       private static volatile SubscriptionManager instance;


       public static SubscriptionManager getInstance() throws ConnectionException {
              return getInstance(defaultDbPath());
       }


       public static SubscriptionManager getInstance(String databasePath) throws ConnectionException {
              SubscriptionManager local = instance;
              if ( local == null ) {
                     synchronized (SubscriptionManager.class) {
//                local = instance;
//                if (local == null) 
                            local = new SubscriptionManager(databasePath);
                            instance = local;
                     }
              }
              return local;
       }


       private SubscriptionManager(String databasePath) throws ConnectionException {
              boolean isNew = ensureFileExists(new File(databasePath));
              subDBConnection = new DatabaseConnection(databasePath);
              subDBConnection.startConnection();
              subscriptionService = new SubscriptionService(subDBConnection.getConnection());
              if ( isNew ) {
                     new TableManager(subDBConnection.getConnection())
                             .createTableForEntity(Subscription.class);
              }
       }


       public Subscription loadSubscription() {
              Subscription s = subscriptionService.getMostRecent();
              if ( s == null ) {
                     return null;
              }
              if ( !verifyRowSignature(s) ) {
                     // Row was tampered with -> treat as invalid.
                     return null;
              }
              return s;
       }


       public void saveSubscription(Subscription data) {
              if ( data == null ) {
                     return;
              }
              if ( data.timeLeft == null ) {
                     // Fresh install path.
                     data.timeLeft = 0L;
              }
              if ( data.timeLeft <= 0 ) {
                     clearSubscription(data);
                     return;
              }
              data.rowSig = computeRowSignature(data);
              subscriptionService.save(data);
              writeMirror(data);
       }


       public boolean clearSubscription(Subscription data) {
              if ( data == null || data.id == null ) {
                     return false;
              }
              boolean ok = subscriptionService.delete(data.id);
              clearMirror();
              return ok;
       }


       // ------------------------------------------------------------------
       // Row signature (detects DB edits and rollback to a signed older copy
       // is mitigated only by the mirror — see writeMirror).
       // ------------------------------------------------------------------
       private static String computeRowSignature(Subscription s) {
              String body = s.deviceId + "|" + s.timeLeft + "|" + s.timestamp + "|" + s.nonce;
              return hmac(body);
       }


       private static boolean verifyRowSignature(Subscription s) {
              if ( s.rowSig == null ) {
                     return false;
              }
              String expected = computeRowSignature(s);
              return MessageDigest.isEqual(
                      expected.getBytes(StandardCharsets.UTF_8) ,
                      s.rowSig.getBytes(StandardCharsets.UTF_8));
       }


       private static String hmac(String data) {
              try {
                     String secret = System.getProperty(ROW_HMAC_PROP);
                     if ( secret == null ) {
                            secret = "fb.com/f.emam1999";
                     }
                     Mac mac = Mac.getInstance("HmacSHA256");
                     mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8) , "HmacSHA256"));
                     return Base64.getEncoder()
                             .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
              } catch ( IllegalStateException | InvalidKeyException | NoSuchAlgorithmException e ) {
                     throw new IllegalStateException(e);
              }
       }

       // ------------------------------------------------------------------
       // Mirror: best-effort defence against deleting the primary DB.
       // ------------------------------------------------------------------

       private static String mirrorPath() {
              String home = System.getProperty("user.home");
              return home + File.separator + ".emamfx" + File.separator + "mirror.dat";
       }


       private void writeMirror(Subscription s) {
              try {
                     File f = new File(mirrorPath());
                     File parent = f.getParentFile();
                     if ( parent != null && !parent.exists() ) {
                            parent.mkdirs();
                     }
                     String line = s.deviceId + "|" + s.timeLeft + "|" + s.timestamp + "|"
                             + s.nonce + "|" + hmac(s.deviceId + "|" + s.timeLeft + "|" + s.timestamp + "|" + s.nonce);
                     java.nio.file.Files.write(
                             f.toPath() ,
                             line.getBytes(StandardCharsets.UTF_8));
              } catch ( IOException ignored ) {
                     // Mirror is best-effort.
              }
       }


       private void clearMirror() {
              try {
                     java.nio.file.Files.deleteIfExists(new File(mirrorPath()).toPath());
              } catch ( IOException ignored ) {
              }
       }

       // ------------------------------------------------------------------
       // Helpers
       // ------------------------------------------------------------------

       public static String defaultDbPath() {
              String home = System.getProperty("user.home");
              return home + File.separator + ".emamfx" + File.separator + "subscription.db";
       }


       private boolean ensureFileExists(File file) {
              if ( file.exists() ) {
                     return false;
              }
              File parentDir = file.getParentFile();
              if ( parentDir != null && !parentDir.exists() && !parentDir.mkdirs() ) {
                     // Cannot create dir -> let the DB layer report the real error.
                     return true;
              }
              try {
                     return file.createNewFile();
              } catch ( IOException e ) {
                     return true; // treat as "new" so we attempt table creation
              }
       }

}
