package emam1999.auth;


import emam1999.auth.security.DeviceUtils;

/**
 Standalone key generator. Run this from your own machine.
 Usage:
 java -cp app.jar emamfx.keygen.KeyGenerator <deviceId> <minutes>
 To produce a device-specific key, run on the target machine:
 java -cp app.jar emamfx.keygen.KeyGenerator "$(get-device-id)" 10080

 The generator uses CryptoUtils.encode which computes the HMAC. It must be
 compiled against the same HMAC secret as the client. For best security,
 replace HMAC with an ECDSA signature (public key in client, private key
 kept only by you).
 */
public final class KeyGenerator {

       public static void main(String[] args) throws Exception {

              System.out.println(DeviceUtils.getDeviceId());
              // in CMD 
              // reg query "HKLM\SOFTWARE\Microsoft\Cryptography" /v MachineGuid
//              String key = CryptoUtils.encode(
//                      () ,
//                      minutes , System.currentTimeMillis()
//              );
//              System.out.println(key);
       }

}
