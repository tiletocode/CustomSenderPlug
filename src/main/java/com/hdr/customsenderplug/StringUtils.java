package com.hdr.customsenderplug;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringUtils {

    public static String formatDate(long timestamp, String format) {
        SimpleDateFormat formatter = new SimpleDateFormat(format);
        return formatter.format(timestamp);
    }

    public static long toTimestamp(String date, String format) throws ParseException {
        SimpleDateFormat formatter = new SimpleDateFormat(format);
        Date lDate = formatter.parse(date);
        return lDate.getTime();
    }

    public static String replace(String str, String regex, Object replacement) {
        String result = str.replaceAll(regex, Matcher.quoteReplacement(replacement.toString()));
        return result;
    }

    /**
     * 문자열에서 소숫점을 포함한 숫자를 찾아서 소숫점 한 자리까지 반올림
     * 
     * @param text 처리할 문자열
     * @return 소숫점 숫자가 반올림된 문자열
     */
    public static String roundDecimalNumbers(String text, String metricValue) {
        Config config = Config.getConfig();
        int decimalPlaces = config.getInt("webhook.message.decimal.places", 1);
        return roundDecimalNumbers(text, metricValue, decimalPlaces);
    }

    /**
     * 문자열에서 소숫점을 포함한 숫자를 찾아서 지정된 자리까지 반올림
     * 
     * @param text          처리할 문자열
     * @param decimalPlaces 소숫점 자리수 (0-9)
     * @return 소숫점 숫자가 반올림된 문자열
     */
    public static String roundDecimalNumbers(String text, String metricValue, int decimalPlaces) {
        if (text == null) {
            return null;
        }

        if (decimalPlaces < 0 || decimalPlaces > 9) {
            decimalPlaces = 1; // 기본값
        }

        // 소숫점을 포함한 숫자 패턴: 정수부.소수부
        Pattern pattern = Pattern.compile(metricValue);
        Matcher matcher = pattern.matcher(text);

        StringBuffer result = new StringBuffer();

        // 동적으로 DecimalFormat 패턴 생성
        String formatPattern;
        if (decimalPlaces == 0) {
            formatPattern = "#"; // 정수로 표시
        } else {
            StringBuilder patternBuilder = new StringBuilder("#.");
            for (int i = 0; i < decimalPlaces; i++) {
                patternBuilder.append("#");
            }
            formatPattern = patternBuilder.toString();
        }
        DecimalFormat df = new DecimalFormat(formatPattern);

        while (matcher.find()) {
            double number = Double.parseDouble(matcher.group());
            String rounded = df.format(number);
            matcher.appendReplacement(result, rounded);
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * 메시지에서 byte 단위 숫자를 GB로 변환
     * 소수점 처리는 webhook.message.decimal.places 설정값을 따름
     * 
     * @param text 처리할 문자열
     * @return byte가 GB로 변환된 문자열
     */
    public static String convertBytesToGB(String text) {
        if (text == null) {
            return null;
        }

        Config config = Config.getConfig();
        int decimalPlaces = config.getInt("webhook.message.decimal.places", 1);

        // byte 단위로 보이는 큰 숫자 패턴 찾기 (GB 문자 앞의 큰 숫자)
        // 1073741824 이상의 숫자를 byte로 간주하고 GB로 변환 (1GB = 1073741824 bytes)
        Pattern pattern = Pattern.compile("(\\d{10,})GB");
        Matcher matcher = pattern.matcher(text);

        StringBuffer result = new StringBuffer();
        
        // 동적으로 DecimalFormat 패턴 생성
        String formatPattern;
        if (decimalPlaces == 0) {
            formatPattern = "#"; // 정수로 표시
        } else {
            StringBuilder patternBuilder = new StringBuilder("#.");
            for (int i = 0; i < decimalPlaces; i++) {
                patternBuilder.append("#");
            }
            formatPattern = patternBuilder.toString();
        }
        DecimalFormat df = new DecimalFormat(formatPattern);

        while (matcher.find()) {
            long bytes = Long.parseLong(matcher.group(1));
            double gb = bytes / 1073741824.0; // 1GB = 1024^3 bytes
            String converted = df.format(gb) + "GB";
            matcher.appendReplacement(result, converted);
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * 메시지에서 byte 단위 숫자를 MB로 변환
     * 소수점 처리는 webhook.message.decimal.places 설정값을 따름
     * 
     * @param text 처리할 문자열
     * @return byte가 MB로 변환된 문자열
     */
    public static String convertBytesToMB(String text) {
        if (text == null) {
            return null;
        }

        Config config = Config.getConfig();
        int decimalPlaces = config.getInt("webhook.message.decimal.places", 1);

        // byte 단위로 보이는 큰 숫자 패턴 찾기 (MB 문자 앞의 큰 숫자)
        // 1048576 이상의 숫자를 byte로 간주하고 MB로 변환 (1MB = 1048576 bytes)
        Pattern pattern = Pattern.compile("(\\d{7,})MB");
        Matcher matcher = pattern.matcher(text);

        StringBuffer result = new StringBuffer();
        
        // 동적으로 DecimalFormat 패턴 생성
        String formatPattern;
        if (decimalPlaces == 0) {
            formatPattern = "#"; // 정수로 표시
        } else {
            StringBuilder patternBuilder = new StringBuilder("#.");
            for (int i = 0; i < decimalPlaces; i++) {
                patternBuilder.append("#");
            }
            formatPattern = patternBuilder.toString();
        }
        DecimalFormat df = new DecimalFormat(formatPattern);

        while (matcher.find()) {
            long bytes = Long.parseLong(matcher.group(1));
            double mb = bytes / 1048576.0; // 1MB = 1024² bytes = 1,048,576 bytes
            String converted = df.format(mb) + "MB";
            matcher.appendReplacement(result, converted);
        }
        matcher.appendTail(result);

        return result.toString();
    }
}
