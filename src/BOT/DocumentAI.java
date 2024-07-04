package BOT;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.Paths;


import java.net.URL;
import java.util.Base64;
import Config.ConfigurationManager;



public class DocumentAI {
  
    // public static JSONObject sendToDocumentAI(){
    public JSONObject sendToDocumentAI(JSONObject vision_payload,String file_name){
        // JSONObject gate_entry_payload = new JSONObject();
        JSONObject gate_entry_payload = vision_payload;
        JSONArray detailsPayload = new JSONArray();
        System.out.println("Payload before DocumentAI : "+gate_entry_payload);
        String document_response = DocumentAIPostRequest(file_name);
        // // Parse the JSON string into a JSONArray
        JSONArray jsonArray = new JSONArray("["+document_response+"]");
   
   
        JSONArray document_res = jsonArray.getJSONObject(0).getJSONObject("document").getJSONArray("entities");
        document_res.forEach(res->{
            JSONObject labels = new JSONObject(res.toString());
            if (labels.getString("type").equals("Invoice_Line")) {
                JSONArray line_item = labels.getJSONArray("properties");
                System.out.println(line_item.length());
                if (line_item.length()>=3) {      
                    JSONObject gate_entry_line_payload = new JSONObject();
                    line_item.forEach(line->{
                        JSONObject line_item_data = new JSONObject(line.toString());

                        // System.out.println("Line Item data : "+line_item_data.get("type") +"   "+ "Data value : "+line_item_data.get("mentionText"));
                        // gate_entry_line_payload.put((String)line_item_data.get("type"),line_item_data.get("mentionText"));
                        if (line_item_data.get("type").equals("Item_Code")) {
                            gate_entry_line_payload.put("item_code",line_item_data.get("mentionText"));
                        }
                        else if(line_item_data.get("type").equals("Order_Qty")){
                            gate_entry_line_payload.put("quantity",((String) (line_item_data.get("mentionText"))).replaceAll("[^0-9.]", ""));
                        }
                        else if(line_item_data.get("type").equals("UOM")){
                             gate_entry_line_payload.put("uom",line_item_data.get("mentionText"));
                        }
                        else if(line_item_data.get("type").equals("Unit_Rate")){
                            gate_entry_line_payload.put("unit_amount",((String)line_item_data.get("mentionText")).replaceAll("[^0-9.]", ""));
                        }
                        else if(line_item_data.get("type").equals("Extended_Amount")){
                             gate_entry_line_payload.put("amount",((String) line_item_data.get("mentionText")).replaceAll("[^0-9.]", ""));
                        }
                        else if(line_item_data.get("type").equals("HSN_Code")){
                             gate_entry_line_payload.put("hsn_code",line_item_data.get("mentionText"));
                        }
                    });
                    detailsPayload.put(gate_entry_line_payload);

                }
            }else{
                // System.out.println("Invoice data : "+labels.getString("type") +"   "+ "Data value : "+labels.getString("mentionText"));
                
                if(labels.getString("type").equals("Purchase_Order_Number")){
                    gate_entry_payload.put("po_type", labels.getString("mentionText").replaceAll("[^a-zA-Z\\s]", ""));
                }
                if(labels.getString("type").equals("Purchase_Order_Number")){
                    gate_entry_payload.put("po_number", labels.getString("mentionText").replaceAll("[^0-9]", ""));
                }
                else if(labels.getString("type").equals("Purchase_Order_Date")){
                    gate_entry_payload.put("poDate", labels.getString("mentionText"));
                }
                
   
                if (labels.getString("type").equals("CGST_Tax_Amount")) {
                    gate_entry_payload.put("cgst_amount", labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                else if(labels.getString("type").equals("CGST_Tax_Rate")){
                    gate_entry_payload.put("cgst_percentage", labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                else if(labels.getString("type").equals("SGST_Tax_Amount")){
                    gate_entry_payload.put("sgst_amount", labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                else if(labels.getString("type").equals("SGST_Tax_Rate")){
                    gate_entry_payload.put("sgst_percentage", labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                else if(labels.getString("type").equals("Taxable_Amount")){
                    gate_entry_payload.put("taxable_value", labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                else if(labels.getString("type").equals("irn_number_or_invoice_reference_number")){
                    gate_entry_payload.put("irn_number",labels.getString("irn_number_or_invoice_reference_number"));
                }
                else if(labels.getString("type").equals("Total_Invoice_Amount")){
                    gate_entry_payload.put("amount",labels.getString("mentionText").replaceAll("[^0-9.]", ""));
                }
                // else if(labels.getString("type").equals("Vendor_Code")){
                //     gate_entry_payload.put("vendor_code", labels.getString("mentionText"));
                // }
                else if(labels.getString("type").equals("Vendor_Invoice_Date")){
                    gate_entry_payload.put("invoice_date", labels.getString("mentionText"));
                }
                else if(labels.getString("type").equals("Vendor_Invoice_Number")){
                    gate_entry_payload.put("invoice_number", labels.getString("mentionText"));
                }
                // else if(labels.getString("type").equals("Vendor_Name")){
                //     gate_entry_payload.put("vendorname", labels.getString("mentionText"));
                // }
                else if(labels.getString("type").equals("Vendor_GSTIN")){
                    gate_entry_payload.put("supplier_gstin", labels.getString("mentionText"));
                }
            }
        });

        gate_entry_payload.put("details",detailsPayload);
        System.out.println(gate_entry_payload);

   
        return gate_entry_payload;
    }

    public static String DocumentAIPostRequest(String file_name){
        String pdfFileName = file_name; // Replace with the actual PDF file path
        StringBuilder response = new StringBuilder();

        // Specify the path to your JSON file
        String bearer_token = getToken();
        String token = "Bearer " + new JSONObject(bearer_token).get("token").toString();
        System.out.println("Token for Document AI : "+ token);

        try {
            // Read the PDF file and encode it as Base64
            byte[] pdfBytes = Files.readAllBytes(Paths.get(pdfFileName));
            String pdfBase64 = Base64.getEncoder().encodeToString(pdfBytes);

            // Define the API URL
            String apiUrl = "https://us-documentai.googleapis.com/v1/projects/445741207913/locations/us/processors/c6f1e185e3063c72:process";

            // Create the JSON request body
            String jsonBody = "{\n" +
                    "  \"skipHumanReview\": true,\n" +
                    "  \"inlineDocument\": {\n" +
                    "    \"mimeType\": \"application/pdf\",\n" +
                    "    \"content\": \"" + pdfBase64 + "\"\n" +
                    "  }\n" +
                    "}";

            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", token); // Replace with your access token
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
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String inputLine;

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();

            } else {
                System.out.println("HTTP request failed with response code: " + responseCode);
            }
            
            // Close the connection
            connection.disconnect();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return response.toString();
    }

    public static String getToken() {
        String url = ConfigurationManager.getOCRURL()+"/ap_automation_backend_vision/document/token";

        try {
            // Create a URL object
            URL obj = new URL(url);
            HttpURLConnection con = (HttpURLConnection) obj.openConnection();
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);

            int responseCode = con.getResponseCode();

            // Read the response from the server
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();

                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                con.disconnect();
                return response.toString();
            } else {
                System.out.println("HTTP request failed with response code: " + responseCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null; // Return null if something went wrong
    }
}


