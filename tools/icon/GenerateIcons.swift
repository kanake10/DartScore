// Draws the DartScore app icon (dartboard + darts + DART/SCORE wordmark, matching the
// setup screen) and writes every Android and iOS icon size.
//
// Run from the project root:  swift tools/icon/GenerateIcons.swift
import CoreGraphics
import CoreText
import Foundation
import ImageIO
import UniformTypeIdentifiers

// MARK: - Colours (same as DartColors in the app)

func rgb(_ hex: UInt32, _ alpha: CGFloat = 1) -> CGColor {
    CGColor(
        red: CGFloat((hex >> 16) & 0xFF) / 255,
        green: CGFloat((hex >> 8) & 0xFF) / 255,
        blue: CGFloat(hex & 0xFF) / 255,
        alpha: alpha
    )
}

let backgroundTop = rgb(0x142231)
let backgroundBottom = rgb(0x0B1219)
let neon = rgb(0x2EE58A)
let white = rgb(0xFFFFFF)
let ringRed = rgb(0xD7262E)
let ringGreen = rgb(0x16A05A)
let singleDark = rgb(0x15181B)
let singleCream = rgb(0xEADFC4)

let boardNumbers = [20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5]
let space = CGColorSpaceCreateDeviceRGB()

// MARK: - Drawing (in a 1024 × 1024 canvas, y pointing down)

func point(_ c: CGPoint, _ r: CGFloat, _ degrees: CGFloat) -> CGPoint {
    let a = degrees * .pi / 180
    return CGPoint(x: c.x + cos(a) * r, y: c.y + sin(a) * r)
}

func linearGradient(_ ctx: CGContext, _ colors: [CGColor], from: CGPoint, to: CGPoint) {
    let g = CGGradient(colorsSpace: space, colors: colors as CFArray, locations: nil)!
    ctx.drawLinearGradient(g, start: from, end: to, options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
}

func drawBackground(_ ctx: CGContext) {
    linearGradient(ctx, [backgroundTop, backgroundBottom], from: .zero, to: CGPoint(x: 0, y: 1024))
    // Soft glow behind the board.
    let glow = CGGradient(colorsSpace: space, colors: [rgb(0x24405C, 0.9), rgb(0x24405C, 0)] as CFArray, locations: nil)!
    ctx.drawRadialGradient(glow, startCenter: CGPoint(x: 512, y: 430), startRadius: 0,
                           endCenter: CGPoint(x: 512, y: 430), endRadius: 520, options: [])
}

/// Draws text centred on the origin, upright, in the current (y-down) coordinate space.
func drawCentredText(_ ctx: CGContext, _ text: String, font: CTFont, color: CGColor) {
    let attrs: [NSAttributedString.Key: Any] = [
        NSAttributedString.Key(kCTFontAttributeName as String): font,
        NSAttributedString.Key(kCTForegroundColorAttributeName as String): color,
    ]
    let line = CTLineCreateWithAttributedString(NSAttributedString(string: text, attributes: attrs))
    let bounds = CTLineGetBoundsWithOptions(line, .useGlyphPathBounds)
    ctx.saveGState()
    ctx.scaleBy(x: 1, y: -1)
    ctx.textPosition = CGPoint(x: -bounds.midX, y: -bounds.midY)
    CTLineDraw(line, ctx)
    ctx.restoreGState()
}

func drawBoard(_ ctx: CGContext, center c: CGPoint, radius r: CGFloat) {
    ctx.beginTransparencyLayer(auxiliaryInfo: nil)

    ctx.setFillColor(rgb(0x05080B))
    ctx.fillEllipse(in: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))
    ctx.setStrokeColor(rgb(0x3A4A5A))
    ctx.setLineWidth(r * 0.016)
    ctx.strokeEllipse(in: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))

    // Wedges, largest ring first: double, outer single, treble, inner single.
    for (fraction, isRing) in [(0.80, true), (0.74, false), (0.50, true), (0.44, false)] as [(CGFloat, Bool)] {
        for i in 0..<20 {
            let dark = i % 2 == 0
            ctx.setFillColor(isRing ? (dark ? ringRed : ringGreen) : (dark ? singleDark : singleCream))
            let start = -99 + CGFloat(i) * 18
            ctx.beginPath()
            ctx.move(to: c)
            for step in 0...12 {
                ctx.addLine(to: point(c, r * fraction, start + 18 * CGFloat(step) / 12))
            }
            ctx.closePath()
            ctx.fillPath()
        }
    }
    ctx.setFillColor(ringGreen)
    ctx.fillEllipse(in: CGRect(x: c.x - r * 0.08, y: c.y - r * 0.08, width: r * 0.16, height: r * 0.16))
    ctx.setFillColor(ringRed)
    ctx.fillEllipse(in: CGRect(x: c.x - r * 0.035, y: c.y - r * 0.035, width: r * 0.07, height: r * 0.07))

    // Wires
    ctx.setStrokeColor(rgb(0xB8C2CC, 0.5))
    ctx.setLineWidth(r * 0.004)
    for i in 0..<20 {
        let a = -99 + CGFloat(i) * 18
        ctx.move(to: point(c, r * 0.08, a))
        ctx.addLine(to: point(c, r * 0.80, a))
    }
    ctx.strokePath()

    // Numbers around the rim
    let numberFont = CTFontCreateWithName("Arial-BoldMT" as CFString, r * 0.085, nil)
    for (i, number) in boardNumbers.enumerated() {
        let p = point(c, r * 0.90, -90 + CGFloat(i) * 18)
        ctx.saveGState()
        ctx.translateBy(x: p.x, y: p.y)
        ctx.rotate(by: CGFloat(i) * 18 * .pi / 180)
        drawCentredText(ctx, "\(number)", font: numberFont, color: rgb(0xDDE4EA))
        ctx.restoreGState()
    }

    // Fade the bottom of the board out so the wordmark reads over it (as on the setup screen).
    ctx.setBlendMode(.destinationIn)
    linearGradient(ctx, [rgb(0, 1), rgb(0, 1), rgb(0, 0)],
                   from: CGPoint(x: 0, y: c.y - r * 0.1), to: CGPoint(x: 0, y: c.y + r * 0.95))
    ctx.setBlendMode(.normal)

    ctx.endTransparencyLayer()
}

