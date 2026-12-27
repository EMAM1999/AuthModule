package  emam1999.auth.security.db;

import  emam1999.databasemanager.exceptions.ConnectionException;
import  emam1999.databasemanager.generic.GenericService;
import emam1999.auth.security.db.Subscription;
import java.sql.Connection;

public class SubscriptionService extends GenericService<Subscription> {

       public SubscriptionService(Connection connection) throws ConnectionException {
              super(connection , Subscription.class);
       }


       public boolean existsNonce(String deviceId , String nonce) {
              return getByColumn("device_id" , deviceId)
                      .where("nonce=?" , nonce)
                      .count() > 0;
       }


       public Subscription getMostRecent() {
              return getAllActive()
                      .orderBy("id DESC")
                      .first();
       }

}
