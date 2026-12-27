package emam1999.auth.security;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 ECDSA P-256 signer/verifier.

 Keygen side holds the private key. Client embeds only the public key.
 Payload = deviceId|minutes|issuedAt|nonce (same body CryptoUtils hashes).
 */
public final class KeySigner {

       private static final String ALG = "SHA256withECDSA";


       public static String sign(PrivateKey priv , String body) {
              try {
                     Signature s = Signature.getInstance(ALG);
                     s.initSign(priv);
                     s.update(body.getBytes(StandardCharsets.UTF_8));
                     return Base64.getEncoder().encodeToString(s.sign());
              } catch ( InvalidKeyException | NoSuchAlgorithmException | SignatureException e ) {
                     throw new IllegalStateException(e);
              }
       }


       public static boolean verify(PublicKey pub , String body , String sigB64) {
              try {
                     Signature s = Signature.getInstance(ALG);
                     s.initVerify(pub);
                     s.update(body.getBytes(StandardCharsets.UTF_8));
                     return s.verify(Base64.getDecoder().decode(sigB64));
              } catch ( Exception e ) {
                     return false;
              }
       }


       public static PrivateKey loadPrivate(byte[] pkcs8) throws Exception {
              return KeyFactory.getInstance("EC")
                      .generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
       }


       public static PublicKey loadPublic(byte[] x509) throws Exception {
              return KeyFactory.getInstance("EC")
                      .generatePublic(new X509EncodedKeySpec(x509));
       }

}
