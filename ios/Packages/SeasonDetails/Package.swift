// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "SeasonDetails",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "SeasonDetails",
            targets: ["SeasonDetails"]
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
            name: "SeasonDetailsUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ]
        ),
        .target(
            name: "SeasonDetails",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "SeasonDetailsUI",
            ]
        ),
        .testTarget(
            name: "SeasonDetailsTests",
            dependencies: [
                "SnapshotTestingLib",
                "SeasonDetailsUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
