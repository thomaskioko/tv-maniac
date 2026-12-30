import Components
import DesignSystem
import SwiftUI

struct StepDots: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.onboardingTags) private var tags

    private let steps: [OnboardingScreenPage]
    private let currentIndex: Int?
    private let isOverPosters: Bool
    private let stepLabel: (_ current: Int, _ count: Int) -> String

    init(
        pages: [OnboardingScreenPage],
        currentPage: OnboardingScreenPage,
        isOverPosters: Bool = false,
        stepLabel: @escaping (_ current: Int, _ count: Int) -> String
    ) {
        steps = pages.filter { $0 != .welcome }
        currentIndex = steps.firstIndex(of: currentPage)
        self.isOverPosters = isOverPosters
        self.stepLabel = stepLabel
    }

    var body: some View {
        ZStack {
            if let currentIndex {
                let label = stepLabel(currentIndex + 1, steps.count)
                HStack(spacing: theme.spacing.xSmall) {
                    ForEach(steps.indices, id: \.self) { index in
                        Capsule()
                            .fill(index == currentIndex ? theme.colors.secondary : theme.colors.onSurface.opacity(0.24))
                            .frame(width: index == currentIndex ? 24 : 8, height: 8)
                    }
                }
                .padding(theme.spacing.xSmall)
                .background(theme.colors.background.opacity(isOverPosters ? 0.7 : 0), in: Capsule())
                .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: currentIndex)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(label)
                .testTag(tags.stepDots)
                .onChange(of: label, initial: true) { _, newLabel in
                    AccessibilityNotification.Announcement(newLabel).post()
                }
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: theme.spacing.xxLarge)
    }
}

#if DEBUG
    #Preview {
        StepDots(
            pages: OnboardingScreenPage.allCases,
            currentPage: .notifications,
            stepLabel: OnboardingPreviewSamples.labels.step
        )
        .appPreview()
    }
#endif
