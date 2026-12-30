// AI-assisted experiment; Dart 3, no external dependencies.
// Run: dart paged_feed.dart
import 'dart:async';

typedef Page = ({List<int> items, String? next});
typedef Loader = Future<Page> Function(String? cursor);

class PagedFeed {
  PagedFeed(this.load);
  final Loader load;
  List<int> _items = [];
  List<int> get items => List.unmodifiable(_items);
  String? _cursor;
  bool _started = false;
  bool busy = false;
  Object? error;
  int _generation = 0;
  bool get hasMore => !_started || _cursor != null;

  Future<void> next() async {
    if (busy || !hasMore) return;
    final generation = _generation;
    busy = true;
    error = null;
    try {
      final page = await load(_cursor);
      if (generation != _generation) return;
      if (page.next != null && page.next == _cursor) {
        throw StateError('Cursor did not advance');
      }
      _items = {..._items, ...page.items}.toList();
      _cursor = page.next;
      _started = true;
    } catch (e) {
      if (generation == _generation) error = e;
    } finally {
      if (generation == _generation) busy = false;
    }
  }

  Future<void> refresh() {
    _generation++;
    _items = [];
    _cursor = null;
    _started = false;
    busy = false;
    return next();
  }
}

void check(bool condition, String name) {
  if (!condition) throw StateError(name);
  print('PASS: $name');
}

Future<void> main() async {
  var calls = 0;
  final first = Completer<Page>();
  final feed = PagedFeed((cursor) async {
    calls++;
    if (calls == 1) return first.future;
    if (calls == 2) throw StateError('temporary failure');
    return (items: [2, 3], next: null);
  });
  final pending = feed.next();
  await feed.next();
  check(calls == 1, 'concurrent load suppressed');
  first.complete((items: [1, 2], next: 'p2'));
  await pending;
  check(feed.items.join(',') == '1,2' && feed.hasMore, 'first page');
  await feed.next();
  check(feed.error != null && feed.items.length == 2 && !feed.busy, 'failure preserves state');
  await feed.next();
  check(feed.items.join(',') == '1,2,3' && feed.error == null, 'retry deduplicates');
  await feed.next();
  check(calls == 3 && !feed.hasMore, 'terminal page');

  final stale = Completer<Page>();
  var refreshCalls = 0;
  final refreshing = PagedFeed((_) async {
    if (++refreshCalls == 1) return stale.future;
    return (items: [9], next: null);
  });
  final old = refreshing.next();
  await refreshing.refresh();
  stale.complete((items: [8], next: 'old'));
  await old;
  check(refreshing.items.join(',') == '9' && !refreshing.busy, 'stale page ignored');

  final stuck = PagedFeed((_) async => (items: [1], next: 'same'));
  await stuck.next();
  await stuck.next();
  check(stuck.error is StateError && stuck.items.length == 1, 'nonadvancing cursor rejected');
}
