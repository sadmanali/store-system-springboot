package com.example.emailservice.model;

/**
 * Email Type Enumeration
 * Email notification types defined according to sequence diagrams
 */
public enum EmailType {
    
    // Happy Path email types
    ORDER_CONFIRMED("Order Confirmed", "Order confirmation email"),
    PICKED_UP("Picked Up", "Package pickup email"),
    IN_TRANSIT("In Transit", "In transit email"),
    DELIVERED("Delivered", "Delivery completed email"),
    
    // Failure scenario email types
    PAYMENT_FAILED("Payment Failed", "Payment failed email"),
    PACKAGE_LOST("Package Lost", "Package lost email"),
    REFUND_ISSUED("Refund Issued", "Refund issued email"),
    
    // Order cancellation email type
    ORDER_CANCELLED("Order Cancelled", "Order cancelled email");
    
    private final String displayName;
    private final String description;
    
    EmailType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    /**
     * Get email type by display name
     */
    public static EmailType fromDisplayName(String displayName) {
        for (EmailType type : values()) {
            if (type.displayName.equals(displayName)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown email type: " + displayName);
    }
}
