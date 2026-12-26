// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "EpisodeTracking",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "EpisodeTracking",
            targets: ["EpisodeTracking"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "EpisodeTrackingUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "EpisodeTracking",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "EpisodeTrackingUI",
            ]
        ),
        .testTarget(
            name: "EpisodeTrackingTests",
            dependencies: [
                "SnapshotTestingLib",
                "EpisodeTrackingUI",
                "DesignSystem",
                "Components",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
