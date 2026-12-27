package emam1999.auth;

import emam1999.databasemanager.utils.CsvFile;
import emam1999.auth.model.User;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
/**

 @author MOHAMMED
 */
public class Main {

       public static void main(String[] args) throws IOException , IllegalAccessException , InstantiationException {

              List<User> array = new ArrayList<>();
              array.add(new User());
              System.out.println(CsvFile.convertEntities(array));

              System.out.println(CsvFile.csvRowToEntity(",2026-12-26T18:46:36.875,0,Mohamed,true,,,,,ACTIVE,,emam1999" , User.class));
       }

}
