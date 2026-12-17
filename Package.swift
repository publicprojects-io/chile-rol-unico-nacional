// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "chile-rol-unico-nacional-with-swift",
    platforms: [.macOS(.v10_15), .iOS(.v13), .tvOS(.v13), .watchOS(.v6)],
    products: [
        .library(name: "PublicProjectsChileRolUnicoNacional", targets: ["PublicProjectsChileRolUnicoNacional"]),
    ],
    targets: [
        .target(name: "PublicProjectsChileRolUnicoNacional", path: "implementations/swift/Sources/PublicProjectsChileRolUnicoNacional"),
        .testTarget(name: "PublicProjectsChileRolUnicoNacionalTests", dependencies: ["PublicProjectsChileRolUnicoNacional"], path: "implementations/swift/Tests/PublicProjectsChileRolUnicoNacionalTests"),
    ]
)
