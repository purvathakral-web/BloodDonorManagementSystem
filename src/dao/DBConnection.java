package dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * ============================================================================
 * CLASS: DBConnection (Utility Class)
 * SYLLABUS TOPIC: Phase 3 - JDBC Architecture, Driver Loading, DriverManager,
 *                           Connection, Properties Config, Auto-Schema Setup,
 *                           Graceful Offline Fallback
 * ============================================================================
 *
 * Manages MySQL JDBC connectivity without hardcoding database passwords.
 * Configuration is loaded from:
 *   1. config/database.properties (if present)
 *   2. Environment variables: BDMS_DB_URL, BDMS_DB_USER, BDMS_DB_PASSWORD
 * Also auto-creates the 'blood_donor_db' database and required 5 tables when
 * valid MySQL server credentials are provided.
 */
public final class DBConnection
{
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/blood_donor_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";

    private static String url = DEFAULT_URL;
    private static String user = DEFAULT_USER;
    private static String password = "";
    private static boolean driverLoaded = false;
    private static boolean configPresent = false;
    private static String lastConnectionError = "";

    static
    {
        try
        {
            Class.forName("com.mysql.cj.jdbc.Driver");
            driverLoaded = true;
        }
        catch (ClassNotFoundException ex)
        {
            lastConnectionError = "MySQL JDBC Driver not found in classpath: " + ex.getMessage();
        }
        loadConfiguration();
    }

    private DBConnection()
    {
    }

