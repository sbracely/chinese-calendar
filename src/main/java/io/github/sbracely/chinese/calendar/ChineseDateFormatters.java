package io.github.sbracely.chinese.calendar;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DecimalStyle;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalField;
import java.util.Locale;
import java.util.ResourceBundle;

import static io.github.sbracely.chinese.calendar.ChineseTemporalField.*;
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
 * CLDR-backed text maps and the calendar name use the default locale at initialization.
 * CLDR 文本映射和历法名称使用类初始化时的默认语言环境。
 * Chinese literals and day names remain unchanged when the formatter locale changes.
 * 格式化器的语言环境变化时，中文固定文字和日名不会随之变化。
 * Changing the default locale or using {@code withLocale} later does not change them.
 * 之后更改默认语言环境或调用 {@code withLocale} 不会改变这些文本。
 */
public final class ChineseDateFormatters {

    private static final ResourceBundle CLDR = ResourceBundle.getBundle("cldr.chinese-calendar");

    private ChineseDateFormatters() {
    }

    /**
     * Sexagenary year, numbered lunar month and day, such as 农历乙未年正月初一 with a Chinese default locale.
     * 干支纪年、数序纪月、数序纪日，例如默认语言环境为中文时“农历乙未年正月初一”。
     */
    public static final DateTimeFormatter SEXAGENARY_YEAR_DATE;

    static {
        DateTimeFormatterBuilder sexagenaryYearDate = new DateTimeFormatterBuilder()
                .appendLiteral(CLDR.getString("name"))
                .appendText(SEXAGENARY_YEAR, ChineseDateText.getTextMap(SEXAGENARY_YEAR))
                .appendLiteral('年');
        ChineseDateText.appendLeapMonthPrefix(sexagenaryYearDate);
        sexagenaryYearDate.appendText(MONTH_OF_YEAR, ChineseDateText.getTextMap(MONTH_OF_YEAR));
        ChineseDateText.appendLeapMonthSuffix(sexagenaryYearDate);
        SEXAGENARY_YEAR_DATE = sexagenaryYearDate
                .appendText(DAY_OF_MONTH, ChineseDateText.getTextMap(DAY_OF_MONTH))
                .toFormatter(Locale.SIMPLIFIED_CHINESE)
                .withChronology(ChineseChronology.INSTANCE)
                .withDecimalStyle(DecimalStyle.STANDARD)
                .withResolverStyle(ResolverStyle.STRICT);
    }
}
