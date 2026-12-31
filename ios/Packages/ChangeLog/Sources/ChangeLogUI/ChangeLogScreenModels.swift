public extension ChangeLogScreen {
    enum Kind: Equatable {
        case new
        case improved
        case fixed
    }

    struct Change: Identifiable, Equatable {
        public let id: Int
        public let kind: Kind
        public let kindLabel: String
        public let title: String
        public let subtitle: String

        public init(id: Int, kind: Kind, kindLabel: String, title: String, subtitle: String) {
            self.id = id
            self.kind = kind
            self.kindLabel = kindLabel
            self.title = title
            self.subtitle = subtitle
        }
    }

    struct Release: Identifiable, Equatable {
        public let id: Int
        public let version: String
        public let date: String
        public let latestLabel: String?
        public let changes: [Change]

        public init(id: Int, version: String, date: String, latestLabel: String? = nil, changes: [Change]) {
            self.id = id
            self.version = version
            self.date = date
            self.latestLabel = latestLabel
            self.changes = changes
        }
    }

    struct State: Equatable {
        public let title: String
        public let backLabel: String
        public let releases: [Release]

        public init(title: String, backLabel: String, releases: [Release]) {
            self.title = title
            self.backLabel = backLabel
            self.releases = releases
        }
    }

    struct Tags {
        public let screen: String?
        public let backButton: String?
        public let list: String?
        public let release: (Int) -> String?
        public let change: (Int, Int) -> String?

        public init(
            screen: String? = nil,
            backButton: String? = nil,
            list: String? = nil,
            release: @escaping (Int) -> String? = { _ in nil },
            change: @escaping (Int, Int) -> String? = { _, _ in nil }
        ) {
            self.screen = screen
            self.backButton = backButton
            self.list = list
            self.release = release
            self.change = change
        }
    }
}
