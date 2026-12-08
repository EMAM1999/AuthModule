/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package api;

import internal.*;
import model.Role;
import model.User;
import service.*;
import ui.LoginView;
import ui.RoleManagementView;
import databasemanager.DatabaseConnection;

import javafx.stage.Stage;

import java.util.*;
import java.util.function.Consumer;
import javafx.scene.layout.*;
import ui.UserManagementView;

/**
 AuthModule — single point of entry for the host application.

 Typical usage from the host:

 AuthModule auth = AuthModule.initialize(
 new AuthConfig()
 .databasePath("C:\\myapp\\auth.db")
 .appName("Shop Manager")
 .createDefaultAdmin(true));

 auth.registerPage("sales", "Sales Invoices", 1);
 auth.registerPage("items", "Items", 2);
 *   // ...

 auth.showLogin(stage, () -> {
 *       // show main app
 });

 *   // later, anywhere:
 if (auth.can("sales:add")) { ... }
 auth.require("sales:delete"); // throws AccessDeniedException

 @author MOHAMMED
 */
public final class AuthModule {

       private static AuthModule INSTANCE;

       private final AuthConfig config;
       private final DatabaseConnection dbConnection;
       private final AuthContext ctx;
       private AuthSession currentSession;

       private int passwordMinLength = 6;
       private String passwordRegex = null;   // null = no regex check


       private AuthModule(AuthConfig config ,
               DatabaseConnection dbConnection ,
               AuthContext ctx) {
              this.config = config;
              this.dbConnection = dbConnection;
              this.ctx = ctx;
       }


       /** Returns a Pane that manages users. Only for admins.

        @return */
       public Pane getUserManagementPane() {
              requireAdminForAdminScreens("users");
              UserManagementView v = new UserManagementView(this);
              return v.getPane();
       }


       /** Returns a Pane that manages roles + permissions. Only for admins.

        @return */
       public Pane getRoleManagementPane() {
              requireAdminForAdminScreens("roles");
              RoleManagementView v = new RoleManagementView(this);
              return v.getPane();
       }


       private void requireAdminForAdminScreens(String what) {
              System.out.println(currentSession.permissions);
              if ( !isLoggedIn() || (!currentSession.isAdmin() && !currentSession.can(what, Permission.VIEW)) ) {
                     throw new AccessDeniedException(
                             "Only admins can access " + what + " management");
              }
       }

       // -----------------------------------------------------------------
       // LIFECYCLE
       // -----------------------------------------------------------------

       public static synchronized AuthModule initialize(AuthConfig config) throws AuthException {
              if ( INSTANCE != null ) {
                     return INSTANCE;
              }

              try {
                     setLanguage(config.getLanguageCode());
                     DatabaseConnection db = new DatabaseConnection(config.getDatabasePath());
                     db.startConnection();

                     new SchemaInitializer(db.getConnection()).initialize();
                     AuthContext ctx = new AuthContext(db.getConnection());
                     ctx.userService.setLockoutEnabled(config.isLockoutEnabled());
                     new Seeder(ctx.roleService , ctx.userService).seed(config.shouldCreateDefaultAdmin());

                     INSTANCE = new AuthModule(config , db , ctx);
                     return INSTANCE;
              } catch ( Exception e ) {
                     throw new AuthException("Failed to initialize AuthModule" , e);
              }
       }


       public static void setLanguage(String language) {
              internal.Lang.setLanguage("ar".equals(language)
                      ? internal.Lang.Language.ARABIC
                      : internal.Lang.Language.ENGLISH);
       }


       public static AuthModule getInstance() {
              if ( INSTANCE == null ) {
                     throw new IllegalStateException(
                             "AuthModule not initialized. Call AuthModule.initialize(config) first.");
              }
              return INSTANCE;
       }


       public void shutdown() {
              try {
                     if ( dbConnection != null ) {
                            dbConnection.closeConnection();
                     }
              } catch ( Exception e ) {
                     // swallow
              }
              INSTANCE = null;
              currentSession = null;
       }

       // -----------------------------------------------------------------
       // PAGE REGISTRATION (do once at host startup)
       // -----------------------------------------------------------------

       /**
        Registers a page and ensures the four standard permission rows exist.
        Idempotent. Call for every page your host app supports.
        */
       public void registerPage(String pageKey , String displayName , int order) {
              try {
                     ctx.pageService.registerPage(pageKey , displayName , order);
              } catch ( Exception e ) {
                     throw new RuntimeException("registerPage(" + pageKey + ") failed" , e);
              }
       }


       public void registerPage(String pageKey , String displayName) {
              registerPage(pageKey , displayName , 0);
       }

       // -----------------------------------------------------------------
       // LOGIN / LOGOUT
       // -----------------------------------------------------------------

       /**
        Shows the built-in login screen. Blocks until success or the
        user closes the window. On success, sets the current session and
        invokes onSuccess.
        */
       public void showLogin(Stage owner , Runnable onSuccess) {
              LoginView view = new LoginView(this , config);
              view.show(owner , session -> {
                     currentSession = session;
                     if ( onSuccess != null ) {
                            onSuccess.run();
                     }
              });
       }


       public void showLogin(Stage owner , Consumer<AuthSession> onSuccess) {
              LoginView view = new LoginView(this , config);
              view.show(owner , session -> {
                     currentSession = session;
                     if ( onSuccess != null ) {
                            onSuccess.accept(session);
                     }
              });
       }