func drawDart(_ ctx: CGContext, tip: CGPoint, degrees: CGFloat, length: CGFloat) {
    let a = degrees * .pi / 180
    let dir = CGPoint(x: cos(a), y: sin(a))
    let normal = CGPoint(x: -dir.y, y: dir.x)
    func at(_ t: CGFloat) -> CGPoint { CGPoint(x: tip.x + dir.x * length * t, y: tip.y + dir.y * length * t) }
    func segment(_ from: CGFloat, _ to: CGFloat, _ width: CGFloat, _ color: CGColor) {
        ctx.setStrokeColor(color)
        ctx.setLineWidth(length * width)
        ctx.setLineCap(.round)
        ctx.move(to: at(from))
        ctx.addLine(to: at(to))
        ctx.strokePath()
    }
    segment(0, 0.18, 0.022, rgb(0xCCD3DA)) // point
    segment(0.18, 0.46, 0.06, rgb(0x8E99A4)) // barrel
    segment(0.46, 0.78, 0.026, rgb(0x5E6A76)) // shaft

    let base = at(0.70), end = at(1)
    for side: CGFloat in [1, -1] {
        let wing = CGPoint(x: end.x + normal.x * length * 0.14 * side, y: end.y + normal.y * length * 0.14 * side)
        ctx.saveGState()
        ctx.beginPath()
        ctx.move(to: base)
        ctx.addLine(to: wing)
        ctx.addLine(to: end)
        ctx.closePath()
        ctx.clip()
        linearGradient(ctx, [rgb(0x1E7BFF), rgb(0x38C8FF)], from: base, to: end)
        ctx.restoreGState()
    }
}

