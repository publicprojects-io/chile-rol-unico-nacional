<?php

declare(strict_types=1);

namespace PublicProjects\ChileRolUnicoNacional\Tests;

use PHPUnit\Framework\Attributes\DataProvider;
use PHPUnit\Framework\TestCase;
use PublicProjects\ChileRolUnicoNacional\ErrorKind;
use PublicProjects\ChileRolUnicoNacional\IdentifierException;
use PublicProjects\ChileRolUnicoNacional\ChileRolUnicoNacional;

final class ChileRolUnicoNacionalTest extends TestCase
{
    /**
     * Every worked example in spec/index.md, with its documented result (null when valid).
     *
     * @return list<array{string, ?ErrorKind}>
     */
    public static function worked(): array
    {
        return [
            ['12.345.678-5', null],
            ['12.345.678-4', ErrorKind::Checksum],
            ['5', ErrorKind::Length],
            ['12.345.678-k', ErrorKind::Characters],
            ['1-9', null],
            ['100008-K', null],
            ['100002-0', null],
            ['100008-k', ErrorKind::Characters],
            ['12.345.678-0', ErrorKind::Checksum],
            ['§2.345.678-5', ErrorKind::Characters],
        ];
    }

    /**
     * Asserts the result of validate for one value; a null expected kind means valid.
     */
    private function expect(string $value, ?ErrorKind $expected): void
    {
        self::assertSame($expected, ChileRolUnicoNacional::validate($value), $value);
    }

    public function testExampleIsValidAndEveryConstructorAgrees(): void
    {
        $this->expect('12.345.678-5', null);
        self::assertTrue(ChileRolUnicoNacional::isValid('12.345.678-5'));
        $id = ChileRolUnicoNacional::parse('12.345.678-5');
        self::assertSame(ChileRolUnicoNacional::compact('12.345.678-5'), $id->value());
        self::assertSame('123456785', $id->value());
        self::assertSame($id->value(), (string) $id);
        $again = ChileRolUnicoNacional::tryParse('12.345.678-5');
        self::assertNotNull($again);
        self::assertTrue($id->equals($again));
        self::assertTrue($id->equals(ChileRolUnicoNacional::parse(ChileRolUnicoNacional::compact('12.345.678-5'))));
        self::assertFalse($id->equals($id->value()));
        self::assertSame('"123456785"', json_encode($id, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES));
    }

    #[DataProvider('worked')]
    public function testWorkedExamples(string $value, ?ErrorKind $expected): void
    {
        $this->expect($value, $expected);
        self::assertSame($expected === null, ChileRolUnicoNacional::isValid($value));
        if ($expected === null) {
            self::assertSame(ChileRolUnicoNacional::compact($value), ChileRolUnicoNacional::parse($value)->value());
        } else {
            try {
                ChileRolUnicoNacional::parse($value);
                self::fail('parse accepted an invalid value');
            } catch (IdentifierException $e) {
                self::assertSame($expected, $e->kind());
            }
            self::assertNull(ChileRolUnicoNacional::tryParse($value));
        }
    }

    #[DataProvider('worked')]
    public function testCompactIsIdempotent(string $value, ?ErrorKind $expected): void
    {
        $once = ChileRolUnicoNacional::compact($value);
        self::assertSame($once, ChileRolUnicoNacional::compact($once));
        $this->expect($once, $expected);
    }

    public function testValidationIsTotal(): void
    {
        $chars = preg_split('//u', '12.345.678-5', -1, PREG_SPLIT_NO_EMPTY);
        self::assertIsArray($chars);
        $n = count($chars);
        $values = [];
        for ($i = 0; $i < $n; $i++) {
            foreach (['é', '€', '𝟘', "\0", 'a', 'Z', '-', ' '] as $replacement) {
                $copy = $chars;
                $copy[$i] = $replacement;
                $values[] = implode('', $copy);
            }
        }
        for ($i = 0; $i + 1 < $n; $i++) {
            foreach (['é', 'ß', 'Ñ', '𝟘'] as $replacement) {
                $values[] = implode('', array_slice($chars, 0, $i)) . $replacement . implode('', array_slice($chars, $i + 2));
            }
        }
        for ($k = 0; $k < 40; $k++) {
            foreach (['0', '9', 'A', 'é', '€', '§'] as $c) {
                $values[] = str_repeat($c, $k);
            }
        }
        // Invalid UTF-8 is a PHP string too.
        $values[] = "\xff\xfe";
        foreach ($values as $value) {
            $result = ChileRolUnicoNacional::validate($value);
            self::assertSame($result === null, ChileRolUnicoNacional::isValid($value));
            $once = ChileRolUnicoNacional::compact($value);
            self::assertSame($once, ChileRolUnicoNacional::compact($once));
            self::assertSame($result, ChileRolUnicoNacional::validate($once));
        }
    }

    public function testErrorsNameTheRuleAndNeverEchoTheInput(): void
    {
        $this->expect('§2.345.678-5', ErrorKind::Characters);
        try {
            ChileRolUnicoNacional::parse('§2.345.678-5');
            self::fail('parse accepted an invalid value');
        } catch (IdentifierException $e) {
            self::assertSame(ErrorKind::Characters, $e->kind());
            self::assertSame(ErrorKind::Characters->description(), $e->getMessage());
            self::assertStringNotContainsString('§', $e->getMessage());
        }
        self::assertSame('the check digit or check letter does not match', ErrorKind::Checksum->description());
        self::assertSame(
            [ErrorKind::Characters, ErrorKind::Length, ErrorKind::Checksum, ErrorKind::Date, ErrorKind::Structure],
            ErrorKind::cases(),
        );
        foreach (ErrorKind::cases() as $kind) {
            self::assertSame($kind->name, $kind->value);
        }
    }

    // Scheme-specific cases, ported from the Rust crate's tests.

    public function testChecksShortBodyAndKOrZeroCheck(): void
    {
        $this->expect('1-9', null);
        $this->expect('100008-K', null);
        $this->expect('100002-0', null);
        $this->expect('100008-k', ErrorKind::Characters);
        $this->expect('12.345.678-0', ErrorKind::Checksum);
    }
}
