import SwiftUI

public extension EnvironmentValues {
    @Entry var dismissLabel: String = "Dismiss"
}

public extension View {
    func dismissLabel(_ label: String) -> some View {
        environment(\.dismissLabel, label)
    }
}
