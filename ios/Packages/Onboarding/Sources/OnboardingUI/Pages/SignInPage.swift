import Components
import DesignSystem
import Models
import SwiftUI

struct SignInPage<Theme: ThemeItem>: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.onboardingTags) private var tags

    let providers: [SwiftAuthProvider]
    let signingInProviderId: String?
    let labels: OnboardingLabels
    let onAction: (OnboardingScreen<Theme>.Action) -> Void

    var body: some View {
        PageLayout(isContentAboveButtons: true) {
            PageHeader(
                icon: "person.fill",
                title: labels.signInTitle,
                description: labels.signInDescription
            )
        } aboveBottomBar: {
            ForEach(providers) { provider in
                ProviderButton(title: provider.label, logo: provider.logoName) {
                    onAction(.providerClicked(id: provider.id))
                }
                .testTag(tags.providerButton(provider.id))
                .overlay(alignment: .trailing) {
                    if provider.id == signingInProviderId {
                        ProgressView()
                            .tint(theme.colors.secondary)
                            .padding(.trailing, theme.spacing.large)
                    }
                }
            }
            LinkButton(title: labels.skipSignIn) { onAction(.skipSignInClicked) }
                .testTag(tags.skipSignInLink)
        } bottomBar: {
            NextBar(label: labels.next, tag: tags.signInNextButton) {
                onAction(.skipSignInClicked)
            } leading: {
                BackButton(label: labels.back) { onAction(.backClicked) }
            }
        }
        .disabled(signingInProviderId != nil)
    }
}

#if DEBUG
    #Preview {
        SignInPage<OnboardingPreviewTheme>(
            providers: OnboardingPreviewSamples.providers,
            signingInProviderId: "TRAKT",
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appPreview()
    }
#endif
