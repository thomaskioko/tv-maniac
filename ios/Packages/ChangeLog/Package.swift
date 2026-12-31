// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "ChangeLog",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "ChangeLog",
            targets: ["ChangeLog"]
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
            name: "ChangeLogUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "ChangeLog",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "ChangeLogUI",
            ]
        ),
        .testTarget(
            name: "ChangeLogTests",
            dependencies: [
                "SnapshotTestingLib",
                "ChangeLogUI",
                "DesignSystem",
                "Components",
            ],
            exclude: ["__Snapshots__"]
        ),
        .testTarget(
            name: "ChangeLogMappingTests",
            dependencies: [
                "ChangeLog",
                "ChangeLogUI",
                "TvManiacKit",
            ]
        ),
    ],
    swiftLanguageModes: [.v5]
)
