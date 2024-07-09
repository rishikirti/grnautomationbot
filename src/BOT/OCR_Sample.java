package BOT;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import BOT.Vertex.VertexAIDocument;
import BOT.Vertex.VertexAIPDF;
import Config.ConfigurationManager;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import java.util.*;

import java.text.SimpleDateFormat;
import java.io.File;
import org.apache.pdfbox.pdmodel.PDDocument;
import Functions.*;

public class OCR_Sample {

    public static String processVendorTemplate(JSONArray ocr_data_vision, String vendorCode, String template, String path, JSONObject Supplier_Object, JSONObject ShipToObj,String vertexResponse) {

        try {

            String file_name = path;
            JSONArray jsonArray = ocr_data_vision;
            

            String jdbcUrl = ConfigurationManager.getJDEURL();
            String username = ConfigurationManager.getUsername();
            String password = ConfigurationManager.getPassword();

            try {
                // Establish a connection to the database
                Connection connection = DriverManager.getConnection(jdbcUrl, username, password);

                // Call the function to fetch data from the table
                JSONArray data = OtherFunctions.fetchDataFromTable(connection, vendorCode, template);
                // JSONObject temp_date = new JSONObject();

                List<Double> adjusting_values = OCRFunctions.adjustCoordinates(data, jsonArray);
                if (adjusting_values != null) {

                    System.out.println("Adjusting coordinates values =========" + adjusting_values);

                    // System.out.println(jsonArray.getJSONObject(0).optString("description"));
                    // String[] matchedStrings = findAllGSTINPatternMatches(jsonArray.getJSONObject(0).optString("description"), "\\b\\d{2}[A-Z][A-Z0-9]{12}\\b");
                    String[] matchedStrings = REGEXFunctions.findAllGSTINPatternMatches(jsonArray.getJSONObject(0).optString("description"), "[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]");

                    JSONObject final_json_payload = new JSONObject();
                    JSONArray invoice_lines = new JSONArray();
                    JSONObject invoice_line_obj_1 = new JSONObject();
                    JSONObject Supplier_Obj = new JSONObject();
                    JSONObject BillTo_Obj = new JSONObject();
                    JSONObject ShipTo_Obj = new JSONObject();
                    JSONObject Invoice_Data = new JSONObject();
                    JSONObject VendorInvoice_Info = new JSONObject();
                    JSONObject InvoiceTotal = new JSONObject();
                    JSONArray PO_Lines_Items = new JSONArray();
                    JSONObject po_line_obj = new JSONObject();

                    for (int k = 0; k < data.length(); k++) {
                        

                        int cropper_x1 = data.getJSONObject(k).getInt("startx") + adjusting_values.get(0).intValue();
                        int cropper_y1 = data.getJSONObject(k).getInt("starty") + adjusting_values.get(1).intValue();

                        int cropper_x3 = data.getJSONObject(k).getInt("endx") + adjusting_values.get(2).intValue();
                        int cropper_y3 = data.getJSONObject(k).getInt("endy") + adjusting_values.get(3).intValue();

                        int x1 = cropper_x1;
                        int y1 = cropper_y1;
                        int x3 = cropper_x3;
                        int y3 = cropper_y3;

                        int tolerance = 0;
                        if (cropper_x1 > 0) {
                            String description = OCRFunctions.findDescription(jsonArray, x1, y1, x3, y3, tolerance);
                            if (description != null && description.length() > 0) {
                                String label = data.getJSONObject(k).getString("label");
                               
                                if (label.equalsIgnoreCase("PRODUCT_1")) {
                                    invoice_line_obj_1.put("Item_Code", REGEXFunctions.cleanString(description));
                                } else if (label.equalsIgnoreCase("HSN_CODE_1")) {
                                    invoice_line_obj_1.put("HSN_SAC_Code", REGEXFunctions.cleanString(description));
                                } else if (label.equalsIgnoreCase("QUANTITY_1")) {
                                    invoice_line_obj_1.put("Item_Qty", (description.replaceAll("[^\\d.]", "")));
                                    InvoiceTotal.put("TotalWeight", description);
                                } else if (label.equalsIgnoreCase("UOM_1")) {
                                    invoice_line_obj_1.put("UOM", REGEXFunctions.cleanString(description));
                                } else if (label.equalsIgnoreCase("UNIT_RATE_1")) {
                                    invoice_line_obj_1.put("Unit_Rate", (description.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("WEIGHT_1")) {
                                    invoice_line_obj_1.put("Item_Weight", (description.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("AMOUNT_1")) {
                                    invoice_line_obj_1.put("Extended_Price", (description.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("po_number")) {
                                    String[] po_number_string = REGEXFunctions.splitString(description);

                                    if (po_number_string.length > 1) {
                                        String field1 = po_number_string[0].trim();
                                        String field2 = po_number_string[1].trim();
                                        if (REGEXFunctions.isValidNumber(field1)) {
                                            VendorInvoice_Info.put("PO_Number", field1);
                                            VendorInvoice_Info.put("PO_Type", field2);
                                        } else if (REGEXFunctions.isValidNumber(field2)) {
                                            VendorInvoice_Info.put("PO_Number", field2);
                                            VendorInvoice_Info.put("PO_Type", field1);

                                        }
                                    } else {
                                        System.out.println(po_number_string.length);
                                        if (po_number_string.length>0) {
                                            String field1 = po_number_string[0].trim();
                                            VendorInvoice_Info.put("PO_Number", field1);
                                        }
                                    }
                                } else if (label.equalsIgnoreCase("IRN_NO")) {
                                    VendorInvoice_Info.put("IRN_Number", description);
                                } else if (label.equalsIgnoreCase("eway_Bill")) {
                                    VendorInvoice_Info.put("EwayBill_Number", REGEXFunctions.cleanString(description));
                                } else if (label.equalsIgnoreCase("invoice_type")) {
                                    VendorInvoice_Info.put("Type", REGEXFunctions.extractInvoiceType(REGEXFunctions.cleanString(description)));
                                } else if (label.equalsIgnoreCase("invoice_number")) {
                                    VendorInvoice_Info.put("Invoice_Number", (description));
                                } else if (label.equalsIgnoreCase("invoice_date")) {
                                    VendorInvoice_Info.put("Invoice_Date", OtherFunctions.getDateFormatted(description));
                                } else if (label.equalsIgnoreCase("PO_DATE")) {
                                    VendorInvoice_Info.put("PO_Date", OtherFunctions.getDateFormatted(description));
                                } else if (label.equalsIgnoreCase("vehicle_nbr")) {
                                    VendorInvoice_Info.put("VehicleNumber", REGEXFunctions.cleanString(description));
                                } else if (label.equalsIgnoreCase("taxable_value")) {
                                    InvoiceTotal.put("TaxableValue", description);
                                } else if (label.equalsIgnoreCase("amount")) {
                                    InvoiceTotal.put("TotalInvoiceValue", description);
                                } else if (label.equalsIgnoreCase("cgst_amount")) {
                                    InvoiceTotal.put("CGSTAmount", description);
                                } else if (label.equalsIgnoreCase("sgst_amount")) {
                                    InvoiceTotal.put("SGSTAmount", description);
                                } else if (label.equalsIgnoreCase("igst_amount")) {
                                    InvoiceTotal.put("IGSTAmount", description);
                                } else if (label.equalsIgnoreCase("cgst_percentage")) {
                                    InvoiceTotal.put("CGSTRate", (description));
                                } else if (label.equalsIgnoreCase("sgst_percentage")) {
                                    InvoiceTotal.put("SGSTRate", (description));
                                } else if (label.equalsIgnoreCase("igst_percentage")) {
                                    InvoiceTotal.put("IGSTRate", (description));
                                } else if (label.equalsIgnoreCase("DELIVERY_CHALLAN_NUMBER")) {
                                    VendorInvoice_Info.put("DCNumber", REGEXFunctions.cleanString(description));
                                    VendorInvoice_Info.put("TransactionType", "Job_Work");
                                    VendorInvoice_Info.put("StoreID", "Job Offloading");
                                } else if (label.equalsIgnoreCase("WORK_ORDER_NUMBER")) {
                                    VendorInvoice_Info.put("WorkOrderNumber", REGEXFunctions.cleanString(description));
                                } else {
                                    // VendorInvoice_Info.put("StoreID" , "Material Bill");
                                }
                            } else {
                                x1 = cropper_x1;
                                y1 = cropper_y1;
                                x3 = cropper_x3;
                                y3 = cropper_y3;
                                String description_2 = OCRFunctions.findDescription(jsonArray, x1, y1, x3, y3, tolerance);
                                String label = data.getJSONObject(k).getString("label");
                                if (label.equalsIgnoreCase("PRODUCT_1")) {
                                    invoice_line_obj_1.put("Item_Code", REGEXFunctions.cleanString(description_2));
                                } else if (label.equalsIgnoreCase("HSN_CODE_1")) {
                                    invoice_line_obj_1.put("HSN_SAC_Code", REGEXFunctions.cleanString(description_2));
                                } else if (label.equalsIgnoreCase("QUANTITY_1")) {
                                    invoice_line_obj_1.put("Item_Qty", (description_2));
                                    InvoiceTotal.put("TotalWeight", description_2.replaceAll("[^\\d.]", ""));
                                } else if (label.equalsIgnoreCase("UOM_1")) {
                                    invoice_line_obj_1.put("UOM", REGEXFunctions.cleanString(description_2));
                                } else if (label.equalsIgnoreCase("UNIT_RATE_1")) {
                                    invoice_line_obj_1.put("Unit_Rate", (description_2.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("WEIGHT_1")) {
                                    invoice_line_obj_1.put("Item_Weight", (description_2.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("AMOUNT_1")) {
                                    invoice_line_obj_1.put("Extended_Price", (description_2.replaceAll("[^\\d.]", "")));
                                } else if (label.equalsIgnoreCase("po_number")) {
                                    String[] po_number_string = REGEXFunctions.splitString(description_2);
                                    if (po_number_string.length > 1) {
                                        String field1 = po_number_string[0].trim();
                                        String field2 = po_number_string[1].trim();
                                        if (REGEXFunctions.isValidNumber(field1)) {
                                            VendorInvoice_Info.put("PO_Number", field1);
                                            VendorInvoice_Info.put("PO_Type", field2);
                                        } else if (REGEXFunctions.isValidNumber(field2)) {
                                            VendorInvoice_Info.put("PO_Number", field2);
                                            VendorInvoice_Info.put("PO_Type", field1);

                                        }
                                    } else {
                                        String field1 = po_number_string[0].trim();
                                        VendorInvoice_Info.put("PO_Number", field1);
                                    }

                                } else if (label.equalsIgnoreCase("IRN_NO")) {
                                    VendorInvoice_Info.put("IRN_Number", description_2);
                                } else if (label.equalsIgnoreCase("eway_Bill")) {
                                    VendorInvoice_Info.put("EwayBill_Number", REGEXFunctions.cleanString(description_2));
                                } else if (label.equalsIgnoreCase("invoice_type")) {
                                    VendorInvoice_Info.put("Type",REGEXFunctions.extractInvoiceType(REGEXFunctions.cleanString(description_2)));
                                } else if (label.equalsIgnoreCase("invoice_number")) {
                                    VendorInvoice_Info.put("Invoice_Number", description_2);
                                } else if (label.equalsIgnoreCase("invoice_date")) {
                                    VendorInvoice_Info.put("Invoice_Date", OtherFunctions.getDateFormatted(description_2));
                                } else if (label.equalsIgnoreCase("PO_DATE")) {
                                    VendorInvoice_Info.put("PO_Date", OtherFunctions.getDateFormatted(description_2));
                                } else if (label.equalsIgnoreCase("vehicle_nbr")) {
                                    VendorInvoice_Info.put("VehicleNumber", REGEXFunctions.cleanString(description_2));
                                } else if (label.equalsIgnoreCase("taxable_value")) {
                                    InvoiceTotal.put("TaxableValue", description_2);
                                } else if (label.equalsIgnoreCase("amount")) {
                                    InvoiceTotal.put("TotalInvoiceValue", description_2);
                                } else if (label.equalsIgnoreCase("cgst_amount")) {
                                    InvoiceTotal.put("CGSTAmount", description_2);
                                } else if (label.equalsIgnoreCase("sgst_amount")) {
                                    InvoiceTotal.put("SGSTAmount", description_2);
                                } else if (label.equalsIgnoreCase("igst_amount")) {
                                    InvoiceTotal.put("IGSTAmount", description_2);
                                } else if (label.equalsIgnoreCase("cgst_percentage")) {
                                    InvoiceTotal.put("CGSTRate", (description_2));
                                } else if (label.equalsIgnoreCase("sgst_percentage")) {
                                    InvoiceTotal.put("SGSTRate", (description_2));
                                } else if (label.equalsIgnoreCase("igst_percentage")) {
                                    InvoiceTotal.put("IGSTRate", (description_2));
                                } else if (label.equalsIgnoreCase("DELIVERY_CHALLAN_NUMBER")) {
                                    VendorInvoice_Info.put("DCNumber", REGEXFunctions.cleanString(description_2));
                                    VendorInvoice_Info.put("TransactionType", "Job_Work");
                                    VendorInvoice_Info.put("StoreID", "Job Offloading");
                                } else if (label.equalsIgnoreCase("WORK_ORDER_NUMBER")) {
                                    VendorInvoice_Info.put("WorkOrderNumber", REGEXFunctions.cleanString(description_2));
                                } else {
                                    // VendorInvoice_Info.put("StoreID" , "Material Bill");

                                }
                            }
                        }

                    }
                    for (String matchedString : matchedStrings) {
                        if (matchedString.contains("AABCR3925R")) {
                            final_json_payload.put("billto_gstin", matchedString);
                            final_json_payload.put("shipto_gstin", matchedString);
                        } else {
                            final_json_payload.put("supplier_gstin", matchedString);

                        }
                    }

                    boolean flag_for_GSTIN = true;
                    String supplier_gstin = "";
                    
                    try {
                        supplier_gstin = final_json_payload.getString("supplier_gstin");
                    } catch (Exception e) {
                        try {
                            
                            System.out.println(Supplier_Object.getString("GSTIN"));
                            supplier_gstin = Supplier_Object.getString("GSTIN");
                        } catch (Exception a) {
                           
                            flag_for_GSTIN = false;
                        }
                    }
                    // System.out.println(supplier_gstin);

                    if (flag_for_GSTIN) {

                        if (!REGEXFunctions.getGSTIN_Number(supplier_gstin).isEmpty()) {
                            // Supplier_Obj=
                            // getAddressBookObj(getGSTIN_Number(supplier_gstin),jsonArray.getJSONObject(0).optString("description"));
                            Supplier_Obj = Supplier_Object;
                        }
                        System.out.println(Supplier_Obj);
                        BillTo_Obj = ShipToObj;
                        
                        JSONArray po_types = new JSONArray();
                        po_types.put(0, "OB");
                        po_types.put(1, "OH");
                        po_types.put(2, "OS");
                 
                        ShipTo_Obj = ShipToObj;
                        if ((VendorInvoice_Info.optInt("DCNumber", 0)) != 0) {
                            JSONObject DC_Details = new JSONObject();
                            // System.out.println(Supplier_Obj);
                            DC_Details = JDEFunctions.getDeliveryChallanDetails(VendorInvoice_Info.optInt("DCNumber", 0), Supplier_Obj.optInt("AddressBookCode", 0));
                            
                            if (DC_Details.getInt("PO_Number") > 0) {
                                VendorInvoice_Info.put("PO_Number", DC_Details.getInt("PO_Number"));
                                VendorInvoice_Info.put("PO_Type", DC_Details.getString("PO_Type"));
                                VendorInvoice_Info.put("WorkOrderNumber", DC_Details.getInt("WorkOrderNumber"));
                                VendorInvoice_Info.put("WorkOrderType", DC_Details.getString("WorkOrderType"));
                                int PO_Number = DC_Details.getInt("PO_Number");
                                String PO_Type = DC_Details.getString("PO_Type");
                                int SupplierNumber = Supplier_Obj.getInt("AddressBookCode");
                                JSONArray po_details = JDEFunctions.getPurchaseOrderDetails(PO_Number, SupplierNumber, PO_Type);
                                for (int j = 0; j < po_details.length(); j++) {
                                    JSONObject po_obj = new JSONObject();
                                    po_obj = po_details.getJSONObject(j);
                                    po_line_obj.put("LineNumber", po_obj.getInt("LineNumber"));
                                    po_line_obj.put("ItemCode", po_obj.getString("ItemCode"));
                                    po_line_obj.put("UnitCost", (po_obj.getFloat("UnitCost")));
                                    po_line_obj.put("ExtendedPrice", po_obj.getFloat("ExtendedPrice"));
                                    po_line_obj.put("ItemDescription", po_obj.getString("ItemDescription"));
                                }
                            }
                        }

                        invoice_lines.put(invoice_line_obj_1);
                        System.out.println("invoice line form JDE : "+invoice_lines);
                        PO_Lines_Items.put(po_line_obj);
                        final_json_payload.put("Invoice_lines", invoice_lines);

                        Invoice_Data.put("VendorInfo", Supplier_Obj);
                        Invoice_Data.put("BillToInfo", BillTo_Obj);
                        Invoice_Data.put("ShipToInfo", ShipTo_Obj);
                        Invoice_Data.put("Invoice_lines", invoice_lines);
                        Invoice_Data.put("Vendor_Invoice_Info", VendorInvoice_Info);
                        Invoice_Data.put("InvoiceTotal", InvoiceTotal);
                        Invoice_Data.put("PO_Lines_Items", PO_Lines_Items);

                        System.out.println(Invoice_Data);
                        System.out.println(final_json_payload);

                        Date currentDate = new Date();

                        // Define the date and time format patterns
                        // SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
                        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm:ss a");

                        // Format the date and time
                        // String formattedDate = dateFormat.format(currentDate);
                        String formattedTime = timeFormat.format(currentDate);

                        JSONObject gate_entry_payload = new JSONObject();
                        // JSONArray gateDetails = new JSONArray();
                        // JSONObject gate_entry_line_payload = new JSONObject();
                        gate_entry_payload.put("invoice_number",  REGEXFunctions.removeSpaces(VendorInvoice_Info.getString("Invoice_Number")));
                        gate_entry_payload.put("po_number", VendorInvoice_Info.optInt("PO_Number", 0));
                        gate_entry_payload.put("po_type", VendorInvoice_Info.optString("PO_Type", ""));

                        // clearing invoice number before submitting
                        String tempInvoiceNumber = gate_entry_payload.optString("invoice_number", "");
                        // String tempInvoiceNumber = "INVOICENo.: abxd3234E!/-&";
                        tempInvoiceNumber = tempInvoiceNumber.replaceAll("(?i)DeliveryNote", "").replaceAll("(?i)InvoiceNo.", "").replaceAll("(?i)InvoiceNo.:", "").replaceAll("(?i)No.", "").replaceAll("(?i)No:", "").replaceAll("(?i)Invoice", "").replaceAll("\\s", "").replaceAll("[^A-Za-z0-9/-]", "");
                        gate_entry_payload.put("invoice_number", tempInvoiceNumber);
                        
                        // ASN - Code starts  --------------------------------------

                        // if (!tempInvoiceNumber.isEmpty()) {
                        //     String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor=" + vendorCode + "&invoice=" + tempInvoiceNumber + "";
                        //     JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
                        //     if (!duplicate_invoice.isNull("data")) {
                        //         // String dataValue = duplicate_invoice.getString("data");
                        //         System.out.println("Duplicate Scan Found ");
                        //         connection.close();
                        //         return "Duplicate Invoice";
                        //     }else{
                        //         System.out.println("not duplicate");
                        //         try {
                        //             JSONArray response = CallASN.callASN(vendorCode,tempInvoiceNumber);
                        //             JSONObject ASNResponse = (JSONObject) response.get(0);
                        //             System.out.println(ASNResponse);
                        //             return CallASN.processASN(gate_entry_payload, ASNResponse, VendorInvoice_Info, formattedTime, Supplier_Obj, BillTo_Obj, ShipTo_Obj, file_name);
                                    
                                    
                        //         } catch (Exception e) {
                        //             e.printStackTrace();
                        //             
                        //         }
                        //     }
                            
                        // }
                        
                        // ASN - Code ends --------------------------------------

                        gate_entry_payload.put("vehicle_nbr",REGEXFunctions.extractVehicleNumber(VendorInvoice_Info.optString("VehicleNumber")));
                        gate_entry_payload.put("vendorname", Supplier_Obj.optString("MailingName", ""));
                        gate_entry_payload.put("weight", REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("TotalWeight", "0").replaceAll("[^\\d.]", "")));
                        gate_entry_payload.put("division", VendorInvoice_Info.optString("WorkOrderType", ""));
                        gate_entry_payload.put("work_order_type", VendorInvoice_Info.optString("WorkOrderType", ""));
                        gate_entry_payload.put("vendor_code", Supplier_Obj.getInt("AddressBookCode"));
                        gate_entry_payload.put("in_time", formattedTime);

                        gate_entry_payload.put("company_code", "00201");
                        gate_entry_payload.put("business_unit", "20100");
                        gate_entry_payload.put("doc_company", "");
                        gate_entry_payload.put("state", "");
                        gate_entry_payload.put("invoice_type", VendorInvoice_Info.optString("Type", ""));
                        gate_entry_payload.put("invoice_date", REGEXFunctions.removeSpaces(VendorInvoice_Info.getString("Invoice_Date")));
                        gate_entry_payload.put("currency_code", "INR");
                        gate_entry_payload.put("amount",  REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("TotalInvoiceValue", "")));
                        gate_entry_payload.put("supplier_gstin", Supplier_Obj.optString("GSTIN", ""));
                        gate_entry_payload.put("source", "OCR");
                        gate_entry_payload.put("tds_code", "");
                        gate_entry_payload.put("eway_Bill", VendorInvoice_Info.optString("EwayBill_Number", ""));
                        gate_entry_payload.put("storeId", VendorInvoice_Info.optString("StoreID", "Main Store"));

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

                        gate_entry_payload.put("unitName", "RSB UNIT - I");
                        gate_entry_payload.put("poDate", VendorInvoice_Info.optString("PO_Date", ""));
                        gate_entry_payload.put("irn_number", VendorInvoice_Info.optString("IRN_Number", ""));
                        gate_entry_payload.put("supplierInvoiceNbr", VendorInvoice_Info.optString("Invoice_Number", ""));
                        gate_entry_payload.put("workOrderNumber", VendorInvoice_Info.optInt("WorkOrderNumber", 0));
                        gate_entry_payload.put("deliveryChallanNumber", VendorInvoice_Info.optString("DCNumber", ""));
                        gate_entry_payload.put("transactionType",   VendorInvoice_Info.optString("TransactionType", "Material_Bill"));

                        gate_entry_payload.put("cgst_percentage", (InvoiceTotal.optString("CGSTRate", "")));
                        gate_entry_payload.put("sgst_percentage", (InvoiceTotal.optString("SGSTRate", "")));
                        gate_entry_payload.put("igst_percentage", (InvoiceTotal.optString("IGSTRate", "")));

                        gate_entry_payload.put("cgst_amount",REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("SGSTAmount", "").replaceAll("[^\\d.]", "")));
                        gate_entry_payload.put("sgst_amount",REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("SGSTAmount", "").replaceAll("[^\\d.]", "")));
                        gate_entry_payload.put("igst_amount",REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("IGSTAmount", "").replaceAll("[^\\d.]", "")));

                        gate_entry_payload.put("taxable_value",REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("TaxableValue", "0").replaceAll("[^\\d.]", "")));
                        gate_entry_payload.put("taxable_amount",REGEXFunctions.parseStringToFloat(InvoiceTotal.optString("TaxableValue", "0").replaceAll("[^\\d.]", "")));

                        JSONObject gate_status = new JSONObject();
                        gate_status.put("code", 100);

                        gate_entry_payload.put("status", gate_status);  
                        

                        JSONArray OCR_gateDetails = new JSONArray();
                        OCR_gateDetails = OCRFunctions.getItemsDetails(jsonArray.toString(), Supplier_Obj.getInt("AddressBookCode"));
                        if (OCR_gateDetails == null) {
                            return "Error: Train Detail Area to blank.";
                        }
                        System.out.println("Details Line==============");
                        System.out.println(OCR_gateDetails);
                        gate_entry_payload.put("details", OCR_gateDetails);
                        System.out.println("Details Line==============");
                        
                        String tempInvoiceAmount = gate_entry_payload.optString("amount", "");
                        tempInvoiceAmount = tempInvoiceAmount.replaceAll("[^\\d.]", "");
                        gate_entry_payload.put("amount", tempInvoiceAmount);

                        // System.out.println(gate_entry_payload);
                        // String invoice_num = gate_entry_payload.getString("invoice_number").replace("\"", "").replace("|", "");
                        // String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor=" + vendorCode + "&invoice=" + invoice_num + "";
                        // JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
                        // System.out.println(duplicate_invoice);
                       

                        // boolean duplicate_check = false;
                        // if (!duplicate_invoice.isNull("data")) {
                        //     // String dataValue = duplicate_invoice.getString("data");
                        //     System.out.println("Duplicate Scan Found ");
                        //     connection.close();

                        //     return "Duplicate Invoice";
                        // } else {
                          

                            try {
                                String Gate_Number = "";

                                PDDocument document = PDDocument.load(new File(file_name));
                                int pageCount = document.getNumberOfPages();
                                System.out.println("Page Count: " + pageCount);
                                document.close();

                                // =============== vertex calling conditions
                                boolean[] details_vertex_flag = {false};
                                gate_entry_payload.getJSONArray("details").forEach(line->{
                                    JSONObject obj = (JSONObject)line;
                                    String unit_amount =(String) obj.get("unit_amount");
                                    String amount =(String) obj.get("amount");
                                    System.out.println(unit_amount+" and "+amount);
                                    
                                    if (unit_amount.isEmpty() || amount.isEmpty()) {
                                        details_vertex_flag[0] = true;
                                        
                                    }
                                });
                                Double taxable_value =Double.parseDouble(gate_entry_payload.get("taxable_value").toString());
                                Double amount =Double.parseDouble(gate_entry_payload.get("amount").toString());
                                int poNumber =Integer.parseInt(gate_entry_payload.get("po_number").toString());
                                // =============== vertex calling conditions
                                
                                if (pageCount == 1) {
                                    // Assuming vendor_code is a key in your JSON object
                                    String vendorCodeValue = gate_entry_payload.optString("vendor_code", ""); // Retrieve vendor_code value
                                    vendorCodeValue = vendorCodeValue.trim(); // Trim the value
                                    gate_entry_payload.put("vendor_code", vendorCodeValue);
                                    
                                    //===== Vertex AI call =====
                                   
                                    if (details_vertex_flag[0] || gate_entry_payload.getString("invoice_number").isEmpty() || gate_entry_payload.getString("invoice_date").isEmpty() || poNumber==0 || taxable_value==0 || amount == 0) {
                                        System.out.println("empty");
                                        gate_entry_payload = VertexAIDocument.sendToVertexAI(gate_entry_payload,file_name,vertexResponse);
                                    }else{
                                        System.out.println("not empyt");
                                        System.out.println(gate_entry_payload);
                                    }

                                    //===== Vertex AI call =====

                                    String invoice_num = gate_entry_payload.getString("invoice_number").replace("\"", "").replace("|", "");
                                    String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor=" + vendorCode + "&invoice=" + invoice_num + "";
                                    JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
                                    System.out.println(duplicate_invoice);
                                    
                                    // System.out.println(gate_entry_payload.getString("invoice_date"));
                                    // boolean invoiceDateValidation = OtherFunctions.isDateGreaterThanCurrent(gate_entry_payload.getString("invoice_date")); 
                                    
                                    // if (invoiceDateValidation) {
                                    //     System.out.println("date is greater than current date : "+invoiceDateValidation);
                                    //     connection.close();
                                    //     return "Error: Invoice Date is greater than current date!";
                                    // }
                                
                                    if (!duplicate_invoice.isNull("data")) {
                                        System.out.println("Duplicate Scan Found ");
                                        connection.close();
                                       
                                        return "Duplicate Invoice";
                                    }else{
                                        // Gate_Number = "IG12010-24003199";
                                        Gate_Number = APBackendAPICall.getGateNumber("GATE01-Inward");
                                        gate_entry_payload.put("gate_number", Gate_Number);
                                        APBackendAPICall.postGATEData(gate_entry_payload, file_name);
                                        connection.close();
                                        return Gate_Number;
                                    }
                                    
                                } else {
                                    DocumentAI documentAI = new DocumentAI();
                                    System.out.println(gate_entry_payload);
                                    // Assuming vendor_code is a key in your JSON object
                                    String vendorCodeValue = gate_entry_payload.optString("vendor_code", ""); // Retrieve vendor_code value
                                    vendorCodeValue = vendorCodeValue.trim(); // Trim the value

                                    gate_entry_payload.put("vendor_code", vendorCodeValue);

                                     //===== DocumentAI call =====
                                   
                                     JSONObject documentAI_payload = new JSONObject();
                                    if (details_vertex_flag[0] || gate_entry_payload.getString("invoice_number").isEmpty() || gate_entry_payload.getString("invoice_date").isEmpty() || poNumber==0 || taxable_value==0 || amount == 0) {
                                        System.out.println("empty");
                                        documentAI_payload = documentAI.sendToDocumentAI(gate_entry_payload,file_name);
                                        System.out.println("Payload after Document AI : " + gate_entry_payload);
                                    }else{
                                        System.out.println("not empyt");
                                    }

                                    //===== DocumentAI call =====

                                    
                                    String invoice_num = documentAI_payload.getString("invoice_number").replace("\"", "").replace("|", "");
                                    String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor=" + vendorCode + "&invoice=" + invoice_num + "";
                                    JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
                                    System.out.println(duplicate_invoice);
                                    
                                    // System.out.println(gate_entry_payload.getString("invoice_date"));
                                    // boolean invoiceDateValidation = OtherFunctions.isDateGreaterThanCurrent(gate_entry_payload.getString("invoice_date")); 
                                    
                                    // if (invoiceDateValidation) {
                                    //     System.out.println("date is greater than current date : "+invoiceDateValidation);
                                    //     connection.close();
                                    //     return "Error: Invoice Date is greater than current date!";
                                    // }
                                
                                    if (!duplicate_invoice.isNull("data")) {
                                        System.out.println("Duplicate Scan Found ");
                                     
                                        connection.close();
                                        return "Duplicate Invoice";
                                    }else{
                                        Gate_Number = APBackendAPICall.getGateNumber("GATE01-Inward");
                                        gate_entry_payload.put("gate_number", Gate_Number);
                                        APBackendAPICall.postGATEData(documentAI_payload, file_name);

                                        connection.close();
                                        return Gate_Number;
                                    }

                                }
                                // return Gate_Number;
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        // }
                    }

                }else{
                    return "Error: Center not found";
                }
            } catch (SQLException e) {
                e.printStackTrace();
                return null;
            } catch (Exception e) {
                throw new RuntimeException(e);

            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return null;
    }



    // public static String extractVehicleNumber(String input) {
    //     // Regular expression pattern for Indian vehicle numbers
    //     input = input.replaceAll("\\s+", "");
    //     String regex = "(?i)[A-Z]{2}\\d{1,2}[A-Z]{2}\\d{4}";

    //     Pattern pattern = Pattern.compile(regex);
    //     Matcher matcher = pattern.matcher(input);
        
    //     if (matcher.find()) {
    //         String found = matcher.group();
    //         // Check if the found vehicle number has a length between 10 and 12
    //         if (found.length() >= 2 && found.length() <= 11) {
    //             return found;
    //         }
    //     }
        
    //     return null; // No valid vehicle number found
    // }
    

    
 
     // public static JSONObject getAddressBookObj(String GSTIN, String OCR_String) throws Exception {
     //     String payload = "table/F75I210?$filter=F75I210.I75ECCN EQ " + GSTIN + "&$field=F75I210.AN8";
     //     JSONObject addressBook_obj = new JSONObject();
     //     int f0101_an8 = 0;
     //     if (GSTIN != null && !GSTIN.trim().isEmpty()) {
     //         String jsonResponse = JDEFunctions.sendJDEGetRequest("http://192.168.50.158:8075/jderest/v2/dataservice/" + payload, "JDE");
     //         f0101_an8 = getAddressBookNumber(jsonResponse);
     //     }
     //     if (f0101_an8 > 0) {
     //         addressBook_obj = JDEFunctions.getAddressBookObjJDE(f0101_an8, GSTIN);
     //         return addressBook_obj;
     //     } else {
     //         String cin = REGEXFunctions.findCINNumber(OCR_String);
     //         if (cin != null) {
     //             System.out.println("Found CIN: " + cin);
     //             String payload_cin = "table/F75I210?$filter=F75I210.I75ORAC EQ " + cin
     //                     + "&$field=F75I210.AN8|F75I210.I75ECCN";
     //             String jsonResponse_cin = JDEFunctions.sendJDEGetRequest(
     //                     "http://192.168.50.158:8075/jderest/v2/dataservice/" + payload_cin, "JDE");
     //             int f0101_an8_cin = getAddressBookNumber(jsonResponse_cin);
     //             System.out.println(f0101_an8_cin);
     //             String addressBookGSTIN = getAddressBookGSTINJDE(jsonResponse_cin);
     //             System.out.println(addressBookGSTIN);
     //             addressBook_obj = JDEFunctions.getAddressBookObjJDE(f0101_an8_cin, addressBookGSTIN);
     //             return addressBook_obj;
     //         } else {
     //             System.out.println("CIN not found in the input string.");
     //         }
     //     }
     //     return null;
     // }
 
     


}
