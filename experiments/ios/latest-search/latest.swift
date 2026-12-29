// AI-assisted experiment, 2026-12-29.
// Run: swiftc -swift-version 6 -parse-as-library latest.swift -o /tmp/latest && /tmp/latest
actor LatestSearch {
    private var generation = 0
    private(set) var value: String?
    func begin() -> Int { generation += 1; return generation }
    @discardableResult
    func finish(_ token: Int, value: String) -> Bool {
        guard token == generation else { return false }
        self.value = value
        return true
    }
    func invalidate() { generation += 1; value = nil }
}
@main struct Checks {
    static func main() async {
        let state = LatestSearch()
        let first = await state.begin()
        let second = await state.begin()
        let accepted = await state.finish(second, value: "new")
        precondition(accepted)
        let stale = await state.finish(first, value: "old")
        precondition(!stale)
        let current = await state.value
        precondition(current == "new")
        let third = await state.begin()
        await state.invalidate()
        let invalidated = await state.finish(third, value: "late")
        precondition(!invalidated)
        let cleared = await state.value
        precondition(cleared == nil)
        print("5 checks passed")
    }
}
