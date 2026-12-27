/*
 CryptoUtils - authenticated subscription key codec.

 Wire format (before Base64Url):
 deviceId | minutes | issuedAtMillis | nonce | hmac
 where hmac = HMAC-SHA256(secret, deviceId|minutes|issuedAtMillis|nonce)

 The HMAC secret is compiled into the client, so it deters tampering and
 casual forgery but cannot stop a determined reverse engineer. For
 forgery-resistance against anyone who can read the jar, wrap this with
 an asymmetric signature (see KeySigner in the keygen tool).
 */
package emam1999.auth.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;

public final class CryptoUtils {

       private static final String HMAC_ALG = "HmacSHA256";

       // Loaded at class-init. In production, inject via a build-time resource
       // or derive from a native library so it isn't a plain literal in the jar.
       private static final byte[] HMAC_SECRET = loadHmacSecret();


       private CryptoUtils() {
       }

       // ------------------------------------------------------------------
       // Encoding (used by the keygen tool — NOT shipped in the client)
       // ------------------------------------------------------------------

       public static String encode(String deviceId , long minutes , long issuedAtMillis) {
              if ( deviceId == null || deviceId.isEmpty() ) {
                     throw new IllegalArgumentException("deviceId required");
              }
              String nonce = UUID.randomUUID().toString();
              String body = deviceId + "|" + minutes + "|" + issuedAtMillis + "|" + nonce;
              String mac = hmacBase64(body);
              String payload = body + "|" + mac;
              return Base64.getUrlEncoder().withoutPadding()
                      .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
       }

       // ------------------------------------------------------------------
       // Decoding (used by the client)
       // ------------------------------------------------------------------

       public static DecodedKey decode(String key) throws InvalidKeyException {
              if ( key == null ) {
                     throw new InvalidKeyException("null key");
              }
              try {
                     String payload = new String(
                             Base64.getUrlDecoder().decode(key.trim()) ,
                             StandardCharsets.UTF_8);

                     String[] p = payload.split("\\|" , -1);
                     if ( p.length != 5 ) {
                            throw new InvalidKeyException("malformed payload");
                     }

                     String body = p[0] + "|" + p[1] + "|" + p[2] + "|" + p[3];
                     String expected = hmacBase64(body);

                     if ( !MessageDigest.isEqual(
                             expected.getBytes(StandardCharsets.UTF_8) ,
                             p[4].getBytes(StandardCharsets.UTF_8)) ) {
                            throw new InvalidKeyException("bad signature");
                     }

                     long minutes;
                     long issuedAt;
                     try {
                            minutes = Long.parseLong(p[1]);
                            issuedAt = Long.parseLong(p[2]);
                     } catch ( NumberFormatException nfe ) {
                            throw new InvalidKeyException("non-numeric field" , nfe);
                     }

                     return new DecodedKey(p[0] , minutes , issuedAt , p[3]);
              } catch ( InvalidKeyException e ) {
                     throw e;
              } catch ( IllegalArgumentException e ) { // bad base64
                     throw new InvalidKeyException("malformed key" , e);
              } catch ( Exception e ) {
                     throw new InvalidKeyException("malformed key" , e);
              }
       }


       private static String hmacBase64(String data) {
              try {
                     Mac mac = Mac.getInstance(HMAC_ALG);
                     mac.init(new SecretKeySpec(HMAC_SECRET , HMAC_ALG));
                     return Base64.getEncoder()
                             .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
              } catch ( Exception e ) {
                     throw new IllegalStateException("HMAC init failed" , e);
              }
       }


       private static byte[] loadHmacSecret() {
              // Dev override via system property; production: bake at build time.
              String s = System.getProperty("emam.hmac");
              if ( s == null || s.isEmpty() ) {
                     // TODO: replace with your real secret, ideally obfuscated / loaded
                     //       from a native lib. Never commit the production value.
                     s = "CHANGE_ME_REPLACE_BEFORE_SHIPPING_32B_MIN";
              }
              return s.getBytes(StandardCharsets.UTF_8);
       }

       // ------------------------------------------------------------------
       public static final class DecodedKey {

              public final String deviceId;
              public final long minutes;
              public final long issuedAtMillis;
              public final String nonce;


              DecodedKey(String deviceId , long minutes , long issuedAtMillis , String nonce) {
                     this.deviceId = deviceId;
                     this.minutes = minutes;
                     this.issuedAtMillis = issuedAtMillis;
                     this.nonce = nonce;
              }

       }

       public static class InvalidKeyException extends Exception {

              public InvalidKeyException(String m) {
                     super(m);
              }


              public InvalidKeyException(String m , Throwable t) {
                     super(m , t);
              }

       }

}
