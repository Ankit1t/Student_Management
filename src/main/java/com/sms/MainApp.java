package com.sms;

import com.formdev.flatlaf.FlatLightLaf;
import com.sms.dal.DataSourceProvider;
import com.sms.dal.DatabaseBootstrap;
import com.sms.service.ServiceRegistry;
import com.sms.ui.Dialogs;
import com.sms.ui.LoginFrame;
import com.sms.ui.SwingWorkers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point.
 *
 * <p>Startup sequence:
 * <ol>
 *   <li>Install the FlatLaf look and feel.</li>
 *   <li>On a background thread, verify/create the schema and seed the default
 *       administrator (so the UI thread never blocks on the database).</li>
 *   <li>On success, show the login window; on failure, show a clear dialog and
 *       exit cleanly, closing the connection pool.</li>
 * </ol>
 */
public final class MainApp {

    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    private MainApp() {
    }

    public static void main(String[] args) {
        installLookAndFeel();
        Runtime.getRuntime().addShutdownHook(new Thread(DataSourceProvider::shutdown, "sms-shutdown"));
        SwingUtilities.invokeLater(MainApp::launch);
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception e) {
            log.warn("Could not set FlatLaf look and feel, falling back to default", e);
        }
    }

    private static void launch() {
        ServiceRegistry services = new ServiceRegistry();
        SwingWorkers.run(
                () -> {
                    log.info("Bootstrapping Student Management System...");
                    DatabaseBootstrap.initializeSchema();
                    services.auth().ensureDefaultAdmin();
                    return services;
                },
                ready -> new LoginFrame(ready).setVisible(true),
                MainApp::onStartupFailure);
    }

    private static void onStartupFailure(Throwable t) {
        log.error("Startup failed", t);
        Dialogs.error(null, "Startup Error",
                "Could not initialise the database.\n\n"
                        + Dialogs.friendlyMessage(t)
                        + "\n\nMake sure MySQL is running and the 'student_mgmt' database exists\n"
                        + "(create it once, or run src/main/resources/schema.sql), then verify the\n"
                        + "credentials in application.properties (or the DB_URL / DB_USER / DB_PASSWORD\n"
                        + "environment variables).");
        DataSourceProvider.shutdown();
        System.exit(1);
    }
}
