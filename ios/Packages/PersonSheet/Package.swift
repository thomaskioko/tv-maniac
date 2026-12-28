// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "PersonSheet",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "PersonSheet",
            targets: ["PersonSheet"]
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
            name: "PersonSheetUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "PersonSheet",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "PersonSheetUI",
            ]
        ),
        .testTarget(
            name: "PersonSheetTests",
            dependencies: [
                "SnapshotTestingLib",
                "PersonSheetUI",
                "DesignSystem",
                "Components",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
