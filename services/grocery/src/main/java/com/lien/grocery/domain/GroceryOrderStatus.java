package com.lien.grocery.domain;

public enum GroceryOrderStatus {
    PLACED,
    CONFIRMED,
    PACKING,
    READY_FOR_PICKUP,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED
}