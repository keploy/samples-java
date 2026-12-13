package io.keploy.samples.orders;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Today's exchange rates, from a public HTTPS API. The JDK's HttpClient makes the calls, over HTTP/2. */
@Component
class ExchangeRates {

    private final RestClient api;

    ExchangeRates(@Value("${orders.exchange-rates-url}") String url) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.api = RestClient.builder()
                .baseUrl(url)
                .requestFactory(new JdkClientHttpRequestFactory(http))
                .build();
    }

    /** What one US dollar buys in this currency, or nothing for a currency the API does not know. */
    Optional<BigDecimal> fromUsd(String currency) {
        Latest latest = api.get().uri("/v6/latest/USD").retrieve().body(Latest.class);
        return Optional.ofNullable(latest.rates().get(currency));
    }

    private record Latest(Map<String, BigDecimal> rates) {}
}
