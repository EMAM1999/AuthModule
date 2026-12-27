/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.model.Page;
import emam1999.auth.model.PermissionEntry;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**

 @author MOHAMMED
 */

public class PageService extends GenericService<Page> {

       /** The standard actions each page supports. */
       public static final List<String> STANDARD_ACTIONS
               = Arrays.asList("view" , "add" , "edit" , "delete");

       private final PermissionEntryService permissionEntryService;


       public PageService(Connection connection ,
               PermissionEntryService permissionEntryService)
               throws ConnectionException {
              super(connection , Page.class);
              this.permissionEntryService = permissionEntryService;
       }


       public Page findByKey(String pageKey) {
              if ( pageKey == null ) {
                     return null;
              }
              List<Page> found = getByColumn("page_key" , pageKey.toLowerCase().trim()).execute();
              return found.isEmpty() ? null : found.get(0);
       }


       public List<Page> getAllPagesOrdered() {
              return getAllActive().orderBy("display_order" , "display_name").execute();
       }


       /**
        Registers a page. If the page already exists, only updates displayName
        and order. Ensures the standard permission rows exist.

        Idempotent — safe to call on every app start.
        */
       public Page registerPage(String pageKey , String displayName , int order) throws SQLException {
              beginTransaction();
              try {
                     Page page = findByKey(pageKey);
                     if ( page == null ) {
                            page = new Page();
                            page.pageKey = pageKey;
                            page.displayName = displayName;
                            page.displayOrder = order;
                            if ( !save(page) ) {
                                   throw new SQLException("Failed to save page: " + pageKey);
                            }
                     } else {
                            boolean dirty = false;
                            if ( displayName != null && !displayName.equals(page.displayName) ) {
                                   page.displayName = displayName;
                                   dirty = true;
                            }
                            if ( page.displayOrder != order ) {
                                   page.displayOrder = order;
                                   dirty = true;
                            }
                            if ( dirty ) {
                                   update(page);
                            }
                     }

                     // Ensure one PermissionEntry per standard action
                     for ( String action : STANDARD_ACTIONS ) {
                            if ( permissionEntryService.find(page.id , action) == null ) {
                                   PermissionEntry pe = new PermissionEntry();
                                   pe.pageId = page.id;
                                   pe.action = action;
                                   permissionEntryService.save(pe);
                            }
                     }

                     commitTransaction();
                     return page;
              } catch ( Exception e ) {
                     rollbackTransaction();
                     throw new SQLException("registerPage failed: " + e.getMessage() , e);
              }
       }


       /**
        Ensures the given list of custom action strings exist for this page
        beyond the STANDARD_ACTIONS. (Optional — use only if you need actions
        like "approve", "export", "print", etc.)
        */
       public void ensureActions(int pageId , List<String> extraActions) throws SQLException {
              beginTransaction();
              try {
                     for ( String action : extraActions ) {
                            if ( permissionEntryService.find(pageId , action) == null ) {
                                   PermissionEntry pe = new PermissionEntry();
                                   pe.pageId = pageId;
                                   pe.action = action;
                                   permissionEntryService.save(pe);
                            }
                     }
                     commitTransaction();
              } catch ( Exception e ) {
                     rollbackTransaction();
                     throw new SQLException("ensureActions failed: " + e.getMessage() , e);
              }
       }

}