func drawWordmark(_ ctx: CGContext, centerX: CGFloat, baseline: CGFloat, width targetWidth: CGFloat) {
    func line(_ size: CGFloat) -> CTLine {
        let font = CTFontCreateWithName("Arial-Black" as CFString, size, nil)
        let text = NSMutableAttributedString()
        for (part, color) in [("DART", white), ("SCORE", neon)] {
            text.append(NSAttributedString(string: part, attributes: [
                NSAttributedString.Key(kCTFontAttributeName as String): font,
                NSAttributedString.Key(kCTForegroundColorAttributeName as String): color,
            ]))
        }
        return CTLineCreateWithAttributedString(text)
    }
    let probe = line(100)
    let size = 100 * targetWidth / CGFloat(CTLineGetTypographicBounds(probe, nil, nil, nil))
    let wordmark = line(size)
    let width = CGFloat(CTLineGetTypographicBounds(wordmark, nil, nil, nil))

    ctx.saveGState()
    ctx.setShadow(offset: CGSize(width: 0, height: -8), blur: 18, color: rgb(0x000000, 0.7))
    ctx.translateBy(x: centerX, y: baseline)
    ctx.scaleBy(x: 1, y: -1)
    // Italic slant, like the in-app wordmark.
    ctx.concatenate(CGAffineTransform(a: 1, b: 0, c: tan(12 * .pi / 180), d: 1, tx: 0, ty: 0))
    ctx.textPosition = CGPoint(x: -width / 2, y: 0)
    CTLineDraw(wordmark, ctx)
    ctx.restoreGState()
}

/// [compact] keeps everything inside a circle, for Android adaptive icons: launchers
/// mask them to a circle, which is narrowest where the wordmark sits.
func drawArt(_ ctx: CGContext, compact: Bool = false) {
    let center = CGPoint(x: 512, y: compact ? 440 : 470), r: CGFloat = compact ? 360 : 380
    let dartScale: CGFloat = compact ? 0.86 : 1
    drawBoard(ctx, center: center, radius: r)
    drawDart(ctx, tip: CGPoint(x: center.x + r * 0.18, y: center.y - r * 0.46), degrees: -55, length: r * 0.70 * dartScale)
    drawDart(ctx, tip: CGPoint(x: center.x + r * 0.30, y: center.y - r * 0.40), degrees: -40, length: r * 0.62 * dartScale)
    drawWordmark(ctx, centerX: 512, baseline: compact ? 800 : 870, width: compact ? 720 : 860)
}

// MARK: - Output

enum Layer { case full, foreground, background }
enum Shape { case square, roundedSquare, circle }

func render(px: Int, layer: Layer, shape: Shape = .square, opaque: Bool = false) -> CGImage {
    let ctx = CGContext(
        data: nil, width: px, height: px, bitsPerComponent: 8, bytesPerRow: 0, space: space,
        bitmapInfo: (opaque ? CGImageAlphaInfo.noneSkipLast : CGImageAlphaInfo.premultipliedLast).rawValue
    )!
    ctx.interpolationQuality = .high
    ctx.setShouldAntialias(true)
    let s = CGFloat(px) / 1024
    ctx.translateBy(x: 0, y: CGFloat(px))
    ctx.scaleBy(x: s, y: -s)

    let full = CGRect(x: 0, y: 0, width: 1024, height: 1024)
    switch shape {
    case .square: break
    case .roundedSquare: ctx.addPath(CGPath(roundedRect: full.insetBy(dx: 40, dy: 40), cornerWidth: 180, cornerHeight: 180, transform: nil)); ctx.clip()
    case .circle: ctx.addEllipse(in: full.insetBy(dx: 40, dy: 40)); ctx.clip()
    }

    if layer != .foreground { drawBackground(ctx) }
    if layer != .background {
        if layer == .foreground {
            // Adaptive icons can crop to the centre 66 of 108 units; keep everything inside.
            ctx.translateBy(x: 512, y: 512)
            ctx.scaleBy(x: 0.68, y: 0.68)
            ctx.translateBy(x: -512, y: -512)
        } else if shape != .square {
            ctx.translateBy(x: 512, y: 512)
            ctx.scaleBy(x: 0.88, y: 0.88)
            ctx.translateBy(x: -512, y: -512)
        }
        drawArt(ctx, compact: layer == .foreground)
    }
    return ctx.makeImage()!
}

