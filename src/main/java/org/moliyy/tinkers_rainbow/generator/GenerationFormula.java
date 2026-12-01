package org.moliyy.tinkers_rainbow.generator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 燃液发电仓的发电公式求值器。
 *
 * <p>公式来自配置（默认 {@code X*Y}），可用变量：{@code X} = 本 tick 消耗的燃料 mB，
 * {@code Y} = 该流体的匠魂燃料温度。支持 {@code + - * / % ^}、括号与一元正负号，
 * 便于整合包魔改。</p>
 */
public final class GenerationFormula {

    private static final Map<String, Expr> CACHE = new ConcurrentHashMap<>();

    private GenerationFormula() {
    }

    /** 计算公式结果；非法公式/非法结果返回 -1。 */
    public static double evaluate(String formula, double x, double y) {
        double value = org.moliyy.tinkers_rainbow.utils.FormulaParser.evaluate(formula,
                java.util.Map.of('X', x, 'Y', y));
        return Double.isNaN(value) ? -1.0D : value;
    }

    /**
     * 旧实现保留在下方（现已由通用公式解析器替代）。
     */
    private static double evaluateLegacy(String formula, double x, double y) {
        if (formula == null || formula.isBlank()) {
            return -1.0D;
        }
        Expr expr;
        try {
            expr = CACHE.computeIfAbsent(formula.trim(), GenerationFormula::parseCached);
        } catch (RuntimeException exception) {
            return -1.0D;
        }
        try {
            double value = expr.eval(x, y);
            return Double.isFinite(value) ? value : -1.0D;
        } catch (RuntimeException exception) {
            return -1.0D;
        }
    }

    private static Expr parseCached(String formula) {
        Parser parser = new Parser(formula);
        Expr expr = parser.parseExpression();
        parser.skipSpaces();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("Trailing characters in formula: " + formula);
        }
        return expr;
    }

    // ------------------------------------------------------------------
    // 递归下降解析
    // ------------------------------------------------------------------

    private interface Expr {
        double eval(double x, double y);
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
                    left = (x, y) -> l.eval(x, y) + r.eval(x, y);
                } else if (c == '-') {
                    index++;
                    Expr l = left;
                    Expr r = parseTerm();
                    left = (x, y) -> l.eval(x, y) - r.eval(x, y);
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
                    left = (x, y) -> l.eval(x, y) * r.eval(x, y);
                } else if (c == '/') {
                    index++;
                    Expr l = left;
                    Expr r = parseUnary();
                    left = (x, y) -> {
                        double divisor = r.eval(x, y);
                        return divisor == 0.0D ? 0.0D : l.eval(x, y) / divisor;
                    };
                } else if (c == '%') {
                    index++;
                    Expr l = left;
                    Expr r = parseUnary();
                    left = (x, y) -> {
                        double divisor = r.eval(x, y);
                        return divisor == 0.0D ? 0.0D : l.eval(x, y) % divisor;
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
                return (x, y) -> -inner.eval(x, y);
            }
            return parsePower();
        }

        Expr parsePower() {
            Expr base = parsePrimary();
            if (peek() == '^') {
                index++;
                Expr exponent = parseUnary();
                return (x, y) -> Math.pow(base.eval(x, y), exponent.eval(x, y));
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
            if (c == 'X' || c == 'x') {
                index++;
                return (x, y) -> x;
            }
            if (c == 'Y' || c == 'y') {
                index++;
                return (x, y) -> y;
            }
            if (Character.isDigit(c) || c == '.') {
                int start = index;
                while (!atEnd() && (Character.isDigit(text.charAt(index)) || text.charAt(index) == '.')) {
                    index++;
                }
                double value = Double.parseDouble(text.substring(start, index));
                return (x, y) -> value;
            }
            throw new IllegalArgumentException("Unexpected character '" + c + "' at " + index);
        }
    }
}
