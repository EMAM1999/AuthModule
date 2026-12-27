/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.internal.PasswordHasher;
import emam1999.auth.model.User;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

/**

 @author MOHAMMED
 */
public class UserService extends GenericService<User> {

       private static final int MAX_FAILED_ATTEMPTS = 5;
       private static final int LOCK_MINUTES = 15;

       private final AuditLogService auditLogService;
       private boolean lockoutEnabled = true;


       public UserService(Connection connection , AuditLogService auditLogService)
               throws ConnectionException {
              super(connection , User.class);
              this.auditLogService = auditLogService;
       }


       /**
        Updates a user's non-password fields (username, full name, role, isActive).
        Returns null on success, or a localized error message.
        */
       public String updateUser(int userId , String newUsername , String newFullName ,
               int newRoleId , boolean newActive , String actor) {
              try {
                     User user = get(userId);
                     if ( user == null ) {
                            return "User not found";
                     }

                     // Username uniqueness
                     User clash = findByUsername(newUsername);
                     if ( clash != null && !clash.id.equals(user.id) ) {
                            return "Username already exists";
                     }

                     user.username = newUsername.trim();
                     user.fullName = newFullName.trim();
                     user.roleId = newRoleId;
                     user.isActive = newActive;

                     boolean ok = update(user);
                     if ( ok ) {
                            auditLogService.log(actor , "USER_UPDATED" , "USER" , user.id ,
                                    "Updated: " + user.username);
                            return null;
                     }
                     return "Failed to update user";
              } catch ( Exception e ) {
                     e.printStackTrace();
                     return "Error: " + e.getMessage();
              }
       }


       /**
        Verifies a raw password against the user's stored hash. No side effects.

        @param userId
        @param password

        @return */
       public boolean verifyPassword(int userId , char[] password) {
              User user = get(userId);
              if ( user == null || password == null ) {
                     return false;
              }
              return emam1999.auth.internal.PasswordHasher.matches(
                      new String(password) , user.passwordSalt , user.passwordHash);
       }


       public void setLockoutEnabled(boolean enabled) {
              this.lockoutEnabled = enabled;
       }


       public boolean isLockoutEnabled() {
              return lockoutEnabled;
       }


       public User findByUsername(String username) {
              if ( username == null ) {
                     return null;
              }
              List<User> found = getByColumn("username" , username.trim()).execute();
              return found.isEmpty() ? null : found.get(0);
       }


       public List<User> getAllUsersOrdered() {
              return getAllActive().orderBy("full_name").execute();
       }


       /**
        Authenticates a user.

        @return User if valid, or null with an explanation carried by
        the lastAuditEvent (see AuthService.login for the wrapper).
        */
       public AuthResult authenticate(String username , char[] password) {
              if ( username == null || password == null || password.length == 0 ) {
                     auditLogService.log(username , "LOGIN_FAILED" , "USER" , null , "Missing credentials");
                     return AuthResult.fail("Invalid username or password");
              }

              User user = findByUsername(username);
              if ( user == null ) {
                     auditLogService.log(username , "LOGIN_FAILED" , "USER" , null , "Unknown user");
                     return AuthResult.fail("Invalid username or password");
              }

              if ( !user.isActive ) {
                     auditLogService.log(username , "LOGIN_FAILED" , "USER" , user.id , "Account disabled");
                     return AuthResult.fail("Account is disabled");
              }

              if ( lockoutEnabled && user.isLocked() ) {
                     auditLogService.log(username , "LOGIN_FAILED" , "USER" , user.id ,
                             "Locked until " + user.lockedUntil);
                     return AuthResult.fail(
                             "Account is locked. Try again after " + user.lockedUntil);
              }

              boolean ok = PasswordHasher.matches(new String(password) ,
                      user.passwordSalt , user.passwordHash);

              if ( !ok ) {
                     if ( lockoutEnabled ) {
                            user.failedAttempts++;
                            if ( user.failedAttempts >= MAX_FAILED_ATTEMPTS ) {
                                   user.lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
                                   user.failedAttempts = 0;
                            }
                            update(user);
                     }
                     auditLogService.log(username , "LOGIN_FAILED" , "USER" , user.id ,
                             "Bad password" + (lockoutEnabled ? " (attempt " + user.failedAttempts + ")" : ""));
                     return AuthResult.fail("Invalid username or password");
              }

              // Success
              user.failedAttempts = 0;
              user.lockedUntil = null;
              user.lastLogin = LocalDateTime.now();
              update(user);

              auditLogService.log(username , "LOGIN_SUCCESS" , "USER" , user.id , null);
              return AuthResult.success(user);
       }


