public struct SwiftCrewDepartment: Identifiable, Equatable {
    public var id: String {
        title
    }

    public let title: String
    public let members: [SwiftCrewMember]

    public init(title: String, members: [SwiftCrewMember]) {
        self.title = title
        self.members = members
    }
}
