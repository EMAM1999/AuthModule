/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.api;

/**
 Fluent builder for AuthModule configuration.
 Only databasePath is mandatory.

 @author MOHAMMED
 */
public class AuthConfig {

       private String databasePath;
       private String appName = "Application";
       private String logoPath = null;
       private boolean createDefaultAdmin = true;
       private boolean enableLockout = true;
       private String languageCode = "en";   // "en" or "ar"
       private String defaultResetPassword = "@emam1999";


       public AuthConfig language(String code) {
              this.languageCode = "ar".equalsIgnoreCase(code) ? "ar" : "en";
              return this;
       }


       public String getLanguageCode() {
              return languageCode;
       }


       public AuthConfig databasePath(String path) {
              this.databasePath = path;
              return this;
       }


       public AuthConfig appName(String name) {
              this.appName = name;
              return this;
       }


       public AuthConfig logoPath(String path) {
              this.logoPath = path;
              return this;
       }


       public AuthConfig createDefaultAdmin(boolean b) {
              this.createDefaultAdmin = b;
              return this;
       }


       public AuthConfig enableLockout(boolean b) {
              this.enableLockout = b;
              return this;
       }


       /**
        Sets the password used by admin "Reset Password" actions.
        Defaults to "@emam1999".
        */
       public AuthConfig defaultResetPassword(String password) {
              this.defaultResetPassword = (password == null || password.isEmpty())
                      ? "@emam1999" : password;
              return this;
       }


       public String getDefaultResetPassword() {
              return defaultResetPassword;
       }

       // ---- Accessors (package-friendly for internal use) ----

       public String getDatabasePath() {
              if ( databasePath == null || databasePath.trim().isEmpty() ) {
                     throw new IllegalStateException("AuthConfig.databasePath is required");
              }
              return databasePath;
       }


       public String getAppName() {
              return appName;
       }


       public String getLogoPath() {
              return logoPath;
       }


       public boolean shouldCreateDefaultAdmin() {
              return createDefaultAdmin;
       }


       public boolean isLockoutEnabled() {
              return enableLockout;
       }

}