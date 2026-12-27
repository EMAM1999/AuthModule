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
 A page registered by the host application.
 Example: pageKey = "sales", displayName = "Sales Invoices".

 The host app must call AuthModule.registerPage(key, name) before
 the Role Management UI can show checkboxes for this page.

 @author MOHAMMED

 */
@DbTable(name = "auth_pages")
public class Page extends BaseEntity {

       @DbField(nullable = false , columnName = "page_key" , unique = true)
       public String pageKey;

       @DbField(nullable = false , columnName = "display_name")
       public String displayName;

       @DbField(nullable = false , columnName = "display_order" , defaultValue = "0")
       public int displayOrder;


       public Page() {
              this.displayOrder = 0;
       }


       @Override
       public void autoCreateVariables() {
              if ( pageKey != null ) {
                     pageKey = pageKey.trim().toLowerCase();
              }
              if ( displayName != null ) {
                     displayName = displayName.trim();
              }
       }


       @Override
       public String getValidationErrors() {
              if ( !validateNotEmpty(pageKey) ) {
                     return "Page key is required";
              }
              if ( !validateText(pageKey , 2 , 50) ) {
                     return "Page key must be 2-50 chars";
              }
              if ( !validateNotEmpty(displayName) ) {
                     return "Display name is required";
              }
              return null;
       }


       @Override
       public String toString() {
              return displayName;
       }

}
