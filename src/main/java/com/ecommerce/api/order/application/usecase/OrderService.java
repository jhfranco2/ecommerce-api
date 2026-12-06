
package com.ecommerce.api.order.application.usecase;

import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.domain.model.MovementType;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.application.port.input.OrderUseCase;
import com.ecommerce.api.order.application.port.output.OrderRepositoryPort;
import com.ecommerce.api.order.domain.model.*;

import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;

import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.UserAccount;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Implementa el registro transaccional de compras,
 * aplicación de descuentos y consulta del historial.
 */
public class OrderService implements OrderUseCase {

    private static final BigDecimal MAX_AMOUNT =
            new BigDecimal("999999999999.99");

    private final OrderRepositoryPort orderRepository;
    private final ProductRepositoryPort productRepository;
    private final InventoryRepositoryPort inventoryRepository;
    private final PromotionRepositoryPort promotionRepository;
    private final UserRepositoryPort userRepository;
    private final AuditPort auditPort;
    private final Clock clock;
    private final int frequentCustomerThreshold;

    public OrderService(
            OrderRepositoryPort orderRepository,
            ProductRepositoryPort productRepository,
            InventoryRepositoryPort inventoryRepository,
            PromotionRepositoryPort promotionRepository,
            UserRepositoryPort userRepository,
            AuditPort auditPort,
            Clock clock,
            int frequentCustomerThreshold
    ) {

        if (frequentCustomerThreshold < 1) {
            throw new IllegalArgumentException(
                    "El umbral de frecuencia debe ser mayor que cero."
            );
        }

        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.promotionRepository = promotionRepository;
        this.userRepository = userRepository;
        this.auditPort = auditPort;
        this.clock = clock;
        this.frequentCustomerThreshold = frequentCustomerThreshold;
    }

    @Override
    public Order createOrder(CreateOrderCommand command) {

        if (command == null || command.orderType() == null) {
            throw invalidRequest(
                    "Los datos de la orden son obligatorios."
            );
        }

        validateId(command.userId());

        Map<Long, Integer> quantities =
                validateRequestedItems(command);

        // Serializa las compras del mismo usuario.
        userRepository.findByIdForUpdate(command.userId())
                .filter(UserAccount::active)
                .orElseThrow(() -> new UnauthorizedException(
                        "La cuenta no está disponible."
                ));

        if (command.orderType() == OrderType.RANDOM) {

            int limit = ThreadLocalRandom.current()
                    .nextInt(1, 4);

            orderRepository.findRandomProductIds(limit)
                    .forEach(id -> quantities.put(id, 1));

            if (quantities.isEmpty()) {
                throw new ConflictException(
                        "No existen productos disponibles para una compra aleatoria."
                );
            }
        }

        Map<Long, Product> products = new LinkedHashMap<>();

        // Se bloquean primero los productos, en orden ascendente.
        for (Long productId : quantities.keySet()) {

            Product product = productRepository
                    .findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No se encontró el producto " + productId + "."
                    ));

            if (!product.active()) {
                throw new ConflictException(
                        "El producto " + productId + " está inactivo."
                );
            }

