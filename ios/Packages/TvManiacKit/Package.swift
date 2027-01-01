// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "TvManiacKit",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "TvManiacKit",
            targets: ["TvManiacKit"]
        ),
    ],
    dependencies: [
        .package(url: "https://github.com/firebase/firebase-ios-sdk", exact: "13.3.0", traits: []),
        .package(name: "CoreKit", path: "../CoreKit"),
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Models", path: "../Models"),
        .package(name: "Components", path: "../Components"),
        .package(name: "TraktAuthKit", path: "../TraktAuthKit"),
    ],
    targets: [
        .target(
            name: "TvManiacKit",
            dependencies: [
                "CoreKit",
                "DesignSystem",
                "Models",
                "Components",
                "TraktAuthKit",
                .product(name: "FirebaseCrashlytics", package: "firebase-ios-sdk"),
                .product(name: "FirebaseRemoteConfig", package: "firebase-ios-sdk"),
            ]
        ),
        .testTarget(
            name: "TvManiacKitMappingTests",
            dependencies: ["TvManiacKit", "DesignSystem", "Models"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
