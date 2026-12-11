import DesignSystem
import SnapshotTesting
import SwiftUI
import XCTest

public extension SwiftUISnapshotLayout {
    static let defaultDevice = SwiftUISnapshotLayout.device(config: .iPhone13Pro)
}

public struct SnapshotStyles: OptionSet {
    public let rawValue: Int

    public init(rawValue: Int) {
        self.rawValue = rawValue
    }

    public static let light = SnapshotStyles(rawValue: 1 << 0)
    public static let dark = SnapshotStyles(rawValue: 1 << 1)
    public static let all: SnapshotStyles = [.light, .dark]
}

public extension Snapshotting where Value == UIViewController, Format == UIImage {
    static func image(
        precision: Float = 1,
        perceptualPrecision: Float = 1,
        layout: SwiftUISnapshotLayout = .sizeThatFits,
        traits: UITraitCollection = .init()
    ) -> Snapshotting<UIViewController, UIImage> {
        let config = layout.imageConfig(traits: traits)

        return .image(
            on: config,
            precision: precision,
            perceptualPrecision: perceptualPrecision,
            traits: traits
        )
    }

    static func settledImage(
        layout: SwiftUISnapshotLayout,
        traits: UITraitCollection
    ) -> Snapshotting<UIViewController, UIImage> {
        let config = layout.imageConfig(traits: traits)

        return Snapshotting<UIImage, UIImage>
            .image(scale: traits.displayScale)
            .pullback { captureSettledImage(of: $0, config: config, traits: traits) }
    }
}

private extension SwiftUISnapshotLayout {
    func imageConfig(traits: UITraitCollection) -> ViewImageConfig {
        switch self {
        case let .device(config: deviceConfig): deviceConfig
        case .sizeThatFits: ViewImageConfig(traits: traits)
        case let .fixed(width: width, height: height):
            ViewImageConfig(
                size: CGSize(width: width, height: height),
                traits: traits
            )
        }
    }
}

private final class SafeAreaWindow: UIWindow {
    let insets: UIEdgeInsets

    init(frame: CGRect, insets: UIEdgeInsets) {
        self.insets = insets
        super.init(frame: frame)
    }

