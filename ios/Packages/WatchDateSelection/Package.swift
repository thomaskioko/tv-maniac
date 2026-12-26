// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "WatchDateSelection",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "WatchDateSelection",
            targets: ["WatchDateSelection"]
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
            name: "WatchDateSelectionUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "WatchDateSelection",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "WatchDateSelectionUI",
            ]
        ),
        .testTarget(
            name: "WatchDateSelectionTests",
            dependencies: [
                "SnapshotTestingLib",
                "WatchDateSelectionUI",
                "DesignSystem",
                "Components",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
