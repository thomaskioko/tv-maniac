// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "MyShows",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "MyShows",
            targets: ["MyShows"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "Models", path: "../Models"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "UpNext", path: "../UpNext"),
        .package(name: "SnapshotTestingLib", path: "../SnapshotTestingLib"),
    ],
    targets: [
        .target(
            name: "MyShowsUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "UpNext",
            ]
        ),
        .target(
            name: "MyShows",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "MyShowsUI",
            ]
        ),
        .testTarget(
            name: "MyShowsTests",
            dependencies: [
                "SnapshotTestingLib",
                "MyShowsUI",
                "DesignSystem",
                "Components",
                "Models",
                "UpNext",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