       public boolean createUser(String username , char[] password ,
               String fullName , int roleId , String actor) {
              try {
                     if ( findByUsername(username) != null ) {
                            return false;
                     }
                     if ( password == null || password.length < 6 ) {
                            return false;
                     }

                     String salt = PasswordHasher.generateSalt();
                     User user = new User();
                     user.username = username.trim();
                     user.fullName = fullName.trim();
                     user.roleId = roleId;
                     user.passwordSalt = salt;
                     user.passwordHash = PasswordHasher.hash(new String(password) , salt);
                     user.isActive = true;

                     boolean saved = save(user);
                     if ( saved ) {
                            auditLogService.log(actor , "USER_CREATED" , "USER" , user.id ,
                                    "Created user " + username);
                     }
                     return saved;
              } catch ( Exception e ) {
                     e.printStackTrace();
                     return false;
              }
       }


       public boolean changePassword(int userId , char[] newPassword , String actor) {
              try {
                     if ( newPassword == null || newPassword.length < 6 ) {
                            return false;
                     }
                     User user = get(userId);
                     if ( user == null ) {
                            return false;
                     }

                     String salt = PasswordHasher.generateSalt();
                     user.passwordSalt = salt;
                     user.passwordHash = PasswordHasher.hash(new String(newPassword) , salt);

                     boolean ok = update(user);
                     if ( ok ) {
                            auditLogService.log(actor , "PASSWORD_CHANGED" , "USER" , user.id , null);
                     }
                     return ok;
              } catch ( Exception e ) {
                     e.printStackTrace();
                     return false;
              }
       }


       /**
        Admin action: resets a user's password to the configured default.
        Does NOT change isActive / failedAttempts / lockedUntil (reset != deactivation),
        and does NOT force a logout of the target user.

        @param userId
        @param defaultPassword
        @param actor

        @return
        */
       public boolean resetPasswordToDefault(int userId , String defaultPassword , String actor) {
              try {
                     if ( defaultPassword == null || defaultPassword.isEmpty() ) {
                            return false;
                     }
                     User user = get(userId);
                     if ( user == null ) {
                            return false;
                     }

                     String salt = PasswordHasher.generateSalt();
                     user.passwordSalt = salt;
                     user.passwordHash = PasswordHasher.hash(defaultPassword , salt);

                     boolean ok = update(user);
                     if ( ok ) {
                            auditLogService.log(actor , "PASSWORD_RESET" , "USER" , user.id ,
                                    "Password reset to default");
                     }
                     return ok;
              } catch ( Exception e ) {
                     return false;
              }
       }


       public boolean setActive(int userId , boolean active , String actor) {
              try {
                     User user = get(userId);
                     if ( user == null ) {
                            return false;
                     }
                     user.isActive = active;
                     if ( active ) {
                            user.failedAttempts = 0;
                            user.lockedUntil = null;
                     }
                     boolean ok = update(user);
                     if ( ok ) {
                            auditLogService.log(actor ,
                                    active ? "USER_ACTIVATED" : "USER_DEACTIVATED" ,
                                    "USER" , user.id , null);
                     }
                     return ok;
              } catch ( Exception e ) {
                     e.printStackTrace();
                     return false;
              }
       }

       /** Result wrapper for authentication. */
       public static class AuthResult {

              public final boolean success;
              public final User user;
              public final String errorMessage;


              private AuthResult(boolean success , User user , String errorMessage) {
                     this.success = success;
                     this.user = user;
                     this.errorMessage = errorMessage;
              }


              public static AuthResult success(User user) {
                     return new AuthResult(true , user , null);
              }


              public static AuthResult fail(String message) {
                     return new AuthResult(false , null , message);
              }

       }

}
