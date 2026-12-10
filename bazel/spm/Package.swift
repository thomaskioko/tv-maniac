// swift-tools-version: 6.2

// The remote Swift packages of ios/Packages, for rules_swift_package_manager. Bazel builds
// the local packages from the BUILD files that bazel/generate_swift_build_files.py writes.
// Package.resolved is a copy of the Xcode workspace's.

import PackageDescription

let package = Package(
    name: "TvManiacBazelDeps",
    platforms: [
        .iOS(.v26),
    ],
    dependencies: [
        .package(url: "https://github.com/firebase/firebase-ios-sdk", exact: "13.1.1", traits: []),
        .package(url: "https://github.com/getsentry/sentry-cocoa", exact: "9.30.2"),
        .package(url: "https://github.com/kean/Nuke", exact: "12.9.0"),
        .package(url: "https://github.com/openid/AppAuth-iOS.git", from: "3.0.0"),
        .package(url: "https://github.com/pointfreeco/swift-snapshot-testing.git", exact: "1.19.7"),
        .package(url: "https://github.com/SvenTiigi/YouTubePlayerKit.git", from: "2.0.5"),
    ]
)
