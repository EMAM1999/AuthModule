package emam1999.auth.internal;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 Safe icon loader. Icons live under /resources/icons/<name>.png.
 Never throws. returns an empty ImageView if the icon is missing

 @author MOHAMMED
 */
public final class Icons {

       private Icons() {
       }


       /** Loads /resources/icons/<name>.png at the given size.

        @param name
        @param size

        @return */
       public static ImageView load(String name , double size) {
              ImageView iv = new ImageView();
              iv.setFitWidth(size);
              iv.setFitHeight(size);
              iv.setPreserveRatio(true);
              if ( name == null || name.isEmpty() ) {
                     return iv;
              }
              try {
                     String path = "/resources/icons/" + name + ".png";
                     java.net.URL url = Icons.class.getResource(path);
                     if ( url != null ) {
                            iv.setImage(new Image(url.toExternalForm() , size , size , true , true));
                     }
              } catch ( Exception ignored ) {
                     // fallback: empty ImageView
              }
              return iv;
       }


       /** True if the named icon actually loaded. */
       public static boolean hasIcon(String name , double size) {
              return load(name , size).getImage() != null;
       }

}
