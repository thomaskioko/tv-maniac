import Foundation

public struct SwiftShow: Identifiable, Equatable {
    public var id: Int64 {
        showId
    }

    public let showId: Int64
    public let title: String
    public let posterUrl: String?
    public let backdropUrl: String?
    public let inLibrary: Bool
    public let score: Double?
    public let date: String?
    public let overview: String?
    public let logoUrl: String?
    public let headerImageUrl: String?

    public init(
        showId: Int64,
        title: String,
        posterUrl: String?,
        backdropUrl: String? = nil,
        inLibrary: Bool,
        score: Double? = nil,
        date: String? = nil,
        overview: String? = nil,
        logoUrl: String? = nil,
        headerImageUrl: String? = nil
    ) {
        self.showId = showId
        self.title = title
        self.posterUrl = posterUrl
        self.backdropUrl = backdropUrl
        self.inLibrary = inLibrary
        self.score = score
        self.date = date
        self.overview = overview
        self.logoUrl = logoUrl
        self.headerImageUrl = headerImageUrl
    }
}
