// AI-assisted experiment; Java 21, synthetic data only.
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class IdempotencyDemo {
    record Key(String tenant, String token) {}
    record Entry(String payload, String response) {}
    static final class Store {
        private final ConcurrentHashMap<Key, Entry> entries = new ConcurrentHashMap<>();
        String execute(Key key, String payload, java.util.function.Supplier<String> action) {
            Objects.requireNonNull(key); Objects.requireNonNull(payload);
            if (key.tenant() == null || key.tenant().isBlank() || key.token() == null || key.token().isBlank())
                throw new IllegalArgumentException("invalid key");
            return entries.compute(key, (k, old) -> {
                if (old != null) {
                    if (!old.payload().equals(payload)) throw new IllegalStateException("payload conflict");
                    return old;
                }
                return new Entry(payload, Objects.requireNonNull(action.get()));
            }).response();
        }
    }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void rejects(Class<? extends RuntimeException> type, Runnable action) {
        try { action.run(); } catch (RuntimeException e) { if (type.isInstance(e)) return; throw e; }
        throw new AssertionError("expected exception");
    }
    public static void main(String[] args) throws Exception {
        var store = new Store(); var count = new AtomicInteger(); var key = new Key("tenant-a", "request-1");
        java.util.function.Supplier<String> action = () -> "order-" + count.incrementAndGet();
        try (var pool = Executors.newFixedThreadPool(8)) {
            var start = new CountDownLatch(1); var jobs = new ArrayList<Future<String>>();
            for (int i = 0; i < 32; i++) jobs.add(pool.submit(() -> { start.await(); return store.execute(key, "item-a", action); }));
            start.countDown();
            for (var job : jobs) check(job.get(5, TimeUnit.SECONDS).equals("order-1"));
        }
        check(count.get() == 1); System.out.println("PASS concurrent replay");
        rejects(IllegalStateException.class, () -> store.execute(key, "item-b", action));
        check(count.get() == 1); System.out.println("PASS payload conflict");
        check(store.execute(new Key("tenant-b", "request-1"), "item-a", action).equals("order-2"));
        System.out.println("PASS tenant isolation");
        var retry = new Key("tenant-a", "request-2");
        rejects(IllegalArgumentException.class, () -> store.execute(retry, "item-a", () -> { throw new IllegalArgumentException("failed"); }));
        check(store.execute(retry, "item-a", action).equals("order-3")); System.out.println("PASS retry after failure");
        rejects(IllegalArgumentException.class, () -> store.execute(new Key("tenant-a", " "), "item-a", action));
        check(count.get() == 3); System.out.println("PASS invalid key");
    }
}
