package com.examease.rules;

import com.examease.model.Student;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ConsecutiveUsnRule implements SeatingRule {
    private static final Pattern TRAILING_NUMBER = Pattern.compile("^(.*?)(\\d+)$");

    @Override
    public boolean studentsConflict(Student first, Student second) {
        Matcher firstMatch = TRAILING_NUMBER.matcher(first.getUsn().trim());
        Matcher secondMatch = TRAILING_NUMBER.matcher(second.getUsn().trim());
        if (!firstMatch.matches() || !secondMatch.matches()) {
            return false;
        }

        String firstPrefix = firstMatch.group(1).toLowerCase(Locale.ROOT);
        String secondPrefix = secondMatch.group(1).toLowerCase(Locale.ROOT);
        if (!firstPrefix.equals(secondPrefix)) {
            return false;
        }

        BigInteger firstNumber = new BigInteger(firstMatch.group(2));
        BigInteger secondNumber = new BigInteger(secondMatch.group(2));
        return firstNumber.subtract(secondNumber).abs().equals(BigInteger.ONE);
    }
}
