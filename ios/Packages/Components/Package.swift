// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Components",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Components",
            targets: ["Components"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Models", path: "../Models"),
        .package(url: "https://github.com/kean/Nuke", exact: "12.9.0"),
        .package(url: "https://github.com/SvenTiigi/YouTubePlayerKit.git", exact: "2.0.5"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "Components",
            dependencies: [
                "DesignSystem",
                "Models",
                .product(name: "Nuke", package: "Nuke"),
                .product(name: "NukeUI", package: "Nuke"),
                "YouTubePlayerKit",
            ],
            resources: [
                .process("Resources"),
            ]
        ),
        .testTarget(
            name: "ComponentsTests",
            dependencies: [
                "SnapshotTestingLib",
                "Components",
                "DesignSystem",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
