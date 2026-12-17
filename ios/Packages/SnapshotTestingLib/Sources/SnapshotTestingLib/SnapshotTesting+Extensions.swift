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
        traits: UITraitCollection,
        makeViewController: @escaping () -> UIViewController
    ) -> Snapshotting<UIViewController, UIImage> {
        let config = layout.imageConfig(traits: traits)

        return Snapshotting<UIImage, UIImage>
            .image(scale: traits.displayScale)
            .pullback { _ in captureSettledImage(of: makeViewController, config: config, traits: traits) }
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

private let settleStepSeconds = 0.05
private let settledFrameCount = 10
private let minimumSettleSeconds = 1.5
private let maximumSettleSeconds = 5.0

private var systemSearchFieldIsWarm = false

private func warmUpSystemSearchField(with viewController: @escaping () -> UIViewController, layout: SwiftUISnapshotLayout) {
    guard !systemSearchFieldIsWarm else { return }
    systemSearchFieldIsWarm = true
    let traits = UITraitCollection(userInterfaceStyle: .light)
    _ = captureSettledImage(of: viewController, config: layout.imageConfig(traits: traits), traits: traits)
}

private func clearButtonProbe(_ root: UIView, window: UIWindow) -> String {
    var lines = ["window key=\(window.isKeyWindow) app=\(UIApplication.shared.applicationState.rawValue)"]
    func layerTree(_ layer: CALayer, depth: Int) {
        let pad = String(repeating: " ", count: depth * 2)
        lines.append("\(pad)L \(type(of: layer)) o=\(layer.opacity) hidden=\(layer.isHidden) contents=\(layer.contents.map { String(describing: type(of: $0)) } ?? "nil") size=\(layer.bounds.size) scale=\(layer.contentsScale) bg=\(layer.backgroundColor.map { String(describing: $0) } ?? "nil") filters=\(layer.filters?.count ?? 0) comp=\(String(describing: layer.compositingFilter)) anim=\(layer.animationKeys() ?? [])")
        for sublayer in layer.sublayers ?? [] {
            layerTree(sublayer, depth: depth + 1)
        }
    }
    func viewTree(_ view: UIView, depth: Int) {
        let pad = String(repeating: " ", count: depth * 2)
        lines.append("\(pad)V \(type(of: view)) a=\(view.alpha) hidden=\(view.isHidden) tam=\(view.tintAdjustmentMode.rawValue) tint=\(String(describing: view.tintColor)) appearance=\(view.traitCollection.activeAppearance.rawValue) style=\(view.traitCollection.userInterfaceStyle.rawValue)")
        if let button = view as? UIButton {
            lines.append("\(pad)  B enabled=\(button.isEnabled) hl=\(button.isHighlighted) sel=\(button.isSelected) state=\(button.state.rawValue) config=\(button.configuration != nil) image=\(String(describing: button.currentImage)) imageView=\(String(describing: button.imageView.map { "a=\($0.alpha) tint=\(String(describing: $0.tintColor))" }))")
        }
        for subview in view.subviews {
            viewTree(subview, depth: depth + 1)
        }
    }
    func find(_ view: UIView) {
        if let field = view as? UISearchTextField {
            lines.append("FIELD editing=\(field.isEditing) enabled=\(field.isEnabled) cbm=\(field.clearButtonMode.rawValue) text=\(field.text ?? "") appearance=\(field.traitCollection.activeAppearance.rawValue)")
            for subview in field.subviews where String(describing: type(of: subview)).contains("Clear") {
                viewTree(subview, depth: 1)
                layerTree(subview.layer, depth: 1)
                let size = subview.bounds.size
                let format = UIGraphicsImageRendererFormat()
                format.scale = 1
                let alone = UIGraphicsImageRenderer(size: size, format: format).image { context in
                    subview.layer.render(in: context.cgContext)
                }
                if let cg = alone.cgImage, let data = cg.dataProvider?.data as Data? {
                    let alphaIndex = cg.alphaInfo == .premultipliedFirst || cg.alphaInfo == .first || cg.alphaInfo == .noneSkipFirst ? 0 : 3
                    var total = 0
                    var count = 0
                    var peak = 0
                    for offset in stride(from: alphaIndex, to: data.count, by: 4) {
                        let value = Int(data[offset])
                        total += value
                        peak = max(peak, value)
                        count += 1
                    }
                    lines.append("  ALONE alphaInfo=\(cg.alphaInfo.rawValue) meanAlpha=\(count > 0 ? total / count : -1) peakAlpha=\(peak)")
                }
            }
        }
        for subview in view.subviews {
            find(subview)
        }
    }
    find(root)
    return lines.joined(separator: "\n")
}

private func clearButtonsAreFullyDrawn(in root: UIView) -> Bool {
    var buttons: [UIButton] = []
    func collect(_ view: UIView) {
        if let field = view as? UISearchTextField {
            buttons += field.subviews.compactMap { $0 as? UIButton }.filter { !$0.isHidden && $0.alpha > 0 && $0.bounds.width > 0 }
        }
        view.subviews.forEach(collect)
    }
    collect(root)
    return buttons.allSatisfy { button in
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let image = UIGraphicsImageRenderer(size: button.bounds.size, format: format).image { button.layer.render(in: $0.cgContext) }
        guard let cgImage = image.cgImage, let data = cgImage.dataProvider?.data as Data? else { return false }
        let alphaOffset = [.premultipliedFirst, .first, .noneSkipFirst].contains(cgImage.alphaInfo) ? 0 : 3
        return stride(from: alphaOffset, to: data.count, by: 4).contains { data[$0] == 255 }
    }
}

private var clearAttempt = 0

private func captureSettledImage(of makeViewController: () -> UIViewController, config: ViewImageConfig, traits: UITraitCollection) -> UIImage {
    var image = UIImage()
    for attempt in 1 ... 3 {
        clearAttempt = attempt
        let (attemptImage, fullyDrawn) = captureSettledAttempt(of: makeViewController(), config: config, traits: traits)
        image = attemptImage
        if fullyDrawn {
            return image
        }
    }
    XCTFail("The clear button of the search field never finished drawing")
    return image
}

private func captureSettledAttempt(of viewController: UIViewController, config: ViewImageConfig, traits: UITraitCollection) -> (UIImage, Bool) {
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
    var probeTimeline: [(TimeInterval, String)] = []
    var recentFrames: [Data?] = []
    var image = render()
    var fullyDrawn = false
    while !fullyDrawn || recentFrames.count < settledFrameCount || Set(recentFrames).count > 1 || Date().timeIntervalSince(start) < minimumSettleSeconds {
        guard Date().timeIntervalSince(start) < maximumSettleSeconds, fullyDrawn || Date().timeIntervalSince(start) < minimumSettleSeconds else { break }
        RunLoop.main.run(until: Date(timeIntervalSinceNow: settleStepSeconds))
        image = render()
        fullyDrawn = clearButtonsAreFullyDrawn(in: viewController.view)
        recentFrames = fullyDrawn ? Array((recentFrames + [image.pngData()]).suffix(settledFrameCount)) : []
        let probe = clearButtonProbe(viewController.view, window: window)
        if probe != probeTimeline.last?.1 {
            probeTimeline.append((Date().timeIntervalSince(start), probe))
        }
    }
    let timeline = probeTimeline.map { String(format: "t=%.2f\n", $0.0) + $0.1 }.joined(separator: "\n----\n")
    XCTContext.runActivity(named: "CLEARPROBE style=\(traits.userInterfaceStyle.rawValue) attempt=\(clearAttempt)") { activity in
        let attachment = XCTAttachment(string: timeline)
        attachment.name = "CLEARPROBE style \(traits.userInterfaceStyle.rawValue) attempt \(clearAttempt) full \(fullyDrawn)"
        attachment.lifetime = .keepAlways
        activity.add(attachment)
    }

    window.isHidden = true
    viewController.willMove(toParent: nil)
    viewController.view.removeFromSuperview()
    viewController.removeFromParent()
    return (image, fullyDrawn)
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
        testName: String
    ) {
        var themes: [String: Snapshotting<UIViewController, UIImage>] = [:]

        let settlesSearchField = liquidGlass && settleSystemSearch
        let strategy = { (style: UIUserInterfaceStyle) -> Snapshotting<UIViewController, UIImage> in
            let traits = UITraitCollection(userInterfaceStyle: style)
            return settlesSearchField
                ? .settledImage(layout: layout, traits: traits) { viewController(liquidGlass: liquidGlass) }
                : .image(layout: layout, traits: traits)
        }

        if settlesSearchField {
            warmUpSystemSearchField(with: { viewController(liquidGlass: liquidGlass) }, layout: layout)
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
            for (name, strategy) in themes {
                let message = verifySnapshot(
                    of: viewController(liquidGlass: liquidGlass),
                    as: strategy,
                    named: name,
                    record: recording ?? .all,
                    timeout: timeout,
                    file: file,
                    testName: liquidGlass ? "\(testName)_glass" : testName
                )
                // swift-snapshot-testing reports each recorded image as a failure, which would fail every record run.
                if let message, !message.hasPrefix("Record mode is on.") {
                    XCTFail(message, file: file)
                }
            }
        #else
            assertSnapshots(
                of: viewController(liquidGlass: liquidGlass),
                as: themes,
                record: recording,
                timeout: timeout,
                file: file,
                testName: liquidGlass ? "\(testName)_glass" : testName
            )
        #endif
    }

    private func viewController(liquidGlass: Bool) -> UIViewController {
        let viewController = UIHostingController(rootView: environment(\.liquidGlassEnabled, liquidGlass))

        let view = viewController.view!
        view.bounds = CGRect(origin: .zero, size: view.intrinsicContentSize)
        view.backgroundColor = .clear

        return viewController
    }
}
