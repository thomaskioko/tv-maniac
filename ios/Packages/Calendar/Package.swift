// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Calendar",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Calendar",
            targets: ["Calendar"]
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
            name: "CalendarUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ]
        ),
        .target(
            name: "Calendar",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "CalendarUI",
            ]
        ),
        .testTarget(
            name: "CalendarTests",
            dependencies: [
                "SnapshotTestingLib",
                "CalendarUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
        .testTarget(
            name: "CalendarMappingTests",
            dependencies: [
                "Calendar",
                "CalendarUI",
                "TvManiacKit",
            ]
        ),
    ],
    swiftLanguageModes: [.v5]
)
