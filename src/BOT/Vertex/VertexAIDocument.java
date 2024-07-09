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
import org.json.JSONObject;
import org.json.JSONTokener;

import BOT.DocumentAI;
import Config.ConfigurationManager;

import Functions.OtherFunctions;

public class VertexAIDocument {

    public static JSONObject readJsonFile(String filePath) throws IOException {
        String jsonContent = new String(Files.readAllBytes(Paths.get(filePath)));
        JSONObject jsonObject = new JSONObject(jsonContent);
        return jsonObject;
    }


    // public static void main(String[] args) throws IOException{

    //     String filePath = "C:\\Users\\shubham.nagar\\Desktop\\Workspace\\RSB\\grnautomationbot\\vision.json";
    //     JSONObject jsonObject = readJsonFile(filePath);

    //     String filePath1 = "C:\\Users\\shubham.nagar\\Desktop\\Workspace\\RSB\\grnautomationbot\\vertex.json";
    //     JSONObject jsonObject1 = readJsonFile(filePath1);

    //     sendToVertexAI(jsonObject,"C:\\Users\\shubham.nagar\\Desktop\\Workspace\\RSB\\grnautomationbot\\invoices\\Processed\\06-Jul-2024\\IG12010-23024821.pdf",jsonObject1.toString());
    // }

