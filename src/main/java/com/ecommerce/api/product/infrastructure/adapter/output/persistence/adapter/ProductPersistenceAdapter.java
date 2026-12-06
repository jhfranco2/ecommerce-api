
package com.ecommerce.api.product.infrastructure.adapter.output.persistence.adapter;

import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.domain.model.Product;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.entity.ProductEntity;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.mapper.ProductPersistenceMapper;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.repository.ProductJpaRepository;
import com.ecommerce.api.shared.domain.exception.ConflictException;
import com.ecommerce.api.product.application.dto.ProductPage;
import com.ecommerce.api.product.application.dto.ProductSearchQuery;
import com.ecommerce.api.product.infrastructure.adapter.output.persistence.projection.ProductWithStockProjection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ecommerce.api.product.application.dto.ProductResult;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Implementa las operaciones de persistencia del catálogo
 * mediante Spring Data JPA y MapStruct.
 */
@Repository
@RequiredArgsConstructor
public class ProductPersistenceAdapter
        implements ProductRepositoryPort {

    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;

    private final ProductJpaRepository repository;
    private final ProductPersistenceMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Product save(Product product) {

        try {

            ProductEntity entity = mapper.toEntity(product);

            ProductEntity savedEntity =
                    repository.saveAndFlush(entity);

            return mapper.toDomain(savedEntity);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateKey(exception)) {
                throw new ConflictException(
                        "Ya existe un producto con el SKU indicado."
                );
            }

            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(Long productId) {

        return repository.findById(productId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findBySku(String sku) {

        return repository.findBySku(sku)
                .map(mapper::toDomain);
    }

    /**
     * Identifica una violación de clave única reportada
     * por el motor de base de datos MySQL.
     *
     * @param exception excepción generada durante la persistencia
     * @return verdadero si corresponde a una clave duplicada
     */
    private boolean isDuplicateKey(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof SQLException sqlException
                    && sqlException.getErrorCode()
                    == MYSQL_DUPLICATE_KEY_ERROR) {

                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }


    @Override
    @Transactional(readOnly = true)
    public Optional<ProductResult> findByIdWithStock(Long productId) {

        return repository.findByIdWithStock(productId)
                .map(mapper::toResult);
    }


    @Override
    @Transactional(readOnly = true)
    public ProductPage search(ProductSearchQuery query) {

        Pageable pageable = PageRequest.of(
                query.page(),
                query.size()
        );

        Page<ProductWithStockProjection> result = repository.search(
                query.sku(),
                query.name(),
                query.minPrice(),
                query.maxPrice(),
                Boolean.TRUE.equals(query.inStock()),
                query.includeInactive(),
                pageable
        );

        List<ProductResult> products = result.getContent()
                .stream()
                .map(mapper::toResult)
                .toList();

        return new ProductPage(
                products,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements()
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Product> findByIdForUpdate(Long productId) {

        return repository.findByIdForUpdate(productId)
                .map(mapper::toDomain);
    }


}
