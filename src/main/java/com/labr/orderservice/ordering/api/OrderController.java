package com.labr.orderservice.ordering.api;

import com.labr.orderservice.ordering.api.dto.OrderLineResponse;
import com.labr.orderservice.ordering.api.dto.OrderResponse;
import com.labr.orderservice.ordering.api.dto.PayOrderRequest;
import com.labr.orderservice.ordering.api.dto.PlaceOrderRequest;
import com.labr.orderservice.ordering.application.port.in.GetOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PayOrderUseCase;
import com.labr.orderservice.ordering.application.port.in.PlaceOrderUseCase;
import com.labr.orderservice.ordering.domain.model.Order;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final PlaceOrderUseCase placeOrderUseCase;
    private final PayOrderUseCase payOrderUseCase;
    private final GetOrderUseCase getOrderUseCase;

    public OrderController(PlaceOrderUseCase placeOrderUseCase, PayOrderUseCase payOrderUseCase,
                           GetOrderUseCase getOrderUseCase) {
        this.placeOrderUseCase = placeOrderUseCase;
        this.payOrderUseCase = payOrderUseCase;
        this.getOrderUseCase = getOrderUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody PlaceOrderRequest request) {
        var command = new PlaceOrderUseCase.Command(
                request.customerId(),
                request.lines().stream()
                        .map(l -> new PlaceOrderUseCase.Command.LineItem(l.productId(), l.quantity()))
                        .toList()
        );
        return toResponse(placeOrderUseCase.place(command));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable UUID id) {
        return toResponse(getOrderUseCase.get(id));
    }

    @PostMapping("/{id}/pay")
    public OrderResponse pay(@PathVariable UUID id, @Valid @RequestBody PayOrderRequest request) {
        return toResponse(payOrderUseCase.pay(new PayOrderUseCase.Command(id, request.paymentRef())));
    }



    private OrderResponse toResponse(Order order) {
        var lines = order.getLines().stream()
                .map(l -> new OrderLineResponse(
                        l.getId().value(),
                        l.getProductId(),
                        l.getProductName(),
                        l.getQuantity().value(),
                        l.getUnitPrice().amount(),
                        l.getSubtotal().amount()
                ))
                .toList();

        return new OrderResponse(
                order.getId().value(),
                order.getCustomerId().value(),
                order.getStatus().name(),
                order.getTotal().amount(),
                lines,
                order.getPaymentRef() != null ? order.getPaymentRef().value() : null,
                order.getFulfillmentRef() != null ? order.getFulfillmentRef().value() : null,
                order.getPlacedAt(),
                order.getUpdatedAt()
        );
    }
}
