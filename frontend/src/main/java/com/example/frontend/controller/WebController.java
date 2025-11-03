package com.example.frontend.controller;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.SessionAttributes;

import com.example.frontend.dto.LoginResponse;
import com.example.frontend.dto.OrderResponse;
import com.example.frontend.model.OrderForm;
import com.example.frontend.model.Product;
import com.example.frontend.model.User;
import com.example.frontend.service.StoreApiService;

import jakarta.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Controller
@SessionAttributes("user")
public class WebController {

    private static final Logger logger = LoggerFactory.getLogger(WebController.class);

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
            
            if (loginResponse != null && loginResponse.isSuccess()) {
                User authenticatedUser = new User(
                    loginResponse.getUserId(), 
                    loginResponse.getUsername(), 
                    "customer@example.com", 
                    "Test Customer"
                );
                model.addAttribute("user", authenticatedUser);
                return "redirect:/order-form";
            } else {
                String errorMessage = loginResponse != null ? loginResponse.getMessage() : "Invalid credentials";
                model.addAttribute("error", errorMessage);
                return "login";
            }
        } catch (Exception e) {
            model.addAttribute("error", "Login service unavailable. Please try again later.");
            return "login";
        }
    }

    @GetMapping("/order-form")
    public String orderForm(Model model) {
        try {
            // Get products from Store Service
            List<Product> products = storeApiService.getProducts();
            model.addAttribute("orderForm", new OrderForm());
            model.addAttribute("products", products);
        } catch (Exception e) {
            model.addAttribute("error", "Unable to load products. Please try again later.");
            model.addAttribute("orderForm", new OrderForm());
            model.addAttribute("products", Arrays.asList());
        }
        return "order-form";
    }

    @PostMapping("/order-form")
    public String processOrder(@ModelAttribute OrderForm orderForm, Model model) {
        OrderResponse order = null;
        
        try {
            // Get products first
            List<Product> products = storeApiService.getProducts();
            Product selectedProduct = products.stream()
                    .filter(p -> p.getId().equals(orderForm.getProductId()))
                    .findFirst()
                    .orElse(null);

            if (selectedProduct != null) {
                // SKIP AVAILABILITY CHECK FOR NOW
                // Create order via Store Service directly
                order = storeApiService.createOrder(1, orderForm.getProductId().intValue(), orderForm.getQuantity());
                
                if (order != null) {
                    model.addAttribute("selectedProduct", selectedProduct);
                    model.addAttribute("quantity", orderForm.getQuantity());
                    model.addAttribute("totalAmount", selectedProduct.getPrice().multiply(java.math.BigDecimal.valueOf(orderForm.getQuantity())));
                    model.addAttribute("orderId", order.getOrderId());
                    model.addAttribute("orderNumber", order.getOrderNumber());
                    model.addAttribute("orderStatus", order.getStatus());
                    model.addAttribute("message", "Order placed successfully! Confirmation email will be sent automatically.");
                } else {
                    model.addAttribute("error", "Failed to create order. Please try again.");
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
            model.addAttribute("error", "Order processing failed. Please try again later.");
            model.addAttribute("orderForm", orderForm);
            return "order-form";
        }
        
        return "order-confirmation";
    }

    @GetMapping("/order-status")
    public String orderStatus(@RequestParam(required = false) Long orderId, 
                            Model model,
                            HttpSession session) {
        // Check if user is logged in via session
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/login";
        }
        
        model.addAttribute("user", user);
        
        if (orderId == null) {
            model.addAttribute("message", "No order ID provided. View your orders or place a new order.");
            return "order-status";
        }
        
        try {
            OrderResponse order = storeApiService.getOrder(orderId.intValue());
            if (order != null) {
                model.addAttribute("orderId", order.getOrderId());
                model.addAttribute("orderNumber", order.getOrderNumber());
                model.addAttribute("status", order.getStatus());
                model.addAttribute("totalAmount", order.getTotalAmount());
                if (order.getOrderDate() != null) {
                    model.addAttribute("orderDate", order.getOrderDate());
                }
            } else {
                model.addAttribute("error", "Order not found.");
            }
        } catch (Exception e) {
            model.addAttribute("error", "Unable to retrieve order status: " + e.getMessage());
        }
        
        return "order-status";
    }

    @PostMapping("/cancel-order")
    public String cancelOrder(@RequestParam Long orderId, Model model) {
        try {
            boolean cancelled = storeApiService.cancelOrder(orderId.intValue());
            
            if (cancelled) {
                model.addAttribute("message", "Order cancelled successfully! Refund will be processed within 2-3 business days.");
            } else {
                model.addAttribute("message", "Order cancellation failed. Please contact customer service.");
            }
        } catch (Exception e) {
            model.addAttribute("error", "Order cancellation service unavailable: " + e.getMessage());
        }
        return "redirect:/order-status?orderId=" + orderId + "&msg=cancelled";
    }

    @GetMapping("/email-logs")
    public String emailLogs(Model model) {
        try {
            String jsonResponse = storeApiService.getEmailLogs();
            
            // Parse JSON to list of email objects
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            
            List<java.util.Map<String, Object>> emails = mapper.readValue(
                jsonResponse, 
                new com.fasterxml.jackson.core.type.TypeReference<List<java.util.Map<String, Object>>>() {}
            );
            
            model.addAttribute("emails", emails);
        } catch (Exception e) {
            logger.error("Error fetching email logs: {}", e.getMessage());
            model.addAttribute("emails", java.util.Collections.emptyList());
        }
        return "email-logs";
    }
}