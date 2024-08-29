package BOT.STOT;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.text.ParseException;
import org.json.JSONArray;
import org.json.JSONObject;

import BOT.OCRBot;
import BOT.Vertex.VertexAIDocument;
import Config.ConfigurationManager;
import Functions.*;

public class STOT {
    public static String processSTOT(JSONObject ShipTo_Object, JSONObject Supplier_Object, String file_name, String ocr_string) throws Exception {
        String GateNumber = null;
        String vendorInvoiceNumber = REGEXFunctions.extractInvoiceNumber(ocr_string, "Invoice #\\s*(\\d{6,8})\\s*");        

        if (vendorInvoiceNumber == null) {
            vendorInvoiceNumber = REGEXFunctions.extractInvoiceNumber1(ocr_string);
        }
        if (vendorInvoiceNumber != null) {
            vendorInvoiceNumber = vendorInvoiceNumber.replace("Invoice # ", "").replaceAll("\"|\n", "").replace(" ","");
            vendorInvoiceNumber = vendorInvoiceNumber.replaceAll("[^\\d]", "");
        }
        
        System.out.println("==" + vendorInvoiceNumber + "==");
        
       
        

        String poDateValue = REGEXFunctions.extractCustomerPODateValue(ocr_string);
        if (poDateValue == null) {
            poDateValue = REGEXFunctions.extractCustomerPONumber(ocr_string);
        }
        String hsnSACValue = REGEXFunctions.extractHSNSACValue(ocr_string);
        String poNumber = "";
        String type = "";
        System.out.println("==============");
        System.out.println(poDateValue);
        System.out.println("==============");
        if (poDateValue != null && poDateValue.contains(" ")) {
            String[] parts = poDateValue.split(" ");
            poNumber = parts[0];
            type = parts[1];
        }else if (poDateValue != null && poDateValue.contains("/")) {
            String[] parts = poDateValue.split("/");
            type = parts[0].equals("01") ? "O1" : parts[0];
            poNumber =  parts[1] ;
        }

        if (!poNumber.equals("") && vendorInvoiceNumber == null) {
            System.out.println("Invoice Number Not Found With REGEX Calling Vertex AI");
            String vertexResponse = "";
            if (OCRBot.vertexResponse.equals("")) {
                vertexResponse = VertexAIDocument.VertexAIPostRequest(file_name).replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                OCRBot.vertexResponse = vertexResponse;
            } else {
                vertexResponse = OCRBot.vertexResponse;
            }

            JSONObject json = new JSONObject(vertexResponse.replace("```json", "").replace("```", ""));
            String appayload = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
            JSONObject vertex_payload = new JSONObject(appayload);

            System.out.println("STOT Invoice Number found with vertex : " + vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number"));
            vendorInvoiceNumber = vertex_payload.getString("Fetch_Invoice_No_or_invoice_number_or_bill_No_Not_Reference_Number");
        }

        String apiUrl_JDE = ConfigurationManager.orchUrl;
        System.out.println(ConfigurationManager.orchUrl);
        System.out.println(poNumber);

        for (int i = 1; i <= 2; i++) {
            String STOTType = "";
            if (i == 1) {
                STOTType = "RI";
            } else {
                STOTType = "RW";
            }

            if (!poNumber.isEmpty() && !vendorInvoiceNumber.isEmpty()) {

                String baseUrl = "/jderest/v2/bsfnservice";
                String apiUrl = apiUrl_JDE + baseUrl;
                System.out.println(apiUrl);

                String payload = String.format(
                        "{\"name\":\"STOTValidated_Data\",\"isAsync\":false,\"inParams\":[{\"id\":1,\"value\":\"%s\"},{\"id\":2,\"value\":\"%s\"},{\"id\":3,\"value\":\"%s\"},{\"id\":4,\"value\":\"%s\"},{\"id\":5,\"value\":\"%s\"}],\"outputIds\":[6,7,8,9,10,11,12,13,14,15,16]}",
                        vendorInvoiceNumber, STOTType, "ST", poNumber, "OT");
                String apiResponse = OtherFunctions.sendPostRequest(apiUrl, payload,
                        ConfigurationManager.orchUsername, ConfigurationManager.orchPassword);
                System.out.println(apiResponse);

                JSONObject jsonObject = new JSONObject(apiResponse);
                JSONObject result = jsonObject.getJSONObject("result");
                JSONArray output = result.getJSONArray("output");
                // JSONObject gridData = data.getJSONObject("gridData");

                JSONArray st_ot_details = new JSONArray();
                int JDEResponseError = 0;
                JSONObject eachRow = new JSONObject();
                System.out.println(output);
                int WeightQuantity = 0;
                float UnitPrice = 0;
                if (!output.isEmpty()) {
                    for (int j = 0; j < output.length(); j++) {
                        JSONObject eachRowData = output.getJSONObject(j);
                        if (eachRowData.getInt("id") == 11) {
                            if (eachRowData.optString("value").length()>1) {
                                String[] parts = eachRowData.optString("value").split(" ");
                                eachRow.put("PO_Number", parts[0]);
                                eachRow.put("PO_Type", parts[1]);
                            }
                        } else if (eachRowData.getInt("id") == 6) {
                            eachRow.put("InvoiceDate", eachRowData.optString("value", ""));
                        } else if (eachRowData.getInt("id") == 8) {
                            eachRow.put("ItemCode", eachRowData.optString("value"));
                        } else if (eachRowData.getInt("id") == 7) {
                            eachRow.put("VehicleNumber", eachRowData.optString("value", ""));
                        } else if (eachRowData.getInt("id") == 10) {
                            eachRow.put("ItemDescription", eachRowData.optString("value"));
                        } else if (eachRowData.getInt("id") == 9) {
                            eachRow.put("ItemUOM", eachRowData.optString("value"));
                        } else if (eachRowData.getInt("id") == 12) {
                            eachRow.put("WeightQuantity", eachRowData.optInt("value", 0));
                            WeightQuantity = eachRowData.optInt("value", 0);
                        } else if (eachRowData.getInt("id") == 14) {
                            eachRow.put("UnitPrice", eachRowData.optFloat("value"));
                            UnitPrice = eachRowData.optFloat("value");
                        } else if (eachRowData.getInt("id") == 15) {
                            eachRow.put("InvoiceAmount", eachRowData.optFloat("value", 0));
                        }else if (eachRowData.getInt("id") == 16) {
                            JDEResponseError =eachRowData.optInt("value");
                        }
                        eachRow.put("TransactionType", "ST/OT");
                        eachRow.put("LineNumber", "");
                        // eachRow.put("LineNumber",eachRowData.optString("F42119_RLLN"));
                        if (j == output.length() - 1) {
                            eachRow.put("TaxableValue", (WeightQuantity * UnitPrice));
                        }
                    }
                    st_ot_details.put(eachRow);
                }

                System.out.println("JDEResponseError : "+JDEResponseError);

                if (JDEResponseError == 0) {
                    System.out.println(st_ot_details);
                    GateNumber = processStockTransfer(Supplier_Object, ShipTo_Object, ShipTo_Object, vendorInvoiceNumber, poNumber, st_ot_details, file_name, ocr_string);
                    return GateNumber;
                } else if (JDEResponseError == 1 && i ==2){
                    System.out.println("Not Found in Either Table F42119 & F4211");
                    return "Error: Not Found in Either Table F42119 & F4211";
                }else if (JDEResponseError == 2 && i ==2) {
                    System.out.println("Found But ST Order at Cancel Status");
                    return "Error: Found But ST Order at Cancel Status";
                }else if (JDEResponseError == 3 && i ==2) {
                    System.out.println("Found but Eway Bill Not found In case of RW/R4");
                    return "Error: Found but Eway Bill Not found In case of RW/R4";
                }else if (JDEResponseError == 4 && i ==2) {
                    System.out.println("Found But IRN Number Not Found in case RI");
                    return "Error: Found But IRN Number Not Found in case RI";
                }

            } else {
                System.out.println("Invoice Number Or PO Number Not Found in OCR Scan");
                return "Error: Invoice Number Or PO Number Not Found in OCR Scan";
            }

        }

        return null;
    }

    public static String processStockTransfer(JSONObject SupplierObj, JSONObject BillTo_Obj, JSONObject ShipTo_Obj,
            String InvoiceNumber, String RelatedOrderNumber, JSONArray InvoiceLines, String file_name,
            String ocr_string) throws Exception {

        Date currentDate = new Date();
        // Define the date and time format patterns
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm:ss a");

        // Format the date and time
        String formattedDate = dateFormat.format(currentDate);
        String formattedTime = timeFormat.format(currentDate);

        JSONObject gate_entry_payload = new JSONObject();
        JSONArray gateDetails = new JSONArray();
        JSONObject gate_entry_line_payload = new JSONObject();

        if (InvoiceLines.getJSONObject(0).optString("VehicleNumber").isEmpty()) {
            gate_entry_payload.put("vehicle_nbr", REGEXFunctions.extractVehicleNumber(ocr_string));
        } else {
            gate_entry_payload.put("vehicle_nbr", InvoiceLines.getJSONObject(0).optString("VehicleNumber"));
        }
        gate_entry_payload.put("vendorname", SupplierObj.optString("MailingName", ""));

        gate_entry_payload.put("weight", InvoiceLines.getJSONObject(0).optInt("WeightQuantity", 0));

        gate_entry_payload.put("division", "");
        gate_entry_payload.put("work_order_type", "");
        gate_entry_payload.put("vendor_code", SupplierObj.getInt("AddressBookCode"));
        gate_entry_payload.put("po_number", InvoiceLines.getJSONObject(0).optString("PO_Number", ""));
        gate_entry_payload.put("po_type", InvoiceLines.getJSONObject(0).optString("PO_Type", ""));
        gate_entry_payload.put("in_time", formattedTime);

        gate_entry_payload.put("company_code", ConfigurationManager.companyCode);
        gate_entry_payload.put("business_unit", ConfigurationManager.bussinesUnit);
        gate_entry_payload.put("unitName", ConfigurationManager.unitName);

        gate_entry_payload.put("doc_company", "");
        gate_entry_payload.put("state", "");
        gate_entry_payload.put("invoice_number", InvoiceNumber);
        gate_entry_payload.put("invoice_type", ("TAX INVOICE"));
        gate_entry_payload.put("invoice_date",InvoiceLines.getJSONObject(0).optString("InvoiceDate", ""));
        gate_entry_payload.put("currency_code", "INR");
        gate_entry_payload.put("amount", InvoiceLines.getJSONObject(0).optString("InvoiceAmount", ""));
        gate_entry_payload.put("supplier_gstin", SupplierObj.optString("GSTIN", ""));
        gate_entry_payload.put("source", "OCR");
        gate_entry_payload.put("tds_code", "");

        gate_entry_payload.put("storeId", "Main Store");

        gate_entry_payload.put("billto_name", BillTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("billto_address1", BillTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("billto_address2", BillTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("billto_address3", BillTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("billto_city", BillTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("billto_state", BillTo_Obj.optString("State", ""));
        gate_entry_payload.put("billto_zipcode", BillTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("billto_gstin", BillTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("shipto_name", ShipTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("shipto_address1", ShipTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("shipto_address2", ShipTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("shipto_address3", ShipTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("shipto_city", ShipTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("shipto_state", ShipTo_Obj.optString("State", ""));
        gate_entry_payload.put("shipto_zipcode", ShipTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("shipto_gstin", ShipTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("poDate", "");

        gate_entry_payload.put("supplierInvoiceNbr", InvoiceNumber);
        gate_entry_payload.put("workOrderNumber", "");
        gate_entry_payload.put("deliveryChallanNumber", "");
        gate_entry_payload.put("transactionType", "ST/OT");

        String CGST_rate = REGEXFunctions.findCGSTRate(ocr_string);
        if (!CGST_rate.isEmpty() && Integer.parseInt(CGST_rate) > 0) {
            gate_entry_payload.put("cgst_percentage", CGST_rate);
            gate_entry_payload.put("sgst_percentage", CGST_rate);
            gate_entry_payload.put("cgst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(CGST_rate)) / 100));
            gate_entry_payload.put("sgst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(CGST_rate)) / 100));
        } else {
            gate_entry_payload.put("cgst_percentage", "");
            gate_entry_payload.put("sgst_percentage", "");
            gate_entry_payload.put("cgst_amount", "");
            gate_entry_payload.put("sgst_amount", "");
        }

        String IGST_rate = REGEXFunctions.findIGSTRate(ocr_string);
        if (!IGST_rate.isEmpty() && Integer.parseInt(IGST_rate) > 0) {
            gate_entry_payload.put("igst_percentage", IGST_rate);
            gate_entry_payload.put("igst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(IGST_rate)) / 100));
        } else {
            gate_entry_payload.put("igst_amount", "");
        }

        gate_entry_payload.put("taxable_value", InvoiceLines.getJSONObject(0).optString("TaxableValue", ""));
        gate_entry_payload.put("taxable_amount", InvoiceLines.getJSONObject(0).optString("TaxableValue", ""));

        JSONObject gate_status = new JSONObject();
        gate_status.put("code", 100);

        String IRN_Number = REGEXFunctions.extractIRNUsingRegex(ocr_string);
        gate_entry_payload.put("irn_number", IRN_Number);
        String Eway_Number = REGEXFunctions.extractEwayUsingRegex(ocr_string);
        gate_entry_payload.put("eway_Bill", Eway_Number);

        gate_entry_payload.put("status", gate_status);
        for (int j = 0; j < InvoiceLines.length(); j++) {
            String hsnSacRegex = "HSN/SAC\\s*([0-9]+)";
            JSONObject lines = InvoiceLines.getJSONObject(j);
            JSONObject Po_lines = InvoiceLines.getJSONObject(j);
            gate_entry_line_payload.put("lineNumber", Po_lines.optInt("LineNumber", 1));
            gate_entry_line_payload.put("s_no", Po_lines.optInt("LineNumber", 1));
            gate_entry_line_payload.put("hsn_code", REGEXFunctions.extractHSNSACUsingRegex(ocr_string, hsnSacRegex));
            gate_entry_line_payload.put("amount", (Po_lines.optString("InvoiceAmount", "")));
            gate_entry_line_payload.put("unit_amount", (Po_lines.optString("UnitPrice", "")));
            gate_entry_line_payload.put("item_code", Po_lines.optString("ItemCode", ""));
            gate_entry_line_payload.put("jdeItemCode", Po_lines.optString("ItemCode", ""));
            gate_entry_line_payload.put("description1", Po_lines.optString("ItemDescription", ""));
            gate_entry_line_payload.put("quantity", (Po_lines.optString("WeightQuantity", "")));
            gate_entry_line_payload.put("uom", Po_lines.optString("ItemUOM", ""));
            gateDetails.put(gate_entry_line_payload);
        }

        gate_entry_payload.put("details", gateDetails);

        System.out.println(gate_entry_payload);
        String paramter_duplicate = ConfigurationManager.backendBaseURL + "/ap_automation_backend/gate/getAll?vendor="
                + SupplierObj.getInt("AddressBookCode") + "&invoice=" + gate_entry_payload.getString("invoice_number")
                + "";
        JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
        System.out.println(duplicate_invoice);
        if (!duplicate_invoice.isNull("data")) {
            String dataValue = duplicate_invoice.getString("data");
            System.out.println("Duplicate Scan Found ");
            return "Duplicate Invoice";
        } else {
            String Gate_Number = APBackendAPICall.getGateNumber(ConfigurationManager.gateID);
            gate_entry_payload.put("gate_number", Gate_Number);

            System.out.println(gate_entry_payload);
            APBackendAPICall.postGATEData(gate_entry_payload, file_name);
            return Gate_Number;
        }
    }

    public static String processStockTransferService(JSONObject SupplierObj, JSONObject BillTo_Obj,
            JSONObject ShipTo_Obj, String InvoiceNumber, String RelatedOrderNumber, JSONArray InvoiceLines,
            String file_name, String ocr_string) throws Exception {
        System.out.println(InvoiceLines);

        Date currentDate = new Date();
        // Define the date and time format patterns
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm:ss a");

        // Format the date and time
        String formattedDate = dateFormat.format(currentDate);
        String formattedTime = timeFormat.format(currentDate);

        JSONObject gate_entry_payload = new JSONObject();
        JSONArray gateDetails = new JSONArray();
        JSONObject gate_entry_line_payload = new JSONObject();

        gate_entry_payload.put("vendorname", SupplierObj.optString("MailingName", ""));

        // gate_entry_payload.put("weight",InvoiceLines.getJSONObject(0).optInt("WeightQuantity",0));

        gate_entry_payload.put("division", "");
        gate_entry_payload.put("work_order_type", "");
        gate_entry_payload.put("vendor_code", SupplierObj.getInt("AddressBookCode"));
        gate_entry_payload.put("po_number", InvoiceLines.getJSONObject(0).optInt("PO_Number", 0));
        gate_entry_payload.put("po_type", InvoiceLines.getJSONObject(0).optString("PO_Type", ""));
        gate_entry_payload.put("in_time", formattedTime);

        gate_entry_payload.put("company_code", ConfigurationManager.companyCode);
        gate_entry_payload.put("business_unit", ConfigurationManager.bussinesUnit);
        gate_entry_payload.put("unitName", ConfigurationManager.unitName);
        
        gate_entry_payload.put("doc_company", "");
        gate_entry_payload.put("state", "");
        gate_entry_payload.put("invoice_number", InvoiceNumber);
        gate_entry_payload.put("invoice_type", ("TAX INVOICE"));
        gate_entry_payload.put("invoice_date",(convertToDateFormat(InvoiceLines.getJSONObject(0).optString("InvoiceDate", ""), "yyyyMMdd","yyyy-MM-dd")));
        gate_entry_payload.put("currency_code", "INR");
        gate_entry_payload.put("amount", InvoiceLines.getJSONObject(0).optBigDecimal("InvoiceAmount", BigDecimal.ZERO));
        gate_entry_payload.put("supplier_gstin", SupplierObj.optString("GSTIN", ""));
        gate_entry_payload.put("source", "OCR");
        gate_entry_payload.put("tds_code", "");

        gate_entry_payload.put("storeId", "Main Store");

        gate_entry_payload.put("billto_name", BillTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("billto_address1", BillTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("billto_address2", BillTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("billto_address3", BillTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("billto_city", BillTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("billto_state", BillTo_Obj.optString("State", ""));
        gate_entry_payload.put("billto_zipcode", BillTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("billto_gstin", BillTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("shipto_name", ShipTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("shipto_address1", ShipTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("shipto_address2", ShipTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("shipto_address3", ShipTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("shipto_city", ShipTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("shipto_state", ShipTo_Obj.optString("State", ""));
        gate_entry_payload.put("shipto_zipcode", ShipTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("shipto_gstin", ShipTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("poDate", "");

        gate_entry_payload.put("supplierInvoiceNbr", InvoiceNumber);
        gate_entry_payload.put("workOrderNumber", "");
        gate_entry_payload.put("deliveryChallanNumber", "");
        gate_entry_payload.put("transactionType", "Service_PO");

        String CGST_rate = REGEXFunctions.findCGSTRate(ocr_string);
        if (!CGST_rate.isEmpty() && Integer.parseInt(CGST_rate) > 0) {
            gate_entry_payload.put("cgst_percentage", CGST_rate);
            gate_entry_payload.put("sgst_percentage", CGST_rate);
            gate_entry_payload.put("cgst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(CGST_rate)) / 100));
            gate_entry_payload.put("sgst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(CGST_rate)) / 100));
        } else {
            gate_entry_payload.put("cgst_percentage", "");
            gate_entry_payload.put("sgst_percentage", "");
            gate_entry_payload.put("cgst_amount", "");
            gate_entry_payload.put("sgst_amount", "");
        }

        String IGST_rate = REGEXFunctions.findIGSTRate(ocr_string);
        if (!IGST_rate.isEmpty() && Integer.parseInt(IGST_rate) > 0) {
            gate_entry_payload.put("igst_percentage", IGST_rate);
            gate_entry_payload.put("igst_amount",
                    ((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue", ""))
                            * Integer.parseInt(IGST_rate)) / 100));
        } else {
            gate_entry_payload.put("igst_amount", "");
        }

        gate_entry_payload.put("taxable_value",
                InvoiceLines.getJSONObject(0).optBigDecimal("TaxableValue", BigDecimal.ZERO));
        gate_entry_payload.put("taxable_amount",
                InvoiceLines.getJSONObject(0).optBigDecimal("TaxableValue", BigDecimal.ZERO));

        JSONObject gate_status = new JSONObject();
        gate_status.put("code", 100);

        String IRN_Number = REGEXFunctions.extractIRNUsingRegex(ocr_string);
        gate_entry_payload.put("irn_number", IRN_Number);
        String Eway_Number = REGEXFunctions.extractEwayUsingRegex(ocr_string);
        gate_entry_payload.put("eway_Bill", Eway_Number);

        gate_entry_payload.put("status", gate_status);
        for (int j = 0; j < InvoiceLines.length(); j++) {
            String hsnSacRegex = "HSN/SAC\\s*([0-9]+)";
            JSONObject lines = InvoiceLines.getJSONObject(j);
            JSONObject Po_lines = InvoiceLines.getJSONObject(j);
            gate_entry_line_payload.put("lineNumber", Po_lines.optInt("LineNumber", 1));
            gate_entry_line_payload.put("s_no", Po_lines.optInt("LineNumber", 1));
            gate_entry_line_payload.put("hsn_code", REGEXFunctions.extractHSNSACUsingRegex(ocr_string, hsnSacRegex));
            gate_entry_line_payload.put("amount", (Po_lines.optString("InvoiceAmount", "")));
            gate_entry_line_payload.put("unit_amount", (Po_lines.optString("UnitPrice", "")));
            gate_entry_line_payload.put("item_code", Po_lines.optString("ItemCode", ""));
            gate_entry_line_payload.put("jdeItemCode", Po_lines.optString("ItemCode", ""));
            gate_entry_line_payload.put("description1", Po_lines.optString("ItemDescription", ""));
            gate_entry_line_payload.put("quantity", (Po_lines.optString("WeightQuantity", "")));
            gate_entry_line_payload.put("uom", Po_lines.optString("ItemUOM", ""));
            gateDetails.put(gate_entry_line_payload);
        }

        // gate_entry_payload.put("details",gateDetails);

        System.out.println(gate_entry_payload);
        String paramter_duplicate = ConfigurationManager.backendBaseURL + "/ap_automation_backend/gate/getAll?vendor="
                + SupplierObj.getInt("AddressBookCode") + "&invoice=" + gate_entry_payload.getString("invoice_number")
                + "";
        JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
        System.out.println(duplicate_invoice);
        if (!duplicate_invoice.isNull("data")) {
            String dataValue = duplicate_invoice.getString("data");
            System.out.println("Duplicate Scan Found ");
            return "Duplicate Invoice";
        } else {
            String Gate_Number = APBackendAPICall.getGateNumber(ConfigurationManager.gateID);
            gate_entry_payload.put("gate_number", Gate_Number);
            System.out.println(gate_entry_payload);
            APBackendAPICall.postGATEData(gate_entry_payload, file_name);
        }
        return paramter_duplicate;
    }

    public static String convertToDateFormat(String inputDate, String inputFormat, String outputFormat) {
        SimpleDateFormat inputDateFormat = new SimpleDateFormat(inputFormat);
        SimpleDateFormat outputDateFormat = new SimpleDateFormat(outputFormat);

        try {
            Date date = inputDateFormat.parse(inputDate);
            return outputDateFormat.format(date);
        } catch (ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

}
