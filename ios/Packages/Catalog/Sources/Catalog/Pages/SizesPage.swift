import DesignSystem
import SwiftUI

struct SizesPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn(spacing: theme.spacing.large) {
            PageSection("Border") {
                border("thin", TvManiacBorder.thin)
                border("regular", TvManiacBorder.regular)
                border("thick", TvManiacBorder.thick)
            }
            PageSection("Icon") {
                icon("medium", TvManiacIconSize.medium)
                icon("large", TvManiacIconSize.large)
            }
            PageSection("Control") {
                control("small", TvManiacControlSize.small)
                control("medium", TvManiacControlSize.medium)
                control("large", TvManiacControlSize.large)
            }
            PageSection("Compact window") { layout(.compact) }
            PageSection("Medium window") { layout(.medium) }
            PageSection("Expanded window") { layout(.expanded) }
            PageSection("Image") {
                EntryRow("posterAspect", value: ImageDimens.posterAspect.label)
                EntryRow("backdropAspect", value: ImageDimens.backdropAspect.label)
                EntryRow("castAspect", value: ImageDimens.castAspect.label)
                EntryRow("gridItemSpacing", value: ImageDimens.gridItemSpacing.points)
            }
        }
    }

    private func border(_ name: String, _ width: CGFloat) -> some View {
        EntryRow(name, value: width.points) {
            Rectangle()
                .strokeBorder(theme.colors.accent, lineWidth: width)
                .frame(width: TvManiacControlSize.small, height: TvManiacControlSize.small)
        }
    }

    private func icon(_ name: String, _ size: CGFloat) -> some View {
        EntryRow(name, value: size.points) {
            Image(systemName: "star.fill")
                .resizable()
                .scaledToFit()
                .foregroundStyle(theme.colors.onBackground)
                .frame(width: size, height: size)
        }
    }

    private func control(_ name: String, _ size: CGFloat) -> some View {
        EntryRow(name, value: size.points) {
            RoundedRectangle(cornerRadius: theme.shapes.small)
                .fill(theme.colors.accent)
                .frame(width: size, height: size)
        }
    }

    @ViewBuilder
    private func layout(_ window: WidthSizeClass) -> some View {
        EntryRow("bodyMargin", value: ImageDimens.bodyMargin(window).points)
        EntryRow("gutter", value: ImageDimens.gutter(window).points)
        EntryRow("posterColumns", value: "\(ImageDimens.posterColumns(window))")
        EntryRow("posterWidth", value: ImageDimens.posterWidth(window).points)
        EntryRow("backdropCardWidth", value: ImageDimens.backdropCardWidth(window).points)
        EntryRow("castCardWidth", value: ImageDimens.castCardWidth(window).points)
        EntryRow("compactThumbnailWidth", value: ImageDimens.compactThumbnailWidth(window).points)
    }
}

#Preview {
    ScrollView {
        SizesPage()
    }
    .appPreview()
}
