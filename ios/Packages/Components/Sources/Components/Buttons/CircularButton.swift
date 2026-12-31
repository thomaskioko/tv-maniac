import DesignSystem
import SwiftUI

public struct CircularButton: View {
    @Environment(\.appTheme) private var theme
    @State private var isPressed = false

    private let iconName: String
    private let width: CGFloat
    private let height: CGFloat
    private let containerColor: Color?
    private let minTargetSize: CGFloat?
    private let action: () -> Void

    public init(
        iconName: String,
        width: CGFloat = 40,
        height: CGFloat = 40,
        containerColor: Color? = nil,
        minTargetSize: CGFloat? = nil,
        action: @escaping () -> Void,
        isPressed: Bool = false
    ) {
        self.iconName = iconName
        self.action = action
        self.width = width
        self.height = height
        self.containerColor = containerColor
        self.minTargetSize = minTargetSize
        self.isPressed = isPressed
    }

    public var body: some View {
        Button(action: {
            isPressed = true
            action()
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) {
                isPressed = false
            }
        }) {
            ZStack {
                Circle()
                    .fill(containerColor.map(AnyShapeStyle.init) ?? AnyShapeStyle(.appSurface.opacity(0.6)))
                    .overlay(
                        Image(systemName: iconName)
                            .resizable()
                            .scaledToFit()
                            .foregroundStyle(.appOnSurface)
                            .textStyle(theme.typography.titleSmall)
                            .padding(theme.spacing.small)
                    )
                    .frame(width: width, height: height)
                    .buttonElevationEffect(isPressed: $isPressed)
            }
            .frame(minWidth: minTargetSize, minHeight: minTargetSize)
            .contentShape(minTargetSize == nil ? AnyShape(Circle()) : AnyShape(Rectangle()))
        }
        .buttonStyle(PlainButtonStyle())
    }
}

#Preview {
    CircularButton(iconName: "arrow.backward", action: {})
}
