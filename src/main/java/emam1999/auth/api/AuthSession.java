/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.api;

import java.util.Collections;
import java.util.Set;

/**



 Immutable snapshot of the logged-in user.
 Returned from AuthModule.getCurrentSession() and passed to callbacks.

 The permissions set is computed at login time. If an admin changes
 the user's role while they are logged in, permissions won't refresh
 until next login (by design — audit-friendly and predictable).

 @author MOHAMMED
 */
public class AuthSession {

       public final int userId;
       public final String username;
       public final String fullName;
       public final int roleId;
       public final String roleName;
       public final Set<String> permissions;  // e.g. {"sales:view","sales:add",...}


       public AuthSession(int userId , String username , String fullName ,
               int roleId , String roleName , Set<String> permissions) {
              this.userId = userId;
              this.username = username;
              this.fullName = fullName;
              this.roleId = roleId;
              this.roleName = roleName;
              this.permissions = Collections.unmodifiableSet(permissions);
       }


       public boolean can(String permission) {
              return permissions.contains(permission);
       }


       public boolean can(String pageKey , String action) {
              return permissions.contains(Permission.of(pageKey , action));
       }


       public boolean isAdmin() {
              return roleName.toUpperCase().contains("ADMIN");
       }


       @Override
       public String toString() {
              return fullName + " [" + roleName + "]";
       }

}
