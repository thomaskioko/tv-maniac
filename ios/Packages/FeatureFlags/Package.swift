// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "FeatureFlags",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "FeatureFlags",
            targets: ["FeatureFlags"]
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
            name: "FeatureFlags",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
            ]
        ),
        .testTarget(
            name: "FeatureFlagsTests",
            dependencies: [
                "SnapshotTestingLib",
                "FeatureFlags",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
