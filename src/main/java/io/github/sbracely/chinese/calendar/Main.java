package io.github.sbracely.chinese.calendar;

public class Main {
    static void main() {
        ChineseDate now = ChineseDate.now();
        String format = ChineseDateFormatters.SEXAGENARY_YEAR_DATE.format(now);
        System.out.println(format);
    }
}
