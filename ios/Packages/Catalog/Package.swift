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
        .package(name: "Components", path: "../Components"),
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(url: "https://github.com/kean/Nuke", exact: "14.0.2"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "Catalog",
            dependencies: [
                "Components",
                "DesignSystem",
                .product(name: "Nuke", package: "Nuke"),
                .product(name: "NukeUI", package: "Nuke"),
            ],
            resources: [
                .process("Resources"),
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
