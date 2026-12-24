package com.example.elearningbackend.modules.orders.application.port;

import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
public interface PaymentGateway {

    /** Short name stored on the order, for example FAKE or STRIPE. */
    String name();

    /** Prepares the payment and returns the URL the learner must be sent to. */
    String startPayment(PurchaseOrder order);
}