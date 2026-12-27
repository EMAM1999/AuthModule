/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.utils;

import  emam1999.databasemanager.generic.annotations.DbField;
import  emam1999.databasemanager.generic.annotations.DbForeignKey;
import  emam1999.databasemanager.generic.annotations.DbTable;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 Utility class for CSV import/export with header-based column mapping

 @author MOHAMMED
 */
public class CSVUtil {

       private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
       private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
       private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");


       /**
        Exports a single table to CSV file

        @param <T>
        @param exportDir directory to save the file
        @param entities
        @param service the service for the entity
        @param entityClass the entity class

        @return true if successful
        */
       private static <T> boolean exportToCSV(File exportDir , List<T> entities , Class<T> entityClass) {
              try {
                     DbTable tableAnnotation = entityClass.getAnnotation(DbTable.class);
                     String tableName = tableAnnotation != null ? tableAnnotation.name() : entityClass.getSimpleName();
                     File csvFile = new File(exportDir , tableName + ".csv");

                     try ( PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(csvFile) , StandardCharsets.UTF_8)) ) {
                            // Get all DbField fields
                            List<Field> dbFields = getDbFields(entityClass);

                            // Write header (column names)
                            StringBuilder header = new StringBuilder();
                            for ( Field field : dbFields ) {
                                   DbField dbField = field.getAnnotation(DbField.class);
                                   String columnName = dbField != null && !dbField.columnName().isEmpty() ? dbField.columnName() : field.getName();
                                   if ( header.length() > 0 ) {
                                          header.append(",");
                                   }
                                   header.append("\"").append(columnName).append("\"");
                            }
                            writer.println(header.toString());

                            // Write data rows
                            for ( Object entity : entities ) {
                                   StringBuilder row = new StringBuilder();
                                   for ( Field field : dbFields ) {
                                          field.setAccessible(true);
                                          Object value = field.get(entity);
                                          String cellValue = formatValueForCSV(value);
                                          if ( row.length() > 0 ) {
                                                 row.append(",");
                                          }
                                          row.append("\"").append(cellValue).append("\"");
                                   }
                                   writer.println(row.toString());
                            }
                     } catch ( FileNotFoundException ex ) {
                     }

