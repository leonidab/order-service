package com.labr.orderservice.ordering.api;

import com.labr.orderservice.ordering.application.port.in.GetOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PayOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PlaceOrderUseCase;
import com.labr.orderservice.ordering.domain.error.IllegalOrderStateException;
import com.labr.orderservice.ordering.domain.error.OrderNotFoundException;
import com.labr.orderservice.ordering.domain.model.*;
import com.labr.orderservice.shared.domain.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockitoBean PlaceOrderUseCase placeOrderUseCase;
    @MockitoBean PayOrderUseCase payOrderUseCase;
    @MockitoBean GetOrderUseCase getOrderUseCase;

    @Test
    void placeOrder_returns201WithOrderBody() throws Exception {
        var order = samplePendingOrder();
        when(placeOrderUseCase.place(any())).thenReturn(order);

        var body = Map.of(
                "customerId", UUID.randomUUID().toString(),
                "lines", List.of(Map.of("productId", UUID.randomUUID().toString(), "quantity", 2))
        );

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.id").isNotEmpty());
    }

    @Test
    void placeOrder_withMissingCustomerId_returns400() throws Exception {
        var body = Map.of("lines", List.of(Map.of("productId", UUID.randomUUID().toString(), "quantity", 1)));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getOrder_returns200WhenFound() throws Exception {
        var order = samplePendingOrder();
        when(getOrderUseCase.get(order.getId().value())).thenReturn(order);

        mockMvc.perform(get("/api/orders/{id}", order.getId().value()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId().value().toString()));
    }

    @Test
    void getOrder_returns404WhenNotFound() throws Exception {
        var id = UUID.randomUUID();
        when(getOrderUseCase.get(id)).thenThrow(new OrderNotFoundException(id));

        mockMvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void payOrder_returns200OnSuccess() throws Exception {
        var order = samplePendingOrder();
        order.pay(new PaymentRef("PAY-001"));
        when(payOrderUseCase.pay(any())).thenReturn(order);

        var body = Map.of("paymentRef", "PAY-001");

        mockMvc.perform(post("/api/orders/{id}/pay", order.getId().value())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paymentRef").value("PAY-001"));
    }

    @Test
    void payOrder_returns409WhenIllegalStateTransition() throws Exception {
        var orderId = UUID.randomUUID();
        when(payOrderUseCase.pay(any()))
                .thenThrow(new IllegalOrderStateException("pay", OrderStatus.PAID));

        var body = Map.of("paymentRef", "PAY-001");

        mockMvc.perform(post("/api/orders/{id}/pay", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_TRANSITION"));
    }

    @Test
    void payOrder_withBlankPaymentRef_returns400() throws Exception {
        var orderId = UUID.randomUUID();
        var body = Map.of("paymentRef", "");

        mockMvc.perform(post("/api/orders/{id}/pay", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private Order samplePendingOrder() {
        var line = new OrderLine(
                new OrderLineId(UUID.randomUUID()),
                UUID.randomUUID(),
                "Widget",
                new Quantity(1),
                new Money(new BigDecimal("10.00"))
        );
        var order = Order.create(new CustomerId(UUID.randomUUID()), List.of(line));
        order.pullEvents();
        return order;
    }
}
