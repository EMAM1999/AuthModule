/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.model.PermissionEntry;
import emam1999.auth.model.RolePermission;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.util.*;
import java.util.stream.Collectors;

/**

 @author MOHAMMED
 */
public class RolePermissionService extends GenericService<RolePermission> {

       private final PermissionEntryService permissionEntryService;


       public RolePermissionService(Connection connection ,
               PermissionEntryService permissionEntryService)
               throws ConnectionException {
              super(connection , RolePermission.class);
              this.permissionEntryService = permissionEntryService;
       }


       public List<Integer> getGrantedPermissionIds(int roleId) {
              return getAllActive()
                      .where("role_id = ?" , roleId)
                      .execute()
                      .stream()
                      .map(rp -> rp.permissionId)
                      .collect(Collectors.toList());
       }


       public boolean isGranted(int roleId , int permissionId) {
              return getAllActive()
                      .where("role_id = ? AND permission_id = ?" , roleId , permissionId)
                      .count() > 0;
       }


       public PermissionEntry findPermission(int pageId , String action) {
              return permissionEntryService.find(pageId , action);
       }


       public List<PermissionEntry> getPermissionEntriesForPage(int pageId) {
              return permissionEntryService.getAllForPage(pageId);
       }


       /**
        Atomic replace: delete all existing grants for this role,
        insert the given set. Must be called inside a transaction
        (RoleService.setGrantedPermissions does that).
        */
       public void replaceAll(int roleId , Set<Integer> permissionIds) throws Exception {
              // Hard-delete existing grants (no soft-delete for join rows)
              List<RolePermission> existing = getAllActive()
                      .where("role_id = ?" , roleId)
                      .execute();
              for ( RolePermission rp : existing ) {
                     hardDelete(rp.id);
              }

              // Insert new ones
              for ( Integer pid : permissionIds ) {
                     RolePermission rp = new RolePermission();
                     rp.roleId = roleId;
                     rp.permissionId = pid;
                     save(rp);
              }
       }

}
