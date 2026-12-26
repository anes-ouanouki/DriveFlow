package flow;

import javafx.application.Application;
import java.io.Console;

public class Main {
    public static void main(String[] args) throws Exception {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Africa/Algiers"));
        if (args.length == 1 && args[0].equals("setup")) {
            Console console = System.console();
            if (console == null) throw new IllegalStateException("Use a terminal");
            String owner = console.readLine("Schema owner: ");
            try (var db = Store.open(owner, new String(console.readPassword("Owner password: ")))) {
                for (String name : new String[]{"admin","manager","agent","mechanic"}) {
                    String password = new String(console.readPassword("New password for %s: ", name));
                    Store.query(db,"select drive.provision(?,?)",name,password);
                }
                db.commit();
            }
            return;
        }
        Application.launch(Drive.class,args);
    }
}

