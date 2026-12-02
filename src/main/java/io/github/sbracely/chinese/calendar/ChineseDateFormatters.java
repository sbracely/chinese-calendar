package io.github.sbracely.chinese.calendar;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalField;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;

import static io.github.sbracely.chinese.calendar.ChineseTemporalField.SEXAGENARY_YEAR;
import static io.github.sbracely.chinese.calendar.ChineseTemporalField.SEXAGENARY_DAY;
import static io.github.sbracely.chinese.calendar.ChineseTemporalField.ZODIAC;
import static java.time.temporal.ChronoField.DAY_OF_MONTH;
import static java.time.temporal.ChronoField.MONTH_OF_YEAR;

/**
 * Immutable, thread-safe formatters for lunar dates with locale-specific CLDR text.
 * 使用区域化 CLDR 文本表示农历日期的不可变、线程安全格式化器。
 * <p>
 * Use {@code date.format(ChineseDateFormatters.SEXAGENARY_YEAR_DATE)} directly,
 * or compose a preset with {@link DateTimeFormatterBuilder#append(DateTimeFormatter)}.
 * 可以直接格式化，也可在原生构建器中追加预设格式器。
 * For custom field combinations, use {@link ChineseDateText#getTextMap(TemporalField)}.
 * 自定义字段组合可使用 {@link ChineseDateText#getTextMap(TemporalField)}。
 * <p>
 * The preset uses the default locale at initialization; {@link #localizedBy(Locale)} creates a locale-specific copy.
 * 预设格式器在类初始化时使用默认语言环境；{@link #localizedBy(Locale)} 可创建指定语言环境的副本。
 * Text maps and pattern literals remain as resolved at initialization when the formatter locale changes.
 * 格式化器语言环境变化时，文本映射和模式字面量仍保持初始化时解析的内容。
 * Changing the default locale or using {@code withLocale} later does not change them.
 * 之后更改默认语言环境或调用 {@code withLocale} 不会改变这些文本。
 */
public final class ChineseDateFormatters {

    private ChineseDateFormatters() {
    }

    /**
     * Sexagenary year, numbered lunar month and day, ordered by the CLDR {@code date.pattern.UMd} pattern.
     * 干支纪年、数序纪月、数序纪日，顺序由 CLDR {@code date.pattern.UMd} 模式决定。
     * For example, 乙未年正月初一 with a Chinese default locale.
     * 例如默认语言环境为中文时“乙未年正月初一”。
     */
    public static final DateTimeFormatter SEXAGENARY_YEAR_DATE = localizedBy(Locale.getDefault());

    /**
     * Zodiac, numbered lunar month and day, ordered by the CLDR {@code date.pattern.zodiacUMd} pattern.
     * 生肖纪年、数序纪月、数序纪日，顺序由 CLDR {@code date.pattern.zodiacUMd} 模式决定。
     */
    public static final DateTimeFormatter ZODIAC_YEAR_DATE = localizedZodiacBy(Locale.getDefault());

    /**
     * Sexagenary day, numbered lunar month and year, ordered by the CLDR {@code date.pattern.sexagenaryDayUMd} pattern.
     * 干支纪日、数序纪月和干支纪年，顺序由 CLDR {@code date.pattern.sexagenaryDayUMd} 模式决定。
     */
    public static final DateTimeFormatter SEXAGENARY_DAY_DATE = localizedSexagenaryDayBy(Locale.getDefault());

    /**
     * Creates this formatter using the CLDR resources for the locale.
     * The formatter uses the locale for CLDR text and pattern lookup while retaining the Chinese chronology.
     *
     * @param locale the locale to use
     * @return a new formatter localized for the specified locale
     * @throws NullPointerException if locale is {@code null}
     */
    public static DateTimeFormatter localizedBy(Locale locale) {
        return localizedBy(locale, "date.pattern.UMd");
    }

    /**
     * Creates the zodiac-year formatter using the CLDR resources for the locale.
     *
     * @param locale the locale to use
     * @return a new formatter localized for the specified locale
     * @throws NullPointerException if locale is {@code null}
     */
    public static DateTimeFormatter localizedZodiacBy(Locale locale) {
        return localizedBy(locale, "date.pattern.zodiacUMd");
    }

