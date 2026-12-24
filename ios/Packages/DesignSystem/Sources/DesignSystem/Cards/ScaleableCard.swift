import SwiftUI

public struct ScaleableCard<Content: View>: View {
    private let action: () -> Void
    private let content: Content

    public init(action: @escaping () -> Void = {}, @ViewBuilder content: () -> Content) {
        self.action = action
        self.content = content()
    }

    public var body: some View {
        Button(action: action) {
            content
        }
        .buttonStyle(PressScaleButtonStyle())
    }
}

#if DEBUG
    #Preview {
        ScaleableCard {
            Text("Loki")
                .padding()
        }
        .padding()
        .appPreview()
    }
#endif
