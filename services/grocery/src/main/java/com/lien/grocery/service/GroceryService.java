package com.lien.grocery.service;

import com.lien.grocery.api.GroceryDtos.*;
import com.lien.grocery.domain.*;
import com.lien.grocery.repository.*;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GroceryService {

    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final GroceryOrderRepository orderRepository;
    private final GroceryOrderItemRepository itemRepository;

    public GroceryService(
            StoreRepository storeRepository,
            ProductRepository productRepository,
            GroceryOrderRepository orderRepository,
            GroceryOrderItemRepository itemRepository) {
        this.storeRepository = storeRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
    }

    @Transactional(readOnly = true)
    public List<StoreResponse> listStores() {
        return storeRepository.findAll().stream().map(StoreResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(UUID storeId) {
        return productRepository.findByStoreIdOrderByNameAsc(storeId).stream().map(ProductResponse::from).toList();
    }

    @Transactional
    public GroceryOrderResponse placeOrder(UUID customerAccountId, String idempotencyKey, PlaceOrderRequest req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }

        var existing = orderRepository.findByCustomerAccountIdAndIdempotencyKey(customerAccountId, idempotencyKey.trim());
        if (existing.isPresent()) {
            GroceryOrder o = existing.get();
            return GroceryOrderResponse.from(o, itemRepository.findByOrderId(o.getId()));
        }

        Store store = storeRepository.findById(req.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        if (!store.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store is currently closed");
        }

        Instant now = Instant.now();
        UUID orderId = UUID.randomUUID();
        long totalMinor = 0;
        String currency = "INR";
        List<GroceryOrderItem> lineItems = new ArrayList<>();

        for (OrderItemRequest itemReq : req.items()) {
            Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + itemReq.productId()));

            // Atomic conditional update: rolls back entire transaction on 409!
            int reserved = productRepository.reserveStock(store.getId(), product.getId(), itemReq.quantity(), now);
            if (reserved == 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for " + product.getName());
            }

            currency = product.getCurrency();
            GroceryOrderItem line = new GroceryOrderItem(
                    UUID.randomUUID(), orderId, product.getId(), product.getName(),
                    itemReq.quantity(), product.getUnitPriceMinor()
            );
            totalMinor += line.getLineTotalMinor();
            lineItems.add(line);
        }

        GroceryOrder order = new GroceryOrder(orderId, store.getId(), customerAccountId, idempotencyKey.trim(), totalMinor, currency);
        orderRepository.save(order);
        itemRepository.saveAll(lineItems);

        return GroceryOrderResponse.from(order, lineItems);
    }

    @Transactional(readOnly = true)
    public GroceryOrderResponse getOrder(UUID orderId, UUID actorId, String actorRole) {
        GroceryOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        boolean isOwner = order.getCustomerAccountId().equals(actorId);
        boolean isPartner = actorId.equals(order.getAssignedPartnerAccountId());
        boolean isAdmin = "ADMIN".equals(actorRole);
        if (!isOwner && !isPartner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to view this order");
        }
        return GroceryOrderResponse.from(order, itemRepository.findByOrderId(order.getId()));
    }

    @Transactional
    public GroceryOrderResponse transition(UUID orderId, UUID actorId, String actorRole, GroceryOrderAction action) {
        GroceryOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        try {
            order.apply(action, actorId, actorRole);
        } catch (SecurityException ex) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
        }
        return GroceryOrderResponse.from(order, itemRepository.findByOrderId(order.getId()));
    }
}