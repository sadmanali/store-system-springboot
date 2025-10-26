package com.comp5348.store.repository;

import com.comp5348.store.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {
    // Basic CRUD operations inherited from JpaRepository
}