// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Debug",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Debug",
            targets: ["Debug"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "Models", path: "../Models"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "DebugUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ]
        ),
        .target(
            name: "Debug",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "DebugUI",
            ]
        ),
        .testTarget(
            name: "DebugTests",
            dependencies: [
                "SnapshotTestingLib",
                "DebugUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
