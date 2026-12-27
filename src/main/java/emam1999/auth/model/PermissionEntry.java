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

/**
 One atomic permission = (pageKey, action).
 Example: pageKey="sales", action="add" → "sales:add".

 Rows are auto-created when a Page is registered
 (one row per action per page).

 @author MOHAMMED
 */
@DbTable(name = "auth_permissions")
public class PermissionEntry extends BaseEntity {

       @DbForeignKey(references = Page.class , column = "page_id" , onDelete = "CASCADE")
       public Integer pageId;

       @DbField(nullable = false , columnName = "action")
       public String action;   // VIEW / ADD / EDIT / DELETE


       public PermissionEntry() {
       }


       @Override
       public void autoCreateVariables() {
              if ( action != null ) {
                     action = action.trim().toLowerCase();
              }
       }


       @Override
       public String getValidationErrors() {
              if ( !validateId(pageId) ) {
                     return "Page is required";
              }
              if ( !validateNotEmpty(action) ) {
                     return "Action is required";
              }
              return null;
       }


       /**
        Convenience: returns the composite key as a string.
        Requires knowing the page key — supplied by callers that loaded the Page.
        */
       public String compositeKey(String pageKey) {
              return pageKey + ":" + action;
       }


       @Override
       public String toString() {
              return action;
       }

}
