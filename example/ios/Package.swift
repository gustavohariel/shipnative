// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "Inventory",
    platforms: [.macOS(.v14), .iOS(.v17)],
    products: [
        .library(name: "IntrospectionKit", targets: ["IntrospectionKit"]),
        .library(name: "InventoryCore", targets: ["InventoryCore"]),
    ],
    targets: [
        .target(name: "IntrospectionKit"),
        .target(name: "InventoryCore", dependencies: ["IntrospectionKit"]),
        .executableTarget(name: "InventoryCLI", dependencies: ["InventoryCore", "IntrospectionKit"]),
        .testTarget(name: "IntrospectionKitTests", dependencies: ["IntrospectionKit"]),
        .testTarget(name: "InventoryCoreTests", dependencies: ["InventoryCore"]),
    ]
)