            products.put(productId, product);
        }

        Map<Long, Inventory> previousStock = new LinkedHashMap<>();
        Map<Long, Inventory> updatedStock = new LinkedHashMap<>();

        BigDecimal subtotal = new BigDecimal("0.00");

        // Se validan todas las existencias antes de persistir.
        for (var entry : quantities.entrySet()) {

            Long productId = entry.getKey();
            int quantity = entry.getValue();

            Product product = products.get(productId);

            Inventory inventory = inventoryRepository
                    .findByProductIdForUpdate(productId)
                    .orElseThrow(() -> new IllegalStateException(
                            "No existe el inventario del producto " + productId
                    ));

            Inventory updated = inventory.applyMovement(-quantity);

            previousStock.put(productId, inventory);
            updatedStock.put(productId, updated);

            subtotal = subtotal.add(
                    product.currentPrice().multiply(
                            BigDecimal.valueOf(quantity)
                    )
            );
        }

        if (subtotal.compareTo(MAX_AMOUNT) > 0) {

            throw invalidRequest(
                    "El importe de la orden supera el máximo permitido."
            );
        }

        Instant placedAt = clock.instant()
                .truncatedTo(ChronoUnit.MICROS);

        PromotionWindow promotion = promotionRepository
                .findActiveAt(placedAt)
                .orElse(null);

        boolean frequentCustomer = promotion != null
                && orderRepository.countByUserId(command.userId())
                >= frequentCustomerThreshold;

        OrderDiscount discount = OrderDiscount.calculate(
                promotion,
                command.orderType(),
                frequentCustomer
        );

        OrderSummary summary = orderRepository.insertOrder(
                command.userId(),
                discount.promotionWindowId(),
                placedAt,
                command.orderType(),
                subtotal,
                discount.baseDiscountPct(),
                discount.frequentDiscountPct()
        );

        List<OrderItem> items = new ArrayList<>();

        for (var entry : quantities.entrySet()) {

            Long productId = entry.getKey();
            int quantity = entry.getValue();

            OrderItem item = orderRepository.insertItem(
                    summary.orderId(),
                    productId,
                    quantity,
                    products.get(productId).currentPrice()
            );

            items.add(item);

            inventoryRepository.updateStock(
                    updatedStock.get(productId)
            );

            InventoryMovement movement =
                    new InventoryMovement(
                            null,
                            productId,
                            item.orderItemId(),
                            command.userId(),
                            MovementType.SALE,
                            -quantity,
                            "Venta asociada a la orden " + summary.orderId(),
                            placedAt
                    );

            InventoryMovement savedMovement =
                    inventoryRepository.saveMovement(movement);

            auditPort.record(
                    command.userId(),
                    "UPDATE",
                    "inventory",
                    productId,
                    Map.of(
                            "availableStock",
                            previousStock.get(productId).availableStock()
                    ),
                    Map.of(
                            "availableStock",
                            updatedStock.get(productId).availableStock(),
                            "movementId", savedMovement.movementId(),
                            "orderId", summary.orderId(),
                            "quantityChange", -quantity
                    )
            );
        }

        recordOrderAudit(summary, items);

        return new Order(summary, items);
    }

    @Override
    public OrderPage listOrders(
            Long userId,
            boolean administrator,
            int page,
            int size
    ) {

        validateId(userId);

        if (page < 0 || size < 1 || size > 100
                || (long) page * size > Integer.MAX_VALUE) {

            throw invalidRequest(
                    "Los parámetros de paginación son inválidos."
            );
        }

        return orderRepository.findPage(
                administrator ? null : userId,
                page,
                size
        );
    }

    @Override
    public Order getOrder(
            Long orderId,
            Long userId,
            boolean administrator
    ) {

        validateId(orderId);
        validateId(userId);

        return orderRepository.findById(
                orderId,
                administrator ? null : userId
        ).orElseThrow(() -> new ResourceNotFoundException(
                "La orden no está disponible."
        ));
    }

    /**
     * Valida los productos solicitados y establece un orden
     * consistente de adquisición de bloqueos.
     */
    private Map<Long, Integer> validateRequestedItems(
            CreateOrderCommand command
    ) {

        Map<Long, Integer> quantities = new TreeMap<>();

        List<CreateOrderCommand.Item> items = command.items();

        if (command.orderType() == OrderType.RANDOM) {

            if (items != null && !items.isEmpty()) {
                throw invalidRequest(
                        "Una compra aleatoria no admite productos seleccionados."
                );
            }

            return quantities;
        }

        if (items == null || items.isEmpty()) {
            throw invalidRequest(
                    "La orden debe contener al menos un producto."
            );
        }

        for (CreateOrderCommand.Item item : items) {

            if (item == null) {
                throw invalidRequest(
                        "La línea de compra es inválida."
                );
            }

            validateId(item.productId());

            if (item.quantity() == null || item.quantity() <= 0) {

                throw invalidRequest(
                        "La cantidad debe ser mayor que cero."
                );
            }

            if (quantities.putIfAbsent(
                    item.productId(),
                    item.quantity()
            ) != null) {

                throw invalidRequest(
                        "No se permiten productos duplicados en la orden."
                );
            }
        }

        return quantities;
    }

    private void recordOrderAudit(
            OrderSummary summary,
            List<OrderItem> items
    ) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("userId", summary.userId());
        data.put("orderType", summary.orderType().name());
        data.put("promotionWindowId", summary.promotionWindowId());
        data.put("placedAt", summary.placedAt().toString());
        data.put("subtotal", summary.subtotal());
        data.put("appliedBaseDiscountPct",
                summary.appliedBaseDiscountPct());
        data.put("appliedFrequentDiscountPct",
                summary.appliedFrequentDiscountPct());
        data.put("discountAmount", summary.discountAmount());
        data.put("total", summary.total());

        data.put("items", items.stream()
                .map(item -> Map.of(
                        "orderItemId", item.orderItemId(),
                        "productId", item.productId(),
                        "quantity", item.quantity(),
                        "unitSalePrice", item.unitSalePrice()
                ))
                .toList());

        auditPort.record(
                summary.userId(),
                "CREATE",
                "orders",
                summary.orderId(),
                null,
                data
        );
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw invalidRequest(
                    "El identificador debe ser mayor que cero."
            );
        }
    }

    private BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