    @available(*, unavailable)
    required init?(coder _: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override var safeAreaInsets: UIEdgeInsets {
        insets
    }
}

/// The first settled image of a test process draws the system search field at another size when the
/// machine is busy, so the first capture is thrown away.
private var searchFieldWarmedUp = false

private let settleStepSeconds = 0.05
private let settledFrameCount = 10
private let minimumSettleSeconds = 1.5
private let maximumSettleSeconds = 5.0

private func captureSettledImage(of viewController: UIViewController, config: ViewImageConfig, traits: UITraitCollection) -> UIImage {
    let animationsWereEnabled = UIView.areAnimationsEnabled
    UIView.setAnimationsEnabled(false)
    defer { UIView.setAnimationsEnabled(animationsWereEnabled) }

    let size = config.size ?? viewController.view.bounds.size
    let allTraits = UITraitCollection(traitsFrom: [config.traits, traits])
    let window = SafeAreaWindow(frame: CGRect(origin: .zero, size: size), insets: config.safeArea)
    let root = UIViewController()
    root.view.backgroundColor = .clear
    root.addChild(viewController)
    root.view.addSubview(viewController.view)
    viewController.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
    root.setOverrideTraitCollection(allTraits, forChild: viewController)
    viewController.didMove(toParent: root)
    window.rootViewController = root
    window.isHidden = false
    viewController.view.frame = root.view.bounds
    root.view.layoutIfNeeded()
    let render = {
        UIGraphicsImageRenderer(bounds: window.bounds, format: .init(for: allTraits)).image {
            viewController.view.layer.render(in: $0.cgContext)
        }
    }
    let start = Date()
    var recentFrames: [Data?] = []
    var image = render()
    while recentFrames.count < settledFrameCount || Set(recentFrames).count > 1 || Date().timeIntervalSince(start) < minimumSettleSeconds {
        guard Date().timeIntervalSince(start) < maximumSettleSeconds else { break }
        RunLoop.main.run(until: Date(timeIntervalSinceNow: settleStepSeconds))
        image = render()
        recentFrames = Array((recentFrames + [image.pngData()]).suffix(settledFrameCount))
    }

    window.isHidden = true
    viewController.willMove(toParent: nil)
    viewController.view.removeFromSuperview()
    viewController.removeFromParent()
    return image
}

public extension View {
    func assertSnapshot(
        record recording: SnapshotTestingConfiguration.Record? = nil,
        layout: SwiftUISnapshotLayout = .defaultDevice,
        styles: SnapshotStyles = .all,
        liquidGlass: Bool = false,
        settleSystemSearch: Bool = false,
        timeout: TimeInterval = {
            // Use longer timeout in CI environment
            if ProcessInfo.processInfo.environment["CI"] != nil {
                return 90
            }
            return 30
        }(),
        file: StaticString = #file,
        line: UInt = #line,
        testName: String
    ) {
        var themes: [String: Snapshotting<UIViewController, UIImage>] = [:]

        let settlesSearchField = liquidGlass && settleSystemSearch
        let strategy = { (style: UIUserInterfaceStyle) -> Snapshotting<UIViewController, UIImage> in
            let traits = UITraitCollection(userInterfaceStyle: style)
            return settlesSearchField
                ? .settledImage(layout: layout, traits: traits)
                : .image(layout: layout, traits: traits)
        }

        if styles.contains(.light) {
            themes["light"] = strategy(.light)
        }

        if styles.contains(.dark) {
            themes["dark"] = strategy(.dark)
        }

        // Recording mode is opted in at build time via the `record_snapshots`
        // Fastlane lane, which passes SWIFT_ACTIVE_COMPILATION_CONDITIONS=SNAPSHOT_RECORD.
        // The per-call `recording` parameter still wins for one-off overrides.
        #if SNAPSHOT_RECORD
            let effectiveRecording: SnapshotTestingConfiguration.Record? = recording ?? .all
            let recordRun = true
        #else
            let effectiveRecording = recording
            let recordRun = false
        #endif

        if settlesSearchField, !searchFieldWarmedUp {
            searchFieldWarmedUp = true
            _ = captureSettledImage(of: viewController(liquidGlass: liquidGlass), config: layout.imageConfig(traits: .init()), traits: .init())
        }

        let snapshotDirectory = bazelSnapshotDirectory(file: file)
        for (name, strategy) in themes {
            let failure = verifySnapshot(
                of: viewController(liquidGlass: liquidGlass),
                as: strategy,
                named: name,
                record: effectiveRecording,
                snapshotDirectory: snapshotDirectory,
                timeout: timeout,
                file: file,
                testName: liquidGlass ? "\(testName)_glass" : testName
            )
            // swift-snapshot-testing reports each recorded image as a failure, which would fail every record run.
            if let failure, !(recordRun && failure.hasPrefix("Record mode is on.")) {
                XCTFail(failure, file: file, line: line)
            }
        }
    }

    /// Bazel compiles `#file` relative to the repository, so the library's default folder
    /// does not exist. The images are in the runfiles, or in SNAPSHOT_SOURCE_ROOT when recording.
    private func bazelSnapshotDirectory(file: StaticString) -> String? {
        let path = "\(file)"
        let environment = ProcessInfo.processInfo.environment
        guard !path.hasPrefix("/"),
              let root = environment["SNAPSHOT_SOURCE_ROOT"] ?? environment["TEST_SRCDIR"].map({ "\($0)/_main" })
        else { return nil }
        let source = URL(fileURLWithPath: root).appendingPathComponent(path)
        return source.deletingLastPathComponent()
            .appendingPathComponent("__Snapshots__")
            .appendingPathComponent(source.deletingPathExtension().lastPathComponent)
            .path
    }

    private func viewController(liquidGlass: Bool) -> UIViewController {
        let viewController = UIHostingController(rootView: environment(\.liquidGlassEnabled, liquidGlass))

        let view = viewController.view!
        view.bounds = CGRect(origin: .zero, size: view.intrinsicContentSize)
        view.backgroundColor = .clear

        return viewController
    }
}
