package Functions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;
import BOT.OCRBot;
import BOT.Vertex.VertexAIDocument;
import Config.ConfigurationManager;

public class JDEFunctions {
    public static String full_pdf_path = "";

    public static JSONObject getVendorDetails(String ocr_String, String ocr_string_final, String full_source_file_path)
            throws Exception {

        try {
            full_pdf_path = full_source_file_path;

            JSONObject supplierObj = new JSONObject();
            JSONObject ShipToObj = new JSONObject();
            JSONObject BillToObj = new JSONObject();
            List<String> gstinList = REGEXFunctions.extractGSTINs(ocr_String.replace(" ", ""));
            List<String> cinList = REGEXFunctions.extractCINNumber(ocr_String);
            List<String> panList = REGEXFunctions.extractPANNumber(ocr_String.replace(" ", ""));
            List<String> rsbBuList = REGEXFunctions.extractRSBVendorCode(ocr_string_final);

            // for (int i = 0; i < gstinList.size(); i++) {
            // if (gstinList.get(i).contains("20AABCR3925RIZ7")) {
            // System.out.println("GSTIN is not clear in Invoice updating manually.");
            // gstinList.set(i, "20AABCR3925R1Z7");
            // }
            // }

            String GSTIN = "";
            String CIN = "";
            String PAN = "";

            String RSBBU = "";
            String RSBPOType = "";
            String RSBPO = REGEXFunctions.extractCustomerPONumber(ocr_string_final);
            
            if (!rsbBuList.isEmpty()) {
                for (String rsbBU : rsbBuList) {
                    RSBBU = rsbBU;
                    break;
                }
            }

            // if (rsbBuList.size() > 1) {
            //     String vertexResponse = "";
            //     if (OCRBot.vertexResponse.equals("")) {
            //         vertexResponse = VertexAIDocument.VertexAIPostRequest(full_pdf_path).replace("\\\"null\\\"", "\\\"\\\"")
            //                 .replace("null", "\\\"\\\"");
            //         OCRBot.vertexResponse = vertexResponse;
            //     } else {
            //         vertexResponse = OCRBot.vertexResponse;
            //     }
        
            //     JSONObject json = new JSONObject(vertexResponse.replace("```json", "").replace("```", ""));
            //     String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
            //             .getJSONArray("parts").getJSONObject(0).getString("text");
            //     JSONObject vertex_payload = new JSONObject(appayload);
            //     String BUCode = vertex_payload.getString("shipped_from_place_of_supply_code");
            //     RSBBU = BUCode;
            // }
           
            if (RSBPO != null && RSBPO.contains(" ") && !RSBBU.equals("")) {
                String[] parts = RSBPO.split(" ");
                RSBPOType = parts[1];
            }else if (RSBPO != null && RSBPO.contains("/") && !RSBBU.equals("")) {
                String[] parts = RSBPO.split("/");
                RSBPOType = parts[0].equals("01") ? "O1" : parts[0];
            }

            if (!gstinList.isEmpty() && gstinList.size() == 1) {
                for (String gstin : gstinList) {
                    GSTIN = gstin;
                }
            } else if (!gstinList.isEmpty() && gstinList.size() > 1 && RSBBU.equals("")) {
                System.out.println("More than 1 GSTIN Found, Calling Vertex AI for vendor GSTIN.");
                String vertexResponse = "";
                if (OCRBot.vertexResponse.equals("")) {
                    vertexResponse = VertexAIDocument.VertexAIPostRequest(full_pdf_path).replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                    OCRBot.vertexResponse = vertexResponse;
                } else {
                    vertexResponse = OCRBot.vertexResponse;
                }

                JSONObject json = new JSONObject(vertexResponse.replace("```json", "").replace("```", ""));
                String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                        .getJSONArray("parts").getJSONObject(0).getString("text");
                JSONObject vertex_payload = new JSONObject(appayload);

                System.out.println("GSTIN found with vertex : " + vertex_payload.getString("supplier_tax_id"));
                if (vertex_payload.getString("bill_to_tax_id").equals("20AABCR3925RIZ7")) {
                    vertex_payload.put("bill_to_tax_id", ConfigurationManager.plantGSTIN);
                }
                
                System.out.println("Vertex Response : "+vertex_payload);
                if (vertex_payload.getString("bill_to_tax_id").contains("AABCR3925R") && !vertex_payload.getString("bill_to_tax_id").contains(ConfigurationManager.plantGSTIN)) {
                    System.out.println("Error: Bill To GSTIN Not belongs to this UNIT: " + vertex_payload.getString("bill_to_tax_id"));
                    // supplierObj = getAddressBookObj(vertex_payload.getString("supplier_tax_id"), ocr_String, CIN, PAN);
                    return supplierObj.put("Error", "Error: Bill To GSTIN Not belongs to this UNIT!");
                } else {
                    if (vertex_payload.getString("bill_to_tax_id").contains("AABCR3925R") && vertex_payload.getString("ship_to_tax_id").contains("AABCR3925R") && !vertex_payload.getString("supplier_tax_id").contains("AABCR3925R")) {                    
                        System.out.println("Vendor GSTIN found with vertex : "+vertex_payload.getString("supplier_tax_id"));
                        GSTIN = vertex_payload.getString("supplier_tax_id");
                    }else{
                        System.out.println("Ship To GSTIN is Diff. "+ vertex_payload.getString("ship_to_tax_id"));
                        ShipToObj = getAddressBookObj(vertex_payload.getString("ship_to_tax_id"),ocr_String,CIN,PAN);
                        GSTIN = vertex_payload.getString("supplier_tax_id");
                    }
                }

                }
                if (!cinList.isEmpty()) {
                    for (String cin : cinList) {
                        CIN = cin;
                        break;
                    }
                }
                if (!panList.isEmpty()) {
                    for (String pan : panList) {
                        PAN = pan;
                        break;
                    }
                }

           

            String f0006_payload = "table/F0006?$filter=F0006.MCU EQ " + RSBBU + "&$field=F0006.AN8";
            if (!RSBBU.isEmpty() && RSBPOType.equals("OT")) {
                String jsonResponse = JDEFunctions.sendJDEGetRequest(ConfigurationManager.orchUrl + "/jderest/v2/dataservice/" + f0006_payload, "JDE");
                int f0006_an8 = parseJsonResponseGet(jsonResponse);
                if (f0006_an8 > 0) {
                    supplierObj = getAddressBookObjJDE(f0006_an8, GSTIN);
                    supplierObj.put("SupplierType", "InterCompany");
                    ShipToObj = getAddressBookObjJDE(40000004, "");
                    supplierObj.put("ShipToObj", ShipToObj);
                } else {
                    supplierObj.put("SupplierType", "InterCompany");
                    ShipToObj = getAddressBookObjJDE(40000004, "");
                    supplierObj.put("ShipToObj", ShipToObj);
                }
            }else if (!RSBBU.isEmpty() && !RSBPOType.equals("OT")) {
                String jsonResponse = JDEFunctions.sendJDEGetRequest(ConfigurationManager.orchUrl + "/jderest/v2/dataservice/" + f0006_payload, "JDE");
                int f0006_an8 = parseJsonResponseGet(jsonResponse);
                System.out.println(f0006_an8);
                if (f0006_an8 > 0) {
                    supplierObj = getAddressBookObjJDE(f0006_an8, GSTIN);
                }
            }

            if (!supplierObj.optString("SupplierType").equalsIgnoreCase("InterCompany")) {
                if (RSBBU.equals("")) {
                    supplierObj = getAddressBookObj(GSTIN, ocr_String, CIN, PAN);
                }
                if (!supplierObj.isEmpty()) {
                    String jdbcUrl = ConfigurationManager.DBURL;
                    String username = ConfigurationManager.DBUsername;
                    String password = ConfigurationManager.DBPassword;

                    System.out.println(supplierObj);
                    Connection connection = DriverManager.getConnection(jdbcUrl, username, password);
                    if (supplierObj.optInt("AddressBookCode") != 0) {
                        JSONArray temp_obj = getSupplierTemplate(connection, supplierObj.optInt("AddressBookCode"));
                        if (temp_obj != null && temp_obj.length() > 0) {
                            supplierObj.put("CenterValue", temp_obj.getJSONObject(0).optString("center_value"));
                            supplierObj.put("TemplateID", temp_obj.getJSONObject(0).optString("vendor_template_id"));
                            supplierObj.put("SupplierType", "Vendor");
                        }
                    }
                    BillToObj = getAddressBookObjJDE(40000004,"");
                    if (ShipToObj.isEmpty()) {
                        supplierObj.put("ShipToObj",BillToObj);
                    }else{
                        supplierObj.put("ShipToObj",ShipToObj);
                    }
                    supplierObj.put("BillToObj",BillToObj);
                    supplierObj.put("SupplierType","Vendor");
                }
        }

            return supplierObj;
        } catch (Exception e) {
            System.out.println("Error in main function : " + e);
            return null;
        }
    }

