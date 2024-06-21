package BOT.STOT;


import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.text.ParseException;
import org.json.JSONArray;
import org.json.JSONObject;
import Functions.*;

import Config.ConfigurationManager;
public class StockTransferProcess {
    public static void main(String args[]){

    }
    public static String processSTOT(JSONObject ShipTo_Object, JSONObject Supplier_Object, String file_name, String ocr_string ) throws Exception {
        String GateNumber = null;
        String vendorInvoiceNumber = REGEXFunctions.extractInvoiceNumber(ocr_string, "\\b23\\d{6}(?!\\s*OT)\\b");
         // Pattern pattern = Pattern.compile(label + "\\s+([^\\n]+)");
        //  Pattern pattern = Pattern.compile("\\b23\\d{6}(?!\\s*OT)\\b");
         // Pattern pattern = Pattern.compile("Invoice #\\s*(\\d+)");
      
        if (vendorInvoiceNumber == null) {
            // vendorInvoiceNumber = REGEXFunctions.extractInvoiceNumber(ocr_string, "Invoice #\\s*(\\d+)");
            vendorInvoiceNumber = REGEXFunctions.extractInvoiceNumber(ocr_string, "Invoice #\\s*(\\d+)\\s*");
            vendorInvoiceNumber = vendorInvoiceNumber.replace("Invoice # ", "").replaceAll("\"|\n", "").replace(" ", "");
            vendorInvoiceNumber = vendorInvoiceNumber.replaceAll("[^\\d]", "");;
        }
        System.out.println("=="+vendorInvoiceNumber.replaceAll("Invoice#", "")+"==");

        String poDateValue = REGEXFunctions.extractCustomerPODateValue(ocr_string);
        System.out.println(poDateValue);
        if (poDateValue == null){
            poDateValue = REGEXFunctions.extractCustomerPONumber(ocr_string);
        }
        String hsnSACValue = REGEXFunctions.extractHSNSACValue(ocr_string);
        String poNumber = "";
        String type ="";
        System.out.println("==============");
        System.out.println(poDateValue);
        System.out.println("==============");
        if (poDateValue != null) {
            String[] parts = poDateValue.split(" ");
            poNumber = parts[0];
            type = parts[1];
        }
       
        String apiUrl_JDE = ConfigurationManager.getOrchURL();
        System.out.println(ConfigurationManager.getOrchURL());
        System.out.println(poNumber);

        for (int i = 1; i <= 2; i++) {
            String STOTType = "";
            if (i == 1) {
                STOTType = "RI";
            }else{
                STOTType = "RW";
            }

            if (!poNumber.isEmpty() && !vendorInvoiceNumber.isEmpty()){
    
                String baseUrl = "/jderest/v2/dataservice/table/F42119";
                String queryParams = String.format(
                        "?$filter=F42119.DOC EQ %s&$filter=F42119.DCT EQ %s&$filter=F42119.DCTO EQ %s&$filter=F42119.RORN EQ %s&$filter=F42119.RCTO EQ %s&$field=F42119.VR01|F42119.RORN|F42119.RCTO|F42119.IVD|F42119.DOC|F42119.DCT|F42119.LITM|F42119.DSC1|F42119.CNID|F42119.LPRC|F42119.SQOR|F42119.UOM|F42119.AEXP|F42119.CNID|F42119.SOQS",
                        vendorInvoiceNumber, STOTType, "ST", poNumber, "OT");
                String apiUrl = apiUrl_JDE+baseUrl + queryParams;
                System.out.println(apiUrl);
                String apiResponse = JDEFunctions.sendJDEGetRequest(apiUrl,"JDE");
    
                JSONObject jsonObject = new JSONObject(apiResponse);
                JSONObject dataBrowserF42119 = jsonObject.getJSONObject("fs_DATABROWSE_F42119");
                JSONObject data = dataBrowserF42119.getJSONObject("data");
                JSONObject gridData = data.getJSONObject("gridData");
                JSONArray rowSet = gridData.getJSONArray("rowset");
    
                JSONArray st_ot_details = new JSONArray();
                JSONObject eachRow = new JSONObject();
                System.out.println(rowSet);
                if (!rowSet.isEmpty()){
                    rowSet.forEach(rowData -> {
                        JSONObject eachRowData = (JSONObject) rowData;
                        eachRow.put("PO_Number",eachRowData.optString("F42119_RORN"));
                        eachRow.put("LineNumber",eachRowData.optString("F42119_RLLN"));
                        eachRow.put("PO_Type",eachRowData.optString("F42119_RCTO"));
                        eachRow.put("ItemCode",eachRowData.optString("F42119_LITM"));
                        eachRow.put("ItemDescription",eachRowData.optString("F42119_DSC1"));
                        eachRow.put("ItemUOM",eachRowData.optString("F42119_UOM"));
                        eachRow.put("UnitPrice",eachRowData.optString("F42119_LPRC"));
                        eachRow.put("VehicleNumber",eachRowData.optString("F42119_CNID",""));
                        eachRow.put("TransactionType","ST/OT");
                        eachRow.put("WeightQuantity",eachRowData.optInt("F42119_SOQS",0));
                        eachRow.put("InvoiceAmount",eachRowData.optFloat("F42119_AEXP",0));
                        eachRow.put("TaxableValue",(eachRowData.optInt("F42119_SOQS",0)*eachRowData.optFloat("F42119_LPRC")));
                        eachRow.put("InvoiceDate",eachRowData.optString("F42119_IVD",""));
                        st_ot_details.put(eachRow);
                    });
                }
                if (st_ot_details.length()>0){
                    System.out.println(st_ot_details);
                    GateNumber = processStockTransfer(Supplier_Object,ShipTo_Object,ShipTo_Object,vendorInvoiceNumber,poNumber,st_ot_details,file_name,ocr_string);
                    return GateNumber;
                }else {
                    System.out.println("Sale Not Updated, Not found in F42119.");
                    System.out.println("ST Not Found in System ");
                    return "Error: Sale Not Updated, Not found in F42119.";
                }
            }else {
                System.out.println("Invoice Number Not Found in OCR Scan ");
                if (!hsnSACValue.isEmpty()){
                    System.out.println("ST With Service ");
                    poNumber="";
                    // JSONArray st_ot_details_srv = new JSONArray();
                    String baseUrl = "/jderest/v2/dataservice/table/F42119";
                    String queryParams = String.format(
                            "?$filter=F42119.DOC EQ %s&$filter=F42119.DCT EQ %s&$filter=F42119.AN8 EQ %s&$field=F42119.VR01|F42119.RORN|F42119.RCTO|F42119.IVD|F42119.DOC|F42119.DCT|F42119.LITM|F42119.DSC1|F42119.CNID|F42119.LPRC|F42119.SQOR|F42119.UOM|F42119.AEXP|F42119.CNID|F42119.SOQS",
                            vendorInvoiceNumber, STOTType,"40000004");
                    String apiUrl = apiUrl_JDE+baseUrl + queryParams;
                    System.out.println(apiUrl);
                    String apiResponse = JDEFunctions.sendJDEGetRequest(apiUrl,"JDE");
    
                    JSONObject jsonObject = new JSONObject(apiResponse);
                    JSONObject dataBrowserF42119 = jsonObject.getJSONObject("fs_DATABROWSE_F42119");
                    JSONObject data = dataBrowserF42119.getJSONObject("data");
                    JSONObject gridData = data.getJSONObject("gridData");
                    JSONArray rowSet = gridData.getJSONArray("rowset");
    
                    JSONArray st_ot_details_service = new JSONArray();
                    JSONObject eachRow = new JSONObject();
                    if (!rowSet.isEmpty()){
                        rowSet.forEach(rowData -> {
                            JSONObject eachRowData = (JSONObject) rowData;
                            eachRow.put("PO_Number",eachRowData.optString("F42119_RORN",""));
                            eachRow.put("LineNumber",eachRowData.optString("F42119_RLLN",""));
                            eachRow.put("PO_Type",eachRowData.optString("F42119_RCTO",""));
                            eachRow.put("ItemCode",eachRowData.optString("F42119_LITM",""));
                            eachRow.put("ItemDescription",eachRowData.optString("F42119_DSC1",""));
                            eachRow.put("ItemUOM",eachRowData.optString("F42119_UOM",""));
                            eachRow.put("UnitPrice",eachRowData.optBigDecimal("F42119_LPRC",BigDecimal.ZERO));
                            eachRow.put("VehicleNumber",eachRowData.optString("F42119_CNID",""));
                            eachRow.put("TransactionType","ST/OT");
                            eachRow.put("WeightQuantity",eachRowData.optDouble("F42119_SOQS",0));
                            eachRow.put("InvoiceAmount",eachRowData.optBigDecimal("F42119_AEXP",BigDecimal.ZERO));
                            BigDecimal quantity = eachRowData.optBigDecimal("F42119_SOQS", BigDecimal.ZERO);
                            BigDecimal price = eachRowData.optBigDecimal("F42119_LPRC", BigDecimal.ZERO);
                            BigDecimal taxableValue = quantity.multiply(price);
                            eachRow.put("TaxableValue", taxableValue);
                            eachRow.put("InvoiceDate",eachRowData.optString("F42119_IVD",""));
                            st_ot_details_service.put(eachRow);
                        });
                    }
                    System.out.println(st_ot_details_service);
    //                processStockTransferService(Supplier_Object,ShipTo_Object,ShipTo_Object,vendorInvoiceNumber,poNumber,st_ot_details_service,file_name,ocr_string);
                }
            }

        }

        return null;
    }