       public void logout() {
              currentSession = null;
       }


       public boolean isLoggedIn() {
              return currentSession != null;
       }


       public AuthSession getCurrentSession() {
              return currentSession;
       }

       // -----------------------------------------------------------------
       // ACCESS CHECKS (use in host code)
       // -----------------------------------------------------------------

       public boolean can(String permission) {
              return currentSession != null && currentSession.can(permission);
       }


       public boolean can(String pageKey , String action) {
              return currentSession != null && currentSession.can(pageKey , action);
       }


       public boolean canAny(String... permissions) {
              if ( currentSession == null ) {
                     return false;
              }
              for ( String p : permissions ) {
                     if ( currentSession.can(p) ) {
                            return true;
                     }
              }
              return false;
       }


       public boolean canAll(String... permissions) {
              if ( currentSession == null ) {
                     return false;
              }
              for ( String p : permissions ) {
                     if ( !currentSession.can(p) ) {
                            return false;
                     }
              }
              return true;
       }


       /** Throws AccessDeniedException if the permission is missing. */
       public void require(String permission) {
              if ( !can(permission) ) {
                     throw new AccessDeniedException("Missing permission: " + permission);
              }
       }


       public void require(String pageKey , String action) {
              require(Permission.of(pageKey , action));
       }


       // -----------------------------------------------------------------
       // ADMIN SCREENS
       // -----------------------------------------------------------------
       public void showUserManagement(Stage owner) {
              if ( !isLoggedIn() || !currentSession.isAdmin() ) {
                     throw new AccessDeniedException("Only admins can manage users");
              }
              new UserManagementView(this).show(owner);
       }


       public void showRoleManagement(Stage owner) {
              if ( !isLoggedIn() || !currentSession.isAdmin() ) {
                     throw new AccessDeniedException("Only admins can manage roles");
              }
              new RoleManagementView(this).show(owner);
       }


       // -----------------------------------------------------------------
       // PROFILE (any logged-in user)
       // -----------------------------------------------------------------
       /** Embeddable profile pane for the currently logged-in user. */
       public Pane getProfilePane() {
              if ( !isLoggedIn() ) {
                     throw new AccessDeniedException("Login required to view profile");
              }
              ui.ProfileView v = new ui.ProfileView(this);
              return v.getPane();
       }


       /** Convenience: open the profile in its own window. */
       public void showProfile(Stage owner) {
              if ( !isLoggedIn() ) {
                     throw new AccessDeniedException("Login required to view profile");
              }
              new ui.ProfileView(this).showAsWindow(owner);
       }


       /** Configured default password used by admin "Reset Password". */
       public String getDefaultResetPassword() {
              return config.getDefaultResetPassword();
       }

       // -----------------------------------------------------------------
       // PACKAGE-PRIVATE HELPERS FOR THE UI LAYER
       // (UI classes live in "ui", so we keep these public-but-documented)
       // -----------------------------------------------------------------

       /** Used by LoginView. Builds an AuthSession or throws AuthException. */
       public AuthSession authenticate(String username , char[] password) throws AuthException {
              UserService.AuthResult result = ctx.userService.authenticate(username , password);
              if ( !result.success ) {
                     throw new AuthException(result.errorMessage);
              }
              User user = result.user;
              Role role = ctx.roleService.get(user.roleId);
              if ( role == null ) {
                     throw new AuthException("User has an invalid role");
              }

              Set<String> permissions = ctx.roleService.getAllPermissionStrings(role.id);
              return new AuthSession(
                      user.id , user.username , user.fullName ,
                      role.id , role.name , permissions
              );
       }


       /** Exposed to UI packages — the raw services they need. */
       public UserService userService() {
              return ctx.userService;
       }


       public RoleService roleService() {
              return ctx.roleService;
       }


       public PageService pageService() {
              return ctx.pageService;
       }


       public PermissionEntryService permissionService() {
              return ctx.permissionEntryService;
       }


       public RolePermissionService rolePermissionService() {
              return ctx.rolePermissionService;
       }


       public AuditLogService auditLogService() {
              return ctx.auditLogService;
       }


       public AuthConfig getConfig() {
              return config;
       }


       // Password 
       public void setPasswordPolicy(int minLength , String regex) {
              this.passwordMinLength = Math.max(1 , minLength);
              this.passwordRegex = (regex == null || regex.trim().isEmpty()) ? null : regex;
       }


       public int getPasswordMinLength() {
              return passwordMinLength;
       }


       public String getPasswordRegex() {
              return passwordRegex;
       }


       /** Returns null if valid, or a localized error message.

        @param password

        @return */
       public String validatePassword(char[] password) {
              if ( password == null ) {
                     return internal.Lang.t("users.password.too.short" , passwordMinLength);
              }
              String s = new String(password);
              if ( s.length() < passwordMinLength ) {
                     return internal.Lang.t("users.password.too.short" , passwordMinLength);
              }
              if ( passwordRegex != null && !s.matches(passwordRegex) ) {
                     return internal.Lang.t("users.password.regex.fail");
              }
              return null;
       }

// --- Lockout toggle (runtime) ---
       private boolean lockoutEnabled = true;


       public void setLockoutEnabled(boolean enabled) {
              this.lockoutEnabled = enabled;
              ctx.userService.setLockoutEnabled(enabled);
       }


       public boolean isLockoutEnabled() {
              return lockoutEnabled;
       }

}
