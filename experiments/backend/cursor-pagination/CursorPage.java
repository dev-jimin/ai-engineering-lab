import java.util.List;
import java.util.Objects;

/** AI-generated lab. Run with JDK 21: java CursorPage.java */
public record CursorPage<T>(List<T> items, Long nextCursor) {
    public CursorPage {
        items = List.copyOf(items);
    }

    public record Row<T>(long id, T value) {}

    // PostgreSQL: SELECT id, title FROM posts WHERE id < ? ORDER BY id DESC LIMIT ?
    // Omit WHERE on the first page. Bind size + 1 for LIMIT.
    public static <T> CursorPage<T> from(List<Row<T>> rows, int size) {
        Objects.requireNonNull(rows);
        if (size < 1 || size > 100 || rows.size() > size + 1) {
            throw new IllegalArgumentException("Expected size 1..100 and at most size + 1 rows");
        }
        for (int i = 1; i < rows.size(); i++) {
            if (rows.get(i - 1).id() <= rows.get(i).id()) {
                throw new IllegalArgumentException("Expected unique IDs in descending order");
            }
        }
        Long cursor = rows.size() > size ? rows.get(size - 1).id() : null;
        return new CursorPage<>(rows.stream().limit(size).map(Row::value).toList(), cursor);
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static void rejects(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected invalid input");
    }

    public static void main(String[] args) {
        var a = new Row<>(9, "A");
        var b = new Row<>(6, "B");
        var c = new Row<>(2, "C");
        var first = from(List.of(a, b, c), 2);
        check(first.equals(new CursorPage<>(List.of("A", "B"), 6L)));
        var afterInsert = List.of(new Row<>(10, "new"), a, b, c);
        var remaining = afterInsert.stream().filter(r -> r.id() < first.nextCursor()).toList();
        check(from(remaining, 2).equals(new CursorPage<>(List.of("C"), null)));
        check(from(List.of(a, b), 2).nextCursor() == null);
        check(from(List.of(), 1).equals(new CursorPage<>(List.of(), null)));
        check(from(List.of(a, b), 1).nextCursor() == 9L);
        rejects(() -> from(List.of(), 0));
        rejects(() -> from(List.of(), 101));
        rejects(() -> from(List.of(a, b, c), 1));
        rejects(() -> from(List.of(a, a), 1));
        rejects(() -> from(List.of(b, a), 1));
        System.out.println("10 checks passed");
    }
}
