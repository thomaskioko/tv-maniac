import TvManiac

public extension String {
    init(_ key: StringKey) {
        self = IosStrings.shared.string(key: key.rawValue)
    }

    init(_ key: StringKey, parameter: Any) {
        self = IosStrings.shared.string(key: key.rawValue, parameter: parameter)
    }

    init(_ key: PluralKey, quantity: Int, _ args: Any...) {
        let mappedArgs = args.map { arg -> Any in
            if let intVal = arg as? Int {
                return Int32(intVal)
            }
            return arg
        }
        self = IosStrings.shared.plural(key: key.rawValue, quantity: Int32(clamping: quantity), args: mappedArgs)
    }
}
