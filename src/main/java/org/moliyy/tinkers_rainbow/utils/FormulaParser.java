package org.moliyy.tinkers_rainbow.utils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通用公式求值器：支持单字母变量（不区分大小写）、数字、括号与 {@code + - * / % ^}。
 *
 * <p>同一公式字符串只解析一次并缓存，供配置里的可编辑公式使用。</p>
 */
public final class FormulaParser {

    private static final Map<String, Expr> CACHE = new ConcurrentHashMap<>();

    private FormulaParser() {
    }

    /** 计算失败（非法公式/非有限结果）返回 {@link Double#NaN}。 */
    public static double evaluate(String formula, Map<Character, Double> variables) {
        if (formula == null || formula.isBlank()) {
            return Double.NaN;
        }
        Expr expr;
        try {
            expr = CACHE.computeIfAbsent(formula.trim(), FormulaParser::parse);
        } catch (RuntimeException exception) {
            return Double.NaN;
        }
        try {
            double value = expr.eval(variables);
            return Double.isFinite(value) ? value : Double.NaN;
        } catch (RuntimeException exception) {
            return Double.NaN;
        }
    }

    private static Expr parse(String formula) {
        Parser parser = new Parser(formula);
        Expr expr = parser.parseExpression();
        parser.skipSpaces();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("Trailing characters: " + formula);
        }
        return expr;
    }

    private interface Expr {
        double eval(Map<Character, Double> variables);
    }

    private static final class Parser {
        private final String text;
        private int index;

        private Parser(String text) {
            this.text = text;
        }

        private boolean atEnd() {
            return index >= text.length();
        }

        private void skipSpaces() {
            while (!atEnd() && Character.isWhitespace(text.charAt(index))) {
                index++;
            }
        }

        private char peek() {
            skipSpaces();
            return atEnd() ? '\0' : text.charAt(index);
        }

        private void expect(char expected) {
            skipSpaces();
            if (atEnd() || text.charAt(index) != expected) {
                throw new IllegalArgumentException("Expected '" + expected + "' at " + index);
            }
            index++;
        }

        Expr parseExpression() {
            Expr left = parseTerm();
            while (true) {
                char c = peek();
                if (c == '+') {
                    index++;
                    Expr l = left;
                    Expr r = parseTerm();
                    left = vars -> l.eval(vars) + r.eval(vars);
                } else if (c == '-') {
                    index++;
                    Expr l = left;
                    Expr r = parseTerm();
                    left = vars -> l.eval(vars) - r.eval(vars);
                } else {
                    return left;
                }
            }
        }

        Expr parseTerm() {
            Expr left = parseUnary();
            while (true) {
                char c = peek();
                if (c == '*') {
                    index++;
                    Expr l = left;
                    Expr r = parseUnary();
                    left = vars -> l.eval(vars) * r.eval(vars);
                } else if (c == '/') {
                    index++;
                    Expr l = left;
                    Expr r = parseUnary();
                    left = vars -> {
                        double divisor = r.eval(vars);
                        return divisor == 0.0D ? 0.0D : l.eval(vars) / divisor;
                    };
                } else if (c == '%') {
                    index++;
                    Expr l = left;
                    Expr r = parseUnary();
                    left = vars -> {
                        double divisor = r.eval(vars);
                        return divisor == 0.0D ? 0.0D : l.eval(vars) % divisor;
                    };
                } else {
                    return left;
                }
            }
        }

        Expr parseUnary() {
            char c = peek();
            if (c == '+') {
                index++;
                return parseUnary();
            }
            if (c == '-') {
                index++;
                Expr inner = parseUnary();
                return vars -> -inner.eval(vars);
            }
            return parsePower();
        }

        Expr parsePower() {
            Expr base = parsePrimary();
            if (peek() == '^') {
                index++;
                Expr exponent = parseUnary();
                return vars -> Math.pow(base.eval(vars), exponent.eval(vars));
            }
            return base;
        }

        Expr parsePrimary() {
            char c = peek();
            if (c == '(') {
                index++;
                Expr inner = parseExpression();
                expect(')');
                return inner;
            }
            if (Character.isLetter(c)) {
                index++;
                char variable = Character.toUpperCase(c);
                return vars -> vars.getOrDefault(variable, 0.0D);
            }
            if (Character.isDigit(c) || c == '.') {
                int start = index;
                while (!atEnd() && (Character.isDigit(text.charAt(index)) || text.charAt(index) == '.')) {
                    index++;
                }
                double value = Double.parseDouble(text.substring(start, index));
                return vars -> value;
            }
            throw new IllegalArgumentException("Unexpected character '" + c + "' at " + index);
        }
    }
}
