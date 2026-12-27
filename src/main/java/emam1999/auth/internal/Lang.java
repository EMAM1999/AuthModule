/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.internal;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 Internal localization for the AuthModule.
 Loads strings from /resources/strings_xx.properties
 bundled inside this JAR. Falls back to English if a key is missing.

 Language is chosen via AuthConfig.language(...) and can be changed
 at runtime via AuthModule.setLanguage(...).

 @author MOHAMMED
 */
public final class Lang {

       public enum Language {
              ENGLISH("en"),
              ARABIC("ar");

              final String code;


              Language(String code) {
                     this.code = code;
              }


              public String getCode() {
                     return code;
              }
       }

       private static Language current = Language.ENGLISH;
       private static final Map<String , String> strings = new HashMap<>();
       private static final Map<String , String> fallback = new HashMap<>();


       static {
              load(Language.ENGLISH , fallback);
              load(current , strings);
       }


       private Lang() {
       }


       public static void setLanguage(Language lang) {
              if ( lang == null || lang == current ) {
                     return;
              }
              current = lang;
              strings.clear();
              load(current , strings);
       }


       public static Language getLanguage() {
              return current;
       }


       public static boolean isRTL() {
              return current == Language.ARABIC;
       }


       private static void load(Language lang , Map<String , String> target) {
              String path = "/resources/strings_" + lang.getCode() + ".properties";
              try ( InputStreamReader r = new InputStreamReader(
                      Lang.class.getResourceAsStream(path) , StandardCharsets.UTF_8) ) {
                     Properties p = new Properties();
                     p.load(r);
                     for ( String k : p.stringPropertyNames() ) {
                            target.put(k , p.getProperty(k));
                     }
              } catch ( Exception e ) {
                     System.err.println("[AuthLang] Failed to load " + path + ": " + e.getMessage());
              }
       }


       public static String t(String key) {
              String v = strings.get(key);
              if ( v == null ) {
                     v = fallback.get(key);
              }
              return v != null ? v : key;
       }


       public static String t(String key , Object... args) {
              try {
                     return String.format(t(key) , args);
              } catch ( Exception e ) {
                     return t(key);
              }
       }

}
