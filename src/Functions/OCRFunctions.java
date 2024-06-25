package Functions;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import Config.ConfigurationManager;

public class OCRFunctions {

    public static JSONArray getOCRData(String file_name) {
        String json_pdf = uploadFile(ConfigurationManager.getOCRURL()+"/ap_automation_backend_vision/api/ocr", file_name);
        JSONArray jsonArray = new JSONArray(json_pdf);
        return jsonArray;
    }
    
    public static String uploadFile(String targetUrl, String filePath) {
        String BOUNDARY = "**********";
        StringBuilder responseContent = new StringBuilder();

        try {
            byte[] fileContent = Files.readAllBytes(Paths.get(filePath));

            // Create a URL object
            URL url = new URL(targetUrl);

            // Open a connection to the URL
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            // Set up the connection properties
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + BOUNDARY);
            connection.setDoOutput(true);

            // Write multipart/form-data content
            try (OutputStream out = connection.getOutputStream()) {
                // Write file field
                out.write(("--" + BOUNDARY + "\r\n").getBytes());
                out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + Paths.get(filePath).getFileName().toString() + "\"\r\n").getBytes());
                out.write("Content-Type: application/octet-stream\r\n\r\n".getBytes());
                out.write(fileContent);
                out.write("\r\n".getBytes());

