/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.model.Page;
import emam1999.auth.model.PermissionEntry;
import emam1999.auth.model.Role;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/**

 @author MOHAMMED
 */
public class RoleService extends GenericService<Role> {

       private final RolePermissionService rolePermissionService;
       private final PageService pageService;
       private final AuditLogService auditLogService;


       public RoleService(Connection connection ,
               RolePermissionService rolePermissionService ,
               PageService pageService , AuditLogService auditLogService) throws ConnectionException {
              super(connection , Role.class);
              this.rolePermissionService = rolePermissionService;
              this.pageService = pageService;
              this.auditLogService = auditLogService;
       }


       /**
        Updates a role's name and description. Prevents renaming to an existing name.
        Returns null on success, or a localized error message.

        @param roleId
        @param newName
        @param actor
        @param newDescription

        @return
        */
       public String updateRole(int roleId , String newName , String newDescription , String actor) {
              try {
                     Role role = get(roleId);
                     if ( role == null ) {
                            return "Role not found";
                     }

                     Role clash = findByName(newName);
                     if ( clash != null && !clash.id.equals(role.id) ) {
                            return "Role name already exists";
                     }

                     // Do not allow renaming the ADMIN role
                     if ( role.isSystem && !newName.equalsIgnoreCase(role.name) ) {
                            return "System role name cannot be changed";
                     }

                     role.name = newName.trim();
                     role.description = newDescription == null ? "" : newDescription.trim();

                     boolean ok = update(role);
                     if ( ok ) {
                            auditLogService.log(actor , "ROLE_UPDATED" , "ROLE" , role.id ,
                                    "Updated: " + role.name);
                            return null;
                     }
                     return "Failed to update role";
              } catch ( Exception e ) {
                     e.printStackTrace();
                     return "Error: " + e.getMessage();
              }
       }


       public Role findByName(String name) {
              if ( name == null ) {
                     return null;
              }
              List<Role> found = getByColumn("name" , name.trim()).execute();
              return found.isEmpty() ? null : found.get(0);
       }


       public List<Role> getAllRolesOrdered() {
              return getAllActive().orderBy("name").execute();
       }


       /** Prevent deletion of protected system roles (Admin). */
       public boolean canDelete(Role role) {
              if ( role == null ) {
                     return false;
              }
              if ( role.isSystem ) {
                     return false;
              }
              // Do not allow deleting the last Admin role
              if ( "ADMIN".equalsIgnoreCase(role.name) ) {
                     long adminCount = getAllActive()
                             .where("UPPER(name) = ?" , "ADMIN")
                             .count();
                     return adminCount > 1;
              }
              return true;
       }


       @Override
       public boolean delete(int id) {
              Role role = get(id);
              if ( !canDelete(role) ) {
                     return false;
              }
              return super.delete(id);
       }

       // ---------------- ROLE PERMISSION GRID ----------------

       /**
        Returns the FULL permission matrix as a Map:
        { pageId -> Set<permissionId granted to this role> }

        The Role Management UI uses this to render checkboxes.
        */
       public Map<Integer , Set<Integer>> getGrantedMatrix(int roleId) {
              Set<Integer> granted = new HashSet<>(rolePermissionService.getGrantedPermissionIds(roleId));
              Map<Integer , Set<Integer>> matrix = new LinkedHashMap<>();

              for ( Page page : pageService.getAllPagesOrdered() ) {
                     // Collect the permission IDs that belong to this page
                     Set<Integer> grantedOnPage = new HashSet<>();
                     for ( PermissionEntry pe : pageServiceActions(page.id) ) {
                            if ( granted.contains(pe.id) ) {
                                   grantedOnPage.add(pe.id);
                            }
                     }
                     matrix.put(page.id , grantedOnPage);
              }
              return matrix;
       }


       /** Internal helper: returns permission entries of a given page. */
       private List<PermissionEntry> pageServiceActions(int pageId) {
              return rolePermissionService.getPermissionEntriesForPage(pageId);
       }


       /**
        Atomically replaces the permission set for the given role.

        @param grantedPermissionIds complete desired set — anything not in
        the set will be removed.
        */
       public void setGrantedPermissions(int roleId , Set<Integer> grantedPermissionIds) throws SQLException {
              beginTransaction();
              try {
                     rolePermissionService.replaceAll(roleId , grantedPermissionIds);
                     commitTransaction();
              } catch ( Exception e ) {
                     rollbackTransaction();
                     throw new SQLException("Failed to update role permissions: " + e.getMessage() , e);
              }
       }


       /**
        Convenience: checks if role has (pageKey, action).
        Used at runtime by AuthSession to answer can("page:action").
        */
       public boolean hasPermission(int roleId , String pageKey , String action) {
              Role role = get(roleId);
              if ( role != null && role.isAdminRole() ) {
                     return true; // Admin has everything
              }
              Page page = pageService.findByKey(pageKey);
              if ( page == null ) {
                     return false;
              }

              PermissionEntry pe = rolePermissionService.findPermission(page.id , action);
              if ( pe == null ) {
                     return false;
              }

              return rolePermissionService.isGranted(roleId , pe.id);
       }


       /** Full set of "pageKey:action" strings for the role. */
       public Set<String> getAllPermissionStrings(int roleId) {
              Role role = get(roleId);
              Set<String> result = new HashSet<>();

              Map<Integer , Page> pagesById = new HashMap<>();
              for ( Page p : pageService.getAllPagesOrdered() ) {
                     pagesById.put(p.id , p);
              }

              // For Admin: grant everything
              if ( role != null && role.isAdminRole() ) {
                     for ( Page p : pagesById.values() ) {
                            for ( PermissionEntry pe : rolePermissionService.getPermissionEntriesForPage(p.id) ) {
                                   result.add(p.pageKey + ":" + pe.action);
                            }
                     }
                     return result;
              }

              Set<Integer> granted = new HashSet<>(rolePermissionService.getGrantedPermissionIds(roleId));
              for ( Page p : pagesById.values() ) {
                     for ( PermissionEntry pe : rolePermissionService.getPermissionEntriesForPage(p.id) ) {
                            if ( granted.contains(pe.id) ) {
                                   result.add(p.pageKey + ":" + pe.action);
                            }
                     }
              }
              return result;
       }

}
