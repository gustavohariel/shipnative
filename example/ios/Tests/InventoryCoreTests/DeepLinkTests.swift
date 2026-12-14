import InventoryCore
import Testing

struct DeepLinkTests {
    @Test(arguments: [
        ("inventory://products/1", DeepLink.product(id: "1")),
        ("inventory://products/abc-42", .product(id: "abc-42")),
        ("inventory://settings", .settings),
    ])
    func parsesKnownLinks(url: String, link: DeepLink) {
        #expect(DeepLink(url: url) == link)
    }

    @Test(arguments: [
        "",
        "inventory://",
        "inventory://products",
        "inventory://products/",
        "inventory://products/1/edit",
        "inventory://settings/",
        "inventory://orders/1",
        "https://example.com/products/1",
        "inventory:/products/1",
    ])
    func rejectsEverythingElse(url: String) {
        #expect(DeepLink(url: url) == nil)
    }
}
