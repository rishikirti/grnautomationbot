package Config;

import java.util.Properties;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.activation.DataHandler;
import javax.activation.DataSource;
import javax.activation.FileDataSource;

public class SendMail {

    public static void send(String subject, String msg, int vendorCode, String vendorName, boolean isFileRename,String filePath) {
        // Email properties
        System.out.println(ConfigurationManager.emailPassword);
        String from = ConfigurationManager.email;
        final String username = ConfigurationManager.email; // your Outlook email
        final String password = ConfigurationManager.emailPassword; // your Outlook password

        // Define recipient arrays
        String[] toRecipients;
        String[] ccRecipients;

        if (ConfigurationManager.companyCode.equals("00201")) {
            
            // Change recipients based on the subject
            if (subject.equals("Error") || subject.equals("vendor-not-found") || subject.equals("duplicate-invoice")) {
                toRecipients = new String[] { "Vipin.das@rsbglobal.com","neha.mishra@rsbglobal.com", "antim.kumari@rsbglobal.com", "subhasish.das@rsbglobal.com"};
                ccRecipients = new String[] { "aditya.chauhan@kirtitec.com","shubham.nagar@kirtitec.com", "shashi.rai@kirtitec.com","piyush.koley@kirtitec.com", "ashish.kumar@kirtitec.com" };
            } else if (subject.equals("template-not-found")) {
                toRecipients = new String[] { "Vipin.das@rsbglobal.com", "neha.mishra@rsbglobal.com","antim.kumari@rsbglobal.com"};
                ccRecipients = new String[] { "shubham.nagar@kirtitec.com","shashi.rai@kirtitec.com","piyush.koley@kirtitec.com", "ashish.kumar@kirtitec.com" };
            } else {
                toRecipients = new String[] { "shubham.nagar@kirtitec.com" };
                ccRecipients = new String[] { "shashi.rai@kirtitec.com","piyush.koley@kirtitec.com", "ashish.kumar@kirtitec.com"  };
            }
        }else {
            if (subject.equals("Error") || subject.equals("vendor-not-found") || subject.equals("duplicate-invoice")) {
                toRecipients = new String[] { "asish.pusti@rsbglobal.com"};
                ccRecipients = new String[] {"shashi.rai@kirtitec.com","piyush.koley@kirtitec.com", "ashish.kumar@kirtitec.com" };
            } else if (subject.equals("template-not-found")) {
                toRecipients = new String[] { "asish.pusti@rsbglobal.com"};
                ccRecipients = new String[] { "shubham.nagar@kirtitec.com","ashish.kumar@kirtitec.com" };
            } else {
                toRecipients = new String[] { "shubham.nagar@kirtitec.com" };
                ccRecipients = new String[] { "shashi.rai@kirtitec.com","piyush.koley@kirtitec.com", "ashish.kumar@kirtitec.com"  };
            }
        }


        // SMTP server information
        String host = "smtp.office365.com";

        // Setup mail server properties
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", "587");

        // Get the Session object
        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        try {
            // Create a default MimeMessage object
            Message message = new MimeMessage(session);

            // Set From: header field
            message.setFrom(new InternetAddress(from));

            // Set To: header field
            InternetAddress[] toAddresses = new InternetAddress[toRecipients.length];
            for (int i = 0; i < toRecipients.length; i++) {
                toAddresses[i] = new InternetAddress(toRecipients[i]);
            }
            message.setRecipients(Message.RecipientType.TO, toAddresses);

            // Set Cc: header field
            if (ccRecipients != null && ccRecipients.length > 0) {
                InternetAddress[] ccAddresses = new InternetAddress[ccRecipients.length];
                for (int i = 0; i < ccRecipients.length; i++) {
                    ccAddresses[i] = new InternetAddress(ccRecipients[i]);
                }
                message.setRecipients(Message.RecipientType.CC, ccAddresses);
            }

            // Set Subject: header field
            if (subject.equals("Error")) {
                message.setSubject("Invoice moved to Error Folder!");
            } else if (subject.equals("vendor-not-found")) {
                message.setSubject("Vendor not found!");
            } else if (subject.equals("duplicate-invoice")) {
                message.setSubject("Duplicate Invoice!");
            } else if (subject.equals("template-not-found")) {
                message.setSubject("Template Not Found!");
            } else if (subject.equals("Bot Down")) {
                message.setSubject("Bot Down!");
            }else if (subject.equals("Error Repeated")) {
                message.setSubject("Error Repeated!");
            }else{
                message.setSubject(subject);
            }

            // Create the message body part with HTML content
            MimeBodyPart messageBodyPart = new MimeBodyPart();
            String htmlContent;
            if (subject.equals("Error")) {
                htmlContent = "<html><body>" +
                        "<p style='color:red;'>Dear Team,</p>" +
                        "<p>One Invoice moved to Error folder</p>" +
                        "<p><strong>Error Message:</strong> " + msg + "</p>" +
                        "<p><strong>Vendor Code:</strong> " + vendorCode + "</p>" +
                        "<p><strong>Vendor Name:</strong> " + vendorName + "</p>" +
                        "<p>Please check Error Folder.</p>" +
                        "<p>Regards, <br>Ap Automation Team</p>" +
                        "</body></html>";
            } else if (subject.equals("duplicate-invoice")) {
                htmlContent = "<html><body>" +
                        "<p style='color:red;'>Dear Team,</p>" +
                        "<p>One Invoice moved to Duplicate_Invoice folder</p>" +
                        "<p><strong>Error Message:</strong> " + msg + "</p>" +
                        "<p><strong>Vendor Code:</strong> " + vendorCode + "</p>" +
                        "<p><strong>Vendor Name:</strong> " + vendorName + "</p>" +
                        "<p>Please check Duplicate_Invoice Folder.</p>" +
                        "<p>Regards, <br>Ap Automation Team</p>" +
                        "</body></html>";
            } else if (subject.equals("template-not-found")) {
                htmlContent = "<html><body>" +
                        "<p style='color:red;'>Dear Team,</p>" +
                        "<p>Please find the attachment</p>" +
                        "<p><strong>Error Message:</strong> " + msg + "</p>" +
                        "<p><strong>Vendor Code:</strong> " + vendorCode + "</p>" +
                        "<p><strong>Vendor Name:</strong> " + vendorName + "</p>" +
                        "<p>Regards, <br>Ap Automation Team</p>" +
                        "</body></html>";
            } else if (subject.equals("vendor-not-found")) {
                htmlContent = "<html><body>" +
                        "<p style='color:red;'>Dear Team,</p>" +
                        "<p>One Invoice moved to vendor-not-found folder</p>" +
                        "<p><strong>Error Message:</strong> " + msg + "</p>" +
                        "<p>Please vendor-not-found Folder.</p>" +
                        "<p>Regards, <br>Ap Automation Team</p>" +
                        "</body></html>";
            } else {
                htmlContent = "<html><body>" +
                        "<p style='color:blue;'>Dear Admin,</p>" +
                        "<p>Message: " + msg + "</p>" +
                        "<p><strong>File Renamed:</strong> " + isFileRename + "</p>" +
                        "<p>Please check the Bot is Down.</p>" +
                        "<p>Regards, <br>Ap Automation Team</p>" +
                        "</body></html>";
            }
            messageBodyPart.setContent(htmlContent, "text/html");

            // Create a multipart message for attachment
            MimeMultipart multipart = new MimeMultipart();

            // Set text message part
            multipart.addBodyPart(messageBodyPart);

            // Part two is the attachment
            if (filePath != null && !filePath.isEmpty()) {
                MimeBodyPart attachmentPart = new MimeBodyPart();
                DataSource source = new FileDataSource(filePath);
                attachmentPart.setDataHandler(new DataHandler(source));
                attachmentPart.setFileName(filePath.substring(filePath.lastIndexOf("/") + 1)); // Extract file name from
                                                                                               // // path
                multipart.addBodyPart(attachmentPart);
            }

            // Send the complete message parts
            message.setContent(multipart);

            // Send message
            Transport.send(message);

            System.out.println("Sent message successfully....");

        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
    }
}
