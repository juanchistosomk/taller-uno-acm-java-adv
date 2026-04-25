package com.taller.ecommerce.entity;

/**
 * Roles
 * ADMIN: acceso total productos, usuarios y órdenes.
 * CLIENTE: puede crear órdenes y consultar sus propias órdenes.
 */
public enum Role {
    ADMIN,
    CLIENTE
}