    public static int parseJsonResponseGet(String jsonResponse) {
        JSONObject root = new JSONObject(jsonResponse);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_F0006");
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");

        if (rowset.length() > 0) {
            JSONObject firstRow = rowset.getJSONObject(0);
            return firstRow.optInt("F0006_AN8");
        }

        return 0; // No data or no F0006_AN8 value found
    }

    private static JSONObject getAddressBookObj(String GSTIN, String OCR_String, String CIN, String PAN)
            throws Exception {
        // String payload = "table/F75I210?$filter=F75I210.I75ECCN EQ
        // "+GSTIN+"&$field=F75I210.AN8";
        String payload = "view/V5600001?$field=F75I210.AN8&$filter=F0101.AT1 NE VX&$filter=F75I210.I75ECCN EQ " + GSTIN;
        JSONObject addressBook_obj = new JSONObject();
        int f0101_an8 = 0;
        if (GSTIN != null && !GSTIN.trim().isEmpty()) {
            String jsonResponse = sendJDEGetRequest(
                    ConfigurationManager.orchUrl + "/jderest/v2/dataservice/" + payload, "JDE");
            f0101_an8 = getAddressBookNumberFromV5600001(jsonResponse);
        }
        if (f0101_an8 > 0) {
            addressBook_obj = getAddressBookObjJDE(f0101_an8, GSTIN);
            return addressBook_obj;
        } else {
            String cin = CIN;
            String pan = PAN;
            if (pan != null && !pan.trim().isEmpty()) {
                System.out.println("PAN Number found: " + pan);
                for (int i = 0; i < 2; i++) {
                    String payload_pan = "";
                    String table = "";
                    if (i == 0) {
                        payload_pan = "table/F75I210?$filter=F75I210.I75ECCN CONTAINS " + PAN + "&$field=F75I210.AN8";
                        table = "F75I210";
                    } else {
                        payload_pan = "table/F75I211?$filter=F75I211.YPN1 CONTAINS " + PAN + "&$field=F75I211.AN8";
                        table = "F75I211";
                    }
                    String jsonResponse_pan = sendJDEGetRequest(
                            ConfigurationManager.orchUrl + "/jderest/v2/dataservice/" + payload_pan, "JDE");
                    int f0101_an8_pan = getAddressBookNumber(jsonResponse_pan, table);
                    if (f0101_an8_pan != 0 || i == 1) {
                        addressBook_obj = getAddressBookObjJDE(f0101_an8_pan, GSTIN);
                        return addressBook_obj;
                    }
                }
            } else if (cin != null && !cin.trim().isEmpty()) {
                System.out.println("Found CIN: " + cin);
                String payload_cin = "table/F75I210?$filter=F75I210.I75ORAC EQ " + cin
                        + "&$field=F75I210.AN8|F75I210.I75ECCN";
                String jsonResponse_cin = sendJDEGetRequest(
                        ConfigurationManager.orchUrl + "/jderest/v2/dataservice/" + payload_cin, "JDE");
                int f0101_an8_cin = getAddressBookNumber(jsonResponse_cin, "F75I210");
                System.out.println(f0101_an8_cin);
                String addressBookGSTIN = getAddressBookGSTINJDE(jsonResponse_cin);
                System.out.println(addressBookGSTIN);
                if (addressBookGSTIN != null) {
                    addressBook_obj = getAddressBookObjJDE(f0101_an8_cin, addressBookGSTIN);
                }
            }
            return addressBook_obj;
        }
    }

