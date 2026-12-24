package com.example.elearningbackend.modules.orders.application.service;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Course;
import com.example.elearningbackend.modules.courses.infrastructure.persistence.repository.CourseRepository;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.entity.Enrollment;
import com.example.elearningbackend.modules.enrollments.infrastructure.persistence.repository.EnrollmentRepository;
import com.example.elearningbackend.modules.instructors.infrastructure.persistence.entity.InstructorProfile;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.PurchaseOrder;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.entity.OrderItem;
import com.example.elearningbackend.modules.orders.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.example.elearningbackend.modules.orders.application.port.PaymentGateway;
import com.example.elearningbackend.modules.orders.presentation.dto.OrderDtos.CheckoutResponse;
import com.example.elearningbackend.modules.orders.presentation.dto.OrderDtos.OrderSummary;
import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.User;
import com.example.elearningbackend.modules.users.infrastructure.persistence.repository.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final UserRepository users;
    private final CourseRepository courses;
    private final PurchaseOrderRepository orders;
    private final EnrollmentRepository enrollments;
    private final PaymentGateway gateway;

    @Value("${app.payment.commission-percent}")
    private BigDecimal commissionPercent;

    @Transactional
    public CheckoutResponse checkout(Long userId, Long courseId) {
        User user = users.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is not active");
        }

        Course course = courses.findById(courseId)
            .filter(this::purchasable)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found"));

        if (course.getInstructor().getUser().getId().equals(userId)) {
            throw conflict("You cannot buy your own course");
        }
        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please verify your email address first");
        }
        if (enrollments.existsByUserIdAndCourseId(userId, courseId)) {
            throw conflict("You already own this course");
        }

        BigDecimal price = course.getPrice();

        // free course: no order, no payment, enroll right away
        if (price.signum() == 0) {
            Enrollment enrollment = new Enrollment();
            enrollment.setUser(user);
            enrollment.setCourse(course);
            enrollments.save(enrollment);
            return new CheckoutResponse("ENROLLED", null, null);
        }

        cancelOpenOrders(userId, courseId);

        // the price and the commission come from the database, never from the browser
        BigDecimal fee = price.multiply(commissionPercent)
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        PurchaseOrder order = new PurchaseOrder();
        order.setUser(user);
        order.setTotal(price);
        order.setCurrency(course.getCurrency());
        order.setPaymentProvider(gateway.name());

        OrderItem item = new OrderItem();
        item.setPurchase(order);
        item.setCourse(course);
        item.setInstructor(course.getInstructor());
        item.setCourseTitle(course.getTitle());
        item.setPricePaid(price);
        item.setPlatformFee(fee);
        item.setInstructorEarning(price.subtract(fee));
        order.getItems().add(item);

        PurchaseOrder saved = orders.saveAndFlush(order);
        return new CheckoutResponse("PAYMENT_REQUIRED", saved.getId(), gateway.startPayment(saved));
    }

    @Transactional(readOnly = true)
    public OrderSummary getOwned(Long userId, Long orderId) {
        // an order that belongs to someone else is simply "not found"
        return orders.findByIdAndUserId(orderId, userId)
            .map(OrderSummary::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    // ---------- helpers ----------

    private boolean purchasable(Course c) {
        return Course.PUBLISHED.equals(c.getStatus())
            && InstructorProfile.APPROVED.equals(c.getInstructor().getApplicationStatus())
            && "ACTIVE".equals(c.getInstructor().getUser().getStatus());
    }

    /** Starting a new checkout for a course cancels the learner's older unpaid orders for it. */
    private void cancelOpenOrders(Long userId, Long courseId) {
        for (PurchaseOrder open : orders.findByUserIdAndStatus(userId, PurchaseOrder.PENDING)) {
            boolean sameCourse = open.getItems().stream().anyMatch(i -> i.getCourse().getId().equals(courseId));
            if (sameCourse) {
                open.setStatus(PurchaseOrder.CANCELLED);
            }
        }
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}