package com.lien.grocery.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "grocery_order_items", schema = "grocery")
public class GroceryOrderItem {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price_minor", nullable = false)
    private long unitPriceMinor;

    @Column(name = "line_total_minor", nullable = false)
    private long lineTotalMinor;

    protected GroceryOrderItem() {}

    public GroceryOrderItem(UUID id, UUID orderId, UUID productId, String productName, int quantity, long unitPriceMinor) {
        this.id = id;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPriceMinor = unitPriceMinor;
        this.lineTotalMinor = unitPriceMinor * quantity;
    }

    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public UUID getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public long getUnitPriceMinor() { return unitPriceMinor; }
    public long getLineTotalMinor() { return lineTotalMinor; }
}