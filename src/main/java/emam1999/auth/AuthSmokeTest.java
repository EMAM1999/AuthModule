package emam1999.auth;

import javafx.application.Application;
import javafx.stage.Stage;

public class AuthSmokeTest extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        emam1999.auth.api.AuthModule auth = emam1999.auth.api.AuthModule.initialize(new emam1999.auth.api.AuthConfig()
                        .databasePath("D:\\TOP_Projects\\Working\\AuthModule\\auth_test.db")
                        .appName("Auth Test")
                        .createDefaultAdmin(true)
                        .language("ar"));

        auth.registerPage("sales",     "فواتير المبيعات", 1);
        auth.registerPage("items",     "المنتجات",        2);
        auth.registerPage("inventory", "المخزون",         3);
        auth.registerPage("users",     "إدارة المستخدمين", 90);
        auth.registerPage("roles",     "إدارة الأدوار",    91);

        auth.showLogin(stage, () -> {
            System.out.println("=== Logged in: " + auth.getCurrentSession());
            System.out.println("Permissions:");
            for (String p : auth.getCurrentSession().permissions) {
                System.out.println("  " + p);
            }
            System.out.println("Can sales:add?   " + auth.can("sales:add"));
            System.out.println("Can items:view?  " + auth.can("items:view"));
            System.out.println("Can users:view?  " + auth.can("users:view"));
            System.out.println("Can roles:delete?" + auth.can("roles:delete"));

            auth.showUserManagement(stage);
            auth.showRoleManagement(stage);
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}