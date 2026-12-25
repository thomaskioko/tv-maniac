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
                action: { onItemClicked(model.item) }
            )
        }
    }
}
