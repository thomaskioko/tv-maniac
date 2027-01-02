// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Catalog",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Catalog",
            targets: ["Catalog"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "Catalog",
            dependencies: [
                "DesignSystem",
            ]
        ),
        .testTarget(
            name: "CatalogTests",
            dependencies: [
                "SnapshotTestingLib",
                "Catalog",
                "DesignSystem",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
