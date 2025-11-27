package Functions;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import Config.ConfigurationManager;

public class REGEXFunctions {
    public static List<String> extractGSTINs(String ocrText) {
        String gstinPattern = "[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]";

        Pattern pattern = Pattern.compile(gstinPattern);
        Matcher matcher = pattern.matcher(ocrText);
        Set<String> uniqueGSTINs = new HashSet<>();
        while (matcher.find()) {
            if (!matcher.group().contains(ConfigurationManager.plantGSTIN)){
                uniqueGSTINs.add(matcher.group());
            }
        }

        return new ArrayList<>(uniqueGSTINs);
    }

    public static List<String> extractCINNumber(String ocrText) {
        String cinPattern = "([LUu]{1})([0-9]{5})([A-Za-z]{2})([0-9]{4})([A-Za-z]{3})([0-9]{6})";

        Pattern pattern = Pattern.compile(cinPattern);
        Matcher matcher = pattern.matcher(ocrText);
        Set<String> uniqueCINs = new HashSet<>();

        while (matcher.find()) {
            if (!matcher.group().contains("U00374JH1989PLC003264")){
                uniqueCINs.add(matcher.group());
            }
        }

        return new ArrayList<>(uniqueCINs);
    }

    public static List<String> extractPANNumber(String ocrText) {
        String panPattern = "[A-Z]{5}[0-9]{4}[A-Z]{1}";

        Pattern pattern = Pattern.compile(panPattern);
        Matcher matcher = pattern.matcher(ocrText);
        Set<String> uniquePANs = new HashSet<>();

        while (matcher.find()) {
            if (!matcher.group().contains("AABCR3925R")){
                uniquePANs.add(matcher.group());
            }

        }

        return new ArrayList<>(uniquePANs);
    }
    

    // public static List<String> extractRSBVendorCode(String ocrText) {
    //     // String rsbBUPattern = "\\[Shipped From/Place of Supply\\]\\s*Code\\s*(\\d+)";
    //     String rsbBUPattern = "";
    //     Set<String> uniqueRSBBUs = new HashSet<>();
    //     for (int i = 0; i <2; i++) {
    //         if (i==0) {
    //            rsbBUPattern = "\\[Shipped From/Place of Supply\\][\\s\\S]*?Code\\s*:?\\s*(\\d+)";
    //         }else{
    //             rsbBUPattern = "Code:?\\s*(\\d+)\\s*\\[Shipped From/Place of Supply\\]";
    //         }
    
    //         Pattern regexPattern = Pattern.compile(rsbBUPattern);
    //         Matcher matcher = regexPattern.matcher(ocrText);
    //         uniqueRSBBUs = new HashSet<>();
        
    //         while (matcher.find()) {
    //             uniqueRSBBUs.add(matcher.group(1));
    //         }
    //         if (!uniqueRSBBUs.isEmpty()) {
    //             System.out.println(uniqueRSBBUs.iterator().next().length());
    //             if (uniqueRSBBUs.iterator().next().length() <=5) {
    //                 break;
    //             }
    //         }
    //     }
    
    //     return new ArrayList<>(uniqueRSBBUs);
    // }

    public static List<String> extractRSBVendorCode(String ocrText) {
        String[] patterns = {
            "\\[Shipped From/Place of Supply\\][\\s\\S]*?Code\\s*:?\\s*(\\d+)",
            "Code:?\\s*(\\d+)\\s*\\[Shipped From/Place of Supply\\]",
             "Code\\s*:?\\s*(\\d+)\\s*\\.\\s*\\[Shipped From/Place of Supply\\]",
            //  "Code\\s*:?\\s*(\\d{5})"
            // "Code:?\\s*(\\d+)" 
        };
        Set<String> uniqueRSBBUs = new HashSet<>();
        
        for (String rsbBUPattern : patterns) {
            Pattern regexPattern = Pattern.compile(rsbBUPattern);
            Matcher matcher = regexPattern.matcher(ocrText);
            
            while (matcher.find()) {
                if (!matcher.group(1).isEmpty() && matcher.group(1).length() <= 5) {
                    uniqueRSBBUs.add(matcher.group(1));
                }
            }
            
            // If we find any valid codes that are 5 digits or less, we break out of the loop
            if (!uniqueRSBBUs.isEmpty() && uniqueRSBBUs.iterator().next().length() <= 5) {
                break;
            }
        }
        
        return new ArrayList<>(uniqueRSBBUs);
    }
    


