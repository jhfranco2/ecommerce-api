
package com.ecommerce.api.order.application.usecase;

import com.ecommerce.api.inventory.application.port.output.InventoryRepositoryPort;
import com.ecommerce.api.inventory.domain.model.Inventory;
import com.ecommerce.api.inventory.domain.model.InventoryMovement;
import com.ecommerce.api.inventory.domain.model.MovementType;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.application.dto.OrderPage;
import com.ecommerce.api.order.application.port.output.OrderRepositoryPort;
import com.ecommerce.api.order.domain.model.*;

import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;

import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import com.ecommerce.api.user.application.port.output.UserRepositoryPort;
import com.ecommerce.api.user.domain.model.RoleName;
import com.ecommerce.api.user.domain.model.UserAccount;

import com.ecommerce.api.shared.application.port.output.AuditPort;
import com.ecommerce.api.shared.domain.exception.BusinessException;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.shared.domain.exception.ResourceNotFoundException;
import com.ecommerce.api.shared.domain.exception.UnauthorizedException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-06T18:00:00Z");

    @Mock
    private OrderRepositoryPort orderRepository;

    @Mock
    private ProductRepositoryPort productRepository;

    @Mock
    private InventoryRepositoryPort inventoryRepository;

    @Mock
    private PromotionRepositoryPort promotionRepository;

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private AuditPort auditPort;

    private OrderService service;

    @BeforeEach
    void setUp() {

        service = new OrderService(
                orderRepository,
                productRepository,
                inventoryRepository,
                promotionRepository,
                userRepository,
                auditPort,
                Clock.fixed(NOW, ZoneOffset.UTC),
                3
        );
    }

    @ParameterizedTest
    @CsvSource({
            "STANDARD,true,2,10,0,90000",
            "STANDARD,true,3,10,5,85000",
            "RANDOM,true,2,50,0,50000",
            "RANDOM,true,3,50,5,45000",
            "STANDARD,false,10,0,0,100000",
            "RANDOM,false,10,0,0,100000"
    })
    @DisplayName("Debe registrar la compra con los descuentos correspondientes")
    void shouldCreateOrder(
            OrderType type,
            boolean promotionActive,
            long previousOrders,
            String basePercentage,
            String frequentPercentage,
            String expectedTotal
    ) {

        int quantity = type == OrderType.STANDARD ? 2 : 1;

        BigDecimal price = type == OrderType.STANDARD
                ? money("50000")
                : money("100000");

        Product product = new Product(
                1L, "TEC-001", "Teclado",
                null, price, true
        );

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer()));

        if (type == OrderType.RANDOM) {

            when(orderRepository.findRandomProductIds(anyInt()))
                    .thenReturn(List.of(1L));
        }

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        when(inventoryRepository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(new Inventory(1L, 10)));

        when(promotionRepository.findActiveAt(NOW))
                .thenReturn(
                        promotionActive
                                ? Optional.of(promotion())
                                : Optional.empty()
                );

        if (promotionActive) {

            when(orderRepository.countByUserId(5L))
                    .thenReturn(previousOrders);
        }

        BigDecimal subtotal = money("100000");
        BigDecimal total = money(expectedTotal);

        OrderSummary summary = new OrderSummary(
                10L,
                5L,
                NOW,
                type,
                promotionActive ? 1L : null,
                subtotal,
                money(basePercentage),
                money(frequentPercentage),
                subtotal.subtract(total),
                total
        );

        when(orderRepository.insertOrder(
                5L,
                summary.promotionWindowId(),
                NOW,
                type,
                subtotal,
                money(basePercentage),
                money(frequentPercentage)
        )).thenReturn(summary);

        when(orderRepository.insertItem(
                10L, 1L, quantity, price
        )).thenReturn(new OrderItem(
                20L, 1L, quantity, price
        ));

        when(inventoryRepository.saveMovement(
                any(InventoryMovement.class)
        )).thenReturn(new InventoryMovement(
                30L,
                1L,
                20L,
                5L,
                MovementType.SALE,
                -quantity,
                "Venta asociada a la orden 10",
                NOW
        ));

        CreateOrderCommand command = new CreateOrderCommand(
                5L,
                type,
                type == OrderType.STANDARD
                        ? List.of(new CreateOrderCommand.Item(1L, quantity))
                        : List.of()
        );

        Order result = service.createOrder(command);

        assertThat(result.summary().total())
                .isEqualByComparingTo(expectedTotal);

        assertThat(result.items()).hasSize(1);

        assertThat(result.items().get(0).unitSalePrice())
                .isEqualByComparingTo(price);

        verify(inventoryRepository).updateStock(
                new Inventory(1L, 10 - quantity)
        );

        verify(inventoryRepository).saveMovement(argThat(
                movement ->
                        movement.movementType() == MovementType.SALE
                                && movement.quantityChange() == -quantity
                                && movement.orderItemId().equals(20L)
        ));

        verify(auditPort).record(
                eq(5L),
                eq("CREATE"),
                eq("orders"),
                eq(10L),
                isNull(),
                argThat(data ->
                        total.equals(data.get("total"))
                )
        );

        if (!promotionActive) {

            verify(orderRepository, never())
                    .countByUserId(anyLong());
        }
    }

    @Test
    @DisplayName("Debe rechazar una compra con stock insuficiente")
    void shouldRejectInsufficientStock() {

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer()));

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product(true)));

        when(inventoryRepository.findByProductIdForUpdate(1L))
                .thenReturn(Optional.of(new Inventory(1L, 1)));

        assertThatThrownBy(() -> service.createOrder(
                standardOrder(2)
        )).isInstanceOf(ConflictException.class);

        verifyNoInteractions(orderRepository, auditPort);

        verify(inventoryRepository, never())
                .updateStock(any());
    }

    @Test
    @DisplayName("Debe rechazar productos inactivos")
    void shouldRejectInactiveProduct() {

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer()));

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product(false)));

        assertThatThrownBy(() -> service.createOrder(
                standardOrder(1)
        )).isInstanceOf(ConflictException.class);

        verifyNoInteractions(
                inventoryRepository,
                orderRepository,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar productos inexistentes")
    void shouldRejectMissingProduct() {

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer()));

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createOrder(
                standardOrder(1)
        )).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(orderRepository, auditPort);
    }

    @Test
    @DisplayName("Debe rechazar productos duplicados")
    void shouldRejectDuplicateProducts() {

        CreateOrderCommand command = new CreateOrderCommand(
                5L,
                OrderType.STANDARD,
                List.of(
                        new CreateOrderCommand.Item(1L, 2),
                        new CreateOrderCommand.Item(1L, 3)
                )
        );

        assertThatThrownBy(() -> service.createOrder(command))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(
                userRepository,
                orderRepository,
                productRepository,
                inventoryRepository,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar cantidades no positivas")
    void shouldRejectInvalidQuantity() {

        assertThatThrownBy(() ->
                service.createOrder(standardOrder(0))
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(orderRepository, userRepository);
    }

    @Test
    @DisplayName("Debe rechazar compras normales sin productos")
    void shouldRejectEmptyOrder() {

        assertThatThrownBy(() -> service.createOrder(
                new CreateOrderCommand(
                        5L,
                        OrderType.STANDARD,
                        List.of()
                )
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(orderRepository, userRepository);
    }

    @Test
    @DisplayName("Debe rechazar productos enviados en compras aleatorias")
    void shouldRejectSelectedRandomProducts() {

        assertThatThrownBy(() -> service.createOrder(
                new CreateOrderCommand(
                        5L,
                        OrderType.RANDOM,
                        List.of(
                                new CreateOrderCommand.Item(1L, 1)
                        )
                )
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(orderRepository, userRepository);
    }

    @Test
    @DisplayName("Debe rechazar compras aleatorias sin candidatos")
    void shouldRejectMissingRandomCandidates() {

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer()));

        when(orderRepository.findRandomProductIds(anyInt()))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.createOrder(
                new CreateOrderCommand(
                        5L, OrderType.RANDOM, List.of()
                )
        )).isInstanceOf(ConflictException.class);

        verifyNoInteractions(
                productRepository,
                inventoryRepository,
                auditPort
        );
    }

    @Test
    @DisplayName("Debe rechazar compras de cuentas desactivadas")
    void shouldRejectInactiveCustomer() {

        when(userRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(customer().deactivate()));

        assertThatThrownBy(() -> service.createOrder(
                standardOrder(1)
        )).isInstanceOf(UnauthorizedException.class);

        verifyNoInteractions(orderRepository, productRepository);
    }

    @Test
    @DisplayName("Debe restringir el historial al cliente autenticado")
    void shouldListCustomerOrders() {

        OrderPage expected = new OrderPage(
                List.of(), 0, 20, 0
        );

        when(orderRepository.findPage(5L, 0, 20))
                .thenReturn(expected);

        assertThat(service.listOrders(5L, false, 0, 20))
                .isEqualTo(expected);

        verify(orderRepository).findPage(5L, 0, 20);
    }

    @Test
    @DisplayName("Debe permitir consultar todas las órdenes como administrador")
    void shouldListAllOrders() {

        OrderPage expected = new OrderPage(
                List.of(), 0, 20, 0
        );

        when(orderRepository.findPage(null, 0, 20))
                .thenReturn(expected);

        assertThat(service.listOrders(1L, true, 0, 20))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("Debe ocultar una orden ajena al cliente")
    void shouldRejectForeignOrder() {

        when(orderRepository.findById(10L, 5L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.getOrder(10L, 5L, false)
        ).isInstanceOf(ResourceNotFoundException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "-1,20",
            "0,0",
            "0,101",
            "2147483647,100"
    })
    @DisplayName("Debe rechazar paginación inválida")
    void shouldRejectInvalidPagination(int page, int size) {

        assertThatThrownBy(() ->
                service.listOrders(5L, false, page, size)
        ).isInstanceOf(BusinessException.class);

        verifyNoInteractions(orderRepository);
    }

    private UserAccount customer() {

        return new UserAccount(
                5L,
                "Cliente de prueba",
                "customer@example.test",
                "hash-simulado",
                RoleName.CUSTOMER,
                true,
                NOW
        );
    }

    private Product product(boolean active) {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                money("50000"),
                active
        );
    }

    private PromotionWindow promotion() {

        return new PromotionWindow(
                1L,
                "Diciembre",
                Instant.parse("2026-12-01T05:00:00Z"),
                Instant.parse("2027-01-01T05:00:00Z"),
                money("10"),
                money("50"),
                money("5")
        );
    }

    private CreateOrderCommand standardOrder(int quantity) {

        return new CreateOrderCommand(
                5L,
                OrderType.STANDARD,
                List.of(
                        new CreateOrderCommand.Item(1L, quantity)
                )
        );
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value).setScale(2);
    }
}
