package dev.witchassist.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public interface VersionRule {
    VersionRule ANY = new VersionRule() {
        @Override
        public boolean matches(String version) {
            return true;
        }

        @Override
        public String describe() {
            return "any version";
        }
    };

    boolean matches(String version);

    String describe();

    static VersionRule any() {
        return ANY;
    }

    static VersionRule atLeast(String minimumVersion) {
        if (minimumVersion == null || minimumVersion.isBlank()) {
            throw new IllegalArgumentException("Minimum version must not be blank");
        }
        return new MinimumVersionRule(minimumVersion);
    }

    final class MinimumVersionRule implements VersionRule {
        private final String minimumVersion;

        private MinimumVersionRule(String minimumVersion) {
            this.minimumVersion = minimumVersion;
        }

        @Override
        public boolean matches(String version) {
            if (version == null || version.isBlank()) {
                return false;
            }
            return compareVersions(version, minimumVersion) >= 0;
        }

        @Override
        public String describe() {
            return ">= " + minimumVersion;
        }
    }

    private static int compareVersions(String left, String right) {
        List<String> leftTokens = tokenize(left);
        List<String> rightTokens = tokenize(right);
        int length = Math.max(leftTokens.size(), rightTokens.size());
        for (int index = 0; index < length; index++) {
            String leftToken = index < leftTokens.size() ? leftTokens.get(index) : "0";
            String rightToken = index < rightTokens.size() ? rightTokens.get(index) : "0";
            int comparison = compareToken(leftToken, rightToken);
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }

    private static int compareToken(String left, String right) {
        boolean leftNumeric = left.chars().allMatch(Character::isDigit);
        boolean rightNumeric = right.chars().allMatch(Character::isDigit);
        if (leftNumeric && rightNumeric) {
            return Integer.compare(Integer.parseInt(left), Integer.parseInt(right));
        }
        if (leftNumeric) {
            return 1;
        }
        if (rightNumeric) {
            return -1;
        }
        return left.toLowerCase(Locale.ROOT).compareTo(right.toLowerCase(Locale.ROOT));
    }

    private static List<String> tokenize(String version) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int index = 0; index < version.length(); index++) {
            char currentChar = version.charAt(index);
            if (Character.isLetterOrDigit(currentChar)) {
                current.append(currentChar);
                continue;
            }
            if (!current.isEmpty()) {
                tokens.add(current.toString());
                current.setLength(0);
            }
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens.isEmpty() ? List.of("0") : List.copyOf(tokens);
    }
}
