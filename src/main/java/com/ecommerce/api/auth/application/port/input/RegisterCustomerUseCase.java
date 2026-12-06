package com.ecommerce.api.auth.application.port.input;

import com.ecommerce.api.auth.application.dto.RegisterCustomerCommand;
import com.ecommerce.api.user.application.dto.UserResult;

/**
 * Define el registro público de cuentas de cliente.
 */
public interface RegisterCustomerUseCase {

    UserResult execute(RegisterCustomerCommand command);
}