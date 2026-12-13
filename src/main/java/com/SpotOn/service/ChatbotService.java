package com.SpotOn.service;

import com.SpotOn.model.ChatbotMessage;
import com.SpotOn.model.Reservation;
import com.SpotOn.model.User;
import com.SpotOn.model.ParkingSlot;
import com.SpotOn.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class ChatbotService {
    
    @Autowired
    private ChatbotMessageRepository chatbotMessageRepository;
    
    @Autowired
    private ReservationRepository reservationRepository;
    
    @Autowired
    private ParkingSlotRepository parkingSlotRepository;
    
    @Autowired
    private ParkingLotRepository parkingLotRepository;
    
    @Autowired
    private LoyaltyManagerService loyaltyManagerService;
    
    // Knowledge base with all Q&A pairs
    private static final Map<String, Map<String, String>> KNOWLEDGE_BASE = new LinkedHashMap<>();
    
    static {
        // BOOKING & RESERVATIONS
        Map<String, String> booking = new LinkedHashMap<>();
        booking.put("how to make a reservation", 
            "To make a parking reservation:\n1. Click 'Quick Reserve' on the dashboard\n2. Select a parking lot and available slot\n3. Choose your date and time\n4. Add your vehicle\n5. Confirm the booking\n6. Proceed to payment\n\nYou'll receive a confirmation with your reservation code and QR code.");
        
        booking.put("available parking slots",
            "You can view all available parking slots in real-time on our dashboard. Available slots are shown in green. We currently have slots in multiple sections (Standard and VIP). Click on 'New Reservation' to see detailed availability.");
        
        booking.put("how much cost to park",
            "Our hourly parking rates are:\n• Standard Slots: LKR 50/hour\n• VIP Slots: LKR 100/hour\n\nMinimum parking duration is 1 hour. Prices may vary by location. You'll see the exact cost before confirming your reservation.");
        
        booking.put("how far advance book",
            "You can book parking slots up to 30 days in advance. This allows you to plan your parking needs ahead of time. Bookings within the next 24 hours are also available if slots are open.");
        
        booking.put("cancel reservation",
            "To cancel your reservation:\n1. Go to 'My Reservations'\n2. Find the reservation you want to cancel\n3. Click 'Cancel Booking'\n4. Confirm the cancellation\n\nNote: You can only cancel PENDING or CONFIRMED reservations. Cancellations may have refund policies.");
        
        booking.put("extend parking time",
            "To extend your parking time:\n1. Go to your active reservation\n2. Click 'Extend Time'\n3. Select the additional duration\n4. Review the extra charges\n5. Complete payment\n\nYour slot will automatically be extended if available.");
        
        booking.put("check reservation status",
            "To check your reservation status:\n1. Click 'Reservations' in the menu\n2. View your active and past reservations\n3. Click on any reservation to see full details including status, QR code, and payment info\n\nStatuses: PENDING → CONFIRMED → IN_PROGRESS → COMPLETED");
        
        booking.put("vip parking spaces",
            "Yes, we offer premium VIP parking spaces! VIP benefits include:\n• Priority location selection\n• Well-lit and monitored areas\n• Concierge services\n• Higher rate (LKR 100/hour)\n\nYou can filter for VIP slots when making a reservation.");
        
        booking.put("minimum parking duration",
            "The minimum parking duration is 1 hour. Even if you only park for 30 minutes, you'll be charged for 1 full hour. After that, billing is hourly.");
        
        booking.put("change reserved parking slot",
            "To change your parking slot:\n1. Go to your CONFIRMED reservation\n2. Click 'Change Slot'\n3. Select a new available slot\n4. If the price differs, you'll need to adjust payment\n5. Confirm the change\n\nNote: You can only change before your reservation starts.");
        
        KNOWLEDGE_BASE.put("Booking & Reservations", booking);
        
        // PARKING LOT & LOCATION INFO
        Map<String, String> location = new LinkedHashMap<>();
        location.put("parking lots available",
            "We have 3 active parking lots:\n1. Downtown Parking Complex - 89 slots\n2. Mall Parking Center - 95 slots\n3. Airport Parking Hub - 63 slots\n\nEach location has real-time availability shown on the dashboard.");
        
        location.put("how many parking spaces",
            "We have a total capacity of 247 parking slots across all locations. Currently available slots are displayed on your dashboard with real-time updates.");
        
        location.put("capacity level 2",
            "Each of our parking lots has multiple levels with varying capacities. Check the dashboard to see current capacity and availability for each level and section.");
        
        location.put("accessible parking",
            "Yes, we provide accessible parking spaces for persons with disabilities at all our locations. Please mention your accessibility needs when making a reservation, and our support team will assist you.");
        
        location.put("nearest parking lot",
            "To find your nearest parking lot:\n1. Go to 'Find Parking' section\n2. Allow location access\n3. View nearby lots sorted by distance\n\nAlternatively, check the map view to see all parking lot locations around you.");
        
        location.put("parking sections",
            "Our parking lots have different sections:\n• Standard Slots - Regular parking spaces (LKR 50/hour)\n• VIP Slots - Premium spaces with extra services (LKR 100/hour)\n• Accessible Slots - For persons with disabilities\n• Compact Slots - For smaller vehicles\n\nChoose based on your preference when booking.");
        
        location.put("covered parking",
            "Yes, most of our parking lots offer covered parking areas. When viewing available slots, you'll see indicators showing whether a slot is covered or open-air. VIP sections are typically covered.");
        
        KNOWLEDGE_BASE.put("Parking Lot & Location Info", location);
        
        // PRICING & PAYMENT
        Map<String, String> pricing = new LinkedHashMap<>();
        pricing.put("hourly parking rate",
            "Our hourly parking rates are:\n• Standard Slots: LKR 50/hour\n• VIP Slots: LKR 100/hour\n\nPrices are fixed and displayed before you confirm your reservation. Additional charges may apply for extensions.");
        
        pricing.put("offers discounts",
            "Yes! We offer several discounts:\n• Loyalty Program: Earn points with every booking (1 point = 1 booking)\n• Discount Coupons: Exclusive codes for special offers\n• Monthly Passes: Subscribe for unlimited monthly parking\n• Corporate Packages: Special rates for businesses\n\nCheck the 'Promotions' section for current offers.");
        
        pricing.put("payment methods",
            "We accept multiple payment methods:\n• Credit Card (Visa, Mastercard)\n• Debit Card\n• Cash Payment\n• Digital Wallets\n• Loyalty Points\n\nChoose your preferred method at checkout. All transactions are secure and encrypted.");
        
        pricing.put("loyalty points payment",
            "Yes! You can use your loyalty points for payment:\n• 1 Loyalty Point = LKR 20 discount\n• View your points balance in your profile\n• Apply points at checkout\n• Points are automatically deducted from your account\n\nEarn more points with each booking!");
        
        pricing.put("loyalty points work",
            "Loyalty Program:\n• Earn 1 point for every parking booking\n• Bonus points for VIP bookings\n• Redeem points for discounts (1 point = LKR 20)\n• No expiration date - points never expire\n• Higher tier members get bonus points\n\nCheck your 'Loyalty Dashboard' to track your points.");
        
        pricing.put("monthly passes",
            "Monthly Pass Benefits:\n• Unlimited parking for 30 days\n• LKR 3,000 per month (regular slots)\n• LKR 6,000 per month (VIP slots)\n• No hourly charges\n• Reserved parking spot\n• Priority support\n\nSubscribe from your account settings.");
        
        pricing.put("discount code available",
            "Yes! We regularly offer discount codes. To redeem:\n1. Go to checkout\n2. Enter your discount code in the 'Promo Code' field\n3. Click 'Apply'\n4. The discount will be calculated automatically\n\nCheck your email for exclusive codes or follow us on social media!");
        
        pricing.put("redeem discount coupon",
            "To redeem a discount coupon:\n1. Proceed to checkout\n2. Enter the coupon code\n3. Click 'Validate Code'\n4. The discount amount will be shown\n5. Complete payment with the reduced amount\n\nOne coupon per booking. Ensure the code is valid and not expired.");
        
        pricing.put("vip parking fee",
            "VIP Parking includes:\n• Premium slot location (closer to entrance)\n• Well-lit and monitored area\n• Concierge parking assistance\n• Cost: LKR 100/hour (double the standard rate)\n\nWorth the premium for peace of mind and convenience!");
        
        KNOWLEDGE_BASE.put("Pricing & Payment", pricing);
        
        // VEHICLES & REGISTRATION
        Map<String, String> vehicles = new LinkedHashMap<>();
        vehicles.put("add vehicle",
            "To register a vehicle:\n1. Click 'Vehicles' in the menu\n2. Click 'Add New Vehicle'\n3. Enter vehicle details:\n   - License Plate\n   - Vehicle Type (Car, SUV, Bike)\n   - Vehicle Color\n   - Manufacturer & Model\n4. Click 'Register Vehicle'\n\nYou'll use this vehicle info when making reservations.");
        
        vehicles.put("register multiple vehicles",
            "Yes! You can register unlimited vehicles:\n1. Go to 'Vehicles' section\n2. Add each vehicle separately\n3. Each vehicle gets a unique ID\n4. Select any registered vehicle when making a reservation\n\nPerfect if you have multiple vehicles!");
        
        vehicles.put("vehicle information needed",
            "When registering a vehicle, we need:\n• License Plate Number (required)\n• Vehicle Type (Car, SUV, Motorcycle, etc.)\n• Color\n• Manufacturer\n• Model\n• Year (optional)\n\nThis information helps ensure accurate parking slot allocation.");
        
        vehicles.put("park different vehicle types",
            "Yes, we accommodate all vehicle types:\n• Cars (Standard slots)\n• SUVs (Standard/VIP slots)\n• Motorcycles (Compact slots, lower rate)\n• Commercial Vehicles (Special rates)\n\nSelect your vehicle type when registering.");
        
        KNOWLEDGE_BASE.put("Vehicles & Registration", vehicles);
        
        // ACCOUNT & PROFILE
        Map<String, String> account = new LinkedHashMap<>();
        account.put("create account",
            "To create an account:\n1. Click 'Sign Up' on the login page\n2. Enter your details:\n   - Full Name\n   - Email Address\n   - Phone Number\n   - Password (min. 6 characters)\n3. Accept Terms & Conditions\n4. Click 'Create Account'\n5. Verify your email\n\nYou're now ready to book parking!");
        
        account.put("reset password",
            "Forgot your password? No problem:\n1. Go to login page\n2. Click 'Forgot Password?'\n3. Enter your email address\n4. Check your email for reset link\n5. Click the link and create a new password\n6. Use your new password to login\n\nIf you don't receive the email, check your spam folder.");
        
        account.put("view parking history",
            "To view your parking history:\n1. Click 'Reservations' in the menu\n2. Scroll through your bookings (showing newest first)\n3. Click on any reservation to see details including:\n   - Date and time\n   - Duration and cost\n   - Payment status\n   - QR code\n\nYou can also filter by status (Completed, Cancelled, etc.)");
        
        account.put("update profile",
            "To update your profile:\n1. Click on your profile avatar (top right)\n2. Select 'Profile Settings'\n3. Update your information:\n   - Full Name\n   - Email\n   - Phone Number\n   - Password (if needed)\n4. Click 'Save Changes'\n5. Confirm via email if changing email address");
        
        account.put("loyalty points balance",
            "To check your loyalty points:\n1. Click your profile avatar (top right)\n2. Select 'Loyalty Dashboard'\n3. View your current points balance\n4. See recent points earned\n5. Check redemption history\n\nYour points never expire!");
        
        KNOWLEDGE_BASE.put("Account & Profile", account);
        
        // QR CODE & CHECK-IN/OUT
        Map<String, String> qrCode = new LinkedHashMap<>();
        qrCode.put("use qr code",
            "Using your QR code:\n1. After confirming your reservation, you'll receive a QR code\n2. At the parking lot entrance, scan the code with our app\n3. The system will validate your booking\n4. You'll receive access/parking instructions\n5. Keep your phone or print the code for reference\n\nThe QR code links to your specific reservation and time slot.");
        
        qrCode.put("reservation code",
            "Your Reservation Code:\n• Unique identifier for your parking booking\n• Displayed in your confirmation email\n• Also shown in the 'Reservations' section\n• Use this code if you need to contact support\n• Write it down for reference\n\nExample format: RES-20260418-XYZ123");
        
        qrCode.put("scan qr check in",
            "To check in using QR code:\n1. Arrive at your parking lot\n2. Open the SpotOn app\n3. Tap 'Check In'\n4. Scan your reservation's QR code\n5. System confirms your check-in\n6. Proceed to your allocated slot\n\nCheck-in starts your parking duration and billing.");
        
        qrCode.put("check out",
            "To check out from your parking:\n1. Before leaving, open the SpotOn app\n2. Find your active reservation\n3. Click 'Check Out'\n4. The system calculates your final charges\n5. If overstayed, additional charges apply\n6. Confirm checkout\n\nYour parking duration ends at checkout.");
        
        KNOWLEDGE_BASE.put("QR Code & Check-in/Out", qrCode);
        
        // ISSUES & SUPPORT
        Map<String, String> issues = new LinkedHashMap<>();
        issues.put("reservation cancelled why",
            "Your reservation may have been cancelled due to:\n• Payment failed\n• You missed check-in (no-show after 30 mins)\n• Admin-initiated cancellation\n• Location became unavailable\n• System error\n\nCheck your email for cancellation details or contact support: support@spoton.lk");
        
        issues.put("slot no longer available",
            "If your booked slot is no longer available:\n• An alternative slot at the same price will be offered\n• You can accept the swap or cancel with refund\n• If no alternatives, full refund is issued\n• We'll notify you immediately via email\n\nContact support for immediate assistance: +94-XX-XXXXXX");
        
        issues.put("cannot find parking",
            "Can't find an available slot?\n• Check our real-time availability dashboard\n• Try alternative time slots\n• Consider nearby parking lots\n• Book for off-peak hours (lower demand)\n• Join our waitlist feature for your preferred location\n\nOur average slot utilization is 70% across all lots.");
        
        issues.put("payment failed",
            "If your payment fails:\n1. Check if your card has sufficient balance\n2. Verify card details are correct\n3. Try an alternative payment method\n4. Ensure your card is not blocked\n5. Retry the payment\n\nIf problem persists, contact: support@spoton.lk or call our helpline.");
        
        issues.put("contact support",
            "Contact Our Support Team:\n📧 Email: support@spoton.lk\n📞 Phone: +94-11-2345678\n💬 Chat: Available on app 9 AM - 6 PM\n🏢 Address: 123 Parking Lane, Colombo 7\n\nResponse time: Usually within 2 hours during business hours.");
        
        issues.put("no show penalty",
            "No-Show Policy:\n• If you don't check in within 30 minutes of booking start time\n• Your reservation is automatically cancelled\n• Penalty: 25% of booking amount\n• Slot becomes available for others\n• Full cancellation details sent via email\n\nAdvance cancellation is free!");
        
        issues.put("late returning spot",
            "Late Return Charges:\n• Hourly billing continues after your end time\n• Additional hour charges apply if you overstay\n• Grace period: None (charges start immediately)\n• Check out ASAP to minimize extra charges\n• Maximum daily charge applies (varies by lot)\n\nSet a reminder to check out on time!");
        
        KNOWLEDGE_BASE.put("Issues & Support", issues);
        
        // SPECIAL CASES
        Map<String, String> special = new LinkedHashMap<>();
        special.put("corporate parking packages",
            "Corporate Parking Solutions:\n• Bulk booking discounts (10+ monthly bookings)\n• Corporate rates: 20% off standard pricing\n• Reserved slots for your employees\n• Monthly invoicing & reporting\n• Priority support team\n• Custom solutions available\n\nContact our corporate team: corporate@spoton.lk");
        
        special.put("guest parking",
            "Guest Parking Options:\n• Register guests with their phone number\n• Send them a guest parking link\n• They can book without creating an account\n• Limited to 5 bookings per guest link\n• Your loyalty points apply\n\nPerfect for visitors and family members!");
        
        special.put("make reservation someone else",
            "To make a reservation for someone else:\n1. Click 'New Reservation'\n2. Select 'Book for Guest' or 'Book for Family'\n3. Enter their phone number or email\n4. They'll receive a booking link\n5. Complete the reservation payment\n6. Send them the confirmation\n\nAlternatively, you can share your app access.");
        
        special.put("checkout check in time",
            "Standard Hours:\n• Check-in: Anytime from 15 minutes before booking start\n• Check-out: Anytime before or at booking end time\n• No fixed checkout hour\n• Billing: Hourly rate continues until checked out\n• After-hours: 24/7 app access for emergencies\n\nFlexible timing for your convenience!");
        
        KNOWLEDGE_BASE.put("Special Cases", special);
    }
    
    // Main method to process user message and get bot response
    public ChatbotMessage processMessage(String userMessage, Long userId) {
        try {
            User user = null;
            if (userId != null) {
                // In a real scenario, you'd fetch the user from repository
                user = new User();
                user.setId(userId);
            }
            
            String botResponse = generateResponse(userMessage, userId);
            String category = identifyCategory(userMessage);
            
            ChatbotMessage message = new ChatbotMessage(user, userMessage, botResponse, category);
            return chatbotMessageRepository.save(message);
            
        } catch (Exception e) {
            return handleError(userMessage, userId);
        }
    }
    
    // Generate response based on user input
    private String generateResponse(String userMessage, Long userId) {
        String lowerMessage = userMessage.toLowerCase().trim();
        
        // Direct match check
        for (Map<String, String> categoryMap : KNOWLEDGE_BASE.values()) {
            for (Map.Entry<String, String> entry : categoryMap.entrySet()) {
                if (lowerMessage.contains(entry.getKey()) || entry.getKey().contains(lowerMessage)) {
                    return entry.getValue();
                }
            }
        }
        
        // Keyword-based fuzzy matching
        String response = findBestMatch(lowerMessage, userId);
        if (response != null) {
            return response;
        }
        
        // Default response if no match found
        return getDefaultResponse(lowerMessage, userId);
    }
    
    // Find best matching response using keyword matching
    private String findBestMatch(String userMessage, Long userId) {
        List<String> keywords = Arrays.asList(userMessage.split("\\s+"));
        
        for (Map<String, String> categoryMap : KNOWLEDGE_BASE.values()) {
            for (Map.Entry<String, String> entry : categoryMap.entrySet()) {
                String question = entry.getKey().toLowerCase();
                int matchCount = 0;
                
                for (String keyword : keywords) {
                    if (keyword.length() > 2 && question.contains(keyword)) {
                        matchCount++;
                    }
                }
                
                if (matchCount >= 2 || (matchCount == 1 && keywords.size() <= 3)) {
                    return entry.getValue();
                }
            }
        }
        
        return null;
    }
    
    // Provide contextual default response
    private String getDefaultResponse(String userMessage, Long userId) {
        StringBuilder response = new StringBuilder();
        response.append("I'm not sure about that specific question, but here are some popular topics I can help with:\n\n");
        
        // Show first 5 categories with their first question as examples
        int count = 0;
        for (Map.Entry<String, Map<String, String>> category : KNOWLEDGE_BASE.entrySet()) {
            if (count < 5) {
                response.append("📌 ").append(category.getKey()).append("\n");
                count++;
            }
        }
        
        response.append("\n💡 Try asking about:\n");
        response.append("• How to make a reservation\n");
        response.append("• Available parking slots\n");
        response.append("• Parking rates and payment\n");
        response.append("• Loyalty points\n");
        response.append("• Support contact\n\n");
        response.append("Or type a more specific question!");
        
        return response.toString();
    }
    
    // Identify question category
    private String identifyCategory(String userMessage) {
        String lowerMessage = userMessage.toLowerCase();
        
        for (Map.Entry<String, Map<String, String>> category : KNOWLEDGE_BASE.entrySet()) {
            for (String question : category.getValue().keySet()) {
                if (lowerMessage.contains(question) || question.contains(lowerMessage)) {
                    return category.getKey();
                }
            }
        }
        
        return "General";
    }
    
    // Get statistics for a user's chatbot interactions
    public Map<String, Object> getUserChatStatistics(Long userId) {
        List<ChatbotMessage> messages = chatbotMessageRepository.findByUserIdOrderByCreatedAtDesc(userId);
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalMessages", messages.size());
        stats.put("messages", messages);
        
        if (!messages.isEmpty()) {
            Map<String, Long> categoryStats = new HashMap<>();
            for (ChatbotMessage msg : messages) {
                categoryStats.put(msg.getCategory(), 
                    categoryStats.getOrDefault(msg.getCategory(), 0L) + 1);
            }
            stats.put("categoriesSought", categoryStats);
        }
        
        return stats;
    }
    
    // Get all FAQ categories
    public Map<String, List<String>> getFAQCategories() {
        Map<String, List<String>> faqMap = new LinkedHashMap<>();
        
        for (Map.Entry<String, Map<String, String>> category : KNOWLEDGE_BASE.entrySet()) {
            faqMap.put(category.getKey(), new ArrayList<>(category.getValue().keySet()));
        }
        
        return faqMap;
    }
    
    // Error handling
    private ChatbotMessage handleError(String userMessage, Long userId) {
        String errorResponse = "Sorry, I encountered an error processing your request. Please try again or contact our support team at support@spoton.lk";
        ChatbotMessage message = new ChatbotMessage(null, userMessage, errorResponse, "Error");
        return chatbotMessageRepository.save(message);
    }
}
