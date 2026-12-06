
package com.ecommerce.api.product.application.port.input;

import com.ecommerce.api.product.application.dto.ProductResult;
import com.ecommerce.api.product.application.dto.UpdateProductCommand;

/**
 * Define la actualización parcial de un producto.
 */
public interface UpdateProductUseCase {

    ProductResult execute(UpdateProductCommand command);
}
