package  emam1999.auth.security.db;

import  emam1999.databasemanager.generic.BaseEntity;
import  emam1999.databasemanager.generic.annotations.DbField;
import  emam1999.databasemanager.generic.annotations.DbTable;

@DbTable(name = "subscription")
public class Subscription extends BaseEntity {

       @DbField(columnName = "device_id" , nullable = false)
       public String deviceId;

       @DbField(columnName = "timestamp")
       public Long timestamp;

       @DbField(columnName = "time_left" , defaultValue = "1440")
       public Long timeLeft;

       @DbField(columnName = "nonce")
       public String nonce;

       @DbField(columnName = "row_sig")
       public String rowSig;


       public Subscription() {
              timestamp = System.currentTimeMillis();
              timeLeft = 24L * 60;
       }


       public Subscription(String deviceId , Long timeLeft , Long timestamp , String nonce) {
              this.deviceId = deviceId;
              this.timeLeft = timeLeft;
              this.timestamp = timestamp;
              this.nonce = nonce;
       }


       @Override
       public void autoCreateVariables() {
       }


       @Override
       public String getValidationErrors() {
              if ( deviceId == null || deviceId.isEmpty() ) {
                     return "deviceId required";
              }
              if ( timestamp == null ) {
                     return "timestamp required";
              }
              if ( nonce == null || nonce.isEmpty() ) {
                     return "nonce required";
              }
              return null;
       }


       public boolean isExpired() {
              return timeLeft == null || timeLeft <= 0;
       }


       public void minusTime(int minutes) {
              if ( timeLeft == null ) {
                     return;
              }
              timeLeft = Math.max(0L , timeLeft - minutes);
       }

}
