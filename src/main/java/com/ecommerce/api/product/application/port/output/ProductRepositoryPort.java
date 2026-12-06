
package com.ecommerce.api.product.application.port.output;

import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.domain.model.Product;

import java.util.Optional;

/**
 * Define las operaciones de persistencia requeridas
 * por los casos de uso del catálogo de productos.
 */
public interface ProductRepositoryPort {

    /**
     * Almacena un producto nuevo o actualiza uno existente.
     *
     * @param product producto que se desea almacenar
     * @return producto persistido con su identificador
     */
    Product save(Product product);

    /**
     * Consulta un producto mediante su identificador.
     *
     * @param productId identificador del producto
     * @return producto encontrado, si existe
     */
    Optional<Product> findById(Long productId);

    /**
     * Consulta un producto mediante su código comercial.
     *
     * @param sku código comercial del producto
     * @return producto encontrado, si existe
     */
    Optional<Product> findBySku(String sku);

    /**
     * Consulta la información comercial de un producto
     * junto con sus existencias disponibles.
     *
     * @param productId identificador del producto
     * @return información comercial e inventario,
     *         si existe el producto
     */
    Optional<ProductResult> findByIdWithStock(Long productId);

    /**
     * Consulta los productos que coinciden con los criterios
     * comerciales y de disponibilidad especificados.
     *
     * @param query criterios de búsqueda y paginación
     * @return página de productos encontrados
     */
    ProductPage search(ProductSearchQuery query);

    /**
     * Consulta un producto para su modificación exclusiva
     * dentro de una transacción.
     *
     * @param productId identificador del producto
     * @return producto encontrado, si existe
     */
    Optional<Product> findByIdForUpdate(Long productId);
}
