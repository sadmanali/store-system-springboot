/**
 * In-memory repository for Delivery objects.
 *
 * - Store each delivery after POST /delivery/requests
 * - Let the simulator find/update deliveries every ~5s
 * - Keep state until a terminal status (DELIVERED or LOST)
 *
 * - Thread-safe via ConcurrentHashMap (controller writes + simulator reads/updates)
 * - Data is volatile: it disappears on app restart as this stored in memory 
 */
package com.comp5348.delivery.repo;

import com.comp5348.delivery.model.Delivery;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryDeliveryRepository {
  private final Map<String, Delivery> byId = new ConcurrentHashMap<>();

  public Delivery save(Delivery d) { byId.put(d.deliveryId, d); return d; }
  public Optional<Delivery> findById(String id) { return Optional.ofNullable(byId.get(id)); }
  public Collection<Delivery> findAll() { return byId.values(); }
}