    public static JSONObject sendToVertexAI(JSONObject vision_payload,String pdf_file_name,String vertexResponse) throws IOException{

                    String vertex_response = "";
                    if (vertexResponse.equals("")) {
                        vertex_response = VertexAIPostRequest(pdf_file_name);
                        vertex_response = vertex_response.replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                    }else{
                        vertex_response = vertexResponse;
                    }
                    
                    JSONObject json = new JSONObject(vertex_response.replace("```json", "").replace("```", ""));       
                    String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
                    // String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
                    JSONObject vertex_payload = new JSONObject(appayload);
                    System.out.println(vertex_payload);
                  
                    if (Integer.parseInt(vision_payload.getString("vendor_code"))==40005459) {
                        System.out.println(vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number"));
                        if (vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number").indexOf("/")==4) {
                                vision_payload.put("invoice_number", vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number").replaceAll("[^a-zA-Z0-9-/]", ""));
                        }
                    }else{
                        vision_payload.put("invoice_number", vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number").replaceAll("[^a-zA-Z0-9-/]", ""));
                    }
                    
                    vision_payload.put("invoice_date", OtherFunctions.getDateFormatted(vertex_payload.getString("invoice_date")));
                    
                    JSONObject vat = vertex_payload.getJSONObject("vat");
                    if (vat.get("igst_rate").equals(null) && vat.get("igst_amount").equals(null)) {                        
                        vertex_payload.put("igst_percentage", "");
                        vertex_payload.put("igst_amount", "");
                    }   
                    
                   
                    if (vat.get("igst_rate").getClass().getName().equals("java.lang.String") && vat.get("igst_amount").getClass().getName().equals("java.lang.String")) {
                        if (vat.getString("igst_rate").equals("") && vat.getString("igst_amount").equals("")) {
                            vision_payload.put("sgst_percentage", vat.get("sgst_rate"));
                            if (!vat.get("sgst_amount").equals(null)) {
                                vision_payload.put("sgst_amount", vat.getString("sgst_amount").replaceAll("[^\\d.]", ""));
                            }
                            vision_payload.put("cgst_percentage", vat.get("cgst_rate"));
                            if (!vat.get("cgst_amount").equals(null)) {
                                vision_payload.put("cgst_amount", vat.getString("cgst_amount").replaceAll("[^\\d.]", ""));
                            }
                            vision_payload.put("igst_percentage", "");
                            vision_payload.put("igst_amount", "");
                        }else{
                            vision_payload.put("igst_percentage", vat.get("igst_rate"));
                            if (!vat.get("igst_amount").equals(null)) {
                                vision_payload.put("igst_amount", vat.getString("igst_amount").replaceAll("[^\\d.]", ""));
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
                    // vision_payload.put("deliveryChallanNumber", vertex_payload.get("delivery_challan_number"));
                   


                    String IRN = (String) vertex_payload.get("irn_number_or_invoice_reference_number");
                    if (IRN.length()>50) {
                        vision_payload.put("irn_number", vertex_payload.get("irn_number_or_invoice_reference_number"));
                    }else{
                        vision_payload.put("irn_number", "");
                    }
                    
                   
                        if (!vertex_payload.get("purchase_order_number").equals(null)) {      
                            String[] sc = vertex_payload.getString("purchase_order_number").split("[-/\\s]+");      
                            if (sc.length==1) {
                                if (sc[0].length() > 2) {
                                    try {
                                        vision_payload.put("po_number", Integer.parseInt(sc[0]));
                                        vision_payload.put("po_type", "");
                                    } catch (Exception e) {
                                        vision_payload.put("po_number", 0);
                                    }
                                }
                            }else{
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

                    JSONArray vertexDetails = vertex_payload.getJSONArray("line_items");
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
                "  \"contents\": [\n" +
                "    {\n" +
                "      \"role\": \"user\",\n" +
                "      \"parts\": [\n" +
                "        {\n" +
                "          \"inlineData\": {\n" +
                "            \"mimeType\": \"application/pdf\",\n" +
                "            \"data\": \"" + pdfBase64 + "\"\n" +
                "          }\n" +
                "        },\n" +
                "        {\n" +
                "          \"text\": \"You are a document entity extraction specialist. Given a document, your task is to extract the text value of the following entities:\\n{\\n \\\"Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number\\\": \\\"\\\",\\n \\\"invoice_date\\\": \\\"\\\",\\n \\\"purchase_order_number\\\": \\\"\\\",\\n \\\"purchase_order_date\\\": \\\"\\\",\\n \\\"workOrderNumber\\\": 0,\\n \\\"vehicle_number\\\": \\\"\\\",\\n \\\"delivery_challan_number\\\": \\\"\\\",\\n \\\"state\\\": \\\"\\\",\\n \\\"irn_number_or_invoice_reference_number\\\": \\\"\\\",\\n \\\"eway_Bill\\\": \\\"\\\",\\n \\\"total_weight_or_quantity_of_invoice\\\": \\\"\\\",\\n \\\"taxable_value\\\": \\\"\\\",\\n \\\"total_amount\\\": \\\"\\\",\\n \\\"supplier_name\\\": \\\"\\\",\\n \\\"supplier_code\\\": \\\"\\\",\\n \\\"supplier's_Ref\\\": \\\"\\\",\\n \\\"vendor_code\\\": \\\"\\\",\\n \\\"Vendor_No\\\": \\\"\\\",\\n \\\"supplier_tax_id\\\": \\\"\\\",\\n \\\"bill_to_name\\\": \\\"\\\",\\n \\\"bill_to_tax_id\\\": \\\"\\\",\\n \\\"ship_to_name\\\": \\\"\\\",\\n \\\"ship_to_tax_id\\\": \\\"\\\",\\n \\\"transporter_name\\\": \\\"\\\",\\n \\\"transporter_tax_id\\\": \\\"\\\",\\n \\\"vat\\\": {\\n  \\\"sgst_rate\\\": \\\"\\\",\\n  \\\"sgst_amount\\\": \\\"\\\",\\n  \\\"cgst_rate\\\": \\\"\\\",\\n  \\\"cgst_amount\\\": \\\"\\\",\\n  \\\"igst_rate\\\": \\\"\\\",\\n  \\\"igst_amount\\\": \\\"\\\"\\n },\\n \\\"line_items\\\": [\\n  {\\n   \\\"s_no\\\": \\\"\\\",\\n   \\\"item_code_or_description\\\": \\\"\\\",\\n   \\\"description\\\": \\\"\\\",\\n   \\\"hsn_code_or_sac_code\\\": \\\"\\\",\\n   \\\"uom\\\": \\\"\\\",\\n   \\\"quantity_or_QTY\\\": \\\"\\\",\\n   \\\"Extract_unit_amount_or_Rate_Not_Base_Rate\\\": \\\"\\\",\\n   \\\"total_line_item_amount\\\": \\\"\\\"\\n  }\\n ]\\n}\"\n" +
                "        }\n" +
                "      ]\n" +
                "    }\n" +
                "  ],\n" +
                "  \"generationConfig\": {\n" +
                "    \"maxOutputTokens\": 8192,\n" +
                "    \"temperature\": 1,\n" +
                "    \"topP\": 0.95\n" +
                "  },\n" +
                "  \"safetySettings\": [\n" +
                "    {\n" +
                "      \"category\": \"HARM_CATEGORY_HATE_SPEECH\",\n" +
                "      \"threshold\": \"BLOCK_MEDIUM_AND_ABOVE\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"category\": \"HARM_CATEGORY_DANGEROUS_CONTENT\",\n" +
                "      \"threshold\": \"BLOCK_MEDIUM_AND_ABOVE\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"category\": \"HARM_CATEGORY_SEXUALLY_EXPLICIT\",\n" +
                "      \"threshold\": \"BLOCK_MEDIUM_AND_ABOVE\"\n" +
                "    },\n" +
                "    {\n" +
                "      \"category\": \"HARM_CATEGORY_HARASSMENT\",\n" +
                "      \"threshold\": \"BLOCK_MEDIUM_AND_ABOVE\"\n" +
                "    }\n" +
                "  ]\n" +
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
