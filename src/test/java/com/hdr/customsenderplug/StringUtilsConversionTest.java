package com.hdr.customsenderplug;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class StringUtilsConversionTest {

    @Test
    public void testConvertBytesToGB() {
        // 테스트 케이스 1: 실제 webhook에서 받은 메시지
        String input = "sctest - /: disk used 82.5653% 현재: 254294704128GB/321800839168GB";
        String result = StringUtils.convertBytesToGB(input);
        
        System.out.println("Input: " + input);
        System.out.println("Result: " + result);
        
        // 변환된 결과에 GB가 포함되어 있고, 원래보다 작은 숫자여야 함
        assertTrue(result.contains("GB"));
        assertFalse(result.contains("254294704128"));
        assertFalse(result.contains("321800839168"));
        
        // 이제 소수점이 포함된 값이 나와야 함 (최종 반올림은 FilePrinter에서)
        assertTrue(result.contains("236.8GB") || result.contains("237GB")); // 소수점 값
        assertTrue(result.contains("299.7GB") || result.contains("300GB")); // 소수점 값
    }

    @Test
    public void testConvertBytesToGB_NoConversion() {
        // 이미 작은 숫자는 변환하지 않음
        String input = "memory used 500GB server status";
        String result = StringUtils.convertBytesToGB(input);
        assertEquals(input, result); // 변경되지 않아야 함 (10자리 미만)
    }

    @Test
    public void testConvertBytesToGB_NonDiskMessage() {
        // disk 키워드가 없어도 큰 숫자는 변환되어야 함
        String input = "memory allocation: 254294704128GB available";
        String result = StringUtils.convertBytesToGB(input);
        
        System.out.println("Input: " + input);
        System.out.println("Result: " + result);
        
        // 키워드 없어도 큰 숫자는 변환되어야 함
        assertFalse(result.contains("254294704128"));
        assertTrue(result.contains("236.8GB") || result.contains("237GB")); // 소수점 값
    }

    @Test
    public void testConvertBytesToGB_NullInput() {
        String result = StringUtils.convertBytesToGB(null);
        assertNull(result);
    }

    @Test
    public void testRoundDecimalNumbers_WithZeroPlaces() {
        // decimal.places=0 설정으로 테스트
        String input = "disk used 82.5653% 현재: 75.8GB available";
        String result = StringUtils.roundDecimalNumbers(input, 0);
        
        System.out.println("Input: " + input);
        System.out.println("Result: " + result);
        
        // 소숫점이 제거되고 정수로 표시되어야 함
        assertTrue(result.contains("83%") || result.contains("82%")); // 82.5653 -> 83 or 82
        assertTrue(result.contains("76GB") || result.contains("75GB")); // 75.8 -> 76 or 75
    }

    @Test
    public void testConvertBytesToMB() {
        // MB 변환 테스트: 7자리 이상 숫자 + MB
        String input = "cache size: 1073741824MB buffer: 2147483648MB";
        String result = StringUtils.convertBytesToMB(input);
        
        System.out.println("MB Test Input: " + input);
        System.out.println("MB Test Result: " + result);
        
        // 1073741824 bytes = 1024MB, 2147483648 bytes = 2048MB
        assertFalse(result.contains("1073741824"));
        assertFalse(result.contains("2147483648"));
        assertTrue(result.contains("1024MB"));
        assertTrue(result.contains("2048MB"));
    }

    @Test
    public void testConvertBytesToMB_NoConversion() {
        // 7자리 미만은 변환하지 않음
        String input = "memory: 512MB cache: 100000MB"; // 6자리
        String result = StringUtils.convertBytesToMB(input);
        assertEquals(input, result); // 변경되지 않아야 함
    }
}
