
package com.ecommerce.api.product.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.entity.ProductEntity;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.mapper.ProductPersistenceMapper;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.repository.ProductJpaRepository;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.projection.ProductWithStockProjection;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mapstruct.factory.Mappers;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica el adaptador de persistencia de productos,
 * incluyendo las conversiones entre modelos y la
 * traducción de excepciones de integridad.
 */
@ExtendWith(MockitoExtension.class)
class ProductPersistenceAdapterTest {

    @Mock
    private ProductJpaRepository repository;

    @Captor
    private ArgumentCaptor<ProductEntity> entityCaptor;

    private ProductPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {

        ProductPersistenceMapper mapper =
                Mappers.getMapper(ProductPersistenceMapper.class);

        adapter = new ProductPersistenceAdapter(
                repository,
                mapper
        );
    }

    @Test
    @DisplayName("Debe almacenar un producto nuevo y retornar su identificador")
    void shouldSaveNewProduct() {

        Product product = newProduct();

        when(repository.saveAndFlush(any(ProductEntity.class)))
                .thenReturn(persistedEntity());

        Product result = adapter.save(product);

        verify(repository)
                .saveAndFlush(entityCaptor.capture());

        ProductEntity captured = entityCaptor.getValue();

        assertThat(captured.getProductId()).isNull();
        assertThat(captured.getSku()).isEqualTo("TEC-001");
        assertThat(captured.getName()).isEqualTo("Teclado");
        assertThat(captured.getDescription()).isNull();
        assertThat(captured.getCurrentPrice())
                .isEqualTo(new BigDecimal("80000.00"));
        assertThat(captured.isActive()).isTrue();

        assertThat(result).isEqualTo(persistedProduct());
    }

    @Test
    @DisplayName("Debe actualizar un producto conservando su identificador")
    void shouldUpdateExistingProduct() {

        Product updated = persistedProduct().update(
                "TEC-002",
                "Teclado inalámbrico",
                "Conexión Bluetooth",
                new BigDecimal("90000"),
                false
        );

        ProductEntity updatedEntity = new ProductEntity(
                1L,
                "TEC-002",
                "Teclado inalámbrico",
                "Conexión Bluetooth",
                new BigDecimal("90000.00"),
                false
        );

        when(repository.saveAndFlush(any(ProductEntity.class)))
                .thenReturn(updatedEntity);

        Product result = adapter.save(updated);

        verify(repository)
                .saveAndFlush(entityCaptor.capture());

        ProductEntity captured = entityCaptor.getValue();

        assertThat(captured.getProductId()).isEqualTo(1L);
        assertThat(captured.getSku()).isEqualTo("TEC-002");
        assertThat(captured.getName())
                .isEqualTo("Teclado inalámbrico");
        assertThat(captured.getDescription())
                .isEqualTo("Conexión Bluetooth");
        assertThat(captured.getCurrentPrice())
                .isEqualTo(new BigDecimal("90000.00"));
        assertThat(captured.isActive()).isFalse();

        assertThat(result).isEqualTo(updated);
    }