                     System.out.println("Exported: " + tableName + " (" + entities.size() + " records)");
                     return true;

              } catch ( IllegalAccessException | IllegalArgumentException | SecurityException e ) {
                     System.err.println("Failed to export table: " + entityClass.getSimpleName());
                     return false;
              }
       }


       /**
        Imports data from CSV file to a specific table using header mapping

        @param <T>
        @param stage parent stage for file chooser
        @param entityClass the entity class

        @return true if import successful

        @throws java.io.IOException
        */
       private static <T> List<T> importFromCSV(Stage stage , Class<T> entityClass) throws IOException {
              FileChooser fileChooser = new FileChooser();
              fileChooser.setTitle("Select CSV File to Import");
              fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files" , "*.csv"));

              File csvFile = fileChooser.showOpenDialog(stage);
              if ( csvFile == null ) {
                     return null;
              }
              return getFromCSV(csvFile , entityClass);
       }


       public static <T> List<T> getFromCSV(File csvFile , Class<T> entityClass) throws IOException {
              List<Map<String , String>> rows = readCSVWithHeader(csvFile);

              // Get field mapping (CSV column -> Entity field)
              Map<String , Field> fieldMapping = buildFieldMapping(entityClass , rows.get(0).keySet());

//                     int importedCount = 0;
//                     int errorCount = 0;
              List<T> entities = new ArrayList<>();

              for ( Map<String , String> row : rows ) {
                     try {
                            T entity = entityClass.getDeclaredConstructor().newInstance();
                            boolean hasData = false;

                            for ( Map.Entry<String , Field> entry : fieldMapping.entrySet() ) {
                                   String csvColumn = entry.getKey();
                                   Field field = entry.getValue();
                                   String value = row.get(csvColumn);

                                   if ( value != null && !value.isEmpty() ) {
                                          hasData = true;
                                          Object convertedValue = convertValueForField(field , value);
                                          field.set(entity , convertedValue);
                                   }
                            }

                            if ( hasData ) {
                                   entities.add(entity);
                            }
                     } catch ( IllegalAccessException | IllegalArgumentException | InstantiationException | NoSuchMethodException | SecurityException | InvocationTargetException e ) {
//                                   errorCount++;
                            System.err.println("Error importing row: " + e.getMessage());
                     }
              }

//                     AlertUtil.showInfo("Import Complete" ,
//                             String.format("Imported: %d records\nErrors: %d" , importedCount , errorCount));
              return entities;
       }


       /**
        Reads CSV file and returns rows as map of header -> value

        @param csvFile

        @return

        @throws java.io.IOException
        */
       public static List<Map<String , String>> readCSVWithHeader(File csvFile) throws IOException {
              List<Map<String , String>> rows = new ArrayList<>();

              try ( BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(csvFile) , StandardCharsets.UTF_8)) ) {
                     String headerLine = reader.readLine();
                     if ( headerLine == null ) {
                            return rows;
                     }

                     String[] headers = parseCSVLine(headerLine);

                     String line;
                     while ( (line = reader.readLine()) != null ) {
                            String[] values = parseCSVLine(line);
                            Map<String , String> row = new LinkedHashMap<>();

                            for ( int i = 0 ; i < headers.length && i < values.length ; i++ ) {
                                   row.put(headers[i] , values[i]);
                            }
                            rows.add(row);
                     }
              }

              return rows;
       }


       /**
        Parses a CSV line handling quoted values
        */
       private static String[] parseCSVLine(String line) {
              List<String> values = new ArrayList<>();
              StringBuilder current = new StringBuilder();
              boolean inQuotes = false;

              for ( int i = 0 ; i < line.length() ; i++ ) {
                     char c = line.charAt(i);

                     if ( c == '"' ) {
                            inQuotes = !inQuotes;
                     } else if ( c == ',' && !inQuotes ) {
                            values.add(current.toString().trim());
                            current = new StringBuilder();
                     } else {
                            current.append(c);
                     }
              }
              values.add(current.toString().trim());

              return values.toArray(new String[0]);
       }


       /**
        Builds mapping from CSV column names to entity fields
        Matches by DbField columnName or field name
        */
       private static <T> Map<String , Field> buildFieldMapping(Class<T> entityClass , Set<String> csvColumns) {
              Map<String , Field> mapping = new HashMap<>();
              List<Field> dbFields = getDbFields(entityClass);

              for ( String csvColumn : csvColumns ) {
                     for ( Field field : dbFields ) {
                            DbField dbField = field.getAnnotation(DbField.class);
                            String columnName = dbField != null && !dbField.columnName().isEmpty() ? dbField.columnName() : field.getName();

                            if ( columnName.equalsIgnoreCase(csvColumn) || field.getName().equalsIgnoreCase(csvColumn) ) {
                                   mapping.put(csvColumn , field);
                                   break;
                            }
                     }
              }

              return mapping;
       }


       /**
        Gets all fields annotated with @DbField
        */
       private static List<Field> getDbFields(Class<?> entityClass) {
              List<Field> dbFields = new ArrayList<>();
              for ( Field field : entityClass.getDeclaredFields() ) {
                     if ( field.isAnnotationPresent(DbField.class)
                             || field.isAnnotationPresent(DbForeignKey.class) ) {
                            dbFields.add(field);
                     }
              }
              return dbFields;
       }


       /**
        Formats value for CSV export

        @param value

        @return
        */
       public static String formatValueForCSV(Object value) {
              if ( value == null ) {
                     return "";
              }
              if ( value instanceof LocalDate ) {
                     return ((LocalDate) value).format(DATE_FORMATTER);
              }
              if ( value instanceof LocalTime ) {
                     return ((LocalTime) value).format(TIME_FORMATTER);
              }
              if ( value instanceof LocalDateTime ) {
                     return ((LocalDateTime) value).format(DATETIME_FORMATTER);
              }
              if ( value instanceof Enum ) {
                     return ((Enum<?>) value).name();
              }
              return value.toString().replace("\"" , "\"\"");
       }


       /**
        Converts string value to appropriate type for field
        */
       private static Object convertValueForField(Field field , String value) {
              if ( value == null || value.isEmpty() ) {
                     return null;
              }

              Class<?> type = field.getType();

              if ( type == String.class ) {
                     return value;
              }
              if ( type == Integer.class || type == int.class ) {
                     return Integer.parseInt(value);
              }
              if ( type == Double.class || type == double.class ) {
                     return Double.parseDouble(value);
              }
              if ( type == Boolean.class || type == boolean.class ) {
                     return Boolean.parseBoolean(value);
              }
              if ( type == LocalDate.class ) {
                     return LocalDate.parse(value , DATE_FORMATTER);
              }
              if ( type == LocalTime.class ) {
                     return LocalTime.parse(value , TIME_FORMATTER);
              }
              if ( type == LocalDateTime.class ) {
                     return LocalDateTime.parse(value , DATETIME_FORMATTER);
              }
              if ( type.isEnum() ) {
                     for ( Object enumConstant : type.getEnumConstants() ) {
                            if ( ((Enum<?>) enumConstant).name().equals(value) ) {
                                   return enumConstant;
                            }
                     }
              }

              return value;
       }

}
