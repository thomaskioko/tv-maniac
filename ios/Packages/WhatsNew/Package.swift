// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "WhatsNew",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "WhatsNew",
            targets: ["WhatsNew"]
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
            name: "WhatsNewUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "WhatsNew",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "WhatsNewUI",
            ]
        ),
        .testTarget(
            name: "WhatsNewTests",
            dependencies: [
                "SnapshotTestingLib",
                "WhatsNewUI",
                "DesignSystem",
                "Components",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
