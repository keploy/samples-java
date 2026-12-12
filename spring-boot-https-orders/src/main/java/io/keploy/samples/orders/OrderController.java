package io.keploy.samples.orders;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
class OrderController {

    private static final Map<String, BigDecimal> PRICES_USD = Map.of(
            "keyboard", new BigDecimal("49.00"),
            "monitor", new BigDecimal("189.00"),
            "headset", new BigDecimal("79.50"));

    private final ExchangeRates rates;
    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong lastId = new AtomicLong();

    OrderController(ExchangeRates rates) {
        this.rates = rates;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Order place(@RequestBody NewOrder order) {
        BigDecimal unitPrice = order.item() == null ? null : PRICES_USD.get(order.item());
        if (unitPrice == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "We do not sell " + order.item());
        }
        if (order.quantity() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantity must be at least 1");
        }
        BigDecimal rate = rates.fromUsd(order.currency()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "We do not know the currency " + order.currency()));

        BigDecimal totalUsd = unitPrice.multiply(BigDecimal.valueOf(order.quantity()));
        BigDecimal total = totalUsd.multiply(rate).setScale(2, RoundingMode.HALF_UP);

        Order placed = new Order(lastId.incrementAndGet(), order.item(), order.quantity(),
                totalUsd, order.currency(), rate, total);
        orders.put(placed.id(), placed);
        return placed;
    }

    @GetMapping("/{id}")
    Order find(@PathVariable long id) {
        Order order = orders.get(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no order " + id);
        }
        return order;
    }

    record NewOrder(String item, int quantity, String currency) {}

    record Order(long id, String item, int quantity, BigDecimal totalUsd,
                 String currency, BigDecimal rate, BigDecimal total) {}
}
