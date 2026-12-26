import DesignSystem
import SwiftUI

public extension View {
    func watchedRowOverlay(_ label: String?, cornerRadius: CGFloat, testTag: String? = nil) -> some View {
        modifier(WatchedRowOverlay(label: label, cornerRadius: cornerRadius, testTag: testTag))
    }
}

struct WatchedRowOverlay: ViewModifier {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let label: String?
    let cornerRadius: CGFloat
    let testTag: String?

    static func fade(reduceMotion: Bool) -> Animation? {
        reduceMotion ? nil : .easeInOut(duration: 0.3)
    }

    func body(content: Content) -> some View {
        content
            .allowsHitTesting(label == nil)
            .accessibilityHidden(label != nil)
            .overlay {
                ZStack {
                    if let label {
                        watchedRow(label)
                            .transition(.opacity)
                    }
                }
                .animation(Self.fade(reduceMotion: reduceMotion), value: label != nil)
            }
            .onChange(of: label) { _, newLabel in
                guard let newLabel else { return }
                AccessibilityNotification.Announcement(newLabel).post()
            }
    }

    private func watchedRow(_ label: String) -> some View {
        HStack(spacing: theme.spacing.xSmall) {
            Image(systemName: "checkmark.circle.fill")
            Text(label)
                .lineLimit(1)
        }
        .textStyle(theme.typography.titleSmall)
        .foregroundStyle(.appScrim)
        .padding(.horizontal, theme.spacing.medium)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(.appSuccess, in: RoundedRectangle(cornerRadius: cornerRadius))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .testTag(testTag)
    }
}

#Preview {
    Text("Circle of Life")
        .frame(maxWidth: .infinity)
        .padding(TvManiacSpacingScheme.default.large)
        .watchedRowOverlay("Watched S06E01 · Circle of Life", cornerRadius: TvManiacSpacingScheme.default.xSmall)
        .padding()
        .appPreview()
}
