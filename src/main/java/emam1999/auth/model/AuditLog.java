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
 Records every significant auth event (login, logout, user created,
 permission changed, etc.). Used for compliance and debugging.

 NOTE: audit rows must survive soft-deletes of users/roles, so we store
 the username/roleName as plain strings (snapshot at time of event),
 not as foreign keys.

 @author MOHAMMED
 */
@DbTable(name = "auth_audit_log")
public class AuditLog extends BaseEntity {

       @DbField(columnName = "actor_username")
       public String actorUsername;

       @DbField(nullable = false , columnName = "event_type")
       public String eventType;   // LOGIN_SUCCESS, LOGIN_FAILED, USER_CREATED, ...

       @DbField(columnName = "target_type")
       public String targetType;  // USER, ROLE, PERMISSION

       @DbField(columnName = "target_id")
       public Integer targetId;

       @DbField(columnName = "details" , defaultValue = "")
       public String details;

       @DbField(columnName = "ip_address")
       public String ipAddress;


       public AuditLog() {
       }


       @Override
       public void autoCreateVariables() {
              if ( details == null ) {
                     details = "";
              }
       }


       @Override
       public String getValidationErrors() {
              if ( !validateNotEmpty(eventType) ) {
                     return "Event type is required";
              }
              return null;
       }

}
