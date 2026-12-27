/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.api;

/**

 @author MOHAMMED
 */
public class AuthException extends Exception {

       public AuthException(String message) {
              super(message);
       }


       public AuthException(String message , Throwable cause) {
              super(message , cause);
       }

}
