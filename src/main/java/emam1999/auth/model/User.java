/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.model;

import emam1999.databasemanager.generic.BaseEntity;
import emam1999.databasemanager.generic.annotations.DbField;
import emam1999.databasemanager.generic.annotations.DbForeignKey;
import emam1999.databasemanager.generic.annotations.DbTable;

import java.time.LocalDateTime;

/**
 Application user. Password is stored as a salted, iterated SHA-256 hash.
 The hashing logic lives in internal/PasswordHasher.

 @author MOHAMMED
 */
@DbTable(name = "auth_users")
public class User extends BaseEntity {

       @DbField(nullable = false , columnName = "username" , unique = true)
       public String username;

       @DbField(nullable = false , columnName = "password_hash")
       public String passwordHash;

       @DbField(nullable = false , columnName = "password_salt")
       public String passwordSalt;

       @DbField(nullable = false , columnName = "full_name")
       public String fullName;

       @DbForeignKey(references = Role.class , column = "role_id" , onDelete = "RESTRICT")
       public Integer roleId;

       @DbField(nullable = false , columnName = "is_active" , defaultValue = "1")
       public boolean isActive;

       @DbField(columnName = "last_login")
       public LocalDateTime lastLogin;

       @DbField(columnName = "failed_attempts" , defaultValue = "0")
       public int failedAttempts;

       @DbField(columnName = "locked_until")
       public LocalDateTime lockedUntil;


       public User() {
              this.isActive = true;
              this.failedAttempts = 0;
       }


       @Override
       public void autoCreateVariables() {
              if ( username != null ) {
                     username = username.trim();
              }
              if ( fullName != null ) {
                     fullName = fullName.trim();
              }
       }


       @Override
       public String getValidationErrors() {
              if ( !validateNotEmpty(username) ) {
                     return "Username is required";
              }
              if ( !validateText(username , 3 , 50) ) {
                     return "Username must be 3-50 characters";
              }
              if ( !validateNotEmpty(fullName) ) {
                     return "Full name is required";
              }
              if ( !validateId(roleId) ) {
                     return "Role is required";
              }
              return null;
       }


       /** True if the account is temporarily locked due to failed logins. */
       public boolean isLocked() {
              return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
       }


       @Override
       public String toString() {
              return fullName + " (" + username + ")";
       }

}
