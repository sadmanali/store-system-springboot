package com.comp5348.store.service;

import com.comp5348.store.entity.Delivery;
import com.comp5348.store.entity.Order;
import com.comp5348.store.entity.OrderItem;
import com.comp5348.store.entity.Warehouse;
import com.comp5348.store.repository.DeliveryRepository;
import com.comp5348.store.repository.OrderItemRepository;
import com.comp5348.store.repository.WarehouseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class DeliveryService {
    
    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);
    
    private final RestTemplate restTemplate;
    private final DeliveryRepository deliveryRepository;
    private final OrderItemRepository orderItemRepository;
    private final WarehouseRepository warehouseRepository;
    
    @Value("${delivery.service.url}")
    private String deliveryServiceUrl;
    
    @Value("${store.callback.url:http://store:8090/delivery/status-callback}")
    private String storeCallbackUrl;
    
    // Customer address - hardcoded for demo
    private static final String CUSTOMER_ADDRESS = "123 Demo Street, Sydney NSW 2000";
    
    public DeliveryService(RestTemplate restTemplate, DeliveryRepository deliveryRepository,
                          OrderItemRepository orderItemRepository, WarehouseRepository warehouseRepository) {
        this.restTemplate = restTemplate;
        this.deliveryRepository = deliveryRepository;
        this.orderItemRepository = orderItemRepository;
        this.warehouseRepository = warehouseRepository;
    }
    
    @Transactional
    public Delivery requestDelivery(Order order) {
        log.info("Requesting delivery for order: {}", order.getOrderNumber());
        
        // Get order items with warehouse details
        List<OrderItem> orderItems = orderItemRepository.findByOrderId(order.getId());
        
        // Build items array for DeliveryCo
        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderItem item : orderItems) {
            Warehouse warehouse = warehouseRepository.findById(item.getWarehouseId())
                    .orElseThrow(() -> new RuntimeException("Warehouse not found: " + item.getWarehouseId()));
            
            Map<String, Object> itemDto = new HashMap<>();
            itemDto.put("warehouseId", warehouse.getId());
            itemDto.put("warehouseName", warehouse.getName());
            itemDto.put("warehouseAddress", warehouse.getAddress() + ", " + warehouse.getCity());
            itemDto.put("productId", item.getProductId());
            itemDto.put("quantity", item.getQuantity());
            
            items.add(itemDto);
        }
        
        // Prepare request body
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("orderId", order.getId());
        requestBody.put("items", items);
        requestBody.put("customerAddress", CUSTOMER_ADDRESS);
        requestBody.put("callbackUrl", storeCallbackUrl);
        
        // Prepare headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
        
        String deliveryUrl = deliveryServiceUrl + "/delivery/requests";
        log.info("Calling DeliveryCo API: {}", deliveryUrl);
        log.info("Request body: {}", requestBody);
        
        try {
            // Call DeliveryCo service
            ResponseEntity<Map> response = restTemplate.exchange(
                    deliveryUrl,
                    HttpMethod.POST,
                    request,
                    Map.class
            );
            
            Map<String, Object> responseBody = response.getBody();
            String deliveryId = (String) responseBody.get("deliveryId");
            String status = (String) responseBody.get("status");
            
            log.info("DeliveryCo response: deliveryId={}, status={}", deliveryId, status);
            
            // Create Delivery record
            Delivery delivery = new Delivery();
            delivery.setOrderId(order.getId());
            delivery.setDeliveryId(deliveryId);
            delivery.setStatusCode(status);
            delivery.setRequestedAt(LocalDateTime.now());
            delivery.setTrackingNotes("Delivery requested from DeliveryCo");
            
            return deliveryRepository.save(delivery);
            
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("DeliveryCo service error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Delivery request failed: " + e.getMessage());
            
        } catch (ResourceAccessException e) {
            log.error("DeliveryCo service timeout or unreachable: {}", e.getMessage());
            throw new RuntimeException("Delivery service timeout");
            
        } catch (Exception e) {
            log.error("Unexpected error calling DeliveryCo service: {}", e.getMessage());
            throw new RuntimeException("Unexpected error: " + e.getMessage());
        }
    }
}