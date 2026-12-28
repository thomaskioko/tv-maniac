// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Settings",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Settings",
            targets: ["Settings"]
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
            name: "SettingsUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ],
            resources: [
                .process("Resources"),
            ]
        ),
        .target(
            name: "Settings",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "SettingsUI",
            ]
        ),
        .testTarget(
            name: "SettingsTests",
            dependencies: [
                "SnapshotTestingLib",
                "SettingsUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
