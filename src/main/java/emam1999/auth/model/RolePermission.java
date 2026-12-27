/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.model;

import emam1999.databasemanager.generic.BaseEntity;
import emam1999.databasemanager.generic.annotations.DbForeignKey;
import emam1999.databasemanager.generic.annotations.DbTable;

/**
 Join row: grants ONE permission to ONE role.
 Kept as a BaseEntity so it flows through GenericService/GenericRepository
 (status, audit fields, soft-delete, transactions).

 A unique (role_id, permission_id) is enforced by the schema initializer
 (the annotation framework doesn't support composite uniques yet).


 @author MOHAMMED
 */
@DbTable(name = "auth_role_permissions")
public class RolePermission extends BaseEntity {

       @DbForeignKey(references = Role.class , column = "role_id" , onDelete = "CASCADE")
       public Integer roleId;

       @DbForeignKey(references = PermissionEntry.class , column = "permission_id" , onDelete = "CASCADE")
       public Integer permissionId;


       public RolePermission() {
       }


       @Override
       public void autoCreateVariables() {
       }


       @Override
       public String getValidationErrors() {
              if ( !validateId(roleId) ) {
                     return "Role is required";
              }
              if ( !validateId(permissionId) ) {
                     return "Permission is required";
              }
              return null;
       }


       @Override
       public String toString() {
              return "role=" + roleId + ", perm=" + permissionId;
       }

}