    // STOT - Starts
    public static String extractInvoiceNumber(String ocr_scan, String label) {
        String value = null;

        // Pattern pattern = Pattern.compile(label + "\\s+([^\\n]+)");
        Pattern pattern = Pattern.compile(label);
        // Pattern pattern = Pattern.compile("Invoice #\\s*(\\d+)");
        Matcher matcher = pattern.matcher(ocr_scan);

        if (matcher.find()) {
            value = matcher.group(0);
        }

        return value;
    }

    
    public static String extractInvoiceNumber1(String ocr_scan) {
        String[] patterns = {
            "RI Invoice#\\s*\\[Consignor/Consignee Information\\]\\s*(\\d+)",
            "Invoice#\\s*(\\d{6,8})\\s*",
        };

        String invoiceNumber = null;
        for (String rsbBUPattern : patterns) {
            Pattern pattern = Pattern.compile(rsbBUPattern);
            Matcher matcher = pattern.matcher(ocr_scan);
            
            if (matcher.find()) {
                invoiceNumber = matcher.group(1);
                if (invoiceNumber !=null) {
                    break;
                }
            }
        }
        return invoiceNumber;
    }

    public static String extractCustomerPODateValue(String ocr_scan) {
        String poDateValue = null;

        // Pattern for extracting Customer PO/Date value
        Pattern poDatePattern = Pattern.compile("Customer PO/Date\\s+(\\d+\\s+OT)");
        Matcher poDateMatcher = poDatePattern.matcher(ocr_scan);

        if (poDateMatcher.find()) {
            poDateValue = poDateMatcher.group(1);
        }

        return poDateValue;
    }

    // public static String extractCustomerPONumber(String ocr_scan) {
    //     String poNumber = null;
    //     // Pattern for extracting an 8-digit numeric value followed by "OT" with a space
    //     Pattern pattern = Pattern.compile("\\b(\\d{8} OT)\\b");
    //     Matcher matcher = pattern.matcher(ocr_scan);
    //     if (matcher.find()) {
    //         poNumber = matcher.group(1);
    //     }
    //     return poNumber;
    // }

    public static String extractCustomerPONumber(String ocr_scan) {
        String[] patterns = {
            "\\b(\\d{8} OT)\\b",
            "\\b(\\d{8} 0T)\\b",
            "\\b([A-Z0-9]{2}/\\d{8})\\b", 
         
        };

        String poNumber = null;
        for (String rsbBUPattern : patterns) {
            Pattern pattern = Pattern.compile(rsbBUPattern);
            Matcher matcher = pattern.matcher(ocr_scan);
            
            if (matcher.find()) {
                poNumber = matcher.group(1);
                if (poNumber !=null) {
                    break;
                }
            }
        }
        return poNumber;
    }