    public static JSONArray getSupplierTemplate(Connection connection, int vendor_code) throws SQLException {
        JSONArray jsonArray = new JSONArray();
        String query = "SELECT supplier_number,template,center_value from ap_ocr_training where supplier_number='"
                + vendor_code + "' group by supplier_number,template,center_value";

        try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                JSONObject dataObject = new JSONObject();
                dataObject.put("vendor_code", vendor_code);
                dataObject.put("vendor_template_id", resultSet.getString("template"));
                dataObject.put("center_value", resultSet.getString("center_value"));
                jsonArray.put(dataObject);
            }
        }
        return jsonArray;
    }

    public static String sendJDEGetRequest(String apiUrl, String type) throws Exception {
        StringBuilder response = new StringBuilder();
        System.out.println(apiUrl);
        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        if (type.equalsIgnoreCase("Backend")) {
            try {
                String authToken = OCRBot.jsonObject.getString("backend_token");
                authToken = "Bearer " + authToken;
                connection.setRequestProperty("Authorization", authToken);
            } catch (Exception e) {
                OtherFunctions.updateBackendTokenAndRetry(OCRBot.JSON_FILE_PATH, OCRBot.jsonObject, OCRBot.JSON_FILE_PATH);
                sendJDEGetRequest(apiUrl, type);
            }

        } else {
            String username = ConfigurationManager.orchUsername;
            String password = ConfigurationManager.orchPassword;
            // Set Basic Authentication header
            String credentials = username + ":" + password;
            String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());
            connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);
        }

        connection.setRequestMethod("GET");
        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String inputLine;

            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }
            in.close();
        } else if (responseCode == 498 || responseCode == 401) {
            if (type.equalsIgnoreCase("Backend")) {
                OtherFunctions.updateBackendTokenAndRetry(OCRBot.JSON_FILE_PATH, OCRBot.jsonObject, OCRBot.JSON_FILE_PATH);
                return sendJDEGetRequest(apiUrl, type);
            }
        }else{
            System.out.println("GET request failed with response code: " + responseCode);
        }

        return response.toString();
    }

    public static String getGSTINByVendorCode(String url, int an8) {
        try {
            // Define the URL
            url = url + "/dataservice/table/F75I210?%24filter=F75I210.AN8 EQ " + an8 + "&field=F75I210.I75ECCN";
            System.out.println(url);
            String username = ConfigurationManager.orchUsername;
            String password = ConfigurationManager.orchPassword;
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();

            // Set the request method to GET
            connection.setRequestMethod("GET");

            // Set the authorization header
            // Set Basic Authentication header
            String credentials = username + ":" + password;
            String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());
            connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);

            // Get the response code
            int responseCode = connection.getResponseCode();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                // Read the response
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                // Parse the JSON response
                JSONObject jsonResponse = new JSONObject(response.toString());
                System.out.println(jsonResponse);

                // Check if records > 0
                int records = jsonResponse.getJSONObject("fs_DATABROWSE_F75I210")
                        .getJSONObject("data")
                        .getJSONObject("gridData")
                        .getJSONObject("summary")
                        .getInt("records");

                if (records > 0) {
                    // Return GSTIN Number or blank
                    String gstin = jsonResponse.getJSONObject("fs_DATABROWSE_F75I210")
                            .getJSONObject("data")
                            .getJSONObject("gridData")
                            .getJSONArray("rowset")
                            .getJSONObject((0))
                            .getString("F75I210_I75ECCN");
                    return gstin;
                } else {
                    return "No records found.";
                }
            } else {
                return "HTTP Error: " + responseCode;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }

    public static JSONObject callBusinessFunction(String url, String functionName, boolean isAsync, String inParams)
            throws IOException {
        URL urlObject = new URL(ConfigurationManager.orchUrl + "/jderest/v2/bsfnservice");
        JSONObject response_json = new JSONObject();
        // String username = "GSKIRTI1";
        // String password = "Pernod@24";
        String username = ConfigurationManager.orchUsername;
        String password = ConfigurationManager.orchPassword;
        HttpURLConnection connection = (HttpURLConnection) urlObject.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");

        // Set Basic Authentication header
        String credentials = username + ":" + password;
        String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());
        connection.setRequestProperty("Authorization", "Basic " + encodedCredentials);
        connection.setDoOutput(true);

        String jsonPayload = String.format("{ \"name\": \"%s\", \"isAsync\": %b, \"inParams\": %s }", functionName,
                isAsync, inParams);

        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                response_json.put("Data", response.toString());
                response_json.put("Status", responseCode);
                return response_json;
            }
        } else {
            response_json.put("Data", "Request failed");
            response_json.put("Status", responseCode);
            return response_json;
        }
    }

    public static JSONObject getDeliveryChallanDetails(int DC_Number, int VendorCode) throws Exception {
        String payload = "/table/F56UD911?$filter=F56UD911.AN8 EQ " + VendorCode + "&$filter=F56UD911.YCHL EQ "
                + DC_Number + "&$filter=F56UD911.FLAG EQ P&$filter=F56UD911.KCO EQ 00201";
        String jsonResponse = JDEFunctions
                .sendJDEGetRequest(ConfigurationManager.orchUrl + "/jderest/v2/dataservice" + payload, "JDE");
        JSONObject dc_data = getDCDetails(jsonResponse);
        if (!dc_data.isEmpty()) {
            if (dc_data.getInt("PO_Number") > 0) {
                return dc_data;
            } else {
                return dc_data;
            }
        } else {
            dc_data.put("PO_Number", 0);
            return dc_data;
        }
    }

    public static JSONArray getPurchaseOrderDetails(int PO_Number, int VendorCode, String PO_Type) throws Exception {
        String payload = "/table/F4311?$filter=F4311.AN8 EQ " + VendorCode + "&$filter=F4311.DOCO EQ " + PO_Number
                + "&$filter=F4311.DCTO EQ " + PO_Type + "&$filter=F4311.KCOO EQ 00201";
        System.out.println(payload);
        String jsonResponse = JDEFunctions
                .sendJDEGetRequest(ConfigurationManager.orchUrl + "/jderest/v2/dataservice" + payload, "JDE");
        JSONArray po_data = getPODetails(jsonResponse);
        if (po_data.length() > 0) {
            return po_data;
        } else {
            return po_data;
        }
    }

    public static JSONObject getDCDetails(String jsonResponse) {
        JSONObject root = new JSONObject(jsonResponse);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_F56UD911");
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");
        JSONObject dc_data = new JSONObject();
        if (rowset.length() > 0) {
            JSONObject firstRow = rowset.getJSONObject(0);
            dc_data.put("PO_Number", firstRow.optInt("F56UD911_MATH01"));
            dc_data.put("PO_Type", firstRow.optString("F56UD911_A1CC"));
            dc_data.put("WorkOrderNumber", firstRow.optInt("F56UD911_DOCO"));
            dc_data.put("WorkOrderType", firstRow.optString("F56UD911_DCTO"));
            return dc_data;
        }
        return dc_data;
    }

    public static JSONArray getPODetails(String jsonResponse) {
        JSONObject root = new JSONObject(jsonResponse);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_F4311");
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");
        JSONObject PO_data = new JSONObject();
        JSONArray PO_Line_Data = new JSONArray();
        if (rowset.length() > 0) {

            for (int i = 0; i < rowset.length(); i++) {
                JSONObject Row = rowset.getJSONObject(i);
                PO_data.put("PO_Number", Row.optInt("F4311_DOCO"));
                PO_data.put("PO_Type", Row.optString("F4311_DCTO"));
                PO_data.put("PO_Company", Row.optInt("F4311_KCOO"));
                PO_data.put("ItemCode", Row.optString("F4311_LITM"));
                PO_data.put("LineNumber", Row.optInt("F4311_LNID"));
                PO_data.put("UnitCost", Row.optFloat("F4311_PRRC"));
                PO_data.put("ExtendedPrice", Row.optFloat("F4311_AEXP"));
                PO_data.put("ItemDescription", Row.optString("F4311_DSC1"));
                PO_Line_Data.put(PO_data);
            }

            return PO_Line_Data;
        }
        return PO_Line_Data;
    }

    public static JSONObject getAddressBookObjJDE(int f0101_an8, String GSTIN) throws IOException {
        System.out.println(GSTIN);
        JSONObject addressBook_obj = new JSONObject();
        JSONObject mappedJsonAddressBook = new JSONObject();
        mappedJsonAddressBook.put("AddressBookCode", f0101_an8);
        mappedJsonAddressBook.put("GSTIN", GSTIN);
        String functionName = "GetAddressBookInformation";
        boolean isAsync = false;
        String bsfn_payload = "[{\"id\": 1, \"value\": \"" + f0101_an8 + "\"}]";
        JSONObject bsfn_response = JDEFunctions.callBusinessFunction(ConfigurationManager.orchUrl + "/jderest/v2",
                functionName, isAsync, bsfn_payload);
        if (bsfn_response.getInt("Status") == 200) {
            JSONObject jde_response = new JSONObject(bsfn_response.getString("Data"));
            JSONObject result = jde_response.getJSONObject("result");
            JSONArray output = result.getJSONArray("output");

            String[] keys = {
                    "szNameAlpha", "szMailingName", "szTaxID", "szTaxID2", "cPersonCorporationCode",
                    "szAddressLine1", "szAddressLine2", "szAddressLine3", "szAddressLine4", "szCity",
                    "szZipCodePostal", "szState", "szCountry", "szCountryDescription", "szPhoneAreaCode1",
                    "szPhoneNumber", "szEmailAddress", "szError"
            };

            for (int i = 0; i < keys.length; i++) {
                JSONObject item = output.getJSONObject(i);
                String value = item.getString("value");
                mappedJsonAddressBook.put(keys[i], value);
            }
        }
        if (GSTIN.isEmpty()) {
            GSTIN = JDEFunctions.getGSTINByVendorCode(ConfigurationManager.orchUrl + "/jderest/v2",
                    mappedJsonAddressBook.getInt("AddressBookCode"));
            mappedJsonAddressBook.put("GSTIN", GSTIN);
        }

        System.out.println(mappedJsonAddressBook);

        addressBook_obj.put("AddressBookCode", mappedJsonAddressBook.getInt("AddressBookCode"));
        addressBook_obj.put("MailingName", mappedJsonAddressBook.getString("szMailingName"));

        if ("HTTP Error: 403".equals(mappedJsonAddressBook.getString("GSTIN"))) {
            addressBook_obj.put("GSTIN", "");
        } else {
            addressBook_obj.put("GSTIN", mappedJsonAddressBook.getString("GSTIN"));
        }

        addressBook_obj.put("AddressLine1", mappedJsonAddressBook.getString("szAddressLine1"));
        addressBook_obj.put("AddressLine2", mappedJsonAddressBook.getString("szAddressLine2"));
        addressBook_obj.put("AddressLine3", "");
        addressBook_obj.put("AddressLine4", "");
        addressBook_obj.put("PinCode", mappedJsonAddressBook.getString("szZipCodePostal"));
        if (GSTIN != null && !GSTIN.trim().isEmpty()) {
            addressBook_obj.put("GSTStateCode", mappedJsonAddressBook.optString("GSTIN").substring(0, 2));
        }

        addressBook_obj.put("State", mappedJsonAddressBook.getString("szState"));
        addressBook_obj.put("Country", mappedJsonAddressBook.getString("szCountry"));
        addressBook_obj.put("PhoneNumber", mappedJsonAddressBook.getString("szPhoneNumber"));
        addressBook_obj.put("Email", mappedJsonAddressBook.getString("szEmailAddress"));
        return addressBook_obj;
    }

    public static String getAddressBookGSTINJDE(String jsonResponse) {
        JSONObject root = new JSONObject(jsonResponse);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_F75I210");
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");

        if (rowset.length() > 0) {
            JSONObject firstRow = rowset.getJSONObject(0);
            return firstRow.optString("F75I210_I75ECCN");
        }
        return null; // No data or no F75I210_AN8 value found
    }

    public static int getAddressBookNumberFromV5600001(String jsonResponse) throws IOException {
        JSONObject root = new JSONObject(jsonResponse);
        System.out.println(root);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_V5600001");
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");

        if (rowset.length() == 1) {
            JSONObject firstRow = rowset.getJSONObject(0);
            return firstRow.optInt("F75I210_AN8");
        } else if (rowset.length() > 1) {
            return getInvoiceVendorCode(rowset, "GSTIN","F75I210_AN8");
        }
        return 0; // No data or no F75I210_AN8 value found
    }

    public static int getAddressBookNumber(String jsonResponse, String table) throws IOException {
        JSONObject root = new JSONObject(jsonResponse);
        System.out.println(root);
        JSONObject fs_DATABROWSE_F0006 = root.getJSONObject("fs_DATABROWSE_" + table);
        JSONObject data = fs_DATABROWSE_F0006.getJSONObject("data");
        JSONObject gridData = data.getJSONObject("gridData");
        JSONArray rowset = gridData.getJSONArray("rowset");

        System.out.println(rowset);

        if (rowset.length() == 1) {
            JSONObject firstRow = rowset.getJSONObject(0);
            return firstRow.optInt(table + "_AN8");
        } else if (rowset.length() > 1) {
            return getInvoiceVendorCode(rowset, "PAN",table + "_AN8");
        }
        return 0; // No data or no F75I210_AN8 value found
    }

    public static int getInvoiceVendorCode(JSONArray rowset, String msg,String tableName) throws IOException {
        System.out.println("Multiple Vendor code present on same " + msg + ".");

        String vertexResponse = "";
        if (OCRBot.vertexResponse.equals("")) {
            vertexResponse = VertexAIDocument.VertexAIPostRequest(full_pdf_path).replace("\\\"null\\\"", "\\\"\\\"")
                    .replace("null", "\\\"\\\"");
            OCRBot.vertexResponse = vertexResponse;
        } else {
            vertexResponse = OCRBot.vertexResponse;
        }

        JSONObject json = new JSONObject(vertexResponse.replace("```json", "").replace("```", ""));
        String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                .getJSONArray("parts").getJSONObject(0).getString("text");
        JSONObject vertex_payload = new JSONObject(appayload);
        System.out.println(vertex_payload);

        String vendorcode = vertex_payload.getString("vendor_code");
        String vendorNo = vertex_payload.getString("Vendor_No");
        String suppliersRef = vertex_payload.getString("supplier's_Ref");
        String supplierCode = vertex_payload.getString("supplier_code");

        Set<String> uniqueValues = new HashSet<>();

        if (!vendorcode.isEmpty()) {
            uniqueValues.add(vendorcode.replaceAll("[^0-9]", ""));
        }
        if (!vendorNo.isEmpty()) {
            uniqueValues.add(vendorNo.replaceAll("[^0-9]", ""));
        }
        if (!suppliersRef.isEmpty()) {
            uniqueValues.add(suppliersRef.replaceAll("[^0-9]", ""));
        }
        if (!supplierCode.isEmpty()) {
            uniqueValues.add(supplierCode.replaceAll("[^0-9]", ""));
        }

        List<String> uniqueValuesList = new ArrayList<>(uniqueValues);
        if (uniqueValuesList.size() == 1) {
            System.out.println("Vendor code found in Invoice : " + uniqueValuesList.get(0));
            System.out.println("Vendor code found on GSTIN : " + rowset);
            for (int i = 0; i < rowset.length(); i++) {
                JSONObject firstRow = rowset.getJSONObject(i);
                System.out.println(uniqueValuesList.get(0).contains(firstRow.get(tableName).toString()));
                if (uniqueValuesList.get(0).contains(firstRow.get(tableName).toString())) {
                    return firstRow.optInt(tableName);
                }
            }
        }
        JSONObject firstRow = rowset.getJSONObject(0);
        return firstRow.optInt(tableName);
    }

    
}