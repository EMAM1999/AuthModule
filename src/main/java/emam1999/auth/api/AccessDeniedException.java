/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.api;

/**

 @author MOHAMMED
 */
/** Thrown by AuthModule.require(...) when permission is missing. */
public class AccessDeniedException extends RuntimeException {

       public AccessDeniedException(String message) {
              super(message);
       }

}
