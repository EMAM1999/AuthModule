/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.model.AuditLog;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

/**
 @author MOHAMMED
 */
public class AuditLogService extends GenericService<AuditLog> {

       public AuditLogService(Connection connection) throws ConnectionException {
              super(connection , AuditLog.class);
       }


       /**
        Fire-and-forget audit writer. Never throws — auth must not fail
        because audit logging failed.
        */
       public void log(String actorUsername , String eventType ,
               String targetType , Integer targetId , String details) {
              try {
                     AuditLog entry = new AuditLog();
                     entry.actorUsername = actorUsername;
                     entry.eventType = eventType;
                     entry.targetType = targetType;
                     entry.targetId = targetId;
                     entry.details = details == null ? "" : details;
                     save(entry);
              } catch ( Exception e ) {
                     System.err.println("[AuditLog] Failed to write: " + e.getMessage());
              }
       }


       /** Recent entries newest first. */
       public List<AuditLog> getRecent(int limit) {
              return getAllActive()
                      .orderBy("created_at DESC")
                      .limit(limit)
                      .execute();
       }


       /** All entries for a target (e.g. all events on user id 3). */
       public List<AuditLog> getForTarget(String targetType , int targetId) {
              return getAllActive()
                      .where("target_type = ? AND target_id = ?" , targetType , targetId)
                      .orderBy("created_at DESC")
                      .execute();
       }


       /** Convenience for time-range queries. */
       public List<AuditLog> getBetween(LocalDateTime from , LocalDateTime to) {
              return getAllActive()
                      .where("created_at >= ? AND created_at <= ?" , from , to)
                      .orderBy("created_at DESC")
                      .execute();
       }

}
