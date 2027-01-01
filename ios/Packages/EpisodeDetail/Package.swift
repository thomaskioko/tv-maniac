// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "EpisodeDetail",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "EpisodeDetail",
            targets: ["EpisodeDetail"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
        .package(url: "https://github.com/kean/Nuke", exact: "14.0.2"),
    ],
    targets: [
        .target(
            name: "EpisodeDetailUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "EpisodeDetail",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "EpisodeDetailUI",
            ]
        ),
        .testTarget(
            name: "EpisodeDetailTests",
            dependencies: [
                "SnapshotTestingLib",
                "EpisodeDetailUI",
                "DesignSystem",
                "Components",
                .product(name: "Nuke", package: "Nuke"),
            ],
            exclude: ["__Snapshots__"]
        ),
        .testTarget(
            name: "EpisodeDetailMappingTests",
            dependencies: [
                "EpisodeDetail",
                "EpisodeDetailUI",
                "TvManiacKit",
            ]
        ),
    ],
    swiftLanguageModes: [.v5]
)
