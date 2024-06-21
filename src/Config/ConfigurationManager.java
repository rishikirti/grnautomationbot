package Config;

import java.io.InputStream;
import java.util.Properties;

public class ConfigurationManager {
    private static Properties properties = new Properties();

    static {
        try {
            InputStream inputStream = ConfigurationManager.class.getClassLoader().getResourceAsStream("config.properties");
            properties.load(inputStream);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getBaseUrl() {
        return properties.getProperty("BackendBaseURL");
    }

    public static String getJDEURL() {
        return properties.getProperty("JDEURL");
    }

    public static String getUsername() {
        return properties.getProperty("username");
    }

    public static String getPassword() {
        return properties.getProperty("password");
    }

    public static String orchUsername() {
        return properties.getProperty("orchUsername");
    }
    
    public static String orchPassword() {
        return properties.getProperty("orchPassword");
    }

    public static String getOrchURL() {
        return properties.getProperty("orchURL");
    }

    public static String BackendUsername() {
        return properties.getProperty("BackendUsername");
    }

    public static String BackendPassword() {
        return properties.getProperty("BackendPassword");
    }

    public static String getDeployment() {
        return properties.getProperty("deployment");
    }

    public static String getSourceFolderPath() {
        return properties.getProperty("sourceFolderPath");
    }

    public static String getVertexURL() {
        return properties.getProperty("vertexURL");
    }

    public static String getOCRURL() {
        return properties.getProperty("OCRURL");
    }
    public static String getEmail() {
        return properties.getProperty("Email");
    }
    public static String getEmailPassword() {
        return properties.getProperty("EmailPassword");
    }
}
