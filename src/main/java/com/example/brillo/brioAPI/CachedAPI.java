package com.example.brillo.brioAPI;

import com.example.brillo.brioAPI.dto.EchelleCote;
import com.example.brillo.brioAPI.dto.ListeSession;
import com.example.brillo.brioAPI.dto.ResultatsCours;
import com.example.brillo.brioAPI.dto.UserInfo;
import com.example.brillo.domaine.Cours;
import com.example.brillo.domaine.Evaluation;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;

public final class CachedAPI implements BrioAPI {
    private static final long CACHE_DURATION_NANOS = Duration.ofMinutes(5).toNanos();

    private final BrioAPI delegate;
    private final LongSupplier nanoTime;
    private final ConcurrentMap<CacheKey, CacheEntry> cache = new ConcurrentHashMap<>();

    public CachedAPI(BrioAPI delegate) {
        this(delegate, System::nanoTime);
    }

    CachedAPI(BrioAPI delegate, LongSupplier nanoTime) {
        this.delegate = Objects.requireNonNull(delegate);
        this.nanoTime = Objects.requireNonNull(nanoTime);
    }

    @Override
    public UserInfo getUserInfo() {
        return cached(key("getUserInfo"), null, ignored -> delegate.getUserInfo());
    }

    @Override
    public EchelleCote getEchelleCote(String idCour) {
        return cached(key("getEchelleCote", idCour), null,
                ignored -> delegate.getEchelleCote(idCour));
    }

    @Override
    public ListeSession getSessions() {
        return cached(key("getSessions"), null, ignored -> delegate.getSessions());
    }

    @Override
    public List<Cours> getListeCours(String session, Consumer<String> warnings) {
        return cached(key("getListeCours", session), warnings,
                warningConsumer -> delegate.getListeCours(session, warningConsumer));
    }

    @Override
    public List<Evaluation> getListeEvaluations(String idCour, String nomCours, Consumer<String> warnings) {
        return cached(key("getListeEvaluations", idCour, nomCours), warnings,
                warningConsumer -> delegate.getListeEvaluations(idCour, nomCours, warningConsumer));
    }

    @Override
    public ResultatsCours getResultatsCours(String idCours) {
        return cached(key("getResultatsCours", idCours), null,
                ignored -> delegate.getResultatsCours(idCours));
    }

    private <T> T cached(CacheKey key, Consumer<String> warnings,
                         Function<Consumer<String>, T> request) {
        boolean[] cacheHit = {false};
        CacheEntry entry = cache.compute(key, (ignored, existing) -> {
            long now = nanoTime.getAsLong();
            if (existing != null && now - existing.cachedAtNanos() < CACHE_DURATION_NANOS) {
                cacheHit[0] = true;
                return existing;
            }

            List<String> capturedWarnings = new ArrayList<>();
            Consumer<String> forwardingWarnings = warnings == null ? null : warning -> {
                capturedWarnings.add(warning);
                warnings.accept(warning);
            };
            T response = request.apply(forwardingWarnings);
            return new CacheEntry(response, List.copyOf(capturedWarnings), nanoTime.getAsLong());
        });

        if (cacheHit[0] && warnings != null) {
            entry.warnings().forEach(warnings);
        }
        @SuppressWarnings("unchecked")
        T response = (T) entry.response();
        return response;
    }

    private static CacheKey key(String method, Object... arguments) {
        return new CacheKey(method, Arrays.asList(arguments));
    }

    private record CacheKey(String method, List<Object> arguments) {
    }

    private record CacheEntry(Object response, List<String> warnings, long cachedAtNanos) {
    }
}