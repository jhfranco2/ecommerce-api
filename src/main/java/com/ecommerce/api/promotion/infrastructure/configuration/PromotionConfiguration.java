
package com.ecommerce.api.promotion.infrastructure.configuration;

import com.ecommerce.api.promotion.application.dto.PromotionCommand;
import com.ecommerce.api.promotion.application.dto.PromotionPage;
import com.ecommerce.api.promotion.application.port.input.PromotionUseCase;
import com.ecommerce.api.promotion.application.port.output.PromotionRepositoryPort;
import com.ecommerce.api.promotion.application.usecase.PromotionService;
import com.ecommerce.api.promotion.domain.model.PromotionWindow;

import com.ecommerce.api.shared.application.port.output.AuditPort;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Configura los casos de uso y límites transaccionales
 * de las ventanas promocionales.
 */
@Configuration(proxyBeanMethods = false)
public class PromotionConfiguration {

    @Bean
    public PromotionUseCase promotionUseCase(
            PromotionRepositoryPort repository,
            AuditPort auditPort,
            PlatformTransactionManager transactionManager
    ) {

        PromotionService service = new PromotionService(
                repository,
                auditPort
        );

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        return new PromotionUseCase() {

            @Override
            public PromotionPage listPromotions(
                    int page,
                    int size
            ) {

                return service.listPromotions(page, size);
            }

            @Override
            public PromotionWindow getPromotion(
                    Long promotionWindowId
            ) {

                return service.getPromotion(
                        promotionWindowId
                );
            }

            @Override
            public PromotionWindow createPromotion(
                    PromotionCommand command
            ) {

                return transactionTemplate.execute(
                        status -> service.createPromotion(command)
                );
            }

            @Override
            public PromotionWindow replacePromotion(
                    Long promotionWindowId,
                    PromotionCommand command
            ) {

                return transactionTemplate.execute(
                        status -> service.replacePromotion(
                                promotionWindowId,
                                command
                        )
                );
            }
        };
    }
}
