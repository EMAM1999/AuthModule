/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.service;

import emam1999.auth.model.PermissionEntry;
import emam1999.databasemanager.exceptions.ConnectionException;
import emam1999.databasemanager.generic.GenericService;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
/**

 @author MOHAMMED
 */

public class PermissionEntryService extends GenericService<PermissionEntry> {

    public PermissionEntryService(Connection connection) throws ConnectionException {
        super(connection, PermissionEntry.class);
    }

    public PermissionEntry find(int pageId, String action) {
        List<PermissionEntry> found = getAllActive()
                .where("page_id = ? AND action = ?", pageId, action.toLowerCase())
                .limit(1)
                .execute();
        return found.isEmpty() ? null : found.get(0);
    }

    public List<PermissionEntry> getAllForPage(int pageId) {
        return getAllActive().where("page_id = ?", pageId).execute();
    }

    /** Map keyed by permissionId → PermissionEntry. */
    public Map<Integer, PermissionEntry> getMapByPage(int pageId) {
        Map<Integer, PermissionEntry> map = new HashMap<>();
        for (PermissionEntry p : getAllForPage(pageId)) {
            map.put(p.id, p);
        }
        return map;
    }
}