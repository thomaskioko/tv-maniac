import DesignSystem
import SwiftUI

struct MotionPage: View {
    var body: some View {
        PageColumn {
            MotionRow(name: "medium", duration: TvManiacMotion.medium)
            MotionRow(name: "slow", duration: TvManiacMotion.slow)
        }
    }
}

private struct MotionRow: View {
    @Environment(\.appTheme) private var theme
    @State private var moved = false
    let name: String
    let duration: TimeInterval

    var body: some View {
        Button {
            withAnimation(.easeInOut(duration: duration)) { moved.toggle() }
        } label: {
            EntryRow(name, value: "\((duration * 1000).label) ms") {
                RoundedRectangle(cornerRadius: theme.shapes.small)
                    .fill(theme.colors.accent)
                    .frame(width: TvManiacControlSize.small, height: TvManiacControlSize.small)
                    .offset(x: moved ? theme.spacing.xxxLarge : theme.spacing.none)
                    .frame(width: theme.spacing.xxxLarge + TvManiacControlSize.small, alignment: .leading)
            }
            .padding(.vertical, theme.spacing.xSmall)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    ScrollView {
        MotionPage()
    }
    .appPreview()
}
