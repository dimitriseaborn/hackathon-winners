package com.example.brillo.brioAPI;

import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Flow;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonBodyHandlerTest {
    @Test
    void deserializesIntoTheProvidedClass() {
        HttpResponse.BodySubscriber<Payload> subscriber = new JsonBodyHandler<>(Payload.class).apply(
                new HttpResponse.ResponseInfo() {
                    @Override
                    public int statusCode() {
                        return 200;
                    }

                    @Override
                    public HttpHeaders headers() {
                        return HttpHeaders.of(Map.of(), (name, value) -> true);
                    }

                    @Override
                    public HttpClient.Version version() {
                        return HttpClient.Version.HTTP_1_1;
                    }
                }
        );
        Flow.Publisher<List<ByteBuffer>> publisher = body -> {
            body.onSubscribe(new Flow.Subscription() {
                @Override
                public void request(long n) {
                }

                @Override
                public void cancel() {
                }
            });
            body.onNext(List.of(ByteBuffer.wrap("{\"value\":\"decoded\"}".getBytes(StandardCharsets.UTF_8))));
            body.onComplete();
        };

        publisher.subscribe(subscriber);

        assertEquals(new Payload("decoded"), subscriber.getBody().toCompletableFuture().join());
    }

    private record Payload(String value) {
    }
}