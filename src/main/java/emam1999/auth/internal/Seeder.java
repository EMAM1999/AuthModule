/*
 To change this license header, choose License Headers in Project Properties.
 To change this template file, choose Tools | Templates
 and open the template in the editor.
 */
package emam1999.auth.internal;

import emam1999.auth.model.Role;
import emam1999.auth.service.RoleService;
import emam1999.auth.service.UserService;

/**
 Seeds:
 - ADMIN role (isSystem = true) with all permissions auto-derived
 - MANAGER role (optional starter, no permissions yet)
 - CASHIER role (optional starter, no permissions yet)
 - default admin user (admin / admin123)

 @author MOHAMMED
 */
public class Seeder {

       private final RoleService roleService;
       private final UserService userService;


       public Seeder(RoleService roleService , UserService userService) {
              this.roleService = roleService;
              this.userService = userService;
       }


       public void seed(boolean createDefaultAdmin) throws Exception {
              // Always ensure ADMIN role exists
              Role admin = roleService.findByName("ADMIN");
              if ( admin == null ) {
                     admin = new Role();
                     admin.name = "ADMIN";
                     admin.description = "Full access to every page";
                     admin.isSystem = true;
                     roleService.save(admin);
                     System.out.println("[Seeder] Created role: ADMIN");
              }

              // Starter roles (non-system, editable from UI)
              if ( roleService.findByName("MANAGER") == null ) {
                     Role r = new Role();
                     r.name = "MANAGER";
                     r.description = "Day-to-day operations, no user management";
                     roleService.save(r);
              }
              if ( roleService.findByName("CASHIER") == null ) {
                     Role r = new Role();
                     r.name = "CASHIER";
                     r.description = "Sales and payments only";
                     roleService.save(r);
              }

              // Default admin user
              if ( createDefaultAdmin && userService.getAllUsersOrdered().isEmpty() ) {
                     boolean created = userService.createUser(
                             "admin" ,
                             "admin123".toCharArray() ,
                             "Administrator" ,
                             admin.id ,
                             "SYSTEM"
                     );
                     if ( created ) {
                            System.out.println("===============================================");
                            System.out.println("  DEFAULT ADMIN CREATED");
                            System.out.println("  Username: admin");
                            System.out.println("  Password: admin123");
                            System.out.println("  >>> CHANGE THIS PASSWORD IMMEDIATELY <<<");
                            System.out.println("===============================================");
                     }
              }
       }

}
