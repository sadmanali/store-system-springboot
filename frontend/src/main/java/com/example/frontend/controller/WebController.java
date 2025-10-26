package com.example.frontend.controller;

import com.example.frontend.dto.ProductResponse;
import com.example.frontend.model.OrderForm;
import com.example.frontend.model.User;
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

    // Mock data for demonstration
    private final List<ProductResponse> products = Arrays.asList(
        new ProductResponse(1, "MacBook Pro 16\"", "Apple MacBook Pro with M3 chip", 3499.00, "Electronics"),
        new ProductResponse(2, "iPhone 15 Pro", "Latest iPhone with A17 Pro chip", 1499.00, "Electronics"),
        new ProductResponse(3, "iPad Air", "iPad Air with M2 chip", 799.00, "Electronics"),
        new ProductResponse(4, "Apple Watch Series 9", "Smartwatch with health tracking", 599.00, "Electronics"),
        new ProductResponse(5, "AirPods Pro", "Noise cancelling earbuds", 349.00, "Audio")
    );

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
        // Simple authentication (as per requirements: username=customer, password=COMP5348)
        if ("customer".equals(user.getUsername()) && "COMP5348".equals(user.getPassword())) {
            // Set user session
            User authenticatedUser = new User(1L, "customer", "customer@example.com", "Test Customer");
            model.addAttribute("user", authenticatedUser);
            return "redirect:/order-form";
        } else {
            model.addAttribute("error", "Invalid credentials");
            return "login";
        }
    }

    @GetMapping("/order-form")
    public String orderForm(Model model) {
        model.addAttribute("orderForm", new OrderForm());
        model.addAttribute("products", products);
        return "order-form";
    }

    @PostMapping("/order-form")
    public String processOrder(@ModelAttribute OrderForm orderForm, Model model) {
        // Find selected product
        ProductResponse selectedProduct = products.stream()
            .filter(p -> p.getProductId().equals(orderForm.getProductId()))
            .findFirst()
            .orElse(null);

        if (selectedProduct != null) {
            model.addAttribute("selectedProduct", selectedProduct);
            model.addAttribute("quantity", orderForm.getQuantity());
            model.addAttribute("totalAmount", selectedProduct.getPrice() * orderForm.getQuantity());
        }

        return "order-confirmation";
    }

    @GetMapping("/order-status")
    public String orderStatus(Model model) {
        // Mock order status data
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
        model.addAttribute("message", "Order cancellation request submitted. Refund will be processed within 2-3 business days.");
        return "order-cancelled";
    }
}