    private static void loadConfiguration()
    {
        String envUrl = System.getenv("BDMS_DB_URL");
        String envUser = System.getenv("BDMS_DB_USER");
        String envPass = System.getenv("BDMS_DB_PASSWORD");

        if (envUrl != null && !envUrl.trim().isEmpty())
        {
            url = envUrl.trim();
            configPresent = true;
        }
        if (envUser != null && !envUser.trim().isEmpty())
        {
            user = envUser.trim();
            configPresent = true;
        }
        if (envPass != null)
        {
            password = envPass;
            configPresent = true;
        }

        File propFile = new File("config/database.properties");
        if (propFile.exists())
        {
            try (FileInputStream fis = new FileInputStream(propFile))
            {
                Properties props = new Properties();
                props.load(fis);
                if (props.getProperty("db.url") != null && !props.getProperty("db.url").trim().isEmpty())
                {
                    url = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.user") != null && !props.getProperty("db.user").trim().isEmpty())
                {
                    user = props.getProperty("db.user").trim();
                }
                if (props.getProperty("db.password") != null)
                {
                    password = props.getProperty("db.password").trim();
                }
                configPresent = true;
            }
            catch (IOException ex)
            {
                lastConnectionError = "Failed to read config/database.properties: " + ex.getMessage();
            }
        }
    }

    public static Connection getConnection() throws SQLException
    {
        if (!driverLoaded)
        {
            throw new SQLException("MySQL JDBC Driver is not loaded in classpath.");
        }
        DriverManager.setLoginTimeout(2);
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Checks if MySQL is reachable. If the target database 'blood_donor_db' does not
     * exist yet on a reachable MySQL server, automatically creates the database and tables.
     */
    public static boolean isDatabaseAvailable()
    {
        if (!driverLoaded)
        {
            return false;
        }
        if (!configPresent)
        {
            lastConnectionError = "No config/database.properties or BDMS_DB_* environment variables configured.";
            return false;
        }
        try (Connection con = getConnection())
        {
            if (con != null && !con.isClosed())
            {
                ensureTablesExist(con);
                lastConnectionError = "";
                return true;
            }
            return false;
        }
        catch (SQLException ex)
        {
            if (ex.getErrorCode() == 1049 || (ex.getMessage() != null && ex.getMessage().contains("Unknown database")))
            {
                return tryInitializeDatabaseAndTables();
            }
            lastConnectionError = ex.getMessage();
            return false;
        }
    }

    /**
     * Updates runtime JDBC credentials and optionally persists config/database.properties.
     */
    public static boolean configureAndConnect(String newUrl, String newUser, String newPassword, boolean saveToFile)
    {
        if (newUrl != null && !newUrl.trim().isEmpty())
        {
            url = newUrl.trim();
        }
        if (newUser != null && !newUser.trim().isEmpty())
        {
            user = newUser.trim();
        }
        password = (newPassword != null) ? newPassword : "";
        configPresent = true;

        boolean ok = isDatabaseAvailable();
        if (ok && saveToFile)
        {
            savePropertiesFile();
        }
        return ok;
    }

    private static boolean tryInitializeDatabaseAndTables()
    {
        String serverUrl = buildServerRootUrl(url);
        String dbName = extractDatabaseName(url);
        try (Connection rootCon = DriverManager.getConnection(serverUrl, user, password);
             Statement stmt = rootCon.createStatement())
        {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName + "`");
            stmt.executeUpdate("USE `" + dbName + "`");
            ensureTablesExist(rootCon);
            lastConnectionError = "";
            return true;
        }
        catch (SQLException ex)
        {
            lastConnectionError = ex.getMessage();
            return false;
        }
    }

    private static void ensureTablesExist(Connection con) throws SQLException
    {
        try (Statement stmt = con.createStatement())
        {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS hospitals ("
                    + "hospital_id VARCHAR(20) PRIMARY KEY, "
                    + "hospital_name VARCHAR(120) NOT NULL, "
                    + "city VARCHAR(80) NOT NULL, "
                    + "contact_number VARCHAR(20) NOT NULL, "
                    + "emergency_ward_available BOOLEAN NOT NULL DEFAULT TRUE)");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS patients ("
                    + "patient_id VARCHAR(20) PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL, "
                    + "age INT NOT NULL, "
                    + "gender VARCHAR(20) NOT NULL, "
                    + "phone_number VARCHAR(20), "
                    + "email VARCHAR(120), "
                    + "city VARCHAR(80), "
                    + "required_blood_group VARCHAR(5) NOT NULL, "
                    + "medical_reason VARCHAR(200), "
                    + "hospital_id VARCHAR(20), "
                    + "CONSTRAINT fk_patients_hospital FOREIGN KEY (hospital_id) "
                    + "REFERENCES hospitals(hospital_id) ON DELETE SET NULL)");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS donors ("
                    + "donor_id VARCHAR(20) PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL, "
                    + "age INT NOT NULL, "
                    + "gender VARCHAR(20) NOT NULL, "
                    + "blood_group VARCHAR(5) NOT NULL, "
                    + "weight_kg DOUBLE NOT NULL, "
                    + "phone_number VARCHAR(15) NOT NULL UNIQUE, "
                    + "email VARCHAR(120), "
                    + "emergency_contact VARCHAR(20), "
                    + "street VARCHAR(150), "
                    + "city VARCHAR(80) NOT NULL, "
                    + "state VARCHAR(80), "
                    + "pincode VARCHAR(15), "
                    + "available BOOLEAN NOT NULL DEFAULT TRUE, "
                    + "availability_note VARCHAR(150), "
                    + "donation_count INT NOT NULL DEFAULT 0, "
                    + "last_donation_date VARCHAR(30))");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS blood_requests ("
                    + "request_id VARCHAR(20) PRIMARY KEY, "
                    + "patient_id VARCHAR(20) NOT NULL, "
                    + "hospital_id VARCHAR(20) NOT NULL, "
                    + "required_blood_group VARCHAR(5) NOT NULL, "
                    + "units_required INT NOT NULL, "
                    + "urgency_level VARCHAR(20) NOT NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'PENDING', "
                    + "request_date VARCHAR(30) NOT NULL, "
                    + "CONSTRAINT fk_requests_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id) ON DELETE RESTRICT, "
                    + "CONSTRAINT fk_requests_hospital FOREIGN KEY (hospital_id) REFERENCES hospitals(hospital_id) ON DELETE RESTRICT)");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS donation_records ("
                    + "record_id VARCHAR(20) PRIMARY KEY, "
                    + "donor_id VARCHAR(20) NOT NULL, "
                    + "donor_name VARCHAR(100) NOT NULL, "
                    + "blood_group VARCHAR(5) NOT NULL, "
                    + "units_donated INT NOT NULL, "
                    + "donation_date VARCHAR(30) NOT NULL, "
                    + "hospital_name VARCHAR(120) NOT NULL, "
                    + "remarks VARCHAR(200), "
                    + "request_id VARCHAR(20) NULL, "
                    + "CONSTRAINT fk_donations_donor FOREIGN KEY (donor_id) REFERENCES donors(donor_id) ON DELETE CASCADE, "
                    + "CONSTRAINT fk_donations_request FOREIGN KEY (request_id) REFERENCES blood_requests(request_id) ON DELETE SET NULL)");
        }
    }

    private static void savePropertiesFile()
    {
        File configDir = new File("config");
        if (!configDir.exists())
        {
            configDir.mkdirs();
        }
        Properties props = new Properties();
        props.setProperty("db.url", url);
        props.setProperty("db.user", user);
        props.setProperty("db.password", password);
        try (FileOutputStream fos = new FileOutputStream(new File(configDir, "database.properties")))
        {
            props.store(fos, "Blood Donor Management System MySQL Configuration");
        }
        catch (IOException ex)
        {
            System.err.println("[Config Warning] Could not save config/database.properties: " + ex.getMessage());
        }
    }

    private static String buildServerRootUrl(String jdbcUrl)
    {
        int qIdx = jdbcUrl.indexOf('?');
        String base = (qIdx >= 0) ? jdbcUrl.substring(0, qIdx) : jdbcUrl;
        String query = (qIdx >= 0) ? jdbcUrl.substring(qIdx) : "";
        int slashIdx = base.lastIndexOf('/');
        if (slashIdx > "jdbc:mysql://".length())
        {
            return base.substring(0, slashIdx + 1) + query;
        }
        return jdbcUrl;
    }

    private static String extractDatabaseName(String jdbcUrl)
    {
        int qIdx = jdbcUrl.indexOf('?');
        String base = (qIdx >= 0) ? jdbcUrl.substring(0, qIdx) : jdbcUrl;
        int slashIdx = base.lastIndexOf('/');
        if (slashIdx >= 0 && slashIdx < base.length() - 1)
        {
            String name = base.substring(slashIdx + 1).replaceAll("[^a-zA-Z0-9_]", "");
            return name.isEmpty() ? "blood_donor_db" : name;
        }
        return "blood_donor_db";
    }

    public static boolean isDriverLoaded()
    {
        return driverLoaded;
    }

    public static boolean isConfigPresent()
    {
        return configPresent;
    }

    public static String getConfiguredUrl()
    {
        return url;
    }

    public static String getConfiguredUser()
    {
        return user;
    }

    public static String getLastConnectionError()
    {
        return lastConnectionError;
    }
}
