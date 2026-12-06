
package com.ecommerce.api.order.infrastructure.adapter.input.rest.request;

import com.ecommerce.api.order.application.dto.CreateOrderCommand;
import com.ecommerce.api.order.domain.model.OrderType;
import com.ecommerce.api.shared.domain.exception.BusinessException;

import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * Interpreta las solicitudes de compra normal y aleatoria.
 */
@Schema(
        name = "OrderInput",
        oneOf = {
                OrderRequest.StandardOrderInput.class,
                OrderRequest.RandomOrderInput.class
        },
        discriminatorProperty = "orderType",
        discriminatorMapping = {
                @DiscriminatorMapping(
                        value = "STANDARD",
                        schema = OrderRequest.StandardOrderInput.class
                ),
                @DiscriminatorMapping(
                        value = "RANDOM",
                        schema = OrderRequest.RandomOrderInput.class
                )
        }
)
public record OrderRequest(
        OrderType orderType,
        List<ItemInput> items
) {

    @Schema(
            name = "StandardOrderInput",
            additionalProperties = Schema.AdditionalPropertiesValue.FALSE,
            requiredProperties = {"orderType", "items"}
    )
    public record StandardOrderInput(

            @Schema(allowableValues = {"STANDARD"}, example = "STANDARD")
            String orderType,

            @io.swagger.v3.oas.annotations.media.ArraySchema(
                    minItems = 1
            )
            List<ItemInput> items
    ) {
    }

    @Schema(
            name = "RandomOrderInput",
            additionalProperties = Schema.AdditionalPropertiesValue.FALSE,
            requiredProperties = {"orderType"}
    )
    public record RandomOrderInput(

            @Schema(allowableValues = {"RANDOM"}, example = "RANDOM")
            String orderType
    ) {
    }

    @Schema(
            name = "ItemInput",
            additionalProperties = Schema.AdditionalPropertiesValue.FALSE,
            requiredProperties = {"productId", "quantity"}
    )
    public record ItemInput(

            @Schema(minimum = "1", example = "1")
            Long productId,

            @Schema(minimum = "1", example = "2")
            Integer quantity
    ) {
    }

    /**
     * Valida la estructura y tipos de datos de la solicitud.
     */
    public static OrderRequest from(JsonNode body) {

        if (body == null || !body.isObject()) {
            throw invalidRequest(
                    "La solicitud debe ser un objeto JSON."
            );
        }

        JsonNode type = body.get("orderType");

        if (type == null || !type.isTextual()) {
            throw invalidRequest(
                    "El tipo de orden es obligatorio."
            );
        }

        OrderType orderType = switch (type.textValue()) {

            case "STANDARD" -> OrderType.STANDARD;

            case "RANDOM" -> OrderType.RANDOM;

            default -> throw invalidRequest(
                    "El tipo de orden debe ser STANDARD o RANDOM."
            );
        };

        if (orderType == OrderType.RANDOM) {

            if (body.size() != 1) {

                throw invalidRequest(
                        "La compra aleatoria solo admite el campo orderType."
                );
            }

            return new OrderRequest(
                    OrderType.RANDOM,
                    List.of()
            );
        }

        JsonNode items = body.get("items");

        if (body.size() != 2
                || items == null
                || !items.isArray()
                || items.isEmpty()) {

            throw invalidRequest(
                    "La compra normal requiere una lista de productos."
            );
        }

        List<ItemInput> result = new ArrayList<>();

        for (JsonNode item : items) {

            if (!item.isObject() || item.size() != 2) {
                throw invalidRequest(
                        "La línea solo admite productId y quantity."
                );
            }

            JsonNode productId = item.get("productId");
            JsonNode quantity = item.get("quantity");

            if (productId == null
                    || !productId.isIntegralNumber()
                    || !productId.canConvertToLong()
                    || productId.longValue() <= 0) {

                throw invalidRequest(
                        "El identificador del producto es inválido."
                );
            }

            if (quantity == null
                    || !quantity.isIntegralNumber()
                    || !quantity.canConvertToInt()
                    || quantity.intValue() <= 0) {

                throw invalidRequest(
                        "La cantidad debe ser un entero positivo."
                );
            }

            result.add(new ItemInput(
                    productId.longValue(),
                    quantity.intValue()
            ));
        }

        return new OrderRequest(
                orderType,
                List.copyOf(result)
        );
    }

    /**
     * Construye el comando utilizando el comprador autenticado.
     */
    public CreateOrderCommand toCommand(Long userId) {

        return new CreateOrderCommand(
                userId,
                orderType,
                items.stream()
                        .map(item -> new CreateOrderCommand.Item(
                                item.productId(),
                                item.quantity()
                        ))
                        .toList()
        );
    }

    private static BusinessException invalidRequest(String message) {

        return new BusinessException(
                "INVALID_REQUEST",
                message
        );
    }
}
