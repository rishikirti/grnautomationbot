package BOT.Vertex;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import BOT.DocumentAI;
import Config.ConfigurationManager;
import Functions.OtherFunctions;

public class VertexAIPDF {

    public static JSONObject readJsonFile(String filePath) throws IOException {
        // Read the contents of the JSON file into a string
        String jsonContent = new String(Files.readAllBytes(Paths.get(filePath)));

        // Parse the string into a JSONObject
        JSONObject jsonObject = new JSONObject(jsonContent);

        // Return the parsed JSONObject
        return jsonObject;
    }


    // public static void main(String[] args) throws IOException{

    //     String filePath = "C:\\Users\\shubham.nagar\\Desktop\\Workspace\\RSB\\grnautomationbot\\visionPayload.json";
    //     JSONObject jsonObject = readJsonFile(filePath);

    //     sendToVertexAI(jsonObject,"C:\\Users\\shubham.nagar\\Desktop\\Workspace\\RSB\\grnautomationbot\\invoices\\642c2c74-2dfe.pdf");
    // }

    public static JSONObject sendToVertexAI(JSONObject vision_payload,String pdf_file_name,String vertexResponse) throws JSONException, Exception{

                    String vertex_response = "";
                    if (vertexResponse.equals("")) {
                        vertex_response = VertexAIPostRequest(pdf_file_name);
                        vertex_response = vertex_response.replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                    }else{
                        vertex_response = vertexResponse;
                    }
                    
                    JSONObject json = new JSONObject(vertex_response.replace("```json", "").replace("```", ""));       
                    String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
                    JSONObject vertex_payload = new JSONObject(appayload);
                    System.out.println(vertex_payload);
                  
                    if (Integer.parseInt(vision_payload.getString("vendor_code"))==40005459) {
                        System.out.println(vertex_payload.getString("Fetch_Invoice_No._or_invoice_number_Not _Reference_Number"));
                        if (vertex_payload.getString("Fetch_Invoice_No._or_invoice_number_Not _Reference_Number").indexOf("/")==4) {
                                vision_payload.put("invoice_number", vertex_payload.getString("Fetch_Invoice_No._or_invoice_number_Not _Reference_Number").replaceAll("[^a-zA-Z0-9-/]", ""));
                        }
                    }else{
                        vision_payload.put("invoice_number", vertex_payload.getString("Fetch_Invoice_No._or_invoice_number_Not _Reference_Number").replaceAll("[^a-zA-Z0-9-/]", ""));
                    }
                    
                    vision_payload.put("invoice_date", OtherFunctions.getFormattedInvoiceDate(vertex_payload.getString("invoice_date"),vision_payload.getString("vendor_code")));
                    
                    if (vertex_payload.get("igst_percentage").equals(null) && vertex_payload.get("igst_amount").equals(null)) {                        
                        vertex_payload.put("igst_percentage", "");
                        vertex_payload.put("igst_amount", "");
                    }   
                    
                   
                    if (vertex_payload.get("igst_percentage").getClass().getName().equals("java.lang.String") && vertex_payload.get("igst_amount").getClass().getName().equals("java.lang.String")) {
                        if (vertex_payload.getString("igst_percentage").equals("") && vertex_payload.getString("igst_amount").equals("")) {
                            vision_payload.put("sgst_percentage", vertex_payload.get("sgst_percentage"));
                            if (!vertex_payload.get("sgst_amount").equals(null)) {
                                vision_payload.put("sgst_amount", vertex_payload.getString("sgst_amount").replaceAll("[^\\d.]", ""));
                            }
                            vision_payload.put("cgst_percentage", vertex_payload.get("cgst_percentage"));
                            if (!vertex_payload.get("cgst_amount").equals(null)) {
                                vision_payload.put("cgst_amount", vertex_payload.getString("cgst_amount").replaceAll("[^\\d.]", ""));
                            }
                            vision_payload.put("igst_percentage", "");
                            vision_payload.put("igst_amount", "");
                        }else{
                            vision_payload.put("igst_percentage", vertex_payload.get("igst_percentage"));
                            if (!vertex_payload.get("igst_amount").equals(null)) {
                                vision_payload.put("igst_amount", vertex_payload.getString("igst_amount").replaceAll("[^\\d.]", ""));
                            }
                            vision_payload.put("sgst_percentage", "");
                            vision_payload.put("cgst_percentage", "");
                            vision_payload.put("sgst_amount", "");
                            vision_payload.put("cgst_amount", "");
                            }
                    }
                    
                    vision_payload.put("taxable_value", vertex_payload.getString("taxable_value").replaceAll("[^\\d.]", ""));
                    vision_payload.put("amount", vertex_payload.getString("total_amount").replaceAll("[^\\d.]", ""));
                    vision_payload.put("eway_Bill", vertex_payload.get("eway_Bill"));
                    vision_payload.put("state", vertex_payload.get("state"));
                    vision_payload.put("vehicle_nbr", vertex_payload.get("vehicle_number"));
                   


                    String IRN = (String) vertex_payload.get("irn_number_or_invoice_reference_number");
                    if (IRN.length()>50) {
                        vision_payload.put("irn_number", vertex_payload.get("irn_number_or_invoice_reference_number"));
                    }else{
                        vision_payload.put("irn_number", "");
                    }
                    
                   
                        if (!vertex_payload.get("purchase_order_number_and_type").equals(null)) {      
                            String[] sc = vertex_payload.getString("purchase_order_number_and_type").split("[-/\\s]+");      
                            if (sc.length>1) {
                                System.out.println(sc[0]);
                                if (sc[0].length() > 2) {
                                    try {
                                        vision_payload.put("po_number", Integer.parseInt(sc[0]));
                                    } catch (Exception e) {
                                        vision_payload.put("po_number", 0);
                                    }
                                    if (sc[1].length()==2) {
                                        vision_payload.put("po_type", sc[1]);
                                    }else{
                                        vision_payload.put("po_type", "");
                                    }
                                }else{
                                    if (sc[0].length()==2) {
                                        if (sc[0].equals("02")) {
                                            vision_payload.put("po_type", "O2");
                                        }else if (sc[0].equals("00")) {
                                            vision_payload.put("po_type", "OO");
                                        }else{
                                            vision_payload.put("po_type", sc[0]);
                                        }
                                    }else{
                                        vision_payload.put("po_type", "");
                                    }
                                    try {
                                        vision_payload.put("po_number", Integer.parseInt(sc[1]));
                                    } catch (Exception e) {
                                        vision_payload.put("po_number", 0);
                                    }
                                }
                            }
                            if (vision_payload.getString("poDate").isEmpty()) {
                                vision_payload.put("poDate", vertex_payload.getString("purchase_order_date"));
                            }
                        }
                    
                    
                    
                    JSONArray details = new JSONArray();
                    

                    double[] total_line_weight = {0};

                    JSONArray vertexDetails = vertex_payload.getJSONArray("details");
                    JSONArray visionDetails = vision_payload.getJSONArray("details");
                    for (int i = 0; i < vertexDetails.length(); i++) {
                        JSONObject lineItem = vertexDetails.getJSONObject(i);
                        

                        JSONObject blankobj = new JSONObject();
                        
                        blankobj.put("s_no", lineItem.get("s_no"));
                        blankobj.put("item_code", lineItem.get("item_code_or_description"));
                        blankobj.put("description1", lineItem.get("description"));
                        blankobj.put("hsn_code", lineItem.get("hsn_code_or_sac_code"));
                        blankobj.put("uom", lineItem.get("uom"));
                        
                        // System.out.println(lineItem.getString("quantity").replaceAll("[^\\d.]", ""));
                        System.out.println( lineItem.getString("Extract_unit_amount_or_Rate_Not_Base_Rate"));
                        blankobj.put("quantity", lineItem.getString("quantity_or_QTY").replaceAll("[^\\d.]", ""));
                        Double line_weight = 0.0;
                        if(!lineItem.getString("quantity_or_QTY").isEmpty()){
                            line_weight=Double.parseDouble(lineItem.getString("quantity_or_QTY").replaceAll("[^\\d.]", ""));
                        }

                        total_line_weight[0] = total_line_weight[0] + line_weight;
                        
                        try {
                            JSONObject visionLineItem = visionDetails.getJSONObject(i);
                            if (visionLineItem.getString("unit_amount").equals("")) {
                                blankobj.put("unit_amount", lineItem.getString("Extract_unit_amount_or_Rate_Not_Base_Rate").replaceAll("[^\\d.]", ""));
                            }else{
                                blankobj.put("unit_amount", visionLineItem.getString("unit_amount"));
                            }
                        } catch (Exception e) {
                            blankobj.put("unit_amount", lineItem.getString("Extract_unit_amount_or_Rate_Not_Base_Rate").replaceAll("[^\\d.]", ""));
                            // TODO: handle exception
                        }
                        
                        
                        
                        blankobj.put("amount", lineItem.getString("total_line_item_amount").replaceAll("[^\\d.]", ""));
                        
                        details.put(blankobj);  
                    }
                    
                    System.out.println(vertex_payload.get("total_weight_or_quantity_of_invoice"));
                    
                    String we = ((String) vertex_payload.get("total_weight_or_quantity_of_invoice")).isEmpty() || vertex_payload.get("total_weight_or_quantity_of_invoice") == null 
                    ? "0" 
                    : ((String) vertex_payload.get("total_weight_or_quantity_of_invoice")).replaceAll("[^\\d.]", "");
                
                    Double totol_we = Double.parseDouble(we);
                    
                    if (totol_we == total_line_weight[0]) {
                        vision_payload.put("weight",we.replaceAll("[^\\d.]", ""));
                    }else{
                        vision_payload.put("weight",total_line_weight[0]);
                    }
                    
                    
                    vision_payload.put("details", details);
                    
                  

                    System.out.println(vision_payload);
                    
                
          
       

        // try (FileWriter file = new FileWriter("after.json")) {
        //     file.write(vision_payload.toString());
        //     System.out.println("Successfully wrote JSON object to file.");
        // } catch (IOException e) {
        //     e.printStackTrace();
        // }

        return vision_payload;
    }


    
    static String JSON_FILE_PATH = "";
    public static String VertexAIPostRequest(String file_name) throws IOException {
        String currentDir = System.getProperty("user.dir");

        if (ConfigurationManager.getDeployment().equals("true")) {
            JSON_FILE_PATH = ConfigurationManager.getSourceFolderPath() + "\\token\\vertexToken.json";
        }else{
            JSON_FILE_PATH = currentDir+"\\invoices\\token\\vertexToken.json";
        }

        String pdfFileName = file_name;
        StringBuilder response = new StringBuilder();

        // Read the JSON file
        JSONObject jsonObject = readJSONObject(JSON_FILE_PATH);

        // Get the value of vertex_token
        String vertexToken = jsonObject.getString("vertex_token");

        String apiUrl = ConfigurationManager.getVertexURL();
        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            // Read the PDF file and encode it as Base64
            byte[] pdfBytes = Files.readAllBytes(Paths.get(pdfFileName));
            String pdfBase64 = Base64.getEncoder().encodeToString(pdfBytes);

            // Define the API URL

            String jsonBody = createRequestBody(pdfBase64);

            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", vertexToken);
            connection.setDoOutput(true);

            // Write the JSON request body to the output stream
            try (DataOutputStream os = new DataOutputStream(connection.getOutputStream())) {
                os.writeBytes(jsonBody);
                os.flush();
            }

            // Get the HTTP response code
            int responseCode = connection.getResponseCode();

            // Read the response from the server
            if (responseCode == HttpURLConnection.HTTP_OK) {
                try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    String inputLine;
                    while ((inputLine = in.readLine()) != null) {
                        response.append(inputLine);
                    }
                }
            } else if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                // Update token and retry
                return updateTokenAndRetry(file_name, jsonObject);
            } else {
                System.out.println("HTTP request failed with response code: " + responseCode);
            }

           
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            connection.disconnect();
        }
        return response.toString();
    }

    private static JSONObject readJSONObject(String filePath) throws IOException {
        try (FileReader reader = new FileReader(filePath)) {
            JSONTokener tokener = new JSONTokener(reader);
            return new JSONObject(tokener);
        }
    }

    private static String updateTokenAndRetry(String file_name, JSONObject jsonObject) throws IOException {
        String bearerToken = DocumentAI.getToken();
        String token = "Bearer " + new JSONObject(bearerToken).get("token").toString();
        System.out.println("Token for Vertex AI: " + token);

        jsonObject.put("vertex_token", token);

        try (FileWriter file = new FileWriter(JSON_FILE_PATH)) {
            file.write(jsonObject.toString());
            System.out.println("JSON object successfully written to file.");
        }
        
        String response = VertexAIPostRequest(file_name); // Retry with updated token
        return response;
    }

    private static String createRequestBody(String pdfBase64) {
        return "{\n" +
                "  \"contents\": {\n" +
                "    \"role\": \"user\",\n" +
                "    \"parts\": [\n" +
                "      {\n" +
                "        \"inlineData\": {\n" +
                "          \"mimeType\": \"application/pdf\",\n" +
                "          \"data\": \"" + pdfBase64 + "\"\n" +
                "        }\n" +
                "      },\n" +
                "      {\n" +
                "        \"text\": \"Extract data in JSON format {\\\"Extract all GSTIN Numbers\\\":\\\"\\\",\\\"purchase_order_number_and_type\\\":\\\"\\\",\\\"Fetch_Invoice_No._or_invoice_number_Not _Reference_Number\\\":\\\"\\\",\\\"invoice_date\\\":\\\"\\\",\\\"vehicle_number\\\":\\\"\\\",\\\"state\\\":\\\"\\\",\\\"workOrderNumber\\\":0,\\\"irn_number_or_invoice_reference_number\\\":\\\"\\\",\\\"eway_Bill\\\":\\\"\\\",\\\"po_type\\\":\\\"\\\",\\\"purchase_order_date\\\":\\\"\\\",\\\"total_weight_or_quantity_of_invoice\\\":\\\"\\\",\\\"sgst_percentage\\\":\\\"\\\",\\\"sgst_amount\\\":\\\"\\\",\\\"cgst_percentage\\\":\\\"\\\",\\\"cgst_amount\\\":\\\"\\\",\\\"igst_percentage\\\":\\\"\\\",\\\"igst_amount\\\":\\\"\\\",\\\"taxable_value\\\":\\\"\\\",\\\"total_amount\\\":\\\"\\\",\\\"supplier's_Ref\\\":\\\"\\\",\\\"vendor_code\\\":\\\"\\\",\\\"Vendor_No.\\\":\\\"\\\",\\\"details\\\":[{\\\"s_no\\\":\\\"\\\",\\\"item_code_or_description\\\":\\\"\\\",\\\"description\\\":\\\"\\\",\\\"hsn_code_or_sac_code\\\":\\\"\\\",\\\"uom\\\":\\\"\\\",\\\"quantity_or_QTY\\\":\\\"\\\",\\\"Extract_unit_amount_or_Rate_Not_Base_Rate\\\":\\\"\\\",\\\"total_line_item_amount\\\":\\\"\\\"}] }\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "\n" +
                "  \"generation_config\": {\n" +
                "    \"temperature\": 0.4,\n" +
                "    \"topP\": 1.0,\n" +
                "    \"topK\": 32,\n" +
                "    \"maxOutputTokens\": 2048\n" +
                "  }\n" +
                "}";
    }

    public static void deleteDirectory(Path directory) throws IOException {
        Files.walk(directory)
             .sorted((a, b) -> b.compareTo(a)) // Reverse order for subdirectories first
             .forEach(path -> {
                 try {
                     Files.delete(path);
                 } catch (NoSuchFileException e) {
                     // Handle the case where the file has already been deleted
                 } catch (DirectoryNotEmptyException e) {
                     // Handle the case where the directory is not empty
                 } catch (IOException e) {
                     e.printStackTrace();
                 }
             });
    }
}
