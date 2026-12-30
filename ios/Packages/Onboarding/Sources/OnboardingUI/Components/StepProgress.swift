import Components
import DesignSystem
import SwiftUI

struct StepProgress: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    private let steps: [OnboardingScreenPage]
    private let currentIndex: Int?
    private let stepLabel: (_ current: Int, _ count: Int) -> String

    init(
        pages: [OnboardingScreenPage],
        currentPage: OnboardingScreenPage,
        stepLabel: @escaping (_ current: Int, _ count: Int) -> String
    ) {
        steps = pages.filter { $0 != .welcome }
        currentIndex = steps.firstIndex(of: currentPage)
        self.stepLabel = stepLabel
    }

    var body: some View {
        ZStack {
            if let currentIndex {
                let label = stepLabel(currentIndex + 1, steps.count)
                SegmentedProgressBar(segmentProgress: steps.indices.map { $0 <= currentIndex ? 1 : 0 })
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel(label)
                    .testTag(tags.stepProgress)
                    .onChange(of: label, initial: true) { _, newLabel in
                        AccessibilityNotification.Announcement(newLabel).post()
                    }
            }
        }
        .padding(.horizontal, theme.spacing.large)
        .frame(height: theme.spacing.xxLarge)
    }
}

#if DEBUG
    #Preview {
        StepProgress(
            pages: OnboardingScreenPage.allCases,
            currentPage: .notifications,
            stepLabel: OnboardingPreviewSamples.labels.step
        )
        .appPreview()
    }
#endif
