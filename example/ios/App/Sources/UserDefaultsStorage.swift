import Foundation
import InventoryCore

final class UserDefaultsStorage: Storage {
    func string(forKey key: String) -> String? {
        UserDefaults.standard.string(forKey: key)
    }

    func set(_ value: String, forKey key: String) {
        UserDefaults.standard.set(value, forKey: key)
    }

    func remove(forKey key: String) {
        UserDefaults.standard.removeObject(forKey: key)
    }
}
