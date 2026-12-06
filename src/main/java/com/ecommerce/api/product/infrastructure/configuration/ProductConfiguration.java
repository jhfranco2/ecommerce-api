
package com.ecommerce.api.product.infrastructure.configuration;

import com.ecommerce.api.product.application.port.input.CreateProductUseCase;
import com.ecommerce.api.product.application.port.output.ProductRepositoryPort;
import com.ecommerce.api.product.application.usecase.CreateProductService;
import com.ecommerce.api.shared.application.port.output.AuditPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.ecommerce.api.product.application.port.input.GetProductUseCase;
import com.ecommerce.api.product.application.usecase.GetProductService;
import com.ecommerce.api.product.application.port.input.ListProductsUseCase;
import com.ecommerce.api.product.application.usecase.ListProductsService;
import com.ecommerce.api.product.application.port.input.UpdateProductUseCase;
import com.ecommerce.api.product.application.port.input.DeactivateProductUseCase;
import com.ecommerce.api.product.application.usecase.ProductMutationService;

/**
 * Configura las dependencias y los límites transaccionales
 * de los casos de uso del catálogo de productos.
 */
@Configuration(proxyBeanMethods = false)
public class ProductConfiguration {

    /**
     * Configura el caso de uso de creación de productos
     * dentro de una transacción de negocio.
     *
     * @param repository puerto de persistencia de productos
     * @param auditPort puerto de registro de auditoría
     * @param transactionManager administrador de transacciones
     * @return caso de uso de creación de productos
     */
    @Bean
    public CreateProductUseCase createProductUseCase(
            ProductRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        CreateProductService service =
                new CreateProductService(
                        repository,
                        auditPort
                );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return command -> transactionTemplate.execute(
                status -> service.execute(command)
        );
    }


    /**
     * Configura el caso de uso encargado de consultar
     * la información comercial y las existencias de un producto.
     *
     * @param repository puerto de persistencia de productos
     * @return caso de uso de consulta
     */
    @Bean
    public GetProductUseCase getProductUseCase(
            ProductRepositoryPort repository
    ) {
        return new GetProductService(repository);
    }

    /**
     * Configura el caso de uso de búsqueda multicriterio
     * del catálogo de productos.
     */
    @Bean
    public ListProductsUseCase listProductsUseCase(
            ProductRepositoryPort repository
    ) {
        return new ListProductsService(repository);
    }


    @Bean
    public UpdateProductUseCase updateProductUseCase(
            ProductRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        ProductMutationService service =
                new ProductMutationService(repository, auditPort);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return command -> transactionTemplate.execute(
                status -> service.execute(command)
        );
    }

    @Bean
    public DeactivateProductUseCase deactivateProductUseCase(
            ProductRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        ProductMutationService service =
                new ProductMutationService(repository, auditPort);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        return (productId, actorId) ->
                transactionTemplate.executeWithoutResult(
                        status -> service.execute(productId, actorId)
                );
    }


}
