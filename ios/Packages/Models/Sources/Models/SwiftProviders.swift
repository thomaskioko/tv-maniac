import Foundation

public struct SwiftProviders: Identifiable, Equatable {
    public var id: Int64 {
        providerId
    }

    public let providerId: Int64
    public let logoUrl: String?
    public let name: String
    public let offerLabel: String

    public init(providerId: Int64, logoUrl: String?, name: String, offerLabel: String) {
        self.logoUrl = logoUrl
        self.providerId = providerId
        self.name = name
        self.offerLabel = offerLabel
    }
}
