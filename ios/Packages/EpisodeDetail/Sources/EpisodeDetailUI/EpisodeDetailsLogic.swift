import SwiftUI

enum EpisodeDetailsContent: Equatable {
    case loading
    case failed(String)
    case loaded
}

struct EpisodeRowPosition: Equatable {
    private(set) var restedId: Int64

    mutating func rest(on id: Int64?, selected: Int64) -> Int64? {
        guard let id, id != restedId else { return nil }
        restedId = id
        return id == selected ? nil : id
    }

    mutating func follow(_ selected: Int64) -> Bool {
        guard selected != restedId else { return false }
        restedId = selected
        return true
    }
}

extension [EpisodePage] {
    func neighbor(of id: Int64, offset: Int) -> Int64? {
        guard let index = firstIndex(where: { $0.id == id }), indices.contains(index + offset) else { return nil }
        return self[index + offset].id
    }
}

func episodeDetailsContent(hasPages: Bool, hasEpisode: Bool, isLoading: Bool, loadError: String?) -> EpisodeDetailsContent {
    if !hasPages, !hasEpisode, let loadError {
        return .failed(loadError)
    }
    if !hasPages, !hasEpisode || isLoading {
        return .loading
    }
    return .loaded
}

func pageAfterSwipe(from start: CGFloat, to target: CGFloat, velocity: CGFloat, pageStep: CGFloat, pageCount: Int) -> Int {
    let startPage = Int((start / pageStep).rounded())
    let distance = target - start
    let page = velocity * distance > 0
        ? startPage + (distance > 0 ? 1 : -1)
        : min(max(Int((target / pageStep).rounded()), startPage - 1), startPage + 1)
    return min(max(page, 0), pageCount - 1)
}

func showsImage(pageId: Int64, selectedEpisodeId: Int64, isSelectedWatched: Bool) -> Bool {
    pageId == selectedEpisodeId && isSelectedWatched
}

func crewLines(_ crew: [EpisodeCredit]) -> [String] {
    var jobs: [String] = []
    for person in crew where !jobs.contains(person.role) {
        jobs.append(person.role)
    }
    return jobs.map { job in
        "\(job): \(crew.filter { $0.role == job }.map(\.name).joined(separator: ", "))"
    }
}

func scoreText(rating: Double, locale: Locale) -> String {
    rating.formatted(.number.precision(.fractionLength(1)).locale(locale))
}

func episodeTextAnimation(reduceMotion: Bool) -> Animation? {
    reduceMotion ? nil : .easeInOut(duration: 0.2)
}

func pageUnderFinger(_ position: CGFloat) -> Int {
    Int((position + 0.5).rounded(.down))
}

func episodeTextAlpha(offset: CGFloat, hasPartner: Bool, reduceMotion: Bool) -> Double {
    if reduceMotion {
        return pageUnderFinger(offset) == 0 ? 1 : 0
    }
    return max(0, 1 - (hasPartner ? 1 : 2) * Double(abs(offset)))
}

func pickerColumns(width: CGFloat, spacing: CGFloat, style: EpisodePickerMode, isWide: Bool) -> Int {
    let (smallestCell, phoneColumns): (CGFloat, Int) = style == .numbers ? (56, 5) : (160, 2)
    let fitting = max(1, Int((width + spacing) / (smallestCell + spacing)))
    return isWide ? fitting : min(fitting, phoneColumns)
}
