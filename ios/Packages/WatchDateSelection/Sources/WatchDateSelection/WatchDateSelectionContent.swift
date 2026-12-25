import Components
import DesignSystem
import SwiftUI
import TvManiacKit

public struct WatchDateSelectionContent: View {
    @Environment(\.appTheme) private var theme

    private let title: String
    private let subtitle: String
    private let posterUrl: String?
    private let currentWatchedAtLabel: String?
    private let options: [WatchDateOptionRowModel]
    private let selected: WatchDateOptionRowModel.Kind
    private let confirmLabel: String
    private let dismissLabel: String
    private let notSelectedLabel: String
    private let pickerConfirmLabel: String
    private let pickerCancelLabel: String
    private let onOptionSelected: (WatchDateOptionRowModel.Kind) -> Void
    private let onDatePicked: (Date) -> Void
    private let onConfirm: () -> Void
    private let onDismiss: () -> Void

    @State private var isPickingDate = false
    @State private var chosenDate = Date.now
    @State private var latestSelectableDate = Date.now

    public init(
        title: String,
        subtitle: String,
        posterUrl: String? = nil,
        currentWatchedAtLabel: String? = nil,
        options: [WatchDateOptionRowModel],
        selected: WatchDateOptionRowModel.Kind,
        confirmLabel: String,
        dismissLabel: String,
        notSelectedLabel: String,
        pickerConfirmLabel: String,
        pickerCancelLabel: String,
        onOptionSelected: @escaping (WatchDateOptionRowModel.Kind) -> Void,
        onDatePicked: @escaping (Date) -> Void,
        onConfirm: @escaping () -> Void,
        onDismiss: @escaping () -> Void
    ) {
        self.title = title
        self.subtitle = subtitle
        self.posterUrl = posterUrl
        self.currentWatchedAtLabel = currentWatchedAtLabel
        self.options = options
        self.selected = selected
        self.confirmLabel = confirmLabel
        self.dismissLabel = dismissLabel
        self.notSelectedLabel = notSelectedLabel
        self.pickerConfirmLabel = pickerConfirmLabel
        self.pickerCancelLabel = pickerCancelLabel
        self.onOptionSelected = onOptionSelected
        self.onDatePicked = onDatePicked
        self.onConfirm = onConfirm
        self.onDismiss = onDismiss
    }

    func pickingDate(_ date: Date) -> Self {
        var copy = self
        copy._isPickingDate = State(initialValue: true)
        copy._chosenDate = State(initialValue: date)
        copy._latestSelectableDate = State(initialValue: date)
        return copy
    }

    public var body: some View {
        VStack(spacing: 0) {
            VStack(spacing: 0) {
                grabber
                header
            }
            .measuresSheetHeight()

            ViewThatFits(in: .vertical) {
                choices.measuresSheetHeight()

                ScrollView {
                    choices.measuresSheetHeight()
                }
            }

            footer
                .measuresSheetHeight()
        }
        .frame(maxWidth: .infinity)
        .screenTag(WatchDateSelectionTestTags.shared.SHEET_TEST_TAG)
    }

    private var grabber: some View {
        RoundedRectangle(cornerRadius: 2.5)
            .fill(theme.colors.onSurface.opacity(0.4))
            .frame(width: 36, height: 5)
            .frame(maxWidth: .infinity, alignment: .center)
            .padding(.vertical, theme.spacing.small)
            .accessibilityHidden(true)
    }