    @Test
    @DisplayName("Debe consultar un producto mediante su identificador")
    void shouldFindProductById() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(persistedEntity()));

        Optional<Product> result = adapter.findById(1L);

        assertThat(result)
                .contains(persistedProduct());

        verify(repository).findById(1L);
    }

    @Test
    @DisplayName("Debe retornar vacío cuando el identificador no existe")
    void shouldReturnEmptyWhenIdDoesNotExist() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Product> result = adapter.findById(99L);

        assertThat(result).isEmpty();

        verify(repository).findById(99L);
    }

    @Test
    @DisplayName("Debe consultar un producto mediante su SKU")
    void shouldFindProductBySku() {

        when(repository.findBySku("TEC-001"))
                .thenReturn(Optional.of(persistedEntity()));

        Optional<Product> result = adapter.findBySku("TEC-001");

        assertThat(result)
                .contains(persistedProduct());

        verify(repository).findBySku("TEC-001");
    }

    @Test
    @DisplayName("Debe retornar vacío cuando el SKU no existe")
    void shouldReturnEmptyWhenSkuDoesNotExist() {

        when(repository.findBySku("UNKNOWN"))
                .thenReturn(Optional.empty());

        Optional<Product> result = adapter.findBySku("UNKNOWN");

        assertThat(result).isEmpty();

        verify(repository).findBySku("UNKNOWN");
    }

    @Test
    @DisplayName("Debe traducir una clave duplicada a una excepción de conflicto")
    void shouldTranslateDuplicateKeyException() {

        SQLException sqlException = new SQLException(
                "Duplicate entry",
                "23000",
                1062
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Violación de clave única.",
                        sqlException
                );

        when(repository.saveAndFlush(any(ProductEntity.class)))
                .thenThrow(exception);

        assertThatThrownBy(() -> adapter.save(newProduct()))
                .isInstanceOf(ConflictException.class)
                .hasMessage(
                        "Ya existe un producto con el SKU indicado."
                );
    }

    @Test
    @DisplayName("Debe propagar otros errores de integridad")
    void shouldPropagateOtherIntegrityViolations() {

        SQLException sqlException = new SQLException(
                "Integrity constraint violation",
                "23000",
                1452
        );

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Violación de integridad referencial.",
                        sqlException
                );

        when(repository.saveAndFlush(any(ProductEntity.class)))
                .thenThrow(exception);

        assertThatThrownBy(() -> adapter.save(newProduct()))
                .isSameAs(exception);
    }


    @Test
    @DisplayName("Debe consultar un producto junto con su inventario")
    void shouldFindProductWithStock() {

        ProductWithStockProjection projection = buildProjection();

        when(repository.findByIdWithStock(1L))
                .thenReturn(Optional.of(projection));

        Optional<ProductResult> result =
                adapter.findByIdWithStock(1L);

        assertThat(result).isPresent();

        assertThat(result.orElseThrow().product().productId())
                .isEqualTo(1L);

        assertThat(result.orElseThrow().availableStock())
                .isEqualTo(20);
    }

    @Test
    @DisplayName("Debe retornar vacío cuando no encuentra el producto")
    void shouldReturnEmptyProductWithStock() {

        when(repository.findByIdWithStock(99L))
                .thenReturn(Optional.empty());

        assertThat(adapter.findByIdWithStock(99L)).isEmpty();
    }

    @Test
    @DisplayName("Debe buscar productos con inventario y paginación")
    void shouldSearchProductsWithStock() {

        ProductWithStockProjection projection = buildProjection();

        PageRequest pageable = PageRequest.of(0, 20);

        ProductSearchQuery query = new ProductSearchQuery(
                null, "Teclado", null, null,
                true, false, 0, 20
        );

        when(repository.search(
                null,
                "Teclado",
                null,
                null,
                true,
                false,
                pageable
        )).thenReturn(
                new PageImpl<>(List.of(projection), pageable, 1)
        );

        ProductPage result = adapter.search(query);

        assertThat(result.items()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);

        assertThat(result.items().get(0).availableStock())
                .isEqualTo(20);
    }

    @Test
    @DisplayName("Debe consultar un producto para su modificación")
    void shouldFindProductForUpdate() {

        ProductEntity entity = new ProductEntity(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000.00"),
                true
        );

        when(repository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(entity));

        Optional<Product> result =
                adapter.findByIdForUpdate(1L);

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().productId()).isEqualTo(1L);
    }

    /**
     * Construye una proyección simulada del producto
     * y sus existencias disponibles.
     */
    private ProductWithStockProjection buildProjection() {

        ProductWithStockProjection projection =
                mock(ProductWithStockProjection.class);

        when(projection.getProductId()).thenReturn(1L);
        when(projection.getSku()).thenReturn("TEC-001");
        when(projection.getName()).thenReturn("Teclado");
        when(projection.getDescription()).thenReturn(null);

        when(projection.getCurrentPrice())
                .thenReturn(new BigDecimal("80000.00"));

        when(projection.getActive()).thenReturn(true);
        when(projection.getAvailableStock()).thenReturn(20);

        return projection;
    }


    /**
     * Construye un producto nuevo sin identificador.
     */
    private Product newProduct() {

        return Product.create(
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000")
        );
    }

    /**
     * Representa una entidad previamente persistida.
     */
    private ProductEntity persistedEntity() {

        return new ProductEntity(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000.00"),
                true
        );
    }

    /**
     * Representa un producto previamente persistido.
     */
    private Product persistedProduct() {

        return new Product(
                1L,
                "TEC-001",
                "Teclado",
                null,
                new BigDecimal("80000.00"),
                true
        );
    }
}
