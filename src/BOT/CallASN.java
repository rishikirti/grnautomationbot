package BOT;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONArray;
import org.json.JSONObject;

import Functions.APBackendAPICall;
import Functions.REGEXFunctions;

public class CallASN {

    public static JSONArray sendGET(String url, String token) throws IOException {
        URL obj = new URL(url);
        HttpURLConnection con = (HttpURLConnection) obj.openConnection();
        con.setRequestMethod("GET");
        // Set token if needed
        con.setRequestProperty("Authorization", "Bearer " + token);

        int responseCode = con.getResponseCode();
        System.out.println("Sending 'GET' request to URL : " + url);
        System.out.println("Response Code : " + responseCode);

        BufferedReader in = new BufferedReader(
                new InputStreamReader(con.getInputStream()));
        String inputLine;
        StringBuffer response = new StringBuffer();

        while ((inputLine = in.readLine()) != null) {
            response.append(inputLine);
        }
        in.close();
        System.out.println(response.toString());
        JSONObject json = new JSONObject(response.toString());

        return json.getJSONArray("data");
    }

    public static JSONArray callASN(String vendorCode, String invoiceNumber) throws Exception {
        // The URL you want to send the GET request to
        String url = "http://192.168.0.28:8080/ibshipment/get?vendorCode=" + vendorCode + "&invoiceNumber="
                + invoiceNumber + "&isGateNumberGenerated=No";
        String token = getAuthTokenBackend("Shashi", "123");
        return sendGET(url, token);
    }

    public static String getAuthTokenBackend(String username, String password) throws Exception {
        URL url = new URL("http://192.168.0.28:8080/auth/signin");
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
                // jsonResponse.get("token"));
                return jsonResponse.getString("token");
            }
        } else {
            System.out.println("POST request failed: " + responseCode);
        }

        return null;
    }

    public static String processASN(JSONObject gate_entry_payload, JSONObject ASNResponse, JSONObject VendorInvoice_Info, String formattedTime, JSONObject Supplier_Obj, JSONObject BillTo_Obj,JSONObject ShipTo_Obj,String file_name) throws Exception {

        JSONArray ASNLineDTL = ASNResponse.getJSONArray("ibShipmentDtl");
        System.out.println(ASNLineDTL);

        gate_entry_payload.put("po_number", ASNResponse.get("poNumber"));
        gate_entry_payload.put("po_type", ASNResponse.get("poType"));
        gate_entry_payload.put("weight", ASNResponse.get("weight"));

        gate_entry_payload.put("state", ASNResponse.get("state"));
        gate_entry_payload.put("cgst_percentage", ASNResponse.get("cgstPercentage"));
        gate_entry_payload.put("sgst_percentage", ASNResponse.get("sgstPercentage"));
        gate_entry_payload.put("igst_percentage", ASNResponse.get("igstPercentage"));
        gate_entry_payload.put("invoice_type", ASNResponse.get("invoiceType"));
        gate_entry_payload.put("invoice_date", ASNResponse.get("invoiceDate"));
        gate_entry_payload.put("irn_number", ASNResponse.get("irnNumber"));
        gate_entry_payload.put("amount", ASNResponse.get("taxableAmount"));
        gate_entry_payload.put("workOrderNumber", ASNResponse.get("workOrderNumber"));
        gate_entry_payload.put("eway_Bill", ASNResponse.get("ewayBillNumber"));

        gate_entry_payload.put("cgst_amount", ASNResponse.get("cgstAmount"));
        gate_entry_payload.put("sgst_amount", ASNResponse.get("sgstAmount"));
        gate_entry_payload.put("igst_amount", ASNResponse.get("igstAmount"));

        gate_entry_payload.put("taxable_value", ASNResponse.get("taxableValue"));
        gate_entry_payload.put("taxable_amount", ASNResponse.get("taxableValue"));

        gate_entry_payload.put("tds_code", "");
        gate_entry_payload.put("division", VendorInvoice_Info.optString("WorkOrderType", ""));
        gate_entry_payload.put("work_order_type", VendorInvoice_Info.optString("WorkOrderType", ""));
        gate_entry_payload.put("storeId", VendorInvoice_Info.optString("StoreID", "Main Store"));
        gate_entry_payload.put("poDate", VendorInvoice_Info.optString("PO_Date", ""));
        gate_entry_payload.put("supplierInvoiceNbr", "");
        gate_entry_payload.put("deliveryChallanNumber", VendorInvoice_Info.optString("DCNumber", ""));
        gate_entry_payload.put("transactionType", VendorInvoice_Info.optString("TransactionType", "Material_Bill"));

        gate_entry_payload.put("supplier_gstin", Supplier_Obj.optString("GSTIN", ""));
        gate_entry_payload.put("vendor_code", Supplier_Obj.getInt("AddressBookCode"));
        gate_entry_payload.put("vendorname", Supplier_Obj.optString("MailingName", ""));
        gate_entry_payload.put("vehicle_nbr", REGEXFunctions.extractVehicleNumber(VendorInvoice_Info.optString("VehicleNumber")));
        gate_entry_payload.put("doc_company", "");

        gate_entry_payload.put("company_code", "00201");
        gate_entry_payload.put("business_unit", "20100");
        gate_entry_payload.put("currency_code", "INR");
        gate_entry_payload.put("source", "OCR");
        gate_entry_payload.put("unitName", "RSB UNIT - I");
        JSONObject gate_status = new JSONObject();
        gate_status.put("code", 100);
        gate_entry_payload.put("status", gate_status);
        gate_entry_payload.put("in_time", formattedTime);

        gate_entry_payload.put("billto_name", BillTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("billto_address1", BillTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("billto_address2", BillTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("billto_address3", "");
        gate_entry_payload.put("billto_city", "");
        gate_entry_payload.put("billto_state", BillTo_Obj.optString("State", ""));
        gate_entry_payload.put("billto_zipcode", BillTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("billto_gstin", BillTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("shipto_name", ShipTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("shipto_address1", ShipTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("shipto_address2", ShipTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("shipto_address3", "");
        gate_entry_payload.put("shipto_city", "");
        gate_entry_payload.put("shipto_state", ShipTo_Obj.optString("State", ""));
        gate_entry_payload.put("shipto_zipcode", ShipTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("shipto_gstin", ShipTo_Obj.optString("GSTIN", ""));

        JSONArray detailsPayload = new JSONArray();
        
        for (int i = 0; i < ASNLineDTL.length(); i++) {
            JSONObject element = ASNLineDTL.getJSONObject(i);
            JSONObject itemObject = new JSONObject();
            
            System.out.println(element);
            itemObject.put("s_no", element.get("sequenceNumber"));
            itemObject.put("item_code",element.get("itemCode"));
            itemObject.put("hsn_code",element.get("hsn"));
            itemObject.put("uom",element.get("uom"));
            itemObject.put("quantity",element.get("shippedQuantity"));
            itemObject.put("unit_amount",element.get("unit"));
            itemObject.put("amount","");
            itemObject.put("description",element.get("description"));

            detailsPayload.put(itemObject);
        
        }
        gate_entry_payload.put("details", detailsPayload);
        String vendorCodeValue = gate_entry_payload.optString("vendor_code", ""); // Retrieve vendor_code value
        vendorCodeValue = vendorCodeValue.trim(); // Trim the value
        gate_entry_payload.put("vendor_code", vendorCodeValue);

        String Gate_Number = APBackendAPICall.getGateNumber("GATE01-Inward");
        gate_entry_payload.put("gate_number", Gate_Number);
        APBackendAPICall.postGATEData(gate_entry_payload, file_name);


        return Gate_Number;

    }
}
