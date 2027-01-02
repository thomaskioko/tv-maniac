// swift-tools-version: 6.2

import PackageDescription

let package = Package(
    name: "Root",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v26),
    ],
    products: [
        .library(
            name: "Root",
            targets: ["Root"]
        ),
    ],
    dependencies: [
        .package(name: "DesignSystem", path: "../DesignSystem"),
        .package(name: "Components", path: "../Components"),
        .package(name: "TvManiacKit", path: "../TvManiacKit"),
        .package(name: "Home", path: "../Home"),
        .package(name: "ShowDetails", path: "../ShowDetails"),
        .package(name: "SeasonDetails", path: "../SeasonDetails"),
        .package(name: "Search", path: "../Search"),
        .package(name: "Settings", path: "../Settings"),
        .package(name: "Debug", path: "../Debug"),
        .package(name: "FeatureFlags", path: "../FeatureFlags"),
        .package(name: "MoreShows", path: "../MoreShows"),
        .package(name: "SectionBrowse", path: "../SectionBrowse"),
        .package(name: "GenreShows", path: "../GenreShows"),
        .package(name: "ShowList", path: "../ShowList"),
        .package(name: "CastList", path: "../CastList"),
        .package(name: "ChangeLog", path: "../ChangeLog"),
        .package(name: "PersonSheet", path: "../PersonSheet"),
        .package(name: "EpisodeDetail", path: "../EpisodeDetail"),
        .package(name: "RatingSheet", path: "../RatingSheet"),
        .package(name: "EpisodeTracking", path: "../EpisodeTracking"),
        .package(name: "WatchDateSelection", path: "../WatchDateSelection"),
        .package(name: "WhatsNew", path: "../WhatsNew"),
        .package(name: "Trailers", path: "../Trailers"),
        .package(name: "Statistics", path: "../Statistics"),
        .package(name: "Lists", path: "../Lists"),
        .package(name: "Onboarding", path: "../Onboarding"),
    ],
    targets: [
        .target(
            name: "RootUI",
            dependencies: [
                "DesignSystem",
                "Components",
            ]
        ),
        .target(
            name: "Root",
            dependencies: [
                "DesignSystem",
                "Components",
                "TvManiacKit",
                "Home",
                "ShowDetails",
                "SeasonDetails",
                "Search",
                "Settings",
                "Debug",
                "FeatureFlags",
                "MoreShows",
                "SectionBrowse",
                "GenreShows",
                "ShowList",
                "CastList",
                "ChangeLog",
                "PersonSheet",
                "EpisodeDetail",
                "RatingSheet",
                "EpisodeTracking",
                "WatchDateSelection",
                "WhatsNew",
                "Trailers",
                "Statistics",
                "Lists",
                "Onboarding",
                "RootUI",
            ]
        ),
        .testTarget(
            name: "RootTests",
            dependencies: ["RootUI"]
        ),
    ],
    swiftLanguageModes: [.v5]
)
