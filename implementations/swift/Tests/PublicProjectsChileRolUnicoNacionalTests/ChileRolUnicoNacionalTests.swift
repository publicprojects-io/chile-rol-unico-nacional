import Foundation
import XCTest
import PublicProjectsChileRolUnicoNacional

final class ChileRolUnicoNacionalTests: XCTestCase {
    /// Every worked example in spec/index.md, with its documented result (nil when valid).
    let worked: [(String, ErrorKind?)] = [
        ("12.345.678-5", nil),
        ("12.345.678-4", .checksum),
        ("5", .length),
        ("12.345.678-k", .characters),
        ("1-9", nil),
        ("100008-K", nil),
        ("100002-0", nil),
        ("100008-k", .characters),
        ("12.345.678-0", .checksum),
        ("§2.345.678-5", .characters),
    ]

    /// Asserts the result of `validate` for one value; nil means valid.
    func expect(_ value: String, _ want: ErrorKind?, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(ChileRolUnicoNacional.validate(value), want, "validate(\(value.debugDescription))", file: file, line: line)
    }

    /// Asserts that two strings have the same UTF-8 bytes (String == would allow canonical
    /// equivalents).
    func sameBytes(_ a: String, _ b: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(Array(a.utf8), Array(b.utf8), "\(a.debugDescription) != \(b.debugDescription)", file: file, line: line)
    }

    func testExampleIsValidAndEveryConstructorAgrees() throws {
        expect("12.345.678-5", nil)
        XCTAssertTrue(ChileRolUnicoNacional.isValid("12.345.678-5"))
        let id = try ChileRolUnicoNacional.parse("12.345.678-5")
        sameBytes(id.value, ChileRolUnicoNacional.compact("12.345.678-5"))
        sameBytes(id.value, "123456785")
        sameBytes(id.description, id.value)
        XCTAssertEqual(ChileRolUnicoNacional("12.345.678-5"), id)
        XCTAssertEqual(ChileRolUnicoNacional(id.description), id)
        XCTAssertEqual(try ChileRolUnicoNacional.parse(ChileRolUnicoNacional.compact("12.345.678-5")), id, "two spellings of one identifier differ")
        XCTAssertEqual(Set([id, try ChileRolUnicoNacional.parse(ChileRolUnicoNacional.compact("12.345.678-5"))]).count, 1)
        XCTAssertFalse(id < id)
        let data = try JSONEncoder().encode([id])
        let encoder = JSONEncoder()
        encoder.outputFormatting = .withoutEscapingSlashes
        XCTAssertEqual(String(decoding: try encoder.encode([id]), as: UTF8.self), "[\"123456785\"]")
        XCTAssertEqual(try JSONDecoder().decode([ChileRolUnicoNacional].self, from: data), [id])
        XCTAssertThrowsError(try JSONDecoder().decode([ChileRolUnicoNacional].self, from: Data("[\"§2.345.678-5\"]".utf8)))
    }

    func testWorkedExamples() {
        for (value, want) in worked {
            expect(value, want)
            XCTAssertEqual(ChileRolUnicoNacional.isValid(value), want == nil, "isValid(\(value.debugDescription)) disagrees with validate")
            XCTAssertEqual(ChileRolUnicoNacional(value) == nil, want != nil)
            do {
                let id = try ChileRolUnicoNacional.parse(value)
                XCTAssertNil(want, "parse(\(value.debugDescription)) accepted")
                sameBytes(id.value, ChileRolUnicoNacional.compact(value))
            } catch {
                XCTAssertEqual(error as? ErrorKind, want, "parse(\(value.debugDescription)) threw \(error)")
            }
        }
    }

    func testCompactIsIdempotent() {
        for (value, want) in worked {
            let once = ChileRolUnicoNacional.compact(value)
            sameBytes(ChileRolUnicoNacional.compact(once), once)
            expect(once, want)
        }
    }

    func testValidationIsTotal() {
        let scalars = Array("12.345.678-5".unicodeScalars)
        let replacements: [Unicode.Scalar] = ["é", "€", "𝟘", "\u{0}", "a", "Z", "-", " ", "\u{301}"]
        for i in scalars.indices {
            for r in replacements {
                var copied = scalars
                copied[i] = r
                let value = String(String.UnicodeScalarView(copied))
                _ = ChileRolUnicoNacional.validate(value)
                _ = ChileRolUnicoNacional.compact(value)
                _ = ChileRolUnicoNacional(value)
            }
        }
        for i in 0..<max(scalars.count - 1, 0) {
            for r in ["é", "ß", "Ñ", "𝟘", "e\u{301}", "🇬🇧"] {
                let value = String(String.UnicodeScalarView(scalars[..<i])) + r + String(String.UnicodeScalarView(scalars[(i + 2)...]))
                _ = ChileRolUnicoNacional.validate(value)
            }
        }
        for n in 0..<40 {
            for c in ["0", "9", "A", "é", "€", "§"] {
                _ = ChileRolUnicoNacional.validate(String(repeating: c, count: n))
            }
        }
        // Swift strings are always valid Unicode; decoding invalid UTF-8 gives U+FFFD.
        _ = ChileRolUnicoNacional.validate(String(decoding: [0xFF, 0xFE], as: UTF8.self))
    }

    func testErrorsNameTheRuleAndNeverEchoTheInput() {
        let error = ChileRolUnicoNacional.validate("§2.345.678-5")
        XCTAssertEqual(error, .characters)
        XCTAssertEqual(error?.description, "characters that cannot appear in this identifier")
        XCTAssertFalse(String(describing: error).contains("§"))
        XCTAssertEqual(ErrorKind.checksum.description, "the check digit or check letter does not match")
        XCTAssertEqual(ErrorKind.allCases.map(\.rawValue), ["Characters", "Length", "Checksum", "Date", "Structure"])
    }

    // Scheme-specific cases, ported from the Rust crate's tests.

    func testChecksShortBodyAndKOrZeroCheck() {
        expect("1-9", nil)
        expect("100008-K", nil)
        expect("100002-0", nil)
        expect("100008-k", .characters)
        expect("12.345.678-0", .checksum)
    }
}
