/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.api;

/**
 Helpers for building permission strings ("page:action").
 The actual valid set is data-driven — it lives in the pages/permissions
 tables and depends on what the host app registered.

 Usage from host:
 auth.can(Permission.of("sales", Permission.ADD))
 auth.require(Permission.of("items", Permission.DELETE))

 @author MOHAMMED
 */
public final class Permission {

       public static final String VIEW = "view";
       public static final String ADD = "add";
       public static final String EDIT = "edit";
       public static final String DELETE = "delete";


       private Permission() {
       }


       public static String of(String pageKey , String action) {
              if ( pageKey == null || action == null ) {
                     return "";
              }
              return pageKey.toLowerCase().trim() + ":" + action.toLowerCase().trim();
       }

}
