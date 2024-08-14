package Config;

import java.io.InputStream;
import java.util.Properties;

import org.json.JSONObject;

import Functions.JDEFunctions;

public class ConfigurationManager {
    private static Properties properties = new Properties();
    private static String propertyFileName = "_config.properties";

    public static String companyCode = ""; 
    public static String businessUnit = ""; 
    public static String unitName = "";

    public static void setPropertyFileName(String fileName) {
        propertyFileName = fileName+propertyFileName;
        System.out.println("Property file set to: " + propertyFileName);
        loadProperties();
        try {
            String res = JDEFunctions.sendJDEGetRequest("http://192.168.50.81:8082/ap_automation_backend/companymaster/companies","Backend");
            // System.out.println(re);
            JSONObject json = new JSONObject(res);
            System.out.println(json.getJSONArray("data").get(0));
            JSONObject obj =  (JSONObject) json.getJSONArray("data").get(0);
            companyCode = obj.getString("doc_company");
            businessUnit = obj.getString("business_unit");
            unitName = obj.getString("unit_name");
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    private static void loadProperties() {
        try {
            InputStream inputStream = ConfigurationManager.class.getClassLoader().getResourceAsStream(propertyFileName);
            if (inputStream != null) {
                properties.load(inputStream);
            } else {
                System.out.println("Property file '" + propertyFileName + "' not found in the classpath.");
            }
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
    
    public static String getPlantGSTIN() {
        return properties.getProperty("PlantGSTIN");
    }
}