/// The Android TV home screen banner: the board on the left, the wordmark on the right.
/// Drawn in a 1600 × 900 canvas (16:9, like the 320 × 180dp banner).
func renderBanner(width px: Int) -> CGImage {
    let height = px * 9 / 16
    let ctx = CGContext(
        data: nil, width: px, height: height, bitsPerComponent: 8, bytesPerRow: 0, space: space,
        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue
    )!
    ctx.interpolationQuality = .high
    ctx.setShouldAntialias(true)
    let s = CGFloat(px) / 1600
    ctx.translateBy(x: 0, y: CGFloat(height))
    ctx.scaleBy(x: s, y: -s)

    linearGradient(ctx, [backgroundTop, backgroundBottom], from: .zero, to: CGPoint(x: 0, y: 900))
    let glow = CGGradient(colorsSpace: space, colors: [rgb(0x24405C, 0.9), rgb(0x24405C, 0)] as CFArray, locations: nil)!
    ctx.drawRadialGradient(glow, startCenter: CGPoint(x: 380, y: 420), startRadius: 0,
                           endCenter: CGPoint(x: 380, y: 420), endRadius: 480, options: [])

    let center = CGPoint(x: 380, y: 440), r: CGFloat = 340
    drawBoard(ctx, center: center, radius: r)
    drawDart(ctx, tip: CGPoint(x: center.x + r * 0.18, y: center.y - r * 0.46), degrees: -55, length: r * 0.70)
    drawDart(ctx, tip: CGPoint(x: center.x + r * 0.30, y: center.y - r * 0.40), degrees: -40, length: r * 0.62)
    drawWordmark(ctx, centerX: 1150, baseline: 510, width: 780)
    return ctx.makeImage()!
}

func write(_ image: CGImage, _ path: String) {
    let url = URL(fileURLWithPath: path)
    try? FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    let dest = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
    CGImageDestinationAddImage(dest, image, nil)
    guard CGImageDestinationFinalize(dest) else { fatalError("Could not write \(path)") }
    print("wrote \(path) (\(image.width)px)")
}

let root = FileManager.default.currentDirectoryPath

// iOS: one opaque 1024px image; iOS applies its own rounded mask.
write(render(px: 1024, layer: .full, opaque: true),
      "\(root)/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png")

// iOS launch screen logo: the rounded icon, shown centred at 160pt on LaunchBackground.
let launch = "\(root)/iosApp/iosApp/Assets.xcassets/LaunchLogo.imageset"
for scale in [1, 2, 3] {
    write(render(px: 160 * scale, layer: .full, shape: .roundedSquare), "\(launch)/LaunchLogo@\(scale)x.png")
}

// Android phone and TV apps: adaptive-icon layers (108dp) and legacy icons (48dp) for each density.
for app in ["androidApp", "tvApp"] {
    let res = "\(root)/\(app)/src/main/res"
    for (density, scale) in [("mdpi", 1.0), ("hdpi", 1.5), ("xhdpi", 2.0), ("xxhdpi", 3.0), ("xxxhdpi", 4.0)] {
        let adaptive = Int(108 * scale), legacy = Int(48 * scale)
        write(render(px: adaptive, layer: .foreground), "\(res)/mipmap-\(density)/ic_launcher_foreground.png")
        write(render(px: adaptive, layer: .background, opaque: true), "\(res)/mipmap-\(density)/ic_launcher_background.png")
        write(render(px: legacy, layer: .full, shape: .roundedSquare), "\(res)/mipmap-\(density)/ic_launcher.png")
        write(render(px: legacy, layer: .full, shape: .circle), "\(res)/mipmap-\(density)/ic_launcher_round.png")
    }
}

// Android TV banner: 320 × 180dp, supplied at xhdpi (640 × 360px) so it stays sharp on 4K TVs.
write(renderBanner(width: 640), "\(root)/tvApp/src/main/res/drawable-xhdpi/tv_banner.png")

// Preview for the screenshots folder.
write(render(px: 1024, layer: .full, shape: .roundedSquare), "\(root)/screenshots/app-icon.png")
