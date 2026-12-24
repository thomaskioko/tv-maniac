import SwiftUI

private let pressedScale: CGFloat = 0.96
private let pressSpring = Animation.spring(response: 0.162, dampingFraction: 0.5)

public struct PressScaleButtonStyle: ButtonStyle {
    public init() {}

    public func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? pressedScale : 1)
            .animation(pressSpring, value: configuration.isPressed)
    }
}