    public static String processStockTransfer(JSONObject SupplierObj,JSONObject BillTo_Obj, JSONObject ShipTo_Obj, String InvoiceNumber , String RelatedOrderNumber, JSONArray InvoiceLines, String file_name, String ocr_string) throws Exception {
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

        if (InvoiceLines.getJSONObject(0).optString("VehicleNumber").isEmpty()){
            gate_entry_payload.put("vehicle_nbr",REGEXFunctions.extractVehicleNumber(ocr_string));
        }else{
            gate_entry_payload.put("vehicle_nbr",InvoiceLines.getJSONObject(0).optString("VehicleNumber"));
        }
        gate_entry_payload.put("vendorname",SupplierObj.optString("MailingName",""));

        gate_entry_payload.put("weight",InvoiceLines.getJSONObject(0).optInt("WeightQuantity",0));

        gate_entry_payload.put("division","");
        gate_entry_payload.put("work_order_type","");
        gate_entry_payload.put("vendor_code",SupplierObj.getInt("AddressBookCode"));
        gate_entry_payload.put("po_number",InvoiceLines.getJSONObject(0).optString("PO_Number",""));
        gate_entry_payload.put("po_type",InvoiceLines.getJSONObject(0).optString("PO_Type",""));
        gate_entry_payload.put("in_time",formattedTime);

        gate_entry_payload.put("company_code","00201");
        gate_entry_payload.put("business_unit","20100");
        gate_entry_payload.put("doc_company","");
        gate_entry_payload.put("state","");
        gate_entry_payload.put("invoice_number",InvoiceNumber);
        gate_entry_payload.put("invoice_type",("TAX INVOICE"));
        gate_entry_payload.put("invoice_date",(convertToDateFormat(InvoiceLines.getJSONObject(0).optString("InvoiceDate",""),"yyyyMMdd", "yyyy-MM-dd")));
        gate_entry_payload.put("currency_code","INR");
        gate_entry_payload.put("amount",InvoiceLines.getJSONObject(0).optString("InvoiceAmount",""));
        gate_entry_payload.put("supplier_gstin",SupplierObj.optString("GSTIN",""));
        gate_entry_payload.put("source","OCR");
        gate_entry_payload.put("tds_code","");

        gate_entry_payload.put("storeId","Main Store");

        gate_entry_payload.put("billto_name",BillTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("billto_address1",BillTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("billto_address2",BillTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("billto_address3",BillTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("billto_city",BillTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("billto_state",BillTo_Obj.optString("State", ""));
        gate_entry_payload.put("billto_zipcode",BillTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("billto_gstin",BillTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("shipto_name",ShipTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("shipto_address1",ShipTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("shipto_address2",ShipTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("shipto_address3",ShipTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("shipto_city",ShipTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("shipto_state",ShipTo_Obj.optString("State", ""));
        gate_entry_payload.put("shipto_zipcode",ShipTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("shipto_gstin",ShipTo_Obj.optString("GSTIN", ""));


        gate_entry_payload.put("unitName","RSB UNIT - I");
        gate_entry_payload.put("poDate","");

        gate_entry_payload.put("supplierInvoiceNbr",InvoiceNumber);
        gate_entry_payload.put("workOrderNumber","");
        gate_entry_payload.put("deliveryChallanNumber","");
        gate_entry_payload.put("transactionType","ST/OT");

        String CGST_rate = REGEXFunctions.findCGSTRate(ocr_string);
        if (!CGST_rate.isEmpty() && Integer.parseInt(CGST_rate)>0){
            gate_entry_payload.put("cgst_percentage",CGST_rate);
            gate_entry_payload.put("sgst_percentage",CGST_rate);
            gate_entry_payload.put("cgst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(CGST_rate))/100));
            gate_entry_payload.put("sgst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(CGST_rate))/100));
        }else {
            gate_entry_payload.put("cgst_percentage","");
            gate_entry_payload.put("sgst_percentage","");
            gate_entry_payload.put("cgst_amount","");
            gate_entry_payload.put("sgst_amount","");
        }

        String IGST_rate = REGEXFunctions.findIGSTRate(ocr_string);
        if (!IGST_rate.isEmpty() && Integer.parseInt(IGST_rate)>0){
            gate_entry_payload.put("igst_percentage",IGST_rate);
            gate_entry_payload.put("igst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(IGST_rate))/100));
        }
        else {
            gate_entry_payload.put("igst_amount","");
        }


        gate_entry_payload.put("taxable_value",InvoiceLines.getJSONObject(0).optString("TaxableValue",""));
        gate_entry_payload.put("taxable_amount",InvoiceLines.getJSONObject(0).optString("TaxableValue",""));

        JSONObject gate_status = new JSONObject();
        gate_status.put("code",100);

        String IRN_Number = REGEXFunctions.extractIRNUsingRegex(ocr_string);
        gate_entry_payload.put("irn_number",IRN_Number);
        String Eway_Number = REGEXFunctions.extractEwayUsingRegex(ocr_string);
        gate_entry_payload.put("eway_Bill",Eway_Number);

        gate_entry_payload.put("status",gate_status);
        for (int j=0 ; j<InvoiceLines.length();j++){
            String hsnSacRegex = "HSN/SAC\\s*([0-9]+)";
            JSONObject lines =  InvoiceLines.getJSONObject(j);
            JSONObject Po_lines =  InvoiceLines.getJSONObject(j);
            gate_entry_line_payload.put("lineNumber",Po_lines.optInt("LineNumber",1));
            gate_entry_line_payload.put("s_no",Po_lines.optInt("LineNumber",1));
            gate_entry_line_payload.put("hsn_code",REGEXFunctions.extractHSNSACUsingRegex(ocr_string,hsnSacRegex));
            gate_entry_line_payload.put("amount",(Po_lines.optString("InvoiceAmount","")));
            gate_entry_line_payload.put("unit_amount",(Po_lines.optString("UnitPrice","")));
            gate_entry_line_payload.put("item_code",Po_lines.optString("ItemCode",""));
            gate_entry_line_payload.put("jdeItemCode",Po_lines.optString("ItemCode",""));
            gate_entry_line_payload.put("description1",Po_lines.optString("ItemDescription",""));
            gate_entry_line_payload.put("quantity",(Po_lines.optString("WeightQuantity","")));
            gate_entry_line_payload.put("uom",Po_lines.optString("ItemUOM",""));
            gateDetails.put(gate_entry_line_payload);
        }

        gate_entry_payload.put("details",gateDetails);

        System.out.println(gate_entry_payload);
        String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor="+SupplierObj.getInt("AddressBookCode")+"&invoice="+gate_entry_payload.getString("invoice_number")+"";
        JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
        System.out.println(duplicate_invoice);
        if (!duplicate_invoice.isNull("data")) {
            String dataValue = duplicate_invoice.getString("data");
            System.out.println("Duplicate Scan Found ");
            return "Duplicate Invoice";
        }else {
            String Gate_Number = APBackendAPICall.getGateNumber("GATE01-Inward");
            gate_entry_payload.put("gate_number",Gate_Number);

            System.out.println(gate_entry_payload);
            APBackendAPICall.postGATEData(gate_entry_payload, file_name);
            return Gate_Number;
        }
    }
    public static String processStockTransferService(JSONObject SupplierObj,JSONObject BillTo_Obj, JSONObject ShipTo_Obj, String InvoiceNumber , String RelatedOrderNumber, JSONArray InvoiceLines, String file_name, String ocr_string) throws Exception {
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


        gate_entry_payload.put("vendorname",SupplierObj.optString("MailingName",""));

//        gate_entry_payload.put("weight",InvoiceLines.getJSONObject(0).optInt("WeightQuantity",0));

        gate_entry_payload.put("division","");
        gate_entry_payload.put("work_order_type","");
        gate_entry_payload.put("vendor_code",SupplierObj.getInt("AddressBookCode"));
        gate_entry_payload.put("po_number",InvoiceLines.getJSONObject(0).optInt("PO_Number",0));
        gate_entry_payload.put("po_type",InvoiceLines.getJSONObject(0).optString("PO_Type",""));
        gate_entry_payload.put("in_time",formattedTime);

        gate_entry_payload.put("company_code","00201");
        gate_entry_payload.put("business_unit","20100");
        gate_entry_payload.put("doc_company","");
        gate_entry_payload.put("state","");
        gate_entry_payload.put("invoice_number",InvoiceNumber);
        gate_entry_payload.put("invoice_type",("TAX INVOICE"));
        gate_entry_payload.put("invoice_date",(convertToDateFormat(InvoiceLines.getJSONObject(0).optString("InvoiceDate",""),"yyyyMMdd", "yyyy-MM-dd")));
        gate_entry_payload.put("currency_code","INR");
        gate_entry_payload.put("amount",InvoiceLines.getJSONObject(0).optBigDecimal("InvoiceAmount",BigDecimal.ZERO));
        gate_entry_payload.put("supplier_gstin",SupplierObj.optString("GSTIN",""));
        gate_entry_payload.put("source","OCR");
        gate_entry_payload.put("tds_code","");

        gate_entry_payload.put("storeId","Main Store");

        gate_entry_payload.put("billto_name",BillTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("billto_address1",BillTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("billto_address2",BillTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("billto_address3",BillTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("billto_city",BillTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("billto_state",BillTo_Obj.optString("State", ""));
        gate_entry_payload.put("billto_zipcode",BillTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("billto_gstin",BillTo_Obj.optString("GSTIN", ""));

        gate_entry_payload.put("shipto_name",ShipTo_Obj.optString("MailingName", ""));
        gate_entry_payload.put("shipto_address1",ShipTo_Obj.optString("AddressLine1", ""));
        gate_entry_payload.put("shipto_address2",ShipTo_Obj.optString("AddressLine2", ""));
        gate_entry_payload.put("shipto_address3",ShipTo_Obj.optString("AddressLine3", ""));
        gate_entry_payload.put("shipto_city",ShipTo_Obj.optString("AddressLine4", ""));
        gate_entry_payload.put("shipto_state",ShipTo_Obj.optString("State", ""));
        gate_entry_payload.put("shipto_zipcode",ShipTo_Obj.optString("PinCode", ""));
        gate_entry_payload.put("shipto_gstin",ShipTo_Obj.optString("GSTIN", ""));


        gate_entry_payload.put("unitName","RSB UNIT - I");
        gate_entry_payload.put("poDate","");

        gate_entry_payload.put("supplierInvoiceNbr",InvoiceNumber);
        gate_entry_payload.put("workOrderNumber","");
        gate_entry_payload.put("deliveryChallanNumber","");
        gate_entry_payload.put("transactionType","Service_PO");

        String CGST_rate = REGEXFunctions.findCGSTRate(ocr_string);
        if (!CGST_rate.isEmpty() && Integer.parseInt(CGST_rate)>0){
            gate_entry_payload.put("cgst_percentage",CGST_rate);
            gate_entry_payload.put("sgst_percentage",CGST_rate);
            gate_entry_payload.put("cgst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(CGST_rate))/100));
            gate_entry_payload.put("sgst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(CGST_rate))/100));
        }else {
            gate_entry_payload.put("cgst_percentage","");
            gate_entry_payload.put("sgst_percentage","");
            gate_entry_payload.put("cgst_amount","");
            gate_entry_payload.put("sgst_amount","");
        }

        String IGST_rate = REGEXFunctions.findIGSTRate(ocr_string);
        if (!IGST_rate.isEmpty() && Integer.parseInt(IGST_rate)>0){
            gate_entry_payload.put("igst_percentage",IGST_rate);
            gate_entry_payload.put("igst_amount",((Float.parseFloat(InvoiceLines.getJSONObject(0).optString("TaxableValue",""))*Integer.parseInt(IGST_rate))/100));
        }
        else {
            gate_entry_payload.put("igst_amount","");
        }


        gate_entry_payload.put("taxable_value",InvoiceLines.getJSONObject(0).optBigDecimal("TaxableValue",BigDecimal.ZERO));
        gate_entry_payload.put("taxable_amount",InvoiceLines.getJSONObject(0).optBigDecimal("TaxableValue",BigDecimal.ZERO));

        JSONObject gate_status = new JSONObject();
        gate_status.put("code",100);

        String IRN_Number = REGEXFunctions.extractIRNUsingRegex(ocr_string);
        gate_entry_payload.put("irn_number",IRN_Number);
        String Eway_Number = REGEXFunctions.extractEwayUsingRegex(ocr_string);
        gate_entry_payload.put("eway_Bill",Eway_Number);

        gate_entry_payload.put("status",gate_status);
        for (int j=0 ; j<InvoiceLines.length();j++){
            String hsnSacRegex = "HSN/SAC\\s*([0-9]+)";
            JSONObject lines =  InvoiceLines.getJSONObject(j);
            JSONObject Po_lines =  InvoiceLines.getJSONObject(j);
            gate_entry_line_payload.put("lineNumber",Po_lines.optInt("LineNumber",1));
            gate_entry_line_payload.put("s_no",Po_lines.optInt("LineNumber",1));
            gate_entry_line_payload.put("hsn_code",REGEXFunctions.extractHSNSACUsingRegex(ocr_string,hsnSacRegex));
            gate_entry_line_payload.put("amount",(Po_lines.optString("InvoiceAmount","")));
            gate_entry_line_payload.put("unit_amount",(Po_lines.optString("UnitPrice","")));
            gate_entry_line_payload.put("item_code",Po_lines.optString("ItemCode",""));
            gate_entry_line_payload.put("jdeItemCode",Po_lines.optString("ItemCode",""));
            gate_entry_line_payload.put("description1",Po_lines.optString("ItemDescription",""));
            gate_entry_line_payload.put("quantity",(Po_lines.optString("WeightQuantity","")));
            gate_entry_line_payload.put("uom",Po_lines.optString("ItemUOM",""));
            gateDetails.put(gate_entry_line_payload);
        }

//        gate_entry_payload.put("details",gateDetails);

        System.out.println(gate_entry_payload);
        String paramter_duplicate = ConfigurationManager.getBaseUrl()+"/ap_automation_backend/gate/getAll?vendor="+SupplierObj.getInt("AddressBookCode")+"&invoice="+gate_entry_payload.getString("invoice_number")+"";
        JSONObject duplicate_invoice = APBackendAPICall.getDuplicateCheck(paramter_duplicate);
        System.out.println(duplicate_invoice);
        if (!duplicate_invoice.isNull("data")) {
            String dataValue = duplicate_invoice.getString("data");
            System.out.println("Duplicate Scan Found ");
            return "Duplicate Invoice";
        }else {
            String Gate_Number = APBackendAPICall.getGateNumber("GATE01-Inward");
            gate_entry_payload.put("gate_number",Gate_Number);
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
