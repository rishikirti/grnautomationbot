package Functions;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONArray;
import org.json.JSONObject;

import Config.ConfigurationManager;

public class APBackendAPICall {

    public static String getAuthTokenBackend(String username, String password) throws Exception {
        URL url = new URL(ConfigurationManager.getBaseUrl() + "/ap_automation_backend/auth/signin");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        // Setting up the request headers
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);

        // Sending the request data
        JSONObject requestData = new JSONObject();
        requestData.put("username", username);
        requestData.put("password", password);

        try (DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream())) {
            outputStream.writeBytes(requestData.toString());
            outputStream.flush();
        }

        // Reading the response
        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) { // success
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String inputLine;
            StringBuilder response = new StringBuilder();

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();

            // Assuming the response is a JSON containing the token, you can parse it like:
            JSONObject jsonResponse = new JSONObject(response.toString());
            if (jsonResponse.has("token")) {
                // System.out.println("POST request failed: " +
                // jsonResponse.getString("token"));
                return jsonResponse.getString("token");
            }
        } else {
            System.out.println("POST request failed: " + responseCode);
        }

        return null;
    }

    public static JSONArray getfromLocalAPIArray(String url) throws Exception {
        JSONObject jsonObject = new JSONObject();
        String JSON_FILE_PATH = "";
        String currentDir = System.getProperty("user.dir");
        if (ConfigurationManager.getDeployment().equals("true")) {
            JSON_FILE_PATH = ConfigurationManager.getSourceFolderPath() + "\\token\\token.json";
        } else {
            JSON_FILE_PATH = currentDir + "\\invoices\\token\\token.json";
        }
        jsonObject = OtherFunctions.readJSONObject(JSON_FILE_PATH);
        String authToken = jsonObject.getString("backend_token");

        URL obj = new URL(url);
        HttpURLConnection connection = (HttpURLConnection) obj.openConnection();

        // Set the request method to GET
        connection.setRequestMethod("GET");

        // Set the Authorization header
        connection.setRequestProperty("Authorization", "Bearer " + authToken);

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            // Read the response
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String inputLine;

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            return new JSONArray(response.toString());
        } else if (responseCode == 498 || responseCode == 401) {
            OtherFunctions.updateBackendTokenAndRetry(JSON_FILE_PATH, jsonObject, JSON_FILE_PATH);
            return getfromLocalAPIArray(url);

        } else {
            // Handle the error response here if needed
            return null;
        }
    }

    public static JSONObject getDuplicateCheck(String url) throws Exception {
        JSONObject jsonObject = new JSONObject();
        String JSON_FILE_PATH = "";
        String currentDir = System.getProperty("user.dir");
        if (ConfigurationManager.getDeployment().equals("true")) {
            JSON_FILE_PATH = ConfigurationManager.getSourceFolderPath() + "\\token\\token.json";
        } else {
            JSON_FILE_PATH = currentDir + "\\invoices\\token\\token.json";
        }
        jsonObject = OtherFunctions.readJSONObject(JSON_FILE_PATH);
        String authToken = jsonObject.getString("backend_token");


        URL obj = new URL(url);
        HttpURLConnection connection = (HttpURLConnection) obj.openConnection();

        // Set the request method to GET
        connection.setRequestMethod("GET");

        // Set the Authorization header
        connection.setRequestProperty("Authorization", "Bearer " + authToken);

        // Get the response code
        int responseCode = connection.getResponseCode();

        

        // Check if the request was successful (HTTP status code 200)
        if (responseCode == HttpURLConnection.HTTP_OK) {
            // Read the response
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String inputLine;

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
            return new JSONObject(response.toString());
        } else if (responseCode == 498 || responseCode == 401) {
            OtherFunctions.updateBackendTokenAndRetry(JSON_FILE_PATH, jsonObject, JSON_FILE_PATH);
            return getDuplicateCheck(url);
        } else {
            // Handle the error response here if needed
            return new JSONObject().put("error", "HTTP GET request failed with response code: " + responseCode);
        }
    }

    public static String postGATEData(JSONObject input_payload, String filename) throws Exception {
        String boundary = Long.toHexString(System.currentTimeMillis()); // Just generate some unique random value.
        String apiUrl = ConfigurationManager.getBaseUrl() + "/ap_automation_backend/gate/addgate";
        URL url = new URL(apiUrl);
     
        JSONObject jsonObject = new JSONObject();
        String JSON_FILE_PATH = "";
        String currentDir = System.getProperty("user.dir");
        if (ConfigurationManager.getDeployment().equals("true")) {
            JSON_FILE_PATH = ConfigurationManager.getSourceFolderPath() + "\\token\\token.json";
        } else {
            JSON_FILE_PATH = currentDir + "\\invoices\\token\\token.json";
        }
        jsonObject = OtherFunctions.readJSONObject(JSON_FILE_PATH);
        String authToken = jsonObject.getString("backend_token");
        authToken = "Bearer " + authToken;

        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        connection.setRequestProperty("Authorization", authToken);

        try (
                DataOutputStream outputStream = new DataOutputStream(connection.getOutputStream());
                FileInputStream fileInputStream = new FileInputStream(new File(filename));) {
            // JSON part
            outputStream.writeBytes("--" + boundary + "\r\n");
            outputStream.writeBytes("Content-Disposition: form-data; name=\"json\"\r\n\r\n");
            outputStream.writeBytes(input_payload.toString()); // Place your entire JSON here
            outputStream.writeBytes("\r\n");

            // File part
            outputStream.writeBytes("--" + boundary + "\r\n");
            outputStream.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n");
            outputStream.writeBytes("Content-Type: application/pdf\r\n\r\n");
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.writeBytes("\r\n");
            outputStream.writeBytes("--" + boundary + "--\r\n");
        }

        // Get response
        int responseCode = connection.getResponseCode();
        StringBuilder response = new StringBuilder();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String line;
            while ((line = in.readLine()) != null) {
                response.append(line);
            }
            in.close();
        }else if (responseCode == 498 || responseCode == 401) {
            OtherFunctions.updateBackendTokenAndRetry(JSON_FILE_PATH, jsonObject, JSON_FILE_PATH);
            return postGATEData(input_payload,filename);
        } else {
            throw new RuntimeException("Request failed. HTTP Code: " + responseCode);
        }

        return response.toString();
    }

    public static String getGateNumber(String input) throws Exception {
        String payload = "gate/find?gateid=" + input;
        String type = "Backend";
        String jsonResponse = JDEFunctions.sendJDEGetRequest(ConfigurationManager.getBaseUrl() + "/ap_automation_backend/" + payload, type);
        JSONObject jsonObject_Gate = new JSONObject(jsonResponse);
        JSONArray dataArray = jsonObject_Gate.getJSONArray("data");
        JSONObject firstObject = dataArray.getJSONObject(0);
        String gateNumber_final = firstObject.getString("gateNumber");
        return gateNumber_final;
    }

    private static String sanitizeJson(String json) {
        // Remove all Cyrillic characters
        return json.replaceAll("[\\p{IsCyrillic}]", "").replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "");
    }

}
