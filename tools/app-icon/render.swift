// 늘기도 iOS 앱 아이콘(1024px PNG 3장)을 그린다: 기본·다크·틴트.
// 도형은 Android `ic_launcher_foreground.xml`과 같은 108 격자(좁고 높은 아치 창 + 십자가, 가운데 정렬)다.
// 실행: swift tools/app-icon/render.swift iosApp/iosApp/Assets.xcassets/AppIcon.appiconset
import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

let outDir = CommandLine.arguments.count > 1 ? CommandLine.arguments[1] : "."
let canvas = 1024
// Android는 108 격자를 0.85배로 줄이고 보이는 72 안에 둔다. iOS는 전체가 보이므로 같은 크기로 보이게 맞춘다.
let unit = CGFloat(canvas) / 108 * (0.85 * 108 / 72)

func rgb(_ hex: UInt32, alpha: CGFloat = 1) -> CGColor {
    CGColor(
        srgbRed: CGFloat((hex >> 16) & 0xFF) / 255,
        green: CGFloat((hex >> 8) & 0xFF) / 255,
        blue: CGFloat(hex & 0xFF) / 255,
        alpha: alpha
    )
}

/// [background]가 nil이면 투명 바탕(다크·틴트), 아니면 불투명(App Store는 기본 아이콘에 투명을 받지 않는다).
func render(_ name: String, background: CGColor?, stroke: CGColor) {
    let alpha: CGImageAlphaInfo = background == nil ? .premultipliedLast : .noneSkipLast
    let ctx = CGContext(
        data: nil, width: canvas, height: canvas, bitsPerComponent: 8, bytesPerRow: 0,
        space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: alpha.rawValue
    )!
    if let background {
        ctx.setFillColor(background)
        ctx.fill(CGRect(x: 0, y: 0, width: canvas, height: canvas))
    }
    // 108 격자, y는 아래로(SVG·Android와 같다). 가운데(54, 54)를 캔버스 가운데에 둔다.
    ctx.translateBy(x: CGFloat(canvas) / 2, y: CGFloat(canvas) / 2)
    ctx.scaleBy(x: unit, y: -unit)
    ctx.translateBy(x: -54, y: -54)
    ctx.setStrokeColor(stroke)
    ctx.setLineCap(.round)
    ctx.setLineJoin(.round)

    // 아치 창(닫힌 테두리). 위아래 끝(24.5–83.5)의 가운데가 54다.
    ctx.setLineWidth(5)
    ctx.move(to: CGPoint(x: 40, y: 81))
    ctx.addLine(to: CGPoint(x: 40, y: 41))
    ctx.addArc(center: CGPoint(x: 54, y: 41), radius: 14, startAngle: .pi, endAngle: 2 * .pi, clockwise: false)
    ctx.addLine(to: CGPoint(x: 68, y: 81))
    ctx.closePath()
    ctx.strokePath()
    // 십자가
    ctx.setLineWidth(4.5)
    ctx.move(to: CGPoint(x: 54, y: 39))
    ctx.addLine(to: CGPoint(x: 54, y: 61))
    ctx.move(to: CGPoint(x: 47, y: 46))
    ctx.addLine(to: CGPoint(x: 61, y: 46))
    ctx.strokePath()

    let url = URL(fileURLWithPath: outDir).appendingPathComponent(name)
    let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, ctx.makeImage()!, nil)
    CGImageDestinationFinalize(dest)
    print("wrote \(url.path)")
}

// 색은 디자인 토큰(ColorTokens.kt): paper, Green accent(라이트), Green accent(다크).
render("app-icon-1024.png", background: rgb(0xFAF7F0), stroke: rgb(0x2F6B4A))
render("app-icon-1024-dark.png", background: nil, stroke: rgb(0x7FB592))
// 틴트: 시스템이 밝기에 색을 입히므로 흰색 도형만 둔다.
render("app-icon-1024-tinted.png", background: nil, stroke: rgb(0xFFFFFF))
