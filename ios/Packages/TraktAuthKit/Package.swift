// swift-tools-version: 6.2
import PackageDescription

let package = Package(
    name: "TraktAuthKit",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "TraktAuthKit",
            targets: ["TraktAuthKit"]
        ),
    ],
    dependencies: [
        .package(
            url: "https://github.com/openid/AppAuth-iOS.git",
            exact: "3.1.0"
        ),
    ],
    targets: [
        .target(
            name: "TraktAuthKit",
            dependencies: [
                .product(name: "AppAuth", package: "AppAuth-iOS"),
            ],
            path: "Sources/TraktAuthKit"
        ),
    ],
    swiftLanguageModes: [.v5]
)
