package com.lien.grocery.api;

import com.lien.grocery.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GroceryDtos {

    private GroceryDtos() {}

    public record Money(long amountMinor, String currency) {}

    public record OrderItemRequest(
            @NotNull UUID productId,
            @Min(1) @Max(50) int quantity
    ) {}

    public record PlaceOrderRequest(
            @NotNull UUID storeId,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record OrderTransitionRequest(@NotNull GroceryOrderAction action) {}

    public record StoreResponse(UUID id, String name, String area, boolean active) {
        public static StoreResponse from(Store s) {
            return new StoreResponse(s.getId(), s.getName(), s.getArea(), s.isActive());
        }
    }

    public record ProductResponse(
            UUID id, UUID storeId, String sku, String name, String category, Money price, int stockQty
    ) {
        public static ProductResponse from(Product p) {
            return new ProductResponse(
                    p.getId(), p.getStoreId(), p.getSku(), p.getName(), p.getCategory(),
                    new Money(p.getUnitPriceMinor(), p.getCurrency()), p.getStockQty()
            );
        }
    }

    public record OrderItemResponse(
            UUID productId, String productName, int quantity, long unitPriceMinor, long lineTotalMinor
    ) {
        public static OrderItemResponse from(GroceryOrderItem i) {
            return new OrderItemResponse(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPriceMinor(), i.getLineTotalMinor());
        }
    }

    public record GroceryOrderResponse(
            UUID orderId,
            UUID storeId,
            UUID customerAccountId,
            UUID assignedPartnerAccountId,
            Money total,
            GroceryOrderStatus status,
            List<OrderItemResponse> items,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static GroceryOrderResponse from(GroceryOrder o, List<GroceryOrderItem> items) {
            return new GroceryOrderResponse(
                    o.getId(), o.getStoreId(), o.getCustomerAccountId(), o.getAssignedPartnerAccountId(),
                    new Money(o.getTotalMinor(), o.getCurrency()), o.getStatus(),
                    items.stream().map(OrderItemResponse::from).toList(),
                    o.getCreatedAt(), o.getUpdatedAt()
            );
        }
    }

    public record ApiError(String code, String message, String requestId) {}
}