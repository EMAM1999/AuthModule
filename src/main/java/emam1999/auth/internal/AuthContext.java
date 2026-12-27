/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.internal;

import emam1999.auth.service.*;
import java.sql.Connection;

/**
 Internal container for all services. Not exported to the host app.

 @author MOHAMMED
 */
public class AuthContext {

       public final Connection connection;

       public final AuditLogService auditLogService;
       public final PermissionEntryService permissionEntryService;
       public final PageService pageService;
       public final RolePermissionService rolePermissionService;
       public final RoleService roleService;
       public final UserService userService;


       public AuthContext(Connection connection) throws Exception {
              this.connection = connection;

              this.auditLogService = new AuditLogService(connection);
              this.permissionEntryService = new PermissionEntryService(connection);
              this.pageService = new PageService(connection , permissionEntryService);
              this.rolePermissionService = new RolePermissionService(connection , permissionEntryService);
              this.roleService = new RoleService(connection , rolePermissionService , pageService, auditLogService);
              this.userService = new UserService(connection , auditLogService);
       }

}