                // End boundary
                out.write(("--" + BOUNDARY + "--\r\n").getBytes());
            }

            // Capture the server's response
            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    responseContent.append(line);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        JSONObject tempObj = new JSONObject(responseContent.toString());

        return tempObj.getJSONArray("ocrResponse").toString();
    }

     public static boolean getBestFit(JSONArray template, JSONArray vert) {
        JSONArray vertices = vert;

        List<String> checkData = new ArrayList<>();

        for (int i = 0; i < template.length(); i++) {
            JSONObject element = template.getJSONObject(i);

            int startX = element.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0).getInt("x");
            int startY = element.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0).getInt("y");
            int endX = element.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(1).getInt("x");
            int endY = element.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(1).getInt("y");

            List<JSONObject> filteredCoordinates = new ArrayList<>();
            for (int j = 0; j < vertices.length(); j++) {
                JSONObject obj = vertices.getJSONObject(j);
                int objStartX = obj.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0).getInt("x");
                int objEndX = obj.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(3).getInt("x");
                int objStartY = obj.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0).getInt("y");
                int objEndY = obj.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(3).getInt("y");

                if (objStartX >= startX && objEndX <= endX && objStartY >= startY && objEndY <= endY) {
                    filteredCoordinates.add(obj);
                }
            }

            // Output the filtered coordinates
            StringBuilder out = new StringBuilder();
            for (JSONObject des : filteredCoordinates) {
                out.append(des.getString("description")).append(" ");
            }

            // Remove spaces and special characters from the start and end of the string
            String cleanedOut = out.toString().trim();
            checkData.add(cleanedOut);
        }

        try {

            if (template.getJSONObject(0).getString("value").equals(checkData.get(0)) &&
                    template.getJSONObject(1).getString("value").equals(checkData.get(1))
                    && template.getJSONObject(2).getString("value").equals(checkData.get(2))) {
                return true;
            } else {
                return false;
            }
        } catch (Exception e) {
            System.out.println("Error in getBestFit : " + e);
            return true;

        }

    }

    public static List<Double> adjustCoordinates(JSONArray templateArray, JSONArray vert) {
        JSONArray vertices = vert;
        List<JSONObject> findVertices = new ArrayList<>();
        List<Double> adjustingValues = new ArrayList<>();

        JSONObject template = templateArray.getJSONObject(0);

        for (int i = 0; i < vertices.length(); i++) {
            JSONObject jsonObject = vertices.getJSONObject(i);

            if (template.getString("centerValue").equals(jsonObject.getString("description"))) {

                findVertices.add(jsonObject); // Found the match, so no need to check further templates
            }
            // for (int j = 0; j < templateArray.length(); j++) {
            // }
        }

        // for (int j = 0; j < templateArray.length(); j++) {
        // JSONObject template = templateArray.getJSONObject(j);

        double[] targetCoords = {
                (template.getDouble("center_x1") + template.getDouble("center_x3")) / 2.0,
                (template.getDouble("center_y1") + template.getDouble("center_y3")) / 2.0
        };
        System.out.println("Find vertices:" + findVertices);

        JSONObject nearestObj = findNearestObject(findVertices, targetCoords);

        System.out.println("Nearest object:" + nearestObj);
        if (nearestObj == null) {
            System.out.println("object null");
            return null;
        } else {

            JSONArray boundingVertices = nearestObj.getJSONObject("boundingPoly").getJSONArray("vertices");
            adjustingValues .add((double) (boundingVertices.getJSONObject(0).getInt("x") - template.getInt("center_x1")));
            adjustingValues.add((double) (boundingVertices.getJSONObject(0).getInt("y") - template.getInt("center_y1")));
            adjustingValues.add((double) (boundingVertices.getJSONObject(2).getInt("x") - template.getInt("center_x3")));
            adjustingValues.add((double) (boundingVertices.getJSONObject(2).getInt("y") - template.getInt("center_y3")));

            return adjustingValues;
        }

    }


     public static double calculateDistance(double[] point1, double[] point2) {
        return Math.sqrt(Math.pow(point1[0] - point2[0], 2) + Math.pow(point1[1] - point2[1], 2));
    }

    public static JSONObject findNearestObject(List<JSONObject> jsonArray, double[] targetCoords) {
        double nearestDistance = Double.POSITIVE_INFINITY;
        JSONObject nearestObject = null;

        for (JSONObject obj : jsonArray) {
            JSONObject boundingPoly = obj.getJSONObject("boundingPoly");
            JSONArray vertices = boundingPoly.getJSONArray("vertices");
            double center_x = (vertices.getJSONObject(0).getInt("x") + vertices.getJSONObject(2).getInt("x")) / 2.0;
            double center_y = (vertices.getJSONObject(0).getInt("y") + vertices.getJSONObject(2).getInt("y")) / 2.0;
            double[] centerCoords = { center_x, center_y };

            double distance = calculateDistance(targetCoords, centerCoords);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestObject = obj;
            }
        }

        return nearestObject;
    }


    

    

      public static JSONArray getItemsDetails(String ocr_response, int vendor_code) throws Exception {

        JSONArray details = new JSONArray();
        // Read the JSON file into a string
        String vertices_string = ocr_response;
        int vendorCode = vendor_code;

        JSONArray vertices = new JSONArray(vertices_string);
        int loopCount = 0;
        // List<ArrayList> result = new ArrayList<>();
        JSONObject response_api = new JSONObject();

        // result = ocrTrainingService.getOcrTrainingData(vendorCode, null, 0L);
        String url_api = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/ocrtraining/get?supplier=" + vendor_code + "";
        response_api = APBackendAPICall.getDuplicateCheck(url_api);

      
        loopCount = response_api.getJSONArray("data").length();
        String template_id = "";
        template_id = response_api.getJSONArray("data").getJSONObject(0).optString("template", "");
        if (loopCount == 1) {
        }


        if (loopCount != 0 && vendorCode != 0) {
            for (int i = 1; i <= loopCount; i++) {

                JSONArray findData = new JSONArray();
                // JSONArray templateHDRData = new JSONArray();
                JSONArray templateDTLData = new JSONArray();

                // int supplierNumber = vendor_code;
                String url_getocr_by_supplier = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/ocrtraining/get?supplier="
                        + vendorCode + "&template=" + template_id + "";

                JSONArray template_data_ocr = APBackendAPICall.getfromLocalAPIArray(url_getocr_by_supplier);

                if (!template_data_ocr.isEmpty()) {
                    System.out.println("Template_" + i);

                    template_data_ocr.forEach(data -> {
                        JSONObject jsonObject = (JSONObject) data;
                        String labelType = jsonObject.getString("label_type");

                        int startX = jsonObject.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0)
                                .getInt("x");
                        int startY = jsonObject.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(0)
                                .getInt("y");
                        int endX = jsonObject.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(1)
                                .getInt("x");
                        int endY = jsonObject.getJSONObject("boundingPoly").getJSONArray("vertices").getJSONObject(1)
                                .getInt("y");

                        if (labelType.equals("Details")) {
                            if (startX != 0 || startY != 0 || endX != 0 || endY != 0) {
                                templateDTLData.put(data);
                            }
                        } else if (labelType.equals("Letter Head")) {
                            findData.put(data);
                        }
                    });

                    boolean flag = OCRFunctions.getBestFit(findData, vertices);
                    System.out.println(flag);

                    List<Double> adjusting_values = OCRFunctions.adjustCoordinates(findData, vertices);
                    if (adjusting_values != null) {

                        if (flag || !flag) {

                            // Create a HashMap to store key-value pairs
                            HashMap<String, String> req_body_details = new HashMap<>();
                            JSONArray detailsPayload = new JSONArray();

                            for (int k = 0; k < templateDTLData.length(); k++) {
                                JSONObject element = templateDTLData.getJSONObject(k);
                                int startX = element.getJSONObject("boundingPoly").getJSONArray("vertices")
                                        .getJSONObject(0)
                                        .getInt("x") + adjusting_values.get(0).intValue();
                                int startY = element.getJSONObject("boundingPoly").getJSONArray("vertices")
                                        .getJSONObject(0)
                                        .getInt("y") + adjusting_values.get(1).intValue();
                                int endX = element.getJSONObject("boundingPoly").getJSONArray("vertices")
                                        .getJSONObject(1)
                                        .getInt("x") + adjusting_values.get(2).intValue();
                                int endY = element.getJSONObject("boundingPoly").getJSONArray("vertices")
                                        .getJSONObject(1)
                                        .getInt("y") + adjusting_values.get(3).intValue();

                                List<JSONObject> filteredCoordinates = new ArrayList<>();
                                for (int j = 0; j < vertices.length(); j++) {
                                    JSONObject obj = vertices.getJSONObject(j);
                                    int objStartX = obj.getJSONObject("boundingPoly").getJSONArray("vertices")
                                            .getJSONObject(0).getInt("x");
                                    int objEndX = obj.getJSONObject("boundingPoly").getJSONArray("vertices")
                                            .getJSONObject(2).getInt("x");
                                    int objStartY = obj.getJSONObject("boundingPoly").getJSONArray("vertices")
                                            .getJSONObject(0).getInt("y");
                                    int objEndY = obj.getJSONObject("boundingPoly").getJSONArray("vertices")
                                            .getJSONObject(2).getInt("y");

                                    if (objStartX >= startX && objEndX <= endX && objStartY >= startY
                                            && objEndY <= endY) {
                                        filteredCoordinates.add(obj);
                                    }
                                }

                                // Output the filtered coordinates
                                StringBuilder out = new StringBuilder();
                                for (JSONObject des : filteredCoordinates) {
                                    out.append(des.getString("description")).append(" ");
                                }
                                // Remove spaces and special characters from the start and end of the string
                                String cleanedOut = out.toString().trim();
                                String cleanOutput = cleanedOut.replaceAll("^[^a-zA-Z0-9]+|[^a-zA-Z0-9]+$", "");

                                if (out.length() != 0) {
                                    try {
                                        req_body_details.put(element.getString("label"), cleanOutput);
                                    } catch (Exception e) {
                                        System.out.println("=========Retrain Template.============");
                                        return null;
                                    }
                                }
                            }

                            System.out.println("req body details : " + req_body_details);

                            int itemsCount = 0;

                            for (String key : req_body_details.keySet()) {
                                if (key.startsWith("PRODUCT_")) {
                                    String numberPart = key.replace("PRODUCT_", "");
                                    int itemNumber;
                                    try {
                                        itemNumber = Integer.parseInt(numberPart);
                                        if (itemNumber > itemsCount) {
                                            itemsCount = itemNumber;
                                        }
                                    } catch (NumberFormatException e) {
                                        // Handle parsing error if necessary
                                    }
                                } else {
                                    if (key.startsWith("s_no_")) {
                                        String numberPart = key.replace("s_no_", "");
                                        int itemNumber;
                                        try {
                                            itemNumber = Integer.parseInt(numberPart);
                                            if (itemNumber > itemsCount) {
                                                itemsCount = itemNumber;
                                            }
                                        } catch (NumberFormatException e) {
                                            // Handle parsing error if necessary
                                        }
                                    }
                                }
                            }

                            System.out.println(itemsCount);

                            // Assuming ItemObject is a class you define

                            if (itemsCount == 1) {
                                for (int j = 1; j <= itemsCount; j++) {
                                    String s_no = req_body_details.getOrDefault("s_no_" + j, "");
                                    String item_code = req_body_details.getOrDefault("PRODUCT_" + j, "");
                                    String hsn_code = req_body_details.getOrDefault("HSN_CODE_" + j, "");
                                    String uom = req_body_details.getOrDefault("UOM_" + j, "");
                                    String quantity = req_body_details.getOrDefault("QUANTITY_" + j, "");
                                    String unit_amount = req_body_details.getOrDefault("UNIT_RATE_" + j, "");
                                    String amount = req_body_details.getOrDefault("AMOUNT_" + j, "");
                                    String description = req_body_details.getOrDefault("DESCRIPTION_" + j, "");

                                    if (!amount.equals("")) {
                                        amount = amount.replaceAll("[^\\d.]", "");
                                    }
                                    if (!quantity.equals("")) {
                                        quantity = quantity.replaceAll("[^\\d.]", "");
                                    }
                                    if (!unit_amount.equals("")) {
                                        unit_amount = unit_amount.replaceAll("[^\\d.]", "");
                                    }

                                    JSONObject itemObject = new JSONObject();
                                    itemObject.put("s_no", s_no);
                                    itemObject.put("item_code", item_code);
                                    itemObject.put("hsn_code", hsn_code);
                                    itemObject.put("uom", uom);
                                    itemObject.put("quantity", quantity);
                                    itemObject.put("unit_amount", unit_amount);
                                    itemObject.put("amount", amount);
                                    itemObject.put("description", description);

                                    detailsPayload.put(itemObject);
                                }
                            } else {

                                /*
                                  for (int i = 1; i <= itemsCount; i++) {
                                    for (int j = 1; j <= itemsCount; j++) {
                                        String temp_sn = req_body_details.get("s_no_" + j);
                                        if (temp_sn != null) {
                                            int tempNumber = Integer.parseInt(temp_sn.replaceAll("[^0-9]", ""));
                                            if (i == tempNumber) {
                                                // Then just repeat the above logic of building the itemObject
                                                // ... [Insert the above logic for building itemObject] ...
                                                details_payload.add(itemObject);
                                            }
                                        }
                                    }
                                }
                                */ 


                                for (int j = 1; j <= itemsCount; j++) {
                                    for (int k = 1; k <= itemsCount; k++) { 
                                        String temp_sn = req_body_details.get("s_no_" + k);
                                        if (temp_sn == null) {
                                            temp_sn = "";
                                        }
                                     
                                      
                                        if (   !temp_sn.equals("")) {
                                            
                                            int tempNumber = Integer.parseInt(temp_sn.replaceAll("[^0-9]", "0"));
                                            if (j == tempNumber) {
                                                String s_no =  temp_sn.replaceAll("[^0-9]", "");
                                                String item_code = req_body_details.getOrDefault("PRODUCT_" + j, "");
                                                String hsn_code = req_body_details.getOrDefault("HSN_CODE_" + j, "");
                                                String uom = req_body_details.getOrDefault("UOM_" + j, "");
                                                String quantity = req_body_details.getOrDefault("QUANTITY_" + j, "");
                                                String unit_amount = req_body_details.getOrDefault("UNIT_RATE_" + j, "");
                                                String amount = req_body_details.getOrDefault("AMOUNT_" + j, "");
                                                String description = req_body_details.getOrDefault("DESCRIPTION_" + j, "");
    
                                                JSONObject itemObject = new JSONObject();
                                                itemObject.put("s_no", s_no);
                                                itemObject.put("item_code", item_code);
                                                itemObject.put("hsn_code", hsn_code);
                                                itemObject.put("uom", uom);
                                                itemObject.put("quantity", quantity.replaceAll("[^\\d.]", ""));
                                                itemObject.put("unit_amount", unit_amount.replaceAll("[^\\d.]", ""));
                                                itemObject.put("amount", amount.replaceAll("[^\\d.]", ""));
                                                itemObject.put("description", description);
    
                                                detailsPayload.put(itemObject);
    
                                            }
                                        }
                                    }
                                }
                            }

                            details = new JSONArray(detailsPayload);

                        }
                    }
                }

            }

        }
        return details;

    }

    public static String findDescription(JSONArray jsonArray, int x1, int y1, int x3, int y3, int tolerance) {
        String Invoice = "";
        int r = 0;
        for (int i = 0; i < jsonArray.length(); i++) {
            JSONObject jsonObject = jsonArray.getJSONObject(i);
            JSONObject boundingPoly = jsonObject.getJSONObject("boundingPoly");
            JSONArray vertices = boundingPoly.getJSONArray("vertices");

            JSONObject vertex1 = vertices.getJSONObject(0);
            JSONObject vertex3 = vertices.getJSONObject(2);

            int vertex1X = vertex1.getInt("x");
            int vertex1Y = vertex1.getInt("y");
            int vertex3X = vertex3.getInt("x");
            int vertex3Y = vertex3.getInt("y");

            // int tolerance_1 = 0;

            // Check if vertices are within the specified tolerance
            if ((vertex1X >= x1) && (vertex1Y >= y1) && (vertex3X <= x3) && (vertex3Y <= y3)) {
                if (r == 0) {
                    Invoice = jsonObject.getString("description");
                } else {
                    Invoice = Invoice + " " + jsonObject.getString("description");
                }
                r = 1;

            }
        }
        return Invoice;
    }

     public static JSONArray findAndProcessObject(JSONArray jsonArray, String targetDescription) {
        JSONArray resultObjectArray = new JSONArray();
        for (int i = 0; i < jsonArray.length(); i++) {
            try {
                Object rawObj = jsonArray.get(i);

                if (rawObj instanceof JSONObject) {
                    JSONObject jsonObj = (JSONObject) rawObj;

                    if (targetDescription.equals(jsonObj.getString("description"))) {
                        JSONObject boundingPoly = jsonObj.getJSONObject("boundingPoly");
                        JSONArray vertices = boundingPoly.getJSONArray("vertices");

                        // Extract and print vertices
                        int w = 0;
                        for (int j = 0; j < vertices.length(); j++) {
                            w = j + 1;
                            JSONObject resultObject = new JSONObject();
                            JSONObject vertex = vertices.getJSONObject(j);
                            int x = vertex.getInt("x");
                            int y = vertex.getInt("y");
                            String key_x = "x" + w;
                            String key_y = "y" + w;
                            resultObject.put(key_x, x);
                            resultObject.put(key_y, y);
                            resultObjectArray.put(resultObject);
                        }
                        return resultObjectArray;
                    }
                } else if (rawObj instanceof Map) {
                    JSONObject jsonObj = new JSONObject((Map<?, ?>) rawObj);

                    if (targetDescription.equals(jsonObj.getString("description"))) {
                        JSONObject boundingPoly = jsonObj.getJSONObject("boundingPoly");
                        JSONArray vertices = boundingPoly.getJSONArray("vertices");

                        // Extract and print vertices
                        for (int j = 0; j < vertices.length(); j++) {
                            // JSONObject vertex = vertices.getJSONObject(j);
                            // int x = vertex.getInt("x");
                            // int y = vertex.getInt("y");
                        }
                        return resultObjectArray;
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        return resultObjectArray;
    }

}
