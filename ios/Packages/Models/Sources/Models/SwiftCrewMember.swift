public struct SwiftCrewMember: Identifiable, Equatable {
    public let id: Int64
    public let name: String
    public let profileUrl: String?
    public let job: String

    public init(id: Int64, name: String, profileUrl: String?, job: String) {
        self.id = id
        self.name = name
        self.profileUrl = profileUrl
        self.job = job
    }
}
