// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "SectionBrowse",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "SectionBrowse",
            targets: ["SectionBrowse"]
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
            name: "SectionBrowseUI",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
            ]
        ),
        .target(
            name: "SectionBrowse",
            dependencies: [
                "DesignSystem",
                "Components",
                "Models",
                "TvManiacKit",
                "SectionBrowseUI",
            ]
        ),
        .testTarget(
            name: "SectionBrowseTests",
            dependencies: [
                "SnapshotTestingLib",
                "SectionBrowseUI",
                "DesignSystem",
                "Components",
                "Models",
            ],
            exclude: ["__Snapshots__"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
