// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Trailers",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Trailers",
            targets: ["Trailers"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "Models", path: "../Models"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
        .package(url: "https://github.com/SvenTiigi/YouTubePlayerKit.git", exact: "2.0.5"),
    ],
    targets: [
        .target(
            name: "TrailersUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "YouTubePlayerKit",
            ]
        ),
        .target(
            name: "Trailers",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "TrailersUI",
            ]
        ),
        .testTarget(
            name: "TrailersTests",
            dependencies: [
                "SnapshotTestingLib",
                "TrailersUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
