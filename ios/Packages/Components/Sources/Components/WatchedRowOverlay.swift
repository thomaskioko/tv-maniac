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

    @State private var shownLabel: String?
    @State private var appearedAt = Date.distantFuture

    init(label: String?, cornerRadius: CGFloat, testTag: String?) {
        self.label = label
        self.cornerRadius = cornerRadius
        self.testTag = testTag
        _shownLabel = State(initialValue: label)
    }

    private static let settleSeconds: TimeInterval = 0.5

    static func fade(reduceMotion: Bool) -> Animation? {
        reduceMotion ? nil : .easeInOut(duration: TvManiacMotion.slow)
    }

    func body(content: Content) -> some View {
        content
            .allowsHitTesting(label == nil)
            .accessibilityHidden(label != nil)
            .overlay {
                ZStack {
                    if let shownLabel {
                        watchedRow(shownLabel)
                            .transition(.opacity)
                    }
                }
            }
            .onAppear { appearedAt = .now }
            .task(id: label) {
                let isSettled = Date.now.timeIntervalSince(appearedAt) > Self.settleSeconds
                withAnimation(isSettled ? Self.fade(reduceMotion: reduceMotion) : nil) { shownLabel = label }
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