    private var header: some View {
        HStack(alignment: .top, spacing: theme.spacing.small) {
            PosterItemView(
                title: nil,
                posterUrl: posterUrl,
                posterWidth: posterWidth,
                posterHeight: posterWidth / ImageDimens.posterAspect,
                posterRadius: theme.shapes.small
            )
            .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                Text(title)
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(.appOnSurface)
                    .accessibilityAddTraits(.isHeader)

                Text(subtitle)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)

                if let currentWatchedAtLabel {
                    Text(currentWatchedAtLabel)
                        .textStyle(theme.typography.bodySmall)
                        .foregroundStyle(theme.colors.onSurfaceVariant)
                }
            }
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)

            closeButton
        }
        .padding(.leading, theme.spacing.medium)
        .padding(.trailing, theme.spacing.xxSmall)
        .padding(.bottom, theme.spacing.xSmall)
    }

    private var closeButton: some View {
        Button(action: onDismiss) {
            Image(systemName: "xmark")
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(theme.colors.onSurfaceVariant)
                .frame(width: minimumTargetSize, height: minimumTargetSize)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(dismissLabel)
        .testTag(WatchDateSelectionTestTags.shared.CLOSE)
    }

    @ViewBuilder
    private var choices: some View {
        if isPickingDate {
            datePicker
        } else {
            VStack(spacing: 0) {
                ForEach(options) { option in
                    WatchDateOptionRow(
                        option: option,
                        isSelected: option.kind == selected,
                        notSelectedLabel: notSelectedLabel
                    ) {
                        select(option.kind)
                    }
                    .testTag(option.kind.testTag)
                }
            }
        }
    }

    private var datePicker: some View {
        DatePicker(
            "",
            selection: $chosenDate,
            in: ...latestSelectableDate,
            displayedComponents: [.date, .hourAndMinute]
        )
        .datePickerStyle(.graphical)
        .labelsHidden()
        .tint(theme.colors.secondary)
        .padding(.horizontal, theme.spacing.medium)
        .screenTag(WatchDateSelectionTestTags.shared.DATE_PICKER)
    }

    private var footer: some View {
        VStack(spacing: 0) {
            if isPickingDate {
                HStack(spacing: theme.spacing.medium) {
                    Button(pickerCancelLabel) { isPickingDate = false }
                        .buttonStyle(.bordered)
                        .testTag(WatchDateSelectionTestTags.shared.PICKER_CANCEL)

                    Button(pickerConfirmLabel) {
                        isPickingDate = false
                        onDatePicked(chosenDate)
                    }
                    .buttonStyle(.borderedProminent)
                    .foregroundStyle(.appOnSecondary)
                    .testTag(WatchDateSelectionTestTags.shared.PICKER_CONFIRM)
                }
                .tint(theme.colors.secondary)
                .frame(maxWidth: .infinity, alignment: .trailing)
            } else {
                confirmButton
            }
        }
        .padding(theme.spacing.medium)
    }

    private var confirmButton: some View {
        Button(action: onConfirm) {
            Text(confirmLabel)
                .textStyle(theme.typography.labelLarge)
                .foregroundStyle(.appOnSecondary)
                .multilineTextAlignment(.center)
                .padding(theme.spacing.small)
                .frame(maxWidth: .infinity, minHeight: confirmButtonHeight)
                .background(.appSecondary, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .testTag(WatchDateSelectionTestTags.shared.CONFIRM)
    }

    private func select(_ kind: WatchDateOptionRowModel.Kind) {
        if kind == .picked {
            latestSelectableDate = .now
            chosenDate = latestSelectableDate
            isPickingDate = true
        } else {
            onOptionSelected(kind)
        }
    }
}

public struct WatchDateSheetHeightKey: PreferenceKey {
    public static var defaultValue: CGFloat = 0

    public static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value += nextValue()
    }
}

private extension View {
    func measuresSheetHeight() -> some View {
        background {
            GeometryReader { proxy in
                Color.clear.preference(key: WatchDateSheetHeightKey.self, value: proxy.size.height)
            }
        }
    }
}

private extension WatchDateOptionRowModel.Kind {
    var testTag: String {
        switch self {
        case .justNow: WatchDateSelectionTestTags.shared.JUST_NOW
        case .releaseDate: WatchDateSelectionTestTags.shared.RELEASE_DATE
        case .sameAsPrevious: WatchDateSelectionTestTags.shared.SAME_AS_PREVIOUS
        case .unknown: WatchDateSelectionTestTags.shared.UNKNOWN_DATE
        case .picked: WatchDateSelectionTestTags.shared.OTHER_DATE
        }
    }
}

private let posterWidth: CGFloat = 56
private let minimumTargetSize: CGFloat = 44
private let confirmButtonHeight: CGFloat = 48

private let previewOptions = [
    WatchDateOptionRowModel(kind: .justNow, label: "Just now", detail: "16 Aug 2026, 20:30"),
    WatchDateOptionRowModel(kind: .releaseDate, label: "Air date", detail: "1 Apr 2022, 21:00"),
    WatchDateOptionRowModel(kind: .sameAsPrevious, label: "Same time as S02E01", detail: "15 Aug 2026, 22:10"),
    WatchDateOptionRowModel(kind: .unknown, label: "Very long time ago", detail: "I don't remember"),
    WatchDateOptionRowModel(kind: .picked, label: "Pick a date & time"),
]

private func previewContent(
    title: String = "When did you watch?",
    subtitle: String = "Slow Horses · S02E02",
    currentWatchedAtLabel: String? = nil,
    options: [WatchDateOptionRowModel] = previewOptions,
    selected: WatchDateOptionRowModel.Kind = .justNow,
    confirmLabel: String = "Mark watched"
) -> WatchDateSelectionContent {
    WatchDateSelectionContent(
        title: title,
        subtitle: subtitle,
        currentWatchedAtLabel: currentWatchedAtLabel,
        options: options,
        selected: selected,
        confirmLabel: confirmLabel,
        dismissLabel: "Dismiss",
        notSelectedLabel: "Not selected",
        pickerConfirmLabel: "OK",
        pickerCancelLabel: "Cancel",
        onOptionSelected: { _ in },
        onDatePicked: { _ in },
        onConfirm: {},
        onDismiss: {}
    )
}

#Preview("Episode") {
    previewContent().appPreview()
}

#Preview("No air date") {
    previewContent(options: [
        previewOptions[0],
        WatchDateOptionRowModel(kind: .releaseDate, label: "Air date", isEnabled: false),
        previewOptions[3],
        previewOptions[4],
    ])
    .appPreview()
}

#Preview("Picked date") {
    previewContent(
        options: Array(previewOptions.dropLast()) + [
            WatchDateOptionRowModel(kind: .picked, label: "Pick a date & time", detail: "12 Aug 2026, 19:45"),
        ],
        selected: .picked
    )
    .appPreview()
}

#Preview("Edit") {
    previewContent(title: "Change watched date", currentWatchedAtLabel: "12 Jan 2026, 20:30")
        .appPreview()
}

#Preview("Date picker") {
    previewContent().pickingDate(.now).appPreview()
}

#Preview("Season") {
    previewContent(
        subtitle: "The Terminal List · 4 Episodes",
        options: [
            previewOptions[0],
            WatchDateOptionRowModel(kind: .releaseDate, label: "Air date"),
            previewOptions[3],
            previewOptions[4],
        ],
        confirmLabel: "Mark 4 episodes watched"
    )
    .appPreview()
}
