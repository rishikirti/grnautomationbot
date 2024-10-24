package Config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.util.Properties;
import java.net.URL;

import org.json.JSONObject;

import BOT.OCRBot;
import Functions.OtherFunctions;

public class ConfigurationManager {
    private static Properties properties = new Properties();
    private static String propertyFileName = "_config.properties";

    public static String env = ""; 
    public static String deployment = ""; 

    public static String companyCode = ""; 
    public static String bussinesUnit = ""; 
    public static String unitName = "";
    public static String sourceFolderPath = "";
    public static String plantGSTIN = "";

    public static String orchUrl = "";
    public static String orchUsername = "";
    public static String orchPassword = "";
    
    public static String email = "";
    public static String emailPassword = "";
    public static String gateID = "";

    public static String OCRURL = "";
    public static String backendBaseURL = "";
    public static String backendUsername = "";
    public static String backendPassword = "";

    public static String DBURL = "";
    public static String DBUsername = "";
    public static String DBPassword = "";

    public static String defaultStore = "";
    public static String defaultDCStore = "";

    public static void setPropertyFileName(String[] args) {
        propertyFileName = args[0]+propertyFileName;
        env = args[0];
        companyCode = args[1];
        deployment = args[2];
        loadProperties();
        try {
            System.out.println("BOT Running for : "+companyCode);
            String res = getConfig(properties.getProperty("BackendBaseURL")+"/ap_automation_backend/companymaster/companies?docCompany="+companyCode);
            
            JSONObject json = new JSONObject(res);
            System.out.println(json.getJSONObject("data"));
            bussinesUnit = json.getJSONObject("data").getString("bussinesUnit");
            unitName = json.getJSONObject("data").getString("unitName");
            sourceFolderPath = json.getJSONObject("data").getString("sourceFolderPath");
            plantGSTIN = json.getJSONObject("data").getString("plantGSTIN");
            
            orchUrl = json.getJSONObject("data").getString("orchUrl");
            orchUsername = json.getJSONObject("data").getString("orchUsername");
            orchPassword = json.getJSONObject("data").getString("orchPassword");
            
            email = json.getJSONObject("data").getString("email");
            emailPassword = json.getJSONObject("data").getString("emailPassword");
            
            gateID = json.getJSONObject("data").getString("gateID");
            OCRURL = json.getJSONObject("data").getString("ocrurl");
            backendBaseURL = json.getJSONObject("data").getString("backendBaseURL");
            backendUsername = json.getJSONObject("data").getString("backendUsername");
            backendPassword = json.getJSONObject("data").getString("backendPassword");

            DBURL = json.getJSONObject("data").getString("dburl");
            DBUsername = json.getJSONObject("data").getString("dbusername");
            DBPassword = json.getJSONObject("data").getString("dbpassword");

            defaultStore = json.getJSONObject("data").getString("defaultStore");
            defaultDCStore = json.getJSONObject("data").getString("defaultDCStore");

        } catch (Exception e) {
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
    
    public static String getDeployment() {
        return properties.getProperty("deployment");
    }

    public static String getVertexURL() {
        return properties.getProperty("vertexURL");
    }  
    public static String getBackendUsername() {
        return properties.getProperty("BackendUsername");
    }  
    public static String getBackendPassword() {
        return properties.getProperty("BackendPassword");
    }  
    public static String getbackendBaseURL() {
        return properties.getProperty("BackendBaseURL");
    }  



    public static String getConfig(String apiUrl) {
        
        StringBuilder response = new StringBuilder();
        try {
            // String authToken = OCRBot.jsonObject.getString("backend_token");
            // authToken = "Bearer " + authToken;
          

            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            // connection.setRequestProperty("Authorization", authToken);

            // Optional: set request headers if needed
            // connection.setRequestProperty("Authorization", "Bearer your_token");

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
            }else if (responseCode == 498 || responseCode == 401) {
                OtherFunctions.updateBackendTokenAndRetry(OCRBot.JSON_FILE_PATH, OCRBot.jsonObject, OCRBot.JSON_FILE_PATH);
                return getConfig(apiUrl);
            } else {
                System.out.println("GET request failed. Response Code: " + responseCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response.toString();
    }
}



