package com.example.brillo.brioAPI;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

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
            browserContext.onRequest(request -> {
                if (request.headerValue("Authorization") != null && !request.headerValue("Authorization").isEmpty()) {
                    token.set(request.headerValue("Authorization"));
                }
            });
            browserContext.waitForCondition(() -> !token.get().isEmpty());
            browserContext.close();
            System.out.println(token.get());
        } catch (RuntimeException exception) {
            playwright.close();
            playwright = null;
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
