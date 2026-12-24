package com.example.elearningbackend.modules.orders.infrastructure.adapter;

import com.example.elearningbackend.modules.orders.application.port.PaymentGateway;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Development only. Sends the learner to a fake payment page in our own frontend. */
@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "fake")
public class FakePaymentGateway implements PaymentGateway {

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public String name() {
        return "FAKE";
    }

    @Override
    public String startPayment(PurchaseOrder order) {
        return frontendUrl + "/pay/fake/" + order.getId();
    }
}