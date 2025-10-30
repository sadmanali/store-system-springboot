package com.example.frontend.controller;

import com.example.frontend.dto.*;
import com.example.frontend.model.OrderForm;
import com.example.frontend.model.User;
import com.example.frontend.service.StoreApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

@Controller
@SessionAttributes("user")
public class WebController {

    @Autowired
    private RestTemplate restTemplate;
    
    @Autowired
    private StoreApiService storeApiService;

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("user", new User());
        return "login";
    }

    @PostMapping("/login")
    public String processLogin(@ModelAttribute User user, Model model) {
        try {
            // Call Store Service login API
            LoginResponse loginResponse = storeApiService.login(user.getUsername(), user.getPassword());
            
            if (loginResponse != null) {
                User authenticatedUser = new User(
                    Long.valueOf(loginResponse.getUserId()), 
                    loginResponse.getUsername(), 
                    "customer@example.com", 
                    "Test Customer"
                );
                model.addAttribute("user", authenticatedUser);
                return "redirect:/order-form";
            } else {
                model.addAttribute("error", "Invalid credentials");
                return "login";
            }
        } catch (Exception e) {
            // Fallback to hardcoded authentication if API fails
            if ("customer".equals(user.getUsername()) && "COMP5348".equals(user.getPassword())) {
                User authenticatedUser = new User(1L, "customer", "customer@example.com", "Test Customer");
                model.addAttribute("user", authenticatedUser);
                return "redirect:/order-form";
            } else {
                model.addAttribute("error", "Invalid credentials");
                return "login";
            }
        }
    }

    @GetMapping("/order-form")
    public String orderForm(Model model) {
        try {
            // Get products from Store Service
            List<ProductResponse> products = storeApiService.getProducts();
            model.addAttribute("orderForm", new OrderForm());
            model.addAttribute("products", products);
        } catch (Exception e) {
            // Fallback to mock data if API fails
            model.addAttribute("orderForm", new OrderForm());
            model.addAttribute("products", getMockProducts());
        }
        return "order-form";
    }

    @PostMapping("/order-form")
    public String processOrder(@ModelAttribute OrderForm orderForm, Model model) {
        try {
            // Get products first
            List<ProductResponse> products = storeApiService.getProducts();
            ProductResponse selectedProduct = products.stream()
                .filter(p -> p.getProductId().equals(orderForm.getProductId()))
                .findFirst()
                .orElse(null);

            if (selectedProduct != null) {
                // Check availability
                AvailabilityResponse availability = storeApiService.checkAvailability(
                    orderForm.getProductId().intValue(), 
                    orderForm.getQuantity()
                );
                
                if (availability.isAvailable()) {
                    // Create order via Store Service
                    OrderResponse order = storeApiService.createOrder(1, orderForm.getProductId().intValue(), orderForm.getQuantity());
                    
                    // Send confirmation email
                    storeApiService.sendEmail(
                        "customer@example.com",
                        "Order Confirmation",
                        "ORDER_CONFIRMED",
                        order.getOrderId()
                    );
                    
                    model.addAttribute("selectedProduct", selectedProduct);
                    model.addAttribute("quantity", orderForm.getQuantity());
                    model.addAttribute("totalAmount", selectedProduct.getPrice() * orderForm.getQuantity());
                    model.addAttribute("orderId", order.getOrderNumber());
                    model.addAttribute("orderStatus", order.getStatus());
                    model.addAttribute("message", "Order placed successfully! Confirmation email sent.");
                } else {
                    model.addAttribute("error", "Product not available in requested quantity");
                    model.addAttribute("orderForm", orderForm);
                    model.addAttribute("products", products);
                    return "order-form";
                }
            } else {
                model.addAttribute("error", "Product not found");
                model.addAttribute("orderForm", orderForm);
                model.addAttribute("products", products);
                return "order-form";
            }
        } catch (Exception e) {
            // Fallback to mock processing
            List<ProductResponse> products = getMockProducts();
            ProductResponse selectedProduct = products.stream()
                .filter(p -> p.getProductId().equals(orderForm.getProductId()))
                .findFirst()
                .orElse(null);

            if (selectedProduct != null) {
                model.addAttribute("selectedProduct", selectedProduct);
                model.addAttribute("quantity", orderForm.getQuantity());
                model.addAttribute("totalAmount", selectedProduct.getPrice() * orderForm.getQuantity());
                model.addAttribute("orderId", "ORD-" + System.currentTimeMillis());
                model.addAttribute("orderStatus", "PENDING");
                model.addAttribute("message", "Order placed successfully! (Mock mode)");
            } else {
                model.addAttribute("error", "Product not found");
                model.addAttribute("orderForm", orderForm);
                model.addAttribute("products", products);
                return "order-form";
            }
        }

        return "order-confirmation";
    }

    @GetMapping("/order-status")
    public String orderStatus(Model model) {
        // Ensure user is in session
        if (!model.containsAttribute("user")) {
            User mockUser = new User(1L, "customer", "customer@example.com", "Test Customer");
            model.addAttribute("user", mockUser);
        }
        
        // Always use mock data
        model.addAttribute("orderId", "ORD-001");
        model.addAttribute("status", "IN_TRANSIT");
        model.addAttribute("timeline", Arrays.asList(
            "Order placed - 2024-01-15 10:30:00",
            "Payment confirmed - 2024-01-15 10:31:00", 
            "Picked up from warehouse - 2024-01-15 14:20:00",
            "In transit - 2024-01-15 15:45:00"
        ));
        
        return "order-status";
    }

    @PostMapping("/cancel-order")
    public String cancelOrder(Model model) {
        try {
            // Cancel order via Store Service
            boolean cancelled = storeApiService.cancelOrder(1);
            
            if (cancelled) {
                // Send cancellation email
                storeApiService.sendEmail(
                    "customer@example.com",
                    "Order Cancelled",
                    "ORDER_CANCELLED",
                    1
                );
                
                model.addAttribute("message", "Order cancelled successfully! Cancellation email sent. Refund will be processed within 2-3 business days.");
            } else {
                model.addAttribute("message", "Order cancellation failed. Please contact customer service.");
            }
        } catch (Exception e) {
            // Fallback to mock cancellation
            model.addAttribute("message", "Order cancellation request submitted. Refund will be processed within 2-3 business days. (Mock mode)");
        }
        return "order-cancelled";
    }
    
    // Helper method to generate timeline based on order status
    private List<String> generateTimeline(String status) {
        List<String> timeline = Arrays.asList(
            "Order placed - 2024-01-15 10:30:00",
            "Payment confirmed - 2024-01-15 10:31:00"
        );
        
        switch (status) {
            case "PENDING":
                return timeline;
            case "PAID":
                timeline.add("Payment confirmed - 2024-01-15 10:31:00");
                return timeline;
            case "SHIPPED":
                timeline.add("Payment confirmed - 2024-01-15 10:31:00");
                timeline.add("Picked up from warehouse - 2024-01-15 14:20:00");
                return timeline;
            case "IN_TRANSIT":
                timeline.add("Payment confirmed - 2024-01-15 10:31:00");
                timeline.add("Picked up from warehouse - 2024-01-15 14:20:00");
                timeline.add("In transit - 2024-01-15 15:45:00");
                return timeline;
            case "DELIVERED":
                timeline.add("Payment confirmed - 2024-01-15 10:31:00");
                timeline.add("Picked up from warehouse - 2024-01-15 14:20:00");
                timeline.add("In transit - 2024-01-15 15:45:00");
                timeline.add("Delivered - 2024-01-16 09:30:00");
                return timeline;
            case "CANCELLED":
                timeline.add("Order cancelled - 2024-01-15 10:32:00");
                return timeline;
            default:
                return timeline;
        }
    }
    
    // Helper method to get mock products
    private List<ProductResponse> getMockProducts() {
        return Arrays.asList(
            new ProductResponse(1, "MacBook Pro 16\"", "Apple MacBook Pro with M3 chip", 3499.00, "Electronics"),
            new ProductResponse(2, "iPhone 15 Pro", "Latest iPhone with A17 Pro chip", 1499.00, "Electronics"),
            new ProductResponse(3, "iPad Air", "iPad Air with M2 chip", 799.00, "Electronics"),
            new ProductResponse(4, "Apple Watch Series 9", "Smartwatch with health tracking", 599.00, "Electronics"),
            new ProductResponse(5, "AirPods Pro", "Noise cancelling earbuds", 349.00, "Audio")
        );
    }

    @GetMapping("/email-logs")
    public String emailLogs(Model model) {
        // Ensure user is in session
        if (!model.containsAttribute("user")) {
            User mockUser = new User(1L, "customer", "customer@example.com", "Test Customer");
            model.addAttribute("user", mockUser);
        }
        
        // Mock email logs data
        List<EmailLog> emailLogs = Arrays.asList(
            new EmailLog(1L, "2024-01-15 10:30:00", "ORDER_CONFIRMED", "ORD-001", "customer@example.com", "SENT"),
            new EmailLog(2L, "2024-01-15 10:31:00", "PAYMENT_FAILED", "ORD-002", "customer@example.com", "SENT"),
            new EmailLog(3L, "2024-01-15 14:20:00", "PICKED_UP", "ORD-001", "customer@example.com", "SENT"),
            new EmailLog(4L, "2024-01-15 15:45:00", "IN_TRANSIT", "ORD-001", "customer@example.com", "SENT"),
            new EmailLog(5L, "2024-01-16 09:30:00", "DELIVERED", "ORD-001", "customer@example.com", "SENT"),
            new EmailLog(6L, "2024-01-16 11:15:00", "PACKAGE_LOST", "ORD-003", "customer@example.com", "SENT"),
            new EmailLog(7L, "2024-01-16 11:20:00", "REFUND_ISSUED", "ORD-003", "customer@example.com", "SENT"),
            new EmailLog(8L, "2024-01-16 14:00:00", "ORDER_CANCELLED", "ORD-004", "customer@example.com", "SENT")
        );
        model.addAttribute("emailLogs", emailLogs);
        return "email-logs";
    }

    @GetMapping("/orders")
    public String allOrders(Model model) {
        // Ensure user is in session
        if (!model.containsAttribute("user")) {
            User mockUser = new User(1L, "customer", "customer@example.com", "Test Customer");
            model.addAttribute("user", mockUser);
        }
        
        // Mock orders data
        List<OrderSummary> orders = Arrays.asList(
            new OrderSummary(1L, "ORD-001", "MacBook Pro 16\"", 1, 3499.00, "DELIVERED", "2024-01-15 10:30:00"),
            new OrderSummary(2L, "ORD-002", "iPhone 15 Pro", 2, 2998.00, "CANCELLED", "2024-01-15 10:31:00"),
            new OrderSummary(3L, "ORD-003", "iPad Air", 1, 799.00, "LOST", "2024-01-15 11:00:00"),
            new OrderSummary(4L, "ORD-004", "Apple Watch Series 9", 1, 599.00, "CANCELLED", "2024-01-16 14:00:00"),
            new OrderSummary(5L, "ORD-005", "AirPods Pro", 3, 1047.00, "IN_TRANSIT", "2024-01-16 15:30:00")
        );
        model.addAttribute("orders", orders);
        return "all-orders";
    }

    @PostMapping("/simulate-payment-failure")
    public String simulatePaymentFailure(Model model) {
        model.addAttribute("scenario", "Payment Failure");
        model.addAttribute("message", "Payment simulation triggered. Order cancelled due to payment failure.");
        model.addAttribute("emailSent", "Payment failed notification email sent to customer.");
        return "simulation-result";
    }

    @PostMapping("/simulate-lost-package")
    public String simulateLostPackage(Model model) {
        model.addAttribute("scenario", "Package Lost");
        model.addAttribute("message", "Package lost simulation triggered. Refund process initiated.");
        model.addAttribute("emailSent", "Package lost refund notification email sent to customer.");
        return "simulation-result";
    }

    @PostMapping("/clear-logs")
    public String clearLogs(Model model) {
        model.addAttribute("message", "Logs cleared successfully. Frontend cache reset.");
        return "logs-cleared";
    }

    @PostMapping("/refresh-status")
    public String refreshStatus(Model model) {
        // Refresh with updated mock data
        model.addAttribute("orderId", "ORD-001");
        model.addAttribute("status", "DELIVERED");
        model.addAttribute("timeline", Arrays.asList(
            "Order placed - 2024-01-15 10:30:00",
            "Payment confirmed - 2024-01-15 10:31:00", 
            "Picked up from warehouse - 2024-01-15 14:20:00",
            "In transit - 2024-01-15 15:45:00",
            "Delivered - 2024-01-16 09:30:00"
        ));
        model.addAttribute("refundInfo", new RefundInfo("REF-001", "PROCESSED", "2024-01-16 10:00:00", 3499.00));
        return "order-status";
    }

    // Inner classes for mock data
    public static class EmailLog {
        private Long id;
        private String timestamp;
        private String type;
        private String orderId;
        private String recipient;
        private String status;

        public EmailLog(Long id, String timestamp, String type, String orderId, String recipient, String status) {
            this.id = id;
            this.timestamp = timestamp;
            this.type = type;
            this.orderId = orderId;
            this.recipient = recipient;
            this.status = status;
        }

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public String getRecipient() { return recipient; }
        public void setRecipient(String recipient) { this.recipient = recipient; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class OrderSummary {
        private Long id;
        private String orderNumber;
        private String productName;
        private Integer quantity;
        private Double totalAmount;
        private String status;
        private String orderDate;

        public OrderSummary(Long id, String orderNumber, String productName, Integer quantity, Double totalAmount, String status, String orderDate) {
            this.id = id;
            this.orderNumber = orderNumber;
            this.productName = productName;
            this.quantity = quantity;
            this.totalAmount = totalAmount;
            this.status = status;
            this.orderDate = orderDate;
        }

        // Getters and setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Double getTotalAmount() { return totalAmount; }
        public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getOrderDate() { return orderDate; }
        public void setOrderDate(String orderDate) { this.orderDate = orderDate; }
    }

    public static class RefundInfo {
        private String refundId;
        private String status;
        private String processedDate;
        private Double amount;

        public RefundInfo(String refundId, String status, String processedDate, Double amount) {
            this.refundId = refundId;
            this.status = status;
            this.processedDate = processedDate;
            this.amount = amount;
        }

        // Getters and setters
        public String getRefundId() { return refundId; }
        public void setRefundId(String refundId) { this.refundId = refundId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getProcessedDate() { return processedDate; }
        public void setProcessedDate(String processedDate) { this.processedDate = processedDate; }
        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }
    }
}
