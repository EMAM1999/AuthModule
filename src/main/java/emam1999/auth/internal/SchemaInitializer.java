/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.internal;

import emam1999.auth.model.*;
import emam1999.databasemanager.generic.TableManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 Creates all auth tables and any constraints the annotation framework
 can't express (composite uniques, indexes).

 @author MOHAMMED
 */
public class SchemaInitializer {

       private final Connection connection;


       public SchemaInitializer(Connection connection) {
              this.connection = connection;
       }


       public void initialize() throws Exception {
              TableManager tm = new TableManager(connection);

              // Order matters if FKs were enforced at CREATE time;
              // TableManager sorts topologically anyway.
              tm.createAllTables(
                      Role.class ,
                      Page.class ,
                      PermissionEntry.class ,
                      RolePermission.class ,
                      User.class ,
                      AuditLog.class
              );

              // Composite unique + supporting indexes
              exec("CREATE UNIQUE INDEX IF NOT EXISTS ux_role_perms "
                      + "ON auth_role_permissions(role_id, permission_id)");

              exec("CREATE UNIQUE INDEX IF NOT EXISTS ux_perm_page_action "
                      + "ON auth_permissions(page_id, action)");

              exec("CREATE INDEX IF NOT EXISTS ix_users_username "
                      + "ON auth_users(username)");

              exec("CREATE INDEX IF NOT EXISTS ix_role_perms_role "
                      + "ON auth_role_permissions(role_id)");

              exec("CREATE INDEX IF NOT EXISTS ix_audit_created "
                      + "ON auth_audit_log(created_at)");
       }


       private void exec(String sql) {
              try ( Statement st = connection.createStatement() ) {
                     st.execute(sql);
              } catch ( SQLException e ) {
                     // Ignore "already exists" errors
                     String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
                     if ( !msg.contains("already exists") && !msg.contains("duplicate") ) {
                            System.err.println("[AuthSchema] " + sql + " -> " + e.getMessage());
                     }
              }
       }

}
