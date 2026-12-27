package emam1999.auth.security;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DeviceUtils {

       private DeviceUtils() {
       }


       public static String getDeviceId() {
              // Priority: MachineGuid (always present) > SMBIOS UUID > Ethernet MAC
              String guid = readMachineGuid();
              if ( guid != null && !guid.isEmpty() ) {
                     return normalize(guid);
              }
              String uuid = readSmbiosUuid();
              if ( uuid != null && !uuid.isEmpty() && !uuid.equalsIgnoreCase("00000000-0000-0000-0000-000000000000") ) {
                     return normalize(uuid);
              }
              String mac = readStableMac();
              if ( mac != null ) {
                     return mac;
              }
              throw new IllegalStateException("Cannot determine device id");
       }


       private static String normalize(String s) {
              return s.replaceAll("[^A-Za-z0-9]" , "").toUpperCase();
       }

       // ---------------------------------------------------------------
       // Windows MachineGuid — present on every Windows install
       // ---------------------------------------------------------------

       private static String readMachineGuid() {
              if ( !System.getProperty("os.name").toLowerCase().contains("win") ) {
                     return null;
              }
              try {
                     Process p = new ProcessBuilder(
                             "reg" , "query" ,
                             "HKLM\\SOFTWARE\\Microsoft\\Cryptography" ,
                             "/v" , "MachineGuid")
                             .redirectErrorStream(true)
                             .start();
                     try ( BufferedReader r = new BufferedReader(
                             new InputStreamReader(p.getInputStream() , StandardCharsets.UTF_8)) ) {
                            String line;
                            Pattern pat = Pattern.compile("([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");
                            while ( (line = r.readLine()) != null ) {
                                   Matcher m = pat.matcher(line);
                                   if ( m.find() ) {
                                          return m.group(1);
                                   }
                            }
                     }
                     p.waitFor();
              } catch ( Exception ignored ) {
              }
              return null;
       }

       // ---------------------------------------------------------------
       // SMBIOS / BIOS UUID — hardware-burned
       // ---------------------------------------------------------------

       private static String readSmbiosUuid() {
              if ( !System.getProperty("os.name").toLowerCase().contains("win") ) {
                     return null;
              }
              try {
                     Process p = new ProcessBuilder(
                             "powershell" , "-NoProfile" , "-Command" ,
                             "(Get-CimInstance Win32_ComputerSystemProduct).UUID")
                             .redirectErrorStream(true)
                             .start();
                     try ( BufferedReader r = new BufferedReader(
                             new InputStreamReader(p.getInputStream() , StandardCharsets.UTF_8)) ) {
                            String line = r.readLine();
                            if ( line != null ) {
                                   String t = line.trim();
                                   if ( t.matches("[0-9a-fA-F-]{32,36}") ) {
                                          return t;
                                   }
                            }
                     }
                     p.waitFor();
              } catch ( Exception ignored ) {
              }
              return null;
       }

       // ---------------------------------------------------------------
       // Ethernet MAC — do NOT require the adapter to be "Up"
       // ---------------------------------------------------------------

       private static String readStableMac() {
              try {
                     List<String> macs = new ArrayList<>();
                     for ( NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces()) ) {
                            if ( ni.isLoopback() || ni.isVirtual() ) {
                                   continue;
                            }
                            if ( !ni.getDisplayName().toLowerCase().contains("ethernet") ) {
                                   continue;
                            }
                            byte[] mac = ni.getHardwareAddress();
                            if ( mac == null || mac.length != 6 ) {
                                   continue;
                            }
                            // Skip locally-administered (random) MACs
                            if ( (mac[0] & 0x02) != 0 ) {
                                   continue;
                            }
                            StringBuilder sb = new StringBuilder(12);
                            for ( byte b : mac ) {
                                   sb.append(String.format("%02X" , b));
                            }
                            macs.add(sb.toString());
                     }
                     Collections.sort(macs);
                     return macs.isEmpty() ? null : macs.get(0);
              } catch ( Exception e ) {
                     return null;
              }
       }

}
