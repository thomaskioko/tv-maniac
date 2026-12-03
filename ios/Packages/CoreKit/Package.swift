// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "CoreKit",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "CoreKit",
            targets: ["CoreKit"]
        ),
    ],
    dependencies: [
        .package(url: "https://github.com/firebase/firebase-ios-sdk", exact: "13.1.1", traits: []),
        .package(url: "https://github.com/kean/Nuke", exact: "12.9.0"),
        .package(url: "https://github.com/getsentry/sentry-cocoa", exact: "9.30.2"),
    ],
    targets: [
        .target(
            name: "CoreKit",
            dependencies: [
                .product(name: "FirebaseCore", package: "firebase-ios-sdk"),
                .product(name: "FirebaseCrashlytics", package: "firebase-ios-sdk"),
                .product(name: "FirebaseRemoteConfig", package: "firebase-ios-sdk"),
                .product(name: "Nuke", package: "Nuke"),
                .product(name: "Sentry", package: "sentry-cocoa"),
            ]
        ),
        .testTarget(
            name: "CoreKitTests",
            dependencies: [
                "CoreKit",
                .product(name: "Sentry", package: "sentry-cocoa"),
            ]
        ),
    ],
    swiftLanguageModes: [.v5]
)
