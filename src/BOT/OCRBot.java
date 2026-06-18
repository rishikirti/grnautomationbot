package BOT;
import java.nio.file.StandardCopyOption;
import org.json.JSONArray;
import org.json.JSONObject;

import BOT.STOT.STOT;
import BOT.Vertex.VertexAIDocument;
import Config.ConfigurationManager;
import Config.SendMail;
import Functions.*;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class OCRBot {

    public static String vertexResponse = "";
    public static String JSON_FILE_PATH = "";
    public static JSONObject jsonObject;
    public static void main(String[] args) throws Exception {
        String full_source_file_path = "";
        String sourceFolderPath = "";
        String targetErrorFolderPath = "";
        String targetFolderPath = "";
        String currentDir = System.getProperty("user.dir");
        java.util.Date currentDate = new Date();
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MMM-yyyy");


        if (args.length > 0) {
            System.out.println("Arguments passed to the program: "+args[0]);
            ConfigurationManager.setPropertyFileName(args);
        } else {
            String [] arr = {"PY","00201","false"}; // ENV, Document Company, Deployment : set true while production, BackendBaseURL
            System.out.println("No arguments were passed to the program.");
            ConfigurationManager.setPropertyFileName(arr);   
        }
        
        if (ConfigurationManager.deployment.equals("true")) {
            sourceFolderPath = ConfigurationManager.sourceFolderPath;
            targetErrorFolderPath = ConfigurationManager.sourceFolderPath + "\\vendor-not-found\\";
            targetFolderPath = ConfigurationManager.sourceFolderPath + "\\Processed\\"  + dateFormat.format(currentDate) + "\\";
            JSON_FILE_PATH = ConfigurationManager.sourceFolderPath + "\\token\\token.json";
        } else {
            sourceFolderPath = currentDir + "\\invoices";
            targetErrorFolderPath = currentDir + "\\invoices\\vendor-not-found\\";
            targetFolderPath = currentDir + "\\invoices\\Processed\\" + dateFormat.format(currentDate) + "\\";
            JSON_FILE_PATH = currentDir+"\\invoices\\token\\token.json";
        }
        jsonObject = OtherFunctions.readJSONObject(JSON_FILE_PATH);
        
        try {

            // Source folder containing the files
            String gate_number = null;


            System.out.println("Deployment : " + ConfigurationManager.deployment);

            // String FolderDateName =targetFolderPath+dateFormat.format(currentDate);
            // System.out.println(FolderDateName);
           
           

            File DateFolderPath = new File(targetFolderPath);

            // Define the date and time format patterns
            SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm:ss a");
            // Format the date and time
            String formattedTime = timeFormat.format(currentDate);

            // Create a File object for the source folder
            File sourceFolder = new File(sourceFolderPath);
            System.err.println(sourceFolder);
            // Check if the source folder exists
            if (!sourceFolder.exists() || !sourceFolder.isDirectory()) {
                System.err.println("Source folder does not exist or is not a directory.");
                return;
            }

            // List files in the source folder
            File[] files = sourceFolder.listFiles();

            if (files == null) {
                System.err.println("Failed to list files in the source folder.");
                return;
            }

            // Loop through the files
            for (File file : files) {
                if (file.isFile() && file.getName().toLowerCase().endsWith(".pdf")) {
                    try {
                        vertexResponse = "";
                        String fileName = file.getName();
                        full_source_file_path = sourceFolderPath + "\\" + fileName;
                        System.out.println("File Name: " + full_source_file_path);


                        JSONObject Supplier_Object = new JSONObject();

                        // JSONArray ocr_data_vision = OCRFunctions.getOCRData(sourceFolderPath + "\\" + fileName);
                        JSONArray ocr_data_vision = new JSONArray();
                        // Supplier_Object = JDEFunctions.getVendorDetails(ocr_data_vision.toString(),ocr_data_vision.getJSONObject(0).optString("description"),full_source_file_path);
                        
                        System.out.println("GSTIN Not found with vision, now fetching with vertex AI.");
                        vertexResponse = VertexAIDocument.VertexAIPostRequest(full_source_file_path).replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                        Supplier_Object = JDEFunctions.getVendorDetails(vertexResponse, vertexResponse,full_source_file_path);
                        System.out.println(Supplier_Object);
                        System.out.println(Supplier_Object.isEmpty());
                        
                        
                        // if (Supplier_Object.isEmpty()||Supplier_Object.optString("AddressBookCode").equals("0")) {
                        //     System.out.println("GSTIN Not found with vision, now fetching with vertex AI.");
                        //     vertexResponse = VertexAIDocument.VertexAIPostRequest(full_source_file_path).replace("\\\"null\\\"", "\\\"\\\"").replace("null", "\\\"\\\"");
                        //     Supplier_Object = JDEFunctions.getVendorDetails(vertexResponse, vertexResponse,full_source_file_path);
                        //     System.out.println(Supplier_Object);
                        // }
                        
                        String vendorCode = Supplier_Object.optString("AddressBookCode");
                        String center = Supplier_Object.optString("CenterValue");
                        String template = Supplier_Object.optString("TemplateID");

                        Path sourceFilePath = file.toPath();
                        if (!Supplier_Object.isEmpty() && !vendorCode.equals("0")) {
                            System.out.println(Supplier_Object.optInt("AddressBookCode"));
                            System.out.println(Supplier_Object.optString("MailingName"));
                            if (!Supplier_Object.has("Error")) {
                                
                         
                                if (Supplier_Object.getString("SupplierType").equalsIgnoreCase("InterCompany")) {
                                    gate_number = STOT.processSTOT(
                                            Supplier_Object.getJSONObject("ShipToObj"), Supplier_Object,
                                            full_source_file_path,
                                            ocr_data_vision.getJSONObject(0).optString("description"));
                                // } else if (center == null || center.trim().isEmpty() || vendorCode == null
                                //         || vendorCode.trim().isEmpty() || template == null || template.trim().isEmpty()) {
                                //     System.out.println("Template Not Found ");
                                //     JSONObject gate_entry_payload = new JSONObject();
                                //     System.out.println(Supplier_Object);
                                //     if (Supplier_Object.has("AddressBookCode")) {
                                //         gate_entry_payload.put("vendor_code", Supplier_Object.getInt("AddressBookCode"));
                                //     }
                                //     gate_entry_payload.put("vendorname", Supplier_Object.optString("MailingName", ""));
                                //     gate_entry_payload.put("in_time", formattedTime);
                                //     gate_entry_payload.put("source", "OCR");
                                //     gate_entry_payload.put("company_code", ConfigurationManager.companyCode);
                                //     gate_entry_payload.put("business_unit", ConfigurationManager.bussinesUnit);
                                //     gate_entry_payload.put("unitName", ConfigurationManager.unitName);
                                //     gate_entry_payload.put("storeId", ConfigurationManager.defaultStore);
                                //     gate_entry_payload.put("error_message", "No Suitable Template Found in Master");
                                //     JSONObject gate_status = new JSONObject();
                                //     gate_status.put("code", 100);
                                //     gate_entry_payload.put("status", gate_status);
                                //     if (ConfigurationManager.deployment.equals("true")) {
                                //         SendMail.send("template-not-found", "Template Not Found",Supplier_Object.getInt("AddressBookCode"),Supplier_Object.getString("MailingName"), true, full_source_file_path);
                                //     }
                                    
                                //     gate_number = APBackendAPICall.postGATEData(gate_entry_payload, full_source_file_path);
                                } else {
                                    System.out.println("Bill Found ");
                                    gate_number = OCR_Sample.processVendorTemplate(ocr_data_vision, vendorCode, template, full_source_file_path, Supplier_Object,Supplier_Object.getJSONObject("BillToObj"),Supplier_Object.getJSONObject("ShipToObj"),vertexResponse);
                                }
                            }else{
                                System.out.println(Supplier_Object.getString("Error"));
                                gate_number = Supplier_Object.getString("Error");
                            }


                            if (gate_number == null) {
                                gate_number = fileName;
                                targetFolderPath = targetFolderPath + "Error\\";
                                File skippedFolder = new File(targetFolderPath);
                                if (!skippedFolder.exists() || !skippedFolder.isDirectory()) {
                                    System.out.println("Created Error Folder For Today's date");
                                    skippedFolder.mkdirs();
                                }
                                if (ConfigurationManager.deployment.equals("true") && ConfigurationManager.env.equals("PD")) {
                                    SendMail.send("Error", "Invoice moved to Error",Supplier_Object.getInt("AddressBookCode"),Supplier_Object.getString("MailingName"), true, full_source_file_path);
                                }
                            }

                            // Create a Path object for the target file
                            String[] parts = gate_number.split(":");
                            System.out.println(parts[0]);
                            if (parts[0].equals("Error")) {
                                gate_number = fileName;
                                targetFolderPath = targetFolderPath + "Error\\";
                                File errorFolder = new File(targetFolderPath);
                                if (!errorFolder.exists() || !errorFolder.isDirectory()) {
                                    System.out.println("Created Error Folder For Today's date");
                                    errorFolder.mkdirs();
                                }
                                if (ConfigurationManager.deployment.equals("true") && ConfigurationManager.env.equals("PD")) {
                                    SendMail.send(parts[0], parts[1], Supplier_Object.optInt("AddressBookCode"),Supplier_Object.optString("MailingName"), true, full_source_file_path);
                                }

                            } else if (gate_number.equals("Duplicate Invoice")) {
                                gate_number = fileName;
                                targetFolderPath = targetFolderPath + "Duplicate_invoice\\";
                                File duplicateFolder = new File(targetFolderPath);
                                if (!duplicateFolder.exists() || !duplicateFolder.isDirectory()) {
                                    System.out.println("Created Duplicate Folder For Today's date");
                                    duplicateFolder.mkdirs();
                                }
                                if (ConfigurationManager.deployment.equals("true") && ConfigurationManager.env.equals("PD")) {
                                    SendMail.send("duplicate-invoice", "Duplicate Invoice Number found!", Supplier_Object.getInt("AddressBookCode"),Supplier_Object.getString("MailingName"), true, full_source_file_path);
                                }
                            } else {
                                gate_number = gate_number + ".pdf";
                            }

                            Path targetFilePath = new File(targetFolderPath, gate_number).toPath();

                            // Move the file to the target folder
                            if (DateFolderPath.exists() || DateFolderPath.isDirectory()) {
                                Files.move(sourceFilePath, targetFilePath, StandardCopyOption.REPLACE_EXISTING);
                                System.out.println("Moved to: " + targetFilePath.toString());
                            } else {
                                System.out.println("Created Folder For Today's date");
                                DateFolderPath.mkdirs();
                                Files.move(sourceFilePath, targetFilePath, StandardCopyOption.REPLACE_EXISTING);
                                System.out.println("Moved to: " + targetFilePath.toString());
                            }

                            targetFolderPath = "";
                            if (ConfigurationManager.deployment.equals("true")) {
                                targetFolderPath = ConfigurationManager.sourceFolderPath + "\\Processed\\"
                                        + dateFormat.format(currentDate) + "\\";
                            } else {
                                targetFolderPath = currentDir + "\\invoices\\Processed\\"
                                        + dateFormat.format(currentDate) + "\\";
                            }

                        } else {
                            gate_number = fileName;
                            Path targetFilePathForError = new File(targetErrorFolderPath, gate_number).toPath();
                            if (ConfigurationManager.deployment.equals("true") && ConfigurationManager.env.equals("PD")) {   
                                SendMail.send("vendor-not-found", "Due to GSTIN ,PAN and CIN not present or clear in Invoice", 0, "", true,full_source_file_path);
                            }
                            Files.move(sourceFilePath, targetFilePathForError, StandardCopyOption.REPLACE_EXISTING);

                        }
                    } catch (IOException e) {
                        System.err.println("Error moving file: " + e.getMessage());

                    }
                }

            }
        } catch (Exception e) {
            System.out.println("Error in main function : " + e);
            boolean renamed = false;
            File newFile = new File("");
            if (e.getMessage().equals("A JSONObject text must begin with '{' at 0 [character 1 line 1]")) {
                LocalDateTime now = LocalDateTime.now();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                String formattedNow = now.format(formatter);
    
                File oldFile = new File(full_source_file_path);
                newFile = new File(sourceFolderPath + "\\" + formattedNow.replaceAll("[^a-zA-Z0-9]", "") + ".pdf");
                renamed = oldFile.renameTo(newFile);
                System.out.println(newFile.getAbsolutePath());
    
                if (renamed) {
                    System.out.println("File renamed successfully");
                } else {
                    System.out.println("Failed to rename file");
                }
                if (ConfigurationManager.deployment.equals("true")) {               
                    // SendMail.send("Bot Down", e.toString(), 0, null, renamed, newFile.getAbsolutePath());
                }
            }else{
                @SuppressWarnings("unused")
                String targetMoveFolder = "";
                if (ConfigurationManager.deployment.equals("true")) {
                    targetMoveFolder = ConfigurationManager.sourceFolderPath+"\\token";
                }else{
                    targetMoveFolder = currentDir+"\\invoices\\token\\";
                }
                
                Path sourcePath = new File(full_source_file_path).toPath();
                Path targetPath = new File(targetMoveFolder, sourcePath.getFileName().toString()).toPath();
                String error_file = jsonObject.getString("error_file");
                if (error_file.equals(full_source_file_path)) {
                    if (ConfigurationManager.deployment.equals("true") && ConfigurationManager.env.equals("PD")) {               
                        SendMail.send("Error Repeated", e.toString()+" : File moved to token check! \n Company code : "+ConfigurationManager.companyCode+"\n ENV : "+ConfigurationManager.env, 0, null, renamed,full_source_file_path);
                    }
                    Files.move(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
                }else{
                    jsonObject.put("error_file", full_source_file_path);
                    try (FileWriter file = new FileWriter(JSON_FILE_PATH)) {
                        file.write(jsonObject.toString());
                        System.out.println("JSON object successfully written to file for error file.");
                    }
                }
            }
           

        }
    }
}
