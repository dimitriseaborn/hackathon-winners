package com.example.brillo.brioAPI;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Request;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class AuthHandler implements AutoCloseable {
    private Playwright playwright;
    private BrowserContext browserContext;
    private final AtomicReference<String> token = new AtomicReference<>("");

    public void askUserForAuthToken() {
        if (browserContext != null) {
            return;
        }

        playwright = Playwright.create();
        try {
            browserContext = playwright.chromium().launchPersistentContext(
                    Path.of("chromium-data"),
                    new BrowserType.LaunchPersistentContextOptions()
                            .setHeadless(false)
                            .setArgs(List.of("--app=https://identites.brioeducation.ca/auth"))
            );
            Consumer<Request> captureToken = request -> {
                String authorization = request.headerValue("Authorization");
                if (authorization != null && !authorization.isEmpty()) {
                    token.set(authorization);
                }
            };
            browserContext.onRequest(captureToken);
            try {
                browserContext.waitForCondition(() -> !token.get().isEmpty(), new BrowserContext.WaitForConditionOptions().setTimeout(0));
            } finally {
                browserContext.offRequest(captureToken);
            }
        } catch (RuntimeException exception) {
            playwright.close();
            playwright = null;
            browserContext = null;
            throw exception;
        }
    }

    public AtomicReference<String> getToken() {
        return token;
    }

    @Override
    public void close() {
        if (browserContext != null) {
            browserContext.close();
            browserContext = null;
        }
        if (playwright != null) {
            playwright.close();
            playwright = null;
        }
    }
}