    /**
     * Creates the sexagenary-day formatter using the CLDR resources for the locale.
     *
     * @param locale the locale to use
     * @return a new formatter localized for the specified locale
     * @throws NullPointerException if locale is {@code null}
     */
    public static DateTimeFormatter localizedSexagenaryDayBy(Locale locale) {
        return localizedBy(locale, "date.pattern.sexagenaryDayUMd");
    }

    private static DateTimeFormatter localizedBy(Locale locale, String patternKey) {
        Objects.requireNonNull(locale, "locale");
        ResourceBundle cldr = ResourceBundle.getBundle("cldr.chinese-calendar",
                ChineseDateText.resourceLocale(locale));
        DateTimeFormatterBuilder sexagenaryYearDate = new DateTimeFormatterBuilder();
        appendPattern(sexagenaryYearDate, cldr.getString(patternKey), locale);
        return sexagenaryYearDate.toFormatter(locale)
                .withChronology(ChineseChronology.INSTANCE)
                .withResolverStyle(ResolverStyle.STRICT);
    }

    private static void appendPattern(DateTimeFormatterBuilder builder, String pattern, Locale locale) {
        Objects.requireNonNull(builder, "builder");
        Objects.requireNonNull(pattern, "pattern");
        for (int index = 0; index < pattern.length(); ) {
            if (pattern.startsWith("{zodiac}", index)) {
                builder.appendText(ZODIAC, ChineseDateText.getTextMap(ZODIAC, locale));
                index += "{zodiac}".length();
                continue;
            }
            if (pattern.startsWith("{sexagenaryDay}", index)) {
                builder.appendText(SEXAGENARY_DAY, ChineseDateText.getTextMap(SEXAGENARY_DAY, locale));
                index += "{sexagenaryDay}".length();
                continue;
            }
            char symbol = pattern.charAt(index);
            if (symbol == '\'') {
                if (index + 1 < pattern.length() && pattern.charAt(index + 1) == '\'') {
                    builder.appendLiteral('\'');
                    index += 2;
                    continue;
                }
                StringBuilder literal = new StringBuilder();
                index++;
                boolean closed = false;
                while (index < pattern.length()) {
                    char quoted = pattern.charAt(index++);
                    if (quoted == '\'') {
                        if (index < pattern.length() && pattern.charAt(index) == '\'') {
                            literal.append('\'');
                            index++;
                        } else {
                            closed = true;
                            break;
                        }
                    } else {
                        literal.append(quoted);
                    }
                }
                if (!closed) {
                    throw new IllegalArgumentException("Unterminated quoted literal in CLDR date pattern: " + pattern);
                }
                builder.appendLiteral(literal.toString());
                continue;
            }
            if (isPatternLetter(symbol)) {
                int end = index + 1;
                while (end < pattern.length() && pattern.charAt(end) == symbol) {
                    end++;
                }
                switch (symbol) {
                    case 'U' -> builder.appendText(SEXAGENARY_YEAR,
                            ChineseDateText.getTextMap(SEXAGENARY_YEAR, locale));
                    case 'M' -> {
                        ChineseDateText.appendLeapMonthPrefix(builder, locale);
                        builder.appendText(MONTH_OF_YEAR, ChineseDateText.getTextMap(MONTH_OF_YEAR, locale));
                        ChineseDateText.appendLeapMonthSuffix(builder, locale);
                    }
                    case 'd' -> builder.appendText(DAY_OF_MONTH, ChineseDateText.getTextMap(DAY_OF_MONTH, locale));
                    default -> throw new IllegalArgumentException(
                            "Unsupported field in CLDR date pattern: " + pattern.substring(index, end));
                }
                index = end;
                continue;
            }
            builder.appendLiteral(symbol);
            index++;
        }
    }

    private static boolean isPatternLetter(char character) {
        return character >= 'A' && character <= 'Z' || character >= 'a' && character <= 'z';
    }
}
