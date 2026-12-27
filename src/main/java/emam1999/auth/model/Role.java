/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.model;

import emam1999.databasemanager.generic.BaseEntity;
import emam1999.databasemanager.generic.annotations.DbField;
import emam1999.databasemanager.generic.annotations.DbTable;

/**
 A role groups permissions. Every user has exactly one role.

 System roles (isSystem = true) cannot be deleted and keep their
 Admin role guaranteed access to role/user management.

 @author MOHAMMED
 */
@DbTable(name = "auth_roles")
public class Role extends BaseEntity {

       @DbField(nullable = false , columnName = "name" , unique = true)
       public String name;

       @DbField(columnName = "description")
       public String description;

       @DbField(nullable = false , columnName = "is_system" , defaultValue = "0")
       public boolean isSystem;


       public Role() {
              this.isSystem = false;
       }


       @Override
       public void autoCreateVariables() {
              if ( name != null ) {
                     name = name.trim();
              }
              if ( description != null ) {
                     description = description.trim();
              }
       }


       @Override
       public String getValidationErrors() {
              if ( !validateNotEmpty(name) ) {
                     return "Role name is required";
              }
              if ( !validateText(name , 2 , 50) ) {
                     return "Role name must be between 2 and 50 characters";
              }
              return null;
       }


       public boolean isAdminRole() {
              return "ADMIN".equalsIgnoreCase(name);
       }


       @Override
       public String toString() {
              return name + (description != null ? " — " + description : "");
       }

}
