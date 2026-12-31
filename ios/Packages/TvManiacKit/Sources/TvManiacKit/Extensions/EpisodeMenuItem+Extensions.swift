import Components
import TvManiac

public extension [EpisodeMenuItemModel] {
    func toRowMenuItems(onItemClicked: @escaping (EpisodeMenuItem) -> Void) -> [EpisodeRowMenuItem] {
        map { model in
            EpisodeRowMenuItem(
                id: model.item.name,
                label: model.label,
                isDestructive: model.isDestructive,
                startsGroup: model.startsGroup,
                testTag: EpisodeActionsTestTags.shared.menuItem(item: model.item.name),
                action: { onItemClicked(model.item) }
            )
        }
    }
}