    public static String extractIRNUsingRegex(String input) {
        String regex = "IRN Number:\\s*([0-9a-f]+)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "";
        }
    }

    public static String extractEwayUsingRegex(String input) {
        String regex = "E-Way Bill No:\\s*([A-Z0-9]+)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "";
        }
    }

    // public static String extractVehicleNumber(String ocr_scan, String label) {
    //     String value = null;

    //     Pattern pattern = Pattern.compile(label + "\\s+([^\\n]+)");

    //     Matcher matcher = pattern.matcher(ocr_scan);

    //     if (matcher.find()) {
    //         value = matcher.group(0);
    //     }

    //     return value;
    // }

    public static String extractVehicleNumber(String input) {
        // Regular expression pattern for Indian vehicle numbers
        input = input.replaceAll("\\s+", "");
        String regex = "(?i)[A-Z]{2}\\d{1,2}[A-Z]{2}\\d{4}";

        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);
        
        if (matcher.find()) {
            String found = matcher.group();
            // Check if the found vehicle number has a length between 10 and 12
            if (found.length() >= 2 && found.length() <= 11) {
                return found;
            }
        }
        
        return null; // No valid vehicle number found
    }
    

    public static String findIGSTRate(String text) {
        Pattern pattern = Pattern.compile("IGST@(\\d+)%");
        Matcher matcher = pattern.matcher(text);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "";
        }
    }

    public static String findCGSTRate(String text) {
        Pattern pattern = Pattern.compile("CGST@(\\d+)%");
        Matcher matcher = pattern.matcher(text);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "";
        }
    }

    public static String extractHSNSACValue(String input) {
        String hsnSACPattern = "HSN / SAC\\s*(99\\d+)";
        Pattern pattern = Pattern.compile(hsnSACPattern);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "HSN/SAC value not found";
        }
    }

    public static String extractHSNSACUsingRegex(String input, String regex) {
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(1);
        } else {
            return "Not found";
        }
    }

    
    // STOT - Ends


    public static String findCINNumber(String input) {
        String regexPattern = "\\b[UL][0-9]{5}[A-Za-z]{2}[0-9]{4}[A-Za-z]{3}[0-9]{6}\\b";

        Pattern pattern = Pattern.compile(regexPattern);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(0);
        } else {
            return null;
        }
    }

    public static String removeSpaces(String input) {
        if (input == null) {
            return null; // Return null if the input is null
        }
        // Use the replaceAll method with a regular expression to remove spaces
        String result = input.replaceAll("\\s+", "");
        return result;
    }

    public static boolean isValidInput(String input) {
        // Check if the input string is empty or consists of only spaces
        return input != null && !input.trim().isEmpty();
    }
    
    public static float parseStringToFloat(String input) throws ParseException {
        try {
            if (isValidInput(input)) {
                DecimalFormat decimalFormat = (DecimalFormat) DecimalFormat.getInstance(Locale.US);
                decimalFormat.setParseBigDecimal(true);
                Number number = decimalFormat.parse(input.replace(",", ""));
                return number.floatValue();
            } else {
                // If the input is blank or contains only spaces, return 0
                return 0.0f;
            }
        } catch (Exception e) {
            return 0.0f;
        }
    }

    public static String extractInvoiceType(String input) {
        Pattern pattern = Pattern.compile("\\b(\\w{1,4}) INVOICE\\b");
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group(1) + " INVOICE";
        }

        return null;
    }

    
   

    public static String extractDcNumber(String input) {
        Pattern pattern = Pattern.compile("23\\d{6}");
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            return matcher.group();
        }

        return null;
    }


    
    public static String getGSTIN_Number(String gstin_number) {
        String inputString = gstin_number;
        // Define the regular expression pattern
        Pattern pattern = Pattern.compile("\\b\\d{2}[A-Z][A-Z0-9]{12}\\b");

        // Create a Matcher object and apply the pattern to the input string
        Matcher matcher = pattern.matcher(inputString);

        if (matcher.find()) {
            String matchedString = matcher.group(0);
            return matchedString;
        } else {
            return null;
        }
    }

    public static String cleanString(String input) {
        // Replace special characters, blanks, commas, and other unwanted strings
        String cleaned = input
                .replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}]", " ") // Replace non-alphanumeric characters with space
                .replaceAll("\\s+", " ") // Replace multiple spaces with a single space
                .trim(); // Trim leading and trailing spaces

        return cleaned;
    }

    public static String[] findAllGSTINPatternMatches(String input, String regexPattern) {
        Set<String> uniqueMatches = new HashSet<>();
        Pattern pattern = Pattern.compile(regexPattern);
        Matcher matcher = pattern.matcher(input);
        while (matcher.find()) {
            uniqueMatches.add(matcher.group(0));
        }

        return uniqueMatches.toArray(new String[0]);
    }

    public static long convertToNumber(String input) {
        // Remove commas and non-numeric characters
        String numericString = input.replaceAll("[^\\d]", "").replaceAll(",", "");

        if (numericString.isEmpty()) {
            return 0;
        }

        try {
            return Long.parseLong(numericString);
        } catch (NumberFormatException e) {
            return 0; // Return 0 or another default value for invalid cases
        }
    }

    public static String[] splitString(String input) {
        // Split using a regular expression that matches "-" or "/" or whitespace
        return input.split("[-/\\s]+");
    }

        


    public static boolean isValidNumber(String str) {
        try {
            Long.parseLong(str); // Change to Integer.parseInt if needed
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }







    
}
