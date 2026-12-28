// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Search",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Search",
            targets: ["Search"]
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
            name: "SearchUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ]
        ),
        .target(
            name: "Search",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "SearchUI",
            ]
        ),
        .testTarget(
            name: "SearchTests",
            dependencies: [
                "SnapshotTestingLib",
                "SearchUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
