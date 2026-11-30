import AppKit

// Renders the app icon. Usage: swift make-icons.swift <tile|foreground> <output.png>
// "tile" is the full icon; "foreground" is ring + text on transparency for an Android adaptive icon.
let variant = CommandLine.arguments[1]
let outputPath = CommandLine.arguments[2]
let size = 1024
let side = CGFloat(size)

let rep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: size, pixelsHigh: size, bitsPerSample: 8,
                           samplesPerPixel: 4, hasAlpha: true, isPlanar: false,
                           colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)

let canvas = NSRect(x: 0, y: 0, width: side, height: side)
// An adaptive-icon foreground has to stay inside the launcher's safe zone.
let scale: CGFloat = variant == "tile" ? 1 : 0.62

if variant == "tile" {
    let tile = canvas.insetBy(dx: side * 0.1, dy: side * 0.1)
    let shape = NSBezierPath(roundedRect: tile, xRadius: side * 0.18, yRadius: side * 0.18)
    NSGradient(colors: [NSColor(srgbRed: 0.27, green: 0.31, blue: 0.78, alpha: 1),
                        NSColor(srgbRed: 0.10, green: 0.11, blue: 0.28, alpha: 1)])!
        .draw(in: shape, angle: -90)
}

let center = NSPoint(x: side / 2, y: side / 2)
let ring = NSBezierPath(ovalIn: NSRect(x: center.x - 300 * scale, y: center.y - 300 * scale,
                                       width: 600 * scale, height: 600 * scale))
ring.lineWidth = 52 * scale
NSColor.white.withAlphaComponent(0.92).setStroke()
ring.stroke()

let text = "2FA" as NSString
let attributes: [NSAttributedString.Key: Any] = [
    .font: NSFont.systemFont(ofSize: 220 * scale, weight: .bold),
    .foregroundColor: NSColor.white,
]
let textSize = text.size(withAttributes: attributes)
text.draw(at: NSPoint(x: center.x - textSize.width / 2, y: center.y - textSize.height / 2), withAttributes: attributes)

NSGraphicsContext.restoreGraphicsState()
try! rep.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: outputPath))
