// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "RatingSheet",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "RatingSheet",
            targets: ["RatingSheet"]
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
            name: "RatingSheetUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "RatingSheet",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "RatingSheetUI",
            ]
        ),
        .testTarget(
            name: "RatingSheetTests",
            dependencies: [
                "SnapshotTestingLib",
                "RatingSheetUI",
                "DesignSystem",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
