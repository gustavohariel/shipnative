import Foundation
import InventoryCore
import Security

/// Secrets in the Keychain, readable after the first unlock and never moved to another device.
final class KeychainStorage: SecretStorage {
    func string(forKey key: String) -> String? {
        var query = item(key)
        query[kSecReturnData as String] = true
        var result: AnyObject?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess, let data = result as? Data else {
            return nil
        }
        return String(decoding: data, as: UTF8.self)
    }

    func set(_ value: String, forKey key: String) {
        let data = Data(value.utf8)
        if SecItemUpdate(item(key) as CFDictionary, [kSecValueData as String: data] as CFDictionary) == errSecItemNotFound {
            var added = item(key)
            added[kSecValueData as String] = data
            added[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            SecItemAdd(added as CFDictionary, nil)
        }
    }

    func remove(forKey key: String) {
        SecItemDelete(item(key) as CFDictionary)
    }

    private func item(_ key: String) -> [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: Bundle.main.bundleIdentifier ?? "InventoryMobile",
            kSecAttrAccount as String: key,
        ]
    }
}
