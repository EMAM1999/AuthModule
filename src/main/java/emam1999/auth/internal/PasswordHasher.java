/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.internal;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 Salted, iterated SHA-256. Sufficient for a desktop app.
 If this module ever faces a network, swap the hash body for BCrypt/Argon2.

 @author MOHAMMED
 */
public final class PasswordHasher {

       private static final int SALT_BYTES = 16;
       private static final int ITERATIONS = 10_000;


       private PasswordHasher() {
       }


       public static String generateSalt() {
              byte[] salt = new byte[SALT_BYTES];
              new SecureRandom().nextBytes(salt);
              return Base64.getEncoder().encodeToString(salt);
       }


       public static String hash(String password , String saltBase64) {
              if ( password == null || saltBase64 == null ) {
                     throw new IllegalArgumentException("password and salt cannot be null");
              }
              try {
                     byte[] salt = Base64.getDecoder().decode(saltBase64);
                     MessageDigest md = MessageDigest.getInstance("SHA-256");
                     md.update(salt);
                     byte[] digest = md.digest(password.getBytes("UTF-8"));

                     for ( int i = 0 ; i < ITERATIONS ; i++ ) {
                            md.reset();
                            digest = md.digest(digest);
                     }
                     return Base64.getEncoder().encodeToString(digest);
              } catch ( Exception e ) {
                     throw new RuntimeException("Password hashing failed" , e);
              }
       }


       /** Constant-time equality to prevent timing attacks. */
       public static boolean matches(String raw , String saltBase64 , String storedHash) {
              if ( raw == null || saltBase64 == null || storedHash == null ) {
                     return false;
              }
              String computed = hash(raw , saltBase64);
              if ( computed.length() != storedHash.length() ) {
                     return false;
              }
              int diff = 0;
              for ( int i = 0 ; i < computed.length() ; i++ ) {
                     diff |= computed.charAt(i) ^ storedHash.charAt(i);
              }
              return diff == 0;
       }

}
