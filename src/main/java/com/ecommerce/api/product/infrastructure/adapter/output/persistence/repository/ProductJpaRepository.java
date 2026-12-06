
package com.ecommerce.api.product.infrastructure.adapter.output.persistence.repository;

import com.ecommerce.api.product.infrastructure.adapter.output.persistence.entity.ProductEntity;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.projection.ProductWithStockProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

import java.util.Optional;

/**
 * Repositorio encargado de gestionar la persistencia
 * y consulta de los productos del catálogo comercial.
 */
public interface ProductJpaRepository extends
        JpaRepository<ProductEntity, Long>,
        JpaSpecificationExecutor<ProductEntity> {


    /**
     * Condiciones compartidas entre la consulta de productos
     * y la consulta de conteo para la paginación.
     */
    String SEARCH_FILTERS = """
        FROM products p
        INNER JOIN inventory i
            ON p.product_id = i.product_id
        WHERE (:includeInactive = TRUE OR p.active = TRUE)
          AND (:sku IS NULL OR p.sku = :sku)
          AND (:name IS NULL OR LOCATE(:name, p.name) > 0)
          AND (:minPrice IS NULL OR p.current_price >= :minPrice)
          AND (:maxPrice IS NULL OR p.current_price <= :maxPrice)
          AND (:inStock = FALSE OR i.available_stock > 0)
        """;

    /**
     * Ejecuta una búsqueda paginada aplicando los criterios
     * comerciales y de disponibilidad.
     */
    @Query(
            value = """
                SELECT p.product_id AS productId,
                       p.sku AS sku,
                       p.name AS name,
                       p.description AS description,
                       p.current_price AS currentPrice,
                       p.active AS active,
                       i.available_stock AS availableStock
                """ + SEARCH_FILTERS + """
                ORDER BY p.name ASC, p.product_id ASC
                """,
            countQuery = "SELECT COUNT(*) " + SEARCH_FILTERS,
            nativeQuery = true
    )
    Page<ProductWithStockProjection> search(
            @Param("sku") String sku,
            @Param("name") String name,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("inStock") boolean inStock,
            @Param("includeInactive") boolean includeInactive,
            Pageable pageable
    );


    /**
     * Consulta un producto mediante su código comercial.
     *
     * @param sku código comercial del producto
     * @return entidad encontrada, si existe
     */
    Optional<ProductEntity> findBySku(String sku);

    /**
     * Consulta la información comercial de un producto
     * junto con sus existencias disponibles.
     *
     * @param productId identificador del producto
     * @return proyección del producto y su inventario,
     *         si existe el registro
     */
    @Query(value = """
            SELECT p.product_id AS productId,
                   p.sku AS sku,
                   p.name AS name,
                   p.description AS description,
                   p.current_price AS currentPrice,
                   p.active AS active,
                   i.available_stock AS availableStock
            FROM products p
            INNER JOIN inventory i
                ON p.product_id = i.product_id
            WHERE p.product_id = :productId
            """, nativeQuery = true)
    Optional<ProductWithStockProjection> findByIdWithStock(
            @Param("productId") Long productId
    );


    /**
     * Recupera un producto aplicando un bloqueo
     * pesimista de escritura.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM ProductEntity p
        WHERE p.productId = :productId
        """)
    Optional<ProductEntity> findByIdForUpdate(
            @Param("productId") Long productId
    );

}
