package Functions;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.net.URL;
import java.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import Config.ConfigurationManager;


public class OtherFunctions {

    public static String getDateFormatted(String date_input) {
        List<DateTimeFormatter> inputFormatters = new ArrayList<>();
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MMM-yy")); // New format "23-Aug-11"
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MM/dd/yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MMMM d, yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("d 'of' MMMM, yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd MMM, yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("d 'of' MMMM yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MM-yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MM/dd/yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MM/yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd/yyyy-MM"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy/MM-dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy-MMM-dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MMM-yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MMM-yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy-MMM-dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd/MMM/yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd/MMM/yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd MMM yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MM/dd/yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MM/dd/yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MMM dd, yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MMM dd, yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"));
        inputFormatters.add(DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("dd.MM.yy"));
        inputFormatters.add(DateTimeFormatter.ofPattern("yy.MM.dd"));
        inputFormatters.add(DateTimeFormatter.ofPattern("d MMMM yyyy"));

        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        LocalDate date = null;
        for (DateTimeFormatter formatter : inputFormatters) {
            try {
                date = LocalDate.parse(date_input, formatter);
                break;
            } catch (Exception e) {
            }
        }

        if (date != null) {
            String formattedDate = date.format(outputFormatter);
            return formattedDate;
        } else {
            return date_input;
        }
    }
    
    public static List<DateTimeFormatter> inputFormatters = new ArrayList<>();
    public static String  dateFormat = "";
    public static String getFormattedInvoiceDate(String date_input,String vendorCode) throws Exception {
        date_input = date_input.replaceAll("^[^a-zA-Z0-9]+|[^a-zA-Z0-9]+$", "");
        if (inputFormatters.size() == 0) {
            String jsonResponse = JDEFunctions.sendJDEGetRequest(ConfigurationManager.backendBaseURL+"/ap_automation_backend/ocrtraining/get?supplier="+vendorCode+"&template=Template_1", "Backend");
            JSONArray res = new JSONArray();
            try {
                res = new JSONArray(jsonResponse);
                System.out.println("Date format saved in Database : "+res.getJSONObject(0).getString("date_formate"));
                inputFormatters.add(DateTimeFormatter.ofPattern(res.getJSONObject(0).getString("date_formate"))); 
    
                dateFormat = res.getJSONObject(0).getString("date_formate"); 
            } catch (Exception e) {
                // TODO: handle exception
                // return 
            }

        }
        

        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        LocalDate date = null;
        for (DateTimeFormatter formatter : inputFormatters) {
            try {
                date = LocalDate.parse(date_input, formatter);
                break;
            } catch (Exception e) {
            }
        }

        if (date != null) {
            String formattedDate = date.format(outputFormatter);
            return formattedDate;
        } else {
            return date_input;
        }
    }

    public static JSONArray fetchDataFromTable(Connection connection, String vendor_code, String template)
            throws SQLException {
        JSONArray jsonArray = new JSONArray();
        String query = "SELECT * from ap_ocr_training where supplier_number='" + vendor_code + "'  and template='"
                + template + "'  and label is not null ";

        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                JSONObject dataObject = new JSONObject();

                dataObject.put("label", resultSet.getString("label"));
                dataObject.put("startx", resultSet.getInt("startx"));
                dataObject.put("starty", resultSet.getInt("starty"));
                dataObject.put("endx", resultSet.getInt("endx"));
                dataObject.put("endy", resultSet.getInt("endy"));

                dataObject.put("page_x1", resultSet.getInt("page_x1"));
                dataObject.put("page_x2", resultSet.getInt("page_x2"));
                dataObject.put("page_x3", resultSet.getInt("page_x3"));
                dataObject.put("page_x4", resultSet.getInt("page_x4"));
                dataObject.put("page_y1", resultSet.getInt("page_y1"));
                dataObject.put("page_y2", resultSet.getInt("page_y2"));
                dataObject.put("page_y3", resultSet.getInt("page_y3"));
                dataObject.put("page_y4", resultSet.getInt("page_y4"));

                dataObject.put("center_x1", resultSet.getInt("center_x1"));
                dataObject.put("center_x2", resultSet.getInt("center_x2"));
                dataObject.put("center_x3", resultSet.getInt("center_x3"));
                dataObject.put("center_x4", resultSet.getInt("center_x4"));
                dataObject.put("center_y1", resultSet.getInt("center_y1"));
                dataObject.put("center_y2", resultSet.getInt("center_y2"));
                dataObject.put("center_y3", resultSet.getInt("center_y3"));
                dataObject.put("center_y4", resultSet.getInt("center_y4"));
                dataObject.put("centerValue", resultSet.getString("center_value"));

                jsonArray.put(dataObject);
            }
        }

        return jsonArray;
    }

    public static String sendPostRequest(String apiUrl, String payload, String username, String password) {
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            // Set the request method to POST
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");

            // Add basic authentication header
            String auth = username + ":" + password;
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            connection.setRequestProperty("Authorization", "Basic " + encodedAuth);

            // Enable output for the connection to send the payload
            connection.setDoOutput(true);

            // Write the payload to the output stream
            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = payload.getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            // Get the response code
            int responseCode = connection.getResponseCode();

            // Read the response from the input stream
            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream(), "utf-8"))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
            }

            // Return the response as a string
            return response.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static boolean isDateGreaterThanCurrent(String dateStr) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd"); 
            LocalDate inputDate = LocalDate.parse(dateStr, formatter);
            LocalDate currentDate = LocalDate.now();

            return inputDate.isAfter(currentDate);

        } catch (DateTimeParseException e) {
            try {
                System.out.println(dateFormat);
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(dateFormat); 
                LocalDate inputDate = LocalDate.parse(dateStr, formatter);
                LocalDate currentDate = LocalDate.now();
    
                return inputDate.isAfter(currentDate);
            } catch (Exception ee) {

                System.err.println("Invalid date format: " + ee.getMessage());
                return false;
            }
        }
    }

    public static JSONObject readJSONObject(String filePath) throws IOException {
        try (FileReader reader = new FileReader(filePath)) {
            JSONTokener tokener = new JSONTokener(reader);
            return new JSONObject(tokener);
        }
    }

    public static String removeMultiPoint(String str) {
        String substr = "";
        String restStr = "";
        for (int i = str.length()-1; i >=0; i--) {
            if (str.charAt(i)=='.') {
                substr = str.substring(i);
                restStr = str.substring(0, i).replace(".", "");
                break;
                
            }
        }
        return restStr + substr;
    }

    public static void updateBackendTokenAndRetry(String file_name, JSONObject jsonObject, String JSON_FILE_PATH) throws Exception {
        String username = ConfigurationManager.getBackendUsername();
        String password = ConfigurationManager.getBackendPassword();
        String bearerToken =  APBackendAPICall.getAuthTokenBackend(username, password);
        System.out.println("Token for Backend : " + bearerToken);

        jsonObject.put("backend_token", bearerToken);

        try (FileWriter file = new FileWriter(JSON_FILE_PATH)) {
            file.write(jsonObject.toString());
            System.out.println("JSON object successfully written to file.");
        }
    }
}
