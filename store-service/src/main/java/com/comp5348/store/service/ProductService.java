package com.comp5348.store.service;

import com.comp5348.store.entity.Product;
import com.comp5348.store.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    
    private static final Logger log = LoggerFactory.getLogger(ProductService.class);
    private final ProductRepository productRepository;
    
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }
    
    public List<Product> getAllProducts() {
        log.info("Fetching all products");
        return productRepository.findAll();
    }
    
    public Optional<Product> getProductById(Long id) {
        log.info("Fetching product by id: {}", id);
        return productRepository.findById(id);
    }
    
    public Optional<Product> getProductBySku(String sku) {
        log.info("Fetching product by sku: {}", sku);
        return productRepository.findBySku(sku);
    }
}