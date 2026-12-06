
package com.ecommerce.api.product.domain.model;

import com.ecommerce.api.shared.domain.exception.BusinessException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifica las reglas de negocio del producto
 * y las operaciones sobre su estado.
 */
class ProductTest {

    @Test
    @DisplayName("Debe crear un producto activo sin identificador")
    void shouldCreateActiveProduct() {

        Product product = Product.create(
                "TEC-001",
                "Teclado",
                "Teclado mecánico",
                new BigDecimal("80000")
        );

        assertThat(product.productId()).isNull();
        assertThat(product.sku()).isEqualTo("TEC-001");
        assertThat(product.name()).isEqualTo("Teclado");
        assertThat(product.description())
                .isEqualTo("Teclado mecánico");
        assertThat(product.currentPrice())
                .isEqualTo(new BigDecimal("80000.00"));
        assertThat(product.active()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    @DisplayName("Debe rechazar un SKU nulo o vacío")
    void shouldRejectInvalidSku(String sku) {

        assertThatThrownBy(() -> Product.create(
                sku,
                "Teclado",
                null,
                new BigDecimal("80000")
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El SKU es obligatorio.");
    }

    @Test
    @DisplayName("Debe rechazar un SKU superior a 64 caracteres")
    void shouldRejectLongSku() {

        assertThatThrownBy(() -> Product.create(
                "A".repeat(65),
                "Teclado",
                null,
                new BigDecimal("80000")
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El SKU no puede superar los 64 caracteres."
                );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    @DisplayName("Debe rechazar un nombre nulo o vacío")
    void shouldRejectInvalidName(String name) {

        assertThatThrownBy(() -> Product.create(
                "TEC-001",
                name,
                null,
                new BigDecimal("80000")
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El nombre del producto es obligatorio."
                );
    }

    @Test
    @DisplayName("Debe rechazar un nombre superior a 150 caracteres")
    void shouldRejectLongName() {

        assertThatThrownBy(() -> Product.create(
                "TEC-001",
                "A".repeat(151),
                null,
                new BigDecimal("80000")
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El nombre no puede superar los 150 caracteres."
                );
    }

    @Test
    @DisplayName("Debe rechazar un precio nulo")
    void shouldRejectNullPrice() {

        assertThatThrownBy(() -> createProduct(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El precio es obligatorio.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-0.01", "-80000"})
    @DisplayName("Debe rechazar precios negativos")
    void shouldRejectNegativePrice(String price) {

        assertThatThrownBy(() ->
                createProduct(new BigDecimal(price))
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("El precio no puede ser negativo.");
    }

    @Test
    @DisplayName("Debe permitir un precio igual a cero")
    void shouldAllowZeroPrice() {

        Product product = createProduct(BigDecimal.ZERO);

        assertThat(product.currentPrice())
                .isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    @DisplayName("Debe permitir el precio máximo establecido")
    void shouldAllowMaximumPrice() {

        BigDecimal price = new BigDecimal("999999999999.99");

        Product product = createProduct(price);

        assertThat(product.currentPrice()).isEqualTo(price);
    }

    @Test
    @DisplayName("Debe rechazar un precio superior al máximo")
    void shouldRejectPriceAboveMaximum() {

        assertThatThrownBy(() ->
                createProduct(new BigDecimal("1000000000000.00"))
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El precio supera el valor máximo permitido."
                );
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.123", "0.001", "80000.999"})
    @DisplayName("Debe rechazar precios con más de dos decimales significativos")
    void shouldRejectExcessiveDecimalPlaces(String price) {

        assertThatThrownBy(() ->
                createProduct(new BigDecimal(price))
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El precio admite máximo dos decimales."
                );
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    @DisplayName("Debe rechazar identificadores no positivos")
    void shouldRejectInvalidProductId(long productId) {

        assertThatThrownBy(() -> new Product(
                productId,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000"),
                true
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage(
                        "El identificador del producto debe ser positivo."
                );
    }

    @Test
    @DisplayName("Debe actualizar el producto conservando su identificador")
    void shouldUpdateProduct() {

        Product original = existingProduct();

        Product updated = original.update(
                "TEC-002",
                "Teclado inalámbrico",
                "Conexión Bluetooth",
                new BigDecimal("90000"),
                true
        );

        assertThat(updated.productId()).isEqualTo(1L);
        assertThat(updated.sku()).isEqualTo("TEC-002");
        assertThat(updated.name())
                .isEqualTo("Teclado inalámbrico");
        assertThat(updated.description())
                .isEqualTo("Conexión Bluetooth");
        assertThat(updated.currentPrice())
                .isEqualTo(new BigDecimal("90000.00"));
        assertThat(updated.active()).isTrue();

        assertThat(original.currentPrice())
                .isEqualTo(new BigDecimal("80000.00"));

        assertThat(updated).isNotSameAs(original);
    }

    @Test
    @DisplayName("Debe desactivar el producto sin modificar el original")
    void shouldDeactivateProduct() {

        Product original = existingProduct();

        Product deactivated = original.deactivate();

        assertThat(deactivated.active()).isFalse();
        assertThat(deactivated.productId()).isEqualTo(1L);
        assertThat(original.active()).isTrue();
    }

    @Test
    @DisplayName("Debe conservar el producto cuando ya está inactivo")
    void shouldKeepInactiveProduct() {

        Product inactive = existingProduct().deactivate();

        Product result = inactive.deactivate();

        assertThat(result).isSameAs(inactive);
        assertThat(result.active()).isFalse();
    }

    @Test
    @DisplayName("Debe eliminar espacios exteriores del SKU y nombre")
    void shouldNormalizeTextFields() {

        Product product = Product.create(
                "  TEC-001  ",
                "  Teclado mecánico  ",
                null,
                new BigDecimal("80000")
        );

        assertThat(product.sku()).isEqualTo("TEC-001");
        assertThat(product.name()).isEqualTo("Teclado mecánico");
        assertThat(product.description()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"80000", "80000.0", "80000.000"})
    @DisplayName("Debe normalizar el precio a dos decimales")
    void shouldNormalizePrice(String price) {

        Product product = createProduct(new BigDecimal(price));

        assertThat(product.currentPrice())
                .isEqualTo(new BigDecimal("80000.00"));
    }

    @Test
    @DisplayName("Debe aplicar las validaciones al actualizar un producto")
    void shouldValidateProductUpdate() {

        Product product = existingProduct();

        assertThatThrownBy(() -> product.update(
                product.sku(),
                product.name(),
                product.description(),
                new BigDecimal("-1000"),
                true
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessage("El precio no puede ser negativo.");

        assertThat(product.currentPrice())
                .isEqualTo(new BigDecimal("80000.00"));
    }

    /**
     * Construye un producto nuevo para las pruebas de precio.
     */
    private Product createProduct(BigDecimal price) {

        return Product.create(
                "TEC-001",
                "Teclado",
                null,
                price
        );
    }

    /**
     * Construye un producto previamente persistido.
     */
    private Product existingProduct() {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                "Teclado mecánico",
                new BigDecimal("80000"),
                true
        );
    }
}
