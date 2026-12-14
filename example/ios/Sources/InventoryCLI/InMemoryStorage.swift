import InventoryCore

@MainActor
final class InMemoryStorage: SecretStorage {
    private var values: [String: String]

    init(_ values: [String: String] = [:]) {
        self.values = values
    }

    func string(forKey key: String) -> String? { values[key] }
    func set(_ value: String, forKey key: String) { values[key] = value }
    func remove(forKey key: String) { values[key] = nil }
}
