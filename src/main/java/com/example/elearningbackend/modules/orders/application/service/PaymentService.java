package com.example.elearningbackend.modules.orders.application.service;

import com.example.elearningbackend.common.mail.EmailService;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.OrderItem;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.repository.PurchaseOrderRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PurchaseOrderRepository orders;
    private final EnrollmentRepository enrollments;
    private final EmailService emailService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    /** Called when the gateway confirms the money arrived. Safe to call more than once. */
    @Transactional
    public void markPaid(Long orderId, String providerRef) {
        PurchaseOrder order = orders.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (PurchaseOrder.PAID.equals(order.getStatus())) {
            return; // already processed: do nothing, create nothing
        }
        if (!PurchaseOrder.PENDING.equals(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order is " + order.getStatus());
        }

        User learner = order.getUser();
        for (OrderItem item : order.getItems()) {
            if (enrollments.existsByUserIdAndCourseId(learner.getId(), item.getCourse().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "You already own this course");
            }
        }

        order.setStatus(PurchaseOrder.PAID);
        order.setProviderRef(providerRef);
        order.setPaidAt(LocalDateTime.now());

        for (OrderItem item : order.getItems()) {
            Enrollment enrollment = new Enrollment();
            enrollment.setUser(learner);
            enrollment.setCourse(item.getCourse());
            enrollment.setOrderItem(item);
            enrollments.save(enrollment);

            emailService.sendAfterCommit(learner.getEmail(), "Payment received: " + item.getCourseTitle(),
                "Hi " + learner.getFullName() + ",\n\n"
              + "Thank you! We received your payment of " + item.getPricePaid() + " " + order.getCurrency()
              + " for \"" + item.getCourseTitle() + "\".\n"
              + "Order number: " + order.getId() + "\n\n"
              + "Start learning: " + frontendUrl + "/my-learning");

            User teacher = item.getInstructor().getUser();
            emailService.sendAfterCommit(teacher.getEmail(), "New enrollment: " + item.getCourseTitle(),
                "Hi " + teacher.getFullName() + ",\n\n"
              + "A learner just enrolled in \"" + item.getCourseTitle() + "\".\n"
              + "Your earning from this sale: " + item.getInstructorEarning() + " " + order.getCurrency() + ".");
        }
    }

    @Transactional
    public void markFailed(Long orderId) {
        PurchaseOrder order = orders.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (!PurchaseOrder.PENDING.equals(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order is " + order.getStatus());
        }
        order.setStatus(PurchaseOrder.FAILED);
    }
}