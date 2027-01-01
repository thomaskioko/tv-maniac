//
//  BorderTextView.swift
//
//
//  Created by Thomas Kioko on 9/8/24.
//

import DesignSystem
import SwiftUI

public struct BorderTextView: View {
    @Environment(\.appTheme) private var theme

    private let text: String
    private let color: Color?
    private let colorOpacity: CGFloat
    private let borderOpacity: CGFloat
    private let borderWidth: CGFloat
    private let cornerRadius: CGFloat?
    private let weight: Font.Weight
    private let lineLimit: Int?

    public init(
        text: String,
        color: Color? = nil,
        colorOpacity: CGFloat = 0,
        borderOpacity: CGFloat = 1,
        borderWidth: CGFloat = 1,
        cornerRadius: CGFloat? = nil,
        weight: Font.Weight = .light,
        lineLimit: Int? = 1
    ) {
        self.text = text
        self.borderWidth = borderWidth
        self.color = color
        self.cornerRadius = cornerRadius
        self.borderOpacity = borderOpacity
        self.weight = weight
        self.colorOpacity = colorOpacity
        self.lineLimit = lineLimit
    }

    public var body: some View {
        let textColor = color ?? theme.colors.onPill ?? theme.colors.accent
        let fillColor = color?.opacity(colorOpacity) ?? theme.colors.pill ?? theme.colors.accent.opacity(colorOpacity)
        let borderColor = color?.opacity(borderOpacity) ?? theme.colors.pill ?? theme.colors.accent.opacity(borderOpacity)
        let resolvedCornerRadius = cornerRadius ?? theme.shapes.small

        VStack {
            Text(text)
                .lineLimit(lineLimit)
                .padding(theme.spacing.xxSmall)
                .textStyle(theme.typography.labelMedium)
                .foregroundColor(textColor)
                .background(
                    RoundedRectangle(cornerRadius: resolvedCornerRadius)
                        .fill(fillColor)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: resolvedCornerRadius)
                        .stroke(borderColor, lineWidth: borderWidth)
                )
        }
    }
}

#Preview {
    HStack(spacing: TvManiacSpacingScheme.default.xSmall) {
        BorderTextView(
            text: "Continuing",
            colorOpacity: 0.12,
            borderOpacity: 0.12,
            weight: .bold
        )

        BorderTextView(text: "2024")
    }
}
