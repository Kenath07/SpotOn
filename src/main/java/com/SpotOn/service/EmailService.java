package com.SpotOn.service;

import com.SpotOn.model.DiscountCoupon;
import com.SpotOn.model.Payment;
import com.SpotOn.model.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.name:SpotOn}")
    private String appName;

    @Value("${app.url:http://localhost:8080}")
    private String appUrl;

    @Value("${app.support.email:support@SpotOn.com}")
    private String supportEmail;

    // =======================================================================
    // PUBLIC EMAIL SENDING METHODS
    // =======================================================================

    /**
     * Send welcome email to new user (Registration)
     */
    public void sendWelcomeEmail(User user) {
        logger.info("🚀 Starting welcome email send process for user: {}", user.getEmail());
        
        try {
            // Validate user data
            if (user == null || user.getEmail() == null || user.getEmail().trim().isEmpty()) {
                logger.error("❌ Cannot send email: User or email is null/empty");
                throw new IllegalArgumentException("User or email cannot be null/empty");
            }

            logger.info("📧 Creating MIME message for: {}", user.getEmail());
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Set email properties
            helper.setFrom(fromEmail, appName + " Team");
            helper.setTo(user.getEmail());
            helper.setSubject("🎉 Welcome to " + appName + " - Your Smart Parking Journey Begins!");

            // Create and set HTML content
            String htmlContent = createWelcomeEmailTemplate(user);
            helper.setText(htmlContent, true);

            logger.info("📤 Sending email to: {} from: {}", user.getEmail(), fromEmail);
            
            // Send the email
            mailSender.send(message);
            
            logger.info("✅ Welcome email sent successfully to: {} (User: {})", 
                       user.getEmail(), user.getUsername());
            
        } catch (MessagingException e) {
            logger.error("❌ MessagingException while sending welcome email to: {} - Error: {}", 
                        user.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send welcome email due to messaging error: " + e.getMessage(), e);
            
        } catch (Exception e) {
            logger.error("❌ Unexpected error while sending welcome email to: {} - Error: {}", 
                        user.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send welcome email: " + e.getMessage(), e);
        }
    }

    /**
     * Safe version of welcome email that doesn't throw exceptions
     */
    public boolean sendWelcomeEmailSafe(User user) {
        try {
            sendWelcomeEmail(user);
            return true;
        } catch (Exception e) {
            logger.warn("⚠️ Failed to send welcome email to: {} - Error: {}", 
                       user.getEmail(), e.getMessage());
            return false;
        }
    }

    /**
     * Send payment confirmation email
     */
    public void sendPaymentConfirmationEmail(Payment payment) {
        logger.info("Sending payment confirmation email for payment: {}", payment.getTransactionId());
        
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, appName + " Team");
            helper.setTo(payment.getUser().getEmail());
            helper.setSubject("Payment Confirmation - " + payment.getTransactionId());

            String htmlContent = createPaymentConfirmationTemplate(payment);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            
            logger.info("Payment confirmation email sent successfully to: {}", payment.getUser().getEmail());
            
        } catch (Exception e) {
            logger.error("Failed to send payment confirmation email: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to send payment confirmation email: " + e.getMessage(), e);
        }
    }
    
    /**
     * Send refund notification email
     */
    public void sendRefundNotificationEmail(Payment payment) {
        logger.info("Sending refund notification email for payment: {}", payment.getTransactionId());
        
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, appName + " Team");
            helper.setTo(payment.getUser().getEmail());
            helper.setSubject("Refund Processed - " + payment.getTransactionId());

            String htmlContent = createRefundNotificationTemplate(payment);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            
            logger.info("Refund notification email sent successfully to: {}", payment.getUser().getEmail());
            
        } catch (Exception e) {
            logger.error("Failed to send refund notification email: {}", e.getMessage(), e);
        }
    }
    
    /**
     * Send discount code email to all users
     */
    public void sendDiscountCodeEmail(DiscountCoupon coupon, List<User> users) {
        logger.info("Sending discount code email for coupon: {} to {} users", coupon.getCouponCode(), users.size());
        
        for (User user : users) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

                helper.setFrom(fromEmail, appName + " Team");
                helper.setTo(user.getEmail());
                helper.setSubject("🎉 New Discount Code Available - " + coupon.getCouponCode());

                String htmlContent = createDiscountCodeTemplate(coupon, user);
                helper.setText(htmlContent, true);

                mailSender.send(message);
                
            } catch (Exception e) {
                logger.error("Failed to send discount code email to {}: {}", user.getEmail(), e.getMessage());
            }
        }
        
        logger.info("Discount code emails sent to all users");
    }

    /**
     * Generic method to send any type of email - for future use
     */
    public void sendGenericEmail(String to, String subject, String htmlContent) {
        logger.info("Sending generic email to: {} with subject: {}", to, subject);
        
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, appName + " Team");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            
            logger.info("Generic email sent successfully to: {}", to);
            
        } catch (Exception e) {
            logger.error("Failed to send generic email to {}: {}", to, e.getMessage(), e);
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }

    // =======================================================================
    // PRIVATE TEMPLATE CREATION METHODS
    // =======================================================================

    /**
     * Create welcome email HTML template
     */
    private String createWelcomeEmailTemplate(User user) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Welcome to %s</title>
                <style>
                    * {
                        margin: 0;
                        padding: 0;
                        box-sizing: border-box;
                    }
                    body {
                        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        line-height: 1.6;
                        color: #333;
                        background-color: #f5f7fa;
                    }
                    .container {
                        max-width: 600px;
                        margin: 0 auto;
                        background-color: #ffffff;
                        box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
                        border-radius: 12px;
                        overflow: hidden;
                    }
                    .header {
                        background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                        color: white;
                        padding: 40px 30px;
                        text-align: center;
                        position: relative;
                    }
                    .logo {
                        font-size: 3rem;
                        margin-bottom: 10px;
                        position: relative;
                        z-index: 1;
                    }
                    .welcome-title {
                        font-size: 2.2rem;
                        margin: 0;
                        font-weight: 600;
                        position: relative;
                        z-index: 1;
                    }
                    .subtitle {
                        margin: 10px 0 0 0;
                        opacity: 0.9;
                        font-size: 1.1rem;
                        position: relative;
                        z-index: 1;
                    }
                    .content {
                        padding: 40px 30px;
                    }
                    .greeting {
                        font-size: 1.4rem;
                        margin-bottom: 20px;
                        color: #2d3748;
                        font-weight: 500;
                    }
                    .intro-text {
                        font-size: 1.1rem;
                        margin-bottom: 30px;
                        color: #4a5568;
                        line-height: 1.7;
                    }
                    .user-info {
                        background: linear-gradient(135deg, #f7fafc 0%%, #edf2f7 100%%);
                        padding: 25px;
                        border-radius: 12px;
                        margin: 30px 0;
                        border-left: 4px solid #667eea;
                        box-shadow: 0 2px 8px rgba(102, 126, 234, 0.1);
                    }
                    .user-info h3 {
                        color: #2d3748;
                        margin-bottom: 15px;
                        font-size: 1.2rem;
                    }
                    .user-info p {
                        margin: 8px 0;
                        color: #4a5568;
                        font-size: 1rem;
                    }
                    .btn {
                        display: inline-block;
                        background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                        color: white;
                        padding: 15px 35px;
                        text-decoration: none;
                        border-radius: 30px;
                        font-weight: 600;
                        font-size: 1.1rem;
                        margin: 15px 0;
                        transition: all 0.3s ease;
                        box-shadow: 0 6px 20px rgba(102, 126, 234, 0.3);
                    }
                    .footer {
                        background-color: #2d3748;
                        color: #cbd5e0;
                        text-align: center;
                        padding: 30px;
                    }
                    .footer p {
                        margin: 5px 0;
                        font-size: 0.9rem;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <div class="logo">🚗</div>
                        <h1 class="welcome-title">%s</h1>
                        <p class="subtitle">Smart Parking Made Simple</p>
                    </div>
                    
                    <div class="content">
                        <div class="greeting">Welcome aboard, %s! 🎉</div>
                        
                        <p class="intro-text">
                            We're absolutely thrilled to have you join the %s community! Your account has been successfully created and you're all set to start your smart parking journey with us.
                        </p>
                        
                        <div class="user-info">
                            <h3>✅ Your Account Details</h3>
                            <p><strong>Name:</strong> %s</p>
                            <p><strong>Username:</strong> %s</p>
                            <p><strong>Email:</strong> %s</p>
                            <p><strong>Phone:</strong> %s</p>
                        </div>
                        
                        <div style="text-align: center; margin: 30px 0;">
                            <a href="%s" class="btn">Start Parking Smart →</a>
                        </div>
                        
                        <p style="text-align: center; margin-top: 30px; color: #4a5568;">
                            Need help? Contact us at <strong>%s</strong>
                        </p>
                    </div>
                    
                    <div class="footer">
                        <p><strong>%s Team</strong></p>
                        <p>© 2024 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                appName, appName, user.getFullName(), appName,
                user.getFullName(), user.getUsername(), user.getEmail(), user.getPhoneNumber(),
                appUrl, supportEmail, appName, appName
            );
    }

    /**
     * Create payment confirmation email template
     */
    private String createPaymentConfirmationTemplate(Payment payment) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>Payment Confirmation</title>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: linear-gradient(135deg, #28a745, #20c997); color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                    .content { background: #f8f9fa; padding: 30px; border-radius: 0 0 10px 10px; }
                    .payment-details { background: white; padding: 20px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #28a745; }
                    .amount { font-size: 24px; font-weight: bold; color: #28a745; }
                    .discount { color: #dc3545; font-weight: bold; }
                    .success-icon { font-size: 48px; margin-bottom: 10px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <div class="success-icon">✅</div>
                        <h1>Payment Successful!</h1>
                        <p>Your parking payment has been processed</p>
                    </div>
                    
                    <div class="content">
                        <p>Dear %s,</p>
                        
                        <p>We're pleased to confirm that your payment for parking reservation has been successfully processed.</p>
                        
                        <div class="payment-details">
                            <h3>Payment Details</h3>
                            <table style="width: 100%%; border-collapse: collapse;">
                                <tr><td><strong>Transaction ID:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Reservation:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Payment Method:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Total Amount:</strong></td><td>LKR %s</td></tr>
                                %s
                                <tr><td><strong>Final Amount Paid:</strong></td><td class="amount">LKR %s</td></tr>
                                <tr><td><strong>Payment Date:</strong></td><td>%s</td></tr>
                            </table>
                        </div>
                        
                        <p>Thank you for using %s for your parking needs. If you have any questions, please contact our support team at %s.</p>
                        
                        <p>Best regards,<br>The %s Team</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                payment.getUser().getFullName(),
                payment.getTransactionId() != null ? payment.getTransactionId() : "N/A",
                payment.getReservation().getReservationCode(),
                payment.getPaymentMethod().getDisplayName(),
                payment.getTotalAmount(),
                payment.getDiscountAmount() != null && payment.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0 ? 
                    "<tr><td><strong>Discount Applied:</strong></td><td class=\"discount\">- LKR " + payment.getDiscountAmount() + " (" + payment.getDiscountCodeUsed() + ")</td></tr>" : "",
                payment.getFinalAmount(),
                payment.getCreatedAt(),
                appName,
                supportEmail,
                appName
            );
    }
    
    /**
     * Create refund notification email template
     */
    private String createRefundNotificationTemplate(Payment payment) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>Refund Notification</title>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: linear-gradient(135deg, #17a2b8, #007bff); color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                    .content { background: #f8f9fa; padding: 30px; border-radius: 0 0 10px 10px; }
                    .refund-details { background: white; padding: 20px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #17a2b8; }
                    .amount { font-size: 24px; font-weight: bold; color: #17a2b8; }
                    .refund-icon { font-size: 48px; margin-bottom: 10px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <div class="refund-icon">💰</div>
                        <h1>Refund Processed</h1>
                        <p>Your refund has been initiated</p>
                    </div>
                    
                    <div class="content">
                        <p>Dear %s,</p>
                        
                        <p>We have processed your refund request for the following payment:</p>
                        
                        <div class="refund-details">
                            <h3>Refund Details</h3>
                            <table style="width: 100%%; border-collapse: collapse;">
                                <tr><td><strong>Transaction ID:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Reservation:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Refund Amount:</strong></td><td class="amount">LKR %s</td></tr>
                                <tr><td><strong>Refund Date:</strong></td><td>%s</td></tr>
                            </table>
                        </div>
                        
                        <p>The refund will be credited to your original payment method within 3-5 business days.</p>
                        
                        <p>If you have any questions about this refund, please contact our support team at %s.</p>
                        
                        <p>Best regards,<br>The %s Team</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                payment.getUser().getFullName(),
                payment.getTransactionId() != null ? payment.getTransactionId() : "N/A",
                payment.getReservation().getReservationCode(),
                payment.getFinalAmount(),
                payment.getUpdatedAt(),
                supportEmail,
                appName
            );
    }
    
    /**
     * Create discount code email template
     */
    private String createDiscountCodeTemplate(DiscountCoupon coupon, User user) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>New Discount Code</title>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: linear-gradient(135deg, #ffc107, #fd7e14); color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }
                    .content { background: #f8f9fa; padding: 30px; border-radius: 0 0 10px 10px; }
                    .coupon-code { background: white; padding: 30px; text-align: center; border-radius: 8px; margin: 20px 0; border: 2px dashed #ffc107; }
                    .code { font-size: 32px; font-weight: bold; color: #ffc107; letter-spacing: 2px; margin: 10px 0; }
                    .discount-details { background: white; padding: 20px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #ffc107; }
                    .discount-icon { font-size: 48px; margin-bottom: 10px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <div class="discount-icon">🎁</div>
                        <h1>Exclusive Discount Code!</h1>
                        <p>Save on your next parking payment</p>
                    </div>
                    
                    <div class="content">
                        <p>Dear %s,</p>
                        
                        <p>Great news! We have a special discount just for you. Use the code below to save on your next parking payment:</p>
                        
                        <div class="coupon-code">
                            <p>Your Discount Code:</p>
                            <div class="code">%s</div>
                            <p><strong>%s OFF</strong></p>
                        </div>
                        
                        <div class="discount-details">
                            <h3>Discount Details</h3>
                            <table style="width: 100%%; border-collapse: collapse;">
                                <tr><td><strong>Discount:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Description:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Valid From:</strong></td><td>%s</td></tr>
                                <tr><td><strong>Valid Until:</strong></td><td>%s</td></tr>
                            </table>
                        </div>
                        
                        <p><strong>How to use:</strong></p>
                        <ol>
                            <li>Complete your parking session</li>
                            <li>Proceed to payment</li>
                            <li>Enter the discount code: <strong>%s</strong></li>
                            <li>Enjoy your savings!</li>
                        </ol>
                        
                        <p>Don't wait too long - this offer is valid for a limited time!</p>
                        
                        <p>Happy parking and happy savings!<br>The %s Team</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                user.getFullName(),
                coupon.getCouponCode(),
                coupon.getDiscountType() == DiscountCoupon.DiscountType.PERCENTAGE ? 
                    coupon.getDiscountValue() + "%" : "LKR " + coupon.getDiscountValue(),
                coupon.getDiscountType() == DiscountCoupon.DiscountType.PERCENTAGE ? 
                    coupon.getDiscountValue() + "%" : "LKR " + coupon.getDiscountValue(),
                coupon.getDescription() != null ? coupon.getDescription() : "Special discount for valued customers",
                coupon.getValidFrom(),
                coupon.getValidUntil(),
                coupon.getCouponCode(),
                appName
            );
    }

    /**
     * Send loyalty points notification email
     */
    public void sendLoyaltyPointsNotification(User user, Long points) {
        logger.info("🎁 Starting loyalty points email send for user: {}", user.getEmail());
        
        try {
            if (user == null || user.getEmail() == null || user.getEmail().trim().isEmpty()) {
                logger.error("❌ Cannot send email: User or email is null/empty");
                throw new IllegalArgumentException("User or email cannot be null/empty");
            }

            logger.info("📧 Creating MIME message for loyalty points to: {}", user.getEmail());
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, appName + " Loyalty Team");
            helper.setTo(user.getEmail());
            helper.setSubject("🎉 You've Earned Loyalty Points - " + points + " Points!");

            String htmlContent = createLoyaltyPointsEmailTemplate(user, points);
            helper.setText(htmlContent, true);

            logger.info("📤 Sending loyalty points email to: {}", user.getEmail());
            mailSender.send(message);
            
            logger.info("✅ Loyalty points email sent successfully to: {} - {} points awarded", 
                       user.getEmail(), points);
            
        } catch (MessagingException e) {
            logger.error("❌ MessagingException while sending loyalty email to: {} - Error: {}", 
                        user.getEmail(), e.getMessage(), e);
        } catch (Exception e) {
            logger.error("❌ Unexpected error while sending loyalty email to: {} - Error: {}", 
                        user.getEmail(), e.getMessage(), e);
        }
    }

    /**
     * Create loyalty points email template
     */
    private String createLoyaltyPointsEmailTemplate(User user, Long points) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: Arial, sans-serif; color: #333; line-height: 1.6; }
                    .container { max-width: 600px; margin: 0 auto; background-color: #f5f5f5; padding: 20px; border-radius: 8px; }
                    .header { background-color: #007bff; color: white; padding: 20px; text-align: center; border-radius: 8px 8px 0 0; }
                    .content { background-color: white; padding: 30px; border-radius: 0 0 8px 8px; }
                    .points-box { background: linear-gradient(135deg, #28a745 0%%, #20c997 100%%); color: white; padding: 30px; 
                                   text-align: center; border-radius: 8px; margin: 20px 0; font-size: 2em; font-weight: bold; }
                    .footer { text-align: center; color: #666; font-size: 0.9em; margin-top: 20px; }
                    .button { display: inline-block; background-color: #28a745; color: white; padding: 12px 30px; 
                              text-decoration: none; border-radius: 5px; margin-top: 20px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🎁 Loyalty Points Earned!</h1>
                    </div>
                    <div class="content">
                        <p>Dear <strong>%s</strong>,</p>
                        
                        <p>Great news! You have just received loyalty points from %s!</p>
                        
                        <div class="points-box">
                            ⭐ %d Points Added
                        </div>
                        
                        <p>You can now use these points to get discounts on your parking fees. Here's how:</p>
                        
                        <ol>
                            <li>Log in to your SpotOn account</li>
                            <li>Go to your dashboard to view your loyalty points</li>
                            <li>When making a payment, you can use your points as a discount</li>
                            <li>5 points = 1 parking discount credit</li>
                        </ol>
                        
                        <p><strong>Your Benefits:</strong></p>
                        <ul>
                            <li>✓ Exclusive rewards for loyal customers</li>
                            <li>✓ Points never expire</li>
                            <li>✓ Easy to track and manage</li>
                            <li>✓ Redeem anytime during checkout</li>
                        </ul>
                        
                        <p>Thank you for being a valued customer of %s. We appreciate your loyalty!</p>
                        
                        <a href="%s/dashboard" class="button">View Your Points</a>
                        
                        <div class="footer">
                            <p>If you have any questions, please don't hesitate to contact our support team at %s</p>
                            <p>© 2024 %s. All rights reserved.</p>
                        </div>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                user.getFullName(),
                appName,
                points,
                appName,
                appUrl,
                supportEmail,
                appName
            );
    }
}