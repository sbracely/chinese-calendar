package io.github.sbracely.chinese.calendar;

import org.junit.jupiter.api.Test;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DecimalStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalField;
import java.time.temporal.UnsupportedTemporalTypeException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import static io.github.sbracely.chinese.calendar.ChineseDateFormatters.*;
import static io.github.sbracely.chinese.calendar.ChineseTemporalField.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChineseDateFormattersTest {
    private static final ResourceBundle CLDR = ResourceBundle.getBundle("cldr.chinese-calendar", Locale.getDefault());

    @Test
    void printsSexagenaryYearRepresentationExactly() {
        assertThat(ChineseDate.of(2015, 1, 1).format(SEXAGENARY_YEAR_DATE))
                .isEqualTo(expected(ChineseDate.of(2015, 1, 1)));
    }

    @Test
    void printsZodiacYearUsingLocalizedPattern() {
        ChineseDate date = ChineseDate.of(2024, 1, 1);
        assertThat(date.format(ZODIAC_YEAR_DATE)).isEqualTo(expected(date, Locale.getDefault(),
                "date.pattern.zodiacUMd"));

        DateTimeFormatter english = ChineseDateFormatters.localizedZodiacBy(Locale.ENGLISH);
        assertThat(english.getChronology()).isEqualTo(ChineseChronology.INSTANCE);
        assertThat(date.format(english)).isEqualTo(expected(date, Locale.ENGLISH, "date.pattern.zodiacUMd"));
    }

    @Test
    void printsSexagenaryDayUsingLocalizedPattern() {
        ChineseDate date = ChineseDate.of(2024, 1, 1);
        assertThat(date.format(SEXAGENARY_DAY_DATE)).isEqualTo(expected(date, Locale.getDefault(),
                "date.pattern.sexagenaryDayUMd"));

        DateTimeFormatter english = ChineseDateFormatters.localizedSexagenaryDayBy(Locale.ENGLISH);
        assertThat(english.getChronology()).isEqualTo(ChineseChronology.INSTANCE);
        assertThat(date.format(english))
                .isEqualTo(expected(date, Locale.ENGLISH, "date.pattern.sexagenaryDayUMd"));
    }

    @Test
    void distinguishesLeapMonthsAndLunarYearBoundaries() {
        assertThat(ChineseDate.of(2023, 2, true, 1).format(SEXAGENARY_YEAR_DATE))
                .isEqualTo(expected(ChineseDate.of(2023, 2, true, 1)));
        assertThat(ChineseDate.from(LocalDate.of(2024, 2, 9)).format(SEXAGENARY_YEAR_DATE))
                .isEqualTo(expected(ChineseDate.from(LocalDate.of(2024, 2, 9))));
        assertThat(ChineseDate.from(LocalDate.of(2024, 2, 10)).format(SEXAGENARY_YEAR_DATE))
                .isEqualTo(expected(ChineseDate.from(LocalDate.of(2024, 2, 10))));
    }

    @Test
    void printsEveryNumberedMonthAndDayWithoutNumericFallback() {
        DateTimeFormatter month = new DateTimeFormatterBuilder()
                .appendText(ChronoField.MONTH_OF_YEAR, ChineseDateText.getTextMap(ChronoField.MONTH_OF_YEAR))
                .toFormatter(Locale.SIMPLIFIED_CHINESE);
        for (int i = 1; i <= 12; i++) {
            assertThat(ChineseDate.of(2024, i, 1).format(month)).isEqualTo(CLDR.getString("month." + i));
        }
        DateTimeFormatter day = new DateTimeFormatterBuilder()
                .appendText(ChronoField.DAY_OF_MONTH, ChineseDateText.getTextMap(ChronoField.DAY_OF_MONTH))
                .toFormatter(Locale.SIMPLIFIED_CHINESE);
        for (int i = 1; i <= 30; i++) {
            assertThat(ChineseDate.of(2024, 2, i).format(day)).isEqualTo(CLDR.getString("day." + i));
        }
    }

    @Test
    void providesCompleteImmutableMapsAndRejectsUnsupportedFields() {
        for (var field : List.of(SEXAGENARY_YEAR, SEXAGENARY_DAY, ZODIAC, IS_LEAP_MONTH,
                ChronoField.MONTH_OF_YEAR, ChronoField.DAY_OF_MONTH)) {
            Map<Long, String> map = ChineseDateText.getTextMap(field);
            var range = field == ChronoField.DAY_OF_MONTH
                    ? ChineseChronology.INSTANCE.range(ChronoField.DAY_OF_MONTH) : field.range();
            for (long value = range.getMinimum(); value <= range.getMaximum(); value++) {
                assertThat(map).containsKey(value);
            }
            assertThatThrownBy(() -> map.put(1L, "changed")).isInstanceOf(UnsupportedOperationException.class);
        }
        assertThatThrownBy(() -> ChineseDateText.getTextMap(null)).isInstanceOf(NullPointerException.class);
        for (var field : List.of(ChronoField.YEAR, MONTH_AS_ORDINAL_OF_YEAR)) {
            assertThatThrownBy(() -> ChineseDateText.getTextMap(field))
                    .isInstanceOf(UnsupportedTemporalTypeException.class);
        }
    }

    @Test
    void composesNativeBuildersAndPresetsWithoutChangingChineseTextWithLocale() {
        ChineseDate date = ChineseDate.of(2015, 1, 1);
        DateTimeFormatter composed = new DateTimeFormatterBuilder()
                .appendLiteral('[').append(SEXAGENARY_YEAR_DATE).appendLiteral(']')
                .toFormatter(Locale.ENGLISH).withChronology(ChineseChronology.INSTANCE);
        assertThat(date.format(composed)).isEqualTo("[" + expected(date) + "]");

        DateTimeFormatterBuilder customBuilder = ChineseDateText.appendLeapMonthPrefix(
                new DateTimeFormatterBuilder()
                        .appendText(ZODIAC, ChineseDateText.getTextMap(ZODIAC)).appendLiteral('年'));
        customBuilder.appendText(ChronoField.MONTH_OF_YEAR, ChineseDateText.getTextMap(ChronoField.MONTH_OF_YEAR));
        ChineseDateText.appendLeapMonthSuffix(customBuilder)
                .appendText(ChronoField.DAY_OF_MONTH, ChineseDateText.getTextMap(ChronoField.DAY_OF_MONTH));
        DateTimeFormatter custom = customBuilder.toFormatter(Locale.ENGLISH)
                .withChronology(ChineseChronology.INSTANCE);
        ChineseDate leapDate = ChineseDate.of(2009, 5, true, 11);
        assertThat(leapDate.format(custom)).isEqualTo(text(leapDate, ZODIAC) + "年"
                + monthText(leapDate) + text(leapDate, ChronoField.DAY_OF_MONTH));
        assertThat(date.format(SEXAGENARY_YEAR_DATE.withLocale(Locale.KOREAN))).isEqualTo(expected(date));
    }

    @Test
    void doesNotInferAbsoluteDatesFromPresetOutput() {
        ChineseDate date = ChineseDate.of(2015, 1, 1);
        assertThatThrownBy(() -> SEXAGENARY_YEAR_DATE.parse(date.format(SEXAGENARY_YEAR_DATE), ChineseDate::from))
                .isInstanceOf(DateTimeException.class);
    }

    @Test
    void localizedByUsesLocaleResourcesAndKeepsChineseChronology() {
        ChineseDate date = ChineseDate.of(2024, 1, 1);
        DateTimeFormatter english = ChineseDateFormatters.localizedBy(Locale.ENGLISH);
        assertThat(english.getLocale()).isEqualTo(Locale.ENGLISH);
        assertThat(date.format(english)).isEqualTo(expected(date, Locale.ENGLISH));

        Locale britishRegionOverride = Locale.forLanguageTag("en-u-rg-gbzzzz");
        DateTimeFormatter british = ChineseDateFormatters.localizedBy(britishRegionOverride);
        assertThat(british.getLocale()).isEqualTo(britishRegionOverride);
        assertThat(date.format(british)).isEqualTo(expected(date, Locale.UK));

        Locale thaiBuddhist = Locale.forLanguageTag("th-TH-u-ca-buddhist");
        DateTimeFormatter thai = ChineseDateFormatters.localizedBy(thaiBuddhist);
        assertThat(thai.getLocale()).isEqualTo(thaiBuddhist);
        assertThat(thai.getChronology()).isEqualTo(ChineseChronology.INSTANCE);
        assertThat(date.format(thai)).isEqualTo(expected(date, thaiBuddhist));

        Locale unicodeExtensions = Locale.forLanguageTag("en-u-ca-chinese-nu-thai-tz-uslax");
        DateTimeFormatter extended = ChineseDateFormatters.localizedBy(unicodeExtensions);
        assertThat(extended.getLocale()).isEqualTo(unicodeExtensions);
        assertThat(extended.getChronology()).isEqualTo(ChineseChronology.INSTANCE);
        assertThat(extended.getDecimalStyle()).isEqualTo(DecimalStyle.STANDARD);
        assertThat(extended.getZone()).isNull();
    }

    private static String expected(ChineseDate date) {
        return expected(date, Locale.getDefault());
    }

    private static String expected(ChineseDate date, Locale locale) {
        return expected(date, locale, "date.pattern.UMd");
    }

    private static String expected(ChineseDate date, Locale locale, String patternKey) {
        ResourceBundle cldr = ResourceBundle.getBundle("cldr.chinese-calendar", ChineseDateText.resourceLocale(locale));
        String pattern = cldr.getString(patternKey);
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < pattern.length();) {
            if (pattern.startsWith("{zodiac}", index)) {
                text.append(ChineseDateText.getTextMap(ZODIAC, locale)
                        .get(date.getLong(ZODIAC)));
                index += "{zodiac}".length();
                continue;
            }
            if (pattern.startsWith("{sexagenaryDay}", index)) {
                text.append(ChineseDateText.getTextMap(SEXAGENARY_DAY, locale)
                        .get(date.getLong(SEXAGENARY_DAY)));
                index += "{sexagenaryDay}".length();
                continue;
            }
            char symbol = pattern.charAt(index++);
            if (symbol == '\'') {
                if (index < pattern.length() && pattern.charAt(index) == '\'') {
                    text.append('\'');
                    index++;
                } else {
                    while (index < pattern.length()) {
                        char quoted = pattern.charAt(index++);
                        if (quoted == '\'') {
                            if (index < pattern.length() && pattern.charAt(index) == '\'') {
                                text.append('\'');
                                index++;
                            } else {
                                break;
                            }
                        } else {
                            text.append(quoted);
                        }
                    }
                }
            } else if (isPatternLetter(symbol)) {
                while (index < pattern.length() && pattern.charAt(index) == symbol) {
                    index++;
                }
                switch (symbol) {
                    case 'U' -> text.append(ChineseDateText.getTextMap(SEXAGENARY_YEAR, locale)
                            .get(date.getLong(SEXAGENARY_YEAR)));
                    case 'M' -> text.append(monthText(date, locale, cldr));
                    case 'd' -> text.append(cldr.getString("day." + date.get(ChronoField.DAY_OF_MONTH)));
                    default -> throw new IllegalArgumentException("Unexpected pattern field: " + symbol);
                }
            } else {
                text.append(symbol);
            }
        }
        return text.toString();
    }

    private static String text(ChineseDate date, TemporalField field) {
        return ChineseDateText.getTextMap(field).get(date.getLong(field));
    }

    private static String monthText(ChineseDate date) {
        return monthText(date, Locale.getDefault(), CLDR);
    }

    private static String monthText(ChineseDate date, Locale locale, ResourceBundle cldr) {
        String month = ChineseDateText.getTextMap(ChronoField.MONTH_OF_YEAR, locale)
                .get(date.getLong(ChronoField.MONTH_OF_YEAR));
        return date.getLong(IS_LEAP_MONTH) == 1
                ? cldr.getString("month.leapPattern").replace("{0}", month) : month;
    }

    private static boolean isPatternLetter(char character) {
        return character >= 'A' && character <= 'Z' || character >= 'a' && character <= 'z';
    }
}
