import SwiftUI

private let pressedScale: CGFloat = 0.96
private let pressStiffness: Double = 1500
private let pressSpring = Animation.spring(response: 2 * Double.pi / pressStiffness.squareRoot(), dampingFraction: 0.5)

public struct PressScaleButtonStyle: ButtonStyle {
    public init() {}

    public func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? pressedScale : 1)
            .animation(pressSpring, value: configuration.isPressed)
    }
}
