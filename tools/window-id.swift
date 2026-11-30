import CoreGraphics
import Foundation

// Prints the window number of the first on-screen window owned by the named app, if there is one.
// Usage: swift window-id.swift "TOTP Authenticator"
let owner = CommandLine.arguments[1]
let windows = CGWindowListCopyWindowInfo([.optionOnScreenOnly], kCGNullWindowID) as? [[String: Any]] ?? []
for window in windows
where (window[kCGWindowOwnerName as String] as? String) == owner
    && (window[kCGWindowLayer as String] as? Int) == 0 {
    print(window[kCGWindowNumber as String] as! Int)
    break
}
