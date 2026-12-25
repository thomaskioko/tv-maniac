// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Statistics",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Statistics",
            targets: ["Statistics"]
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
            name: "StatisticsUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "Statistics",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "StatisticsUI",
            ]
        ),
        .testTarget(
            name: "StatisticsTests",
            dependencies: [
                "SnapshotTestingLib",
                "StatisticsUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
