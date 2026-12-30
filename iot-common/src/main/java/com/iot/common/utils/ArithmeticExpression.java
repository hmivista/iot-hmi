package com.iot.common.utils;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * Small, deterministic arithmetic expression evaluator.
 *
 * <p>Supported operands are decimal literals and variable tokens in the form
 * {@code V123}. Supported operators are {@code + - * /} and parentheses.</p>
 */
public final class ArithmeticExpression
{
    private static final MathContext MATH_CONTEXT = MathContext.DECIMAL64;

    private ArithmeticExpression()
    {
    }

    public static BigDecimal evaluate(String expression, Function<Long, BigDecimal> resolver)
    {
        if (StringUtils.isEmpty(expression))
        {
            throw new IllegalArgumentException("Expression is empty");
        }
        Parser parser = new Parser(expression, resolver, false);
        BigDecimal result = parser.parseExpression();
        parser.skipWhitespace();
        if (!parser.isEnd())
        {
            throw parser.error("Unexpected token");
        }
        return result;
    }

    public static Set<Long> extractVariableIds(String expression)
    {
        Set<Long> ids = new LinkedHashSet<>();
        Parser parser = new Parser(expression, id -> {
            ids.add(id);
            return BigDecimal.ONE;
        }, true);
        parser.parseExpression();
        parser.skipWhitespace();
        if (!parser.isEnd())
        {
            throw parser.error("Unexpected token");
        }
        return ids;
    }

    private static final class Parser
    {
        private final String text;
        private final Function<Long, BigDecimal> resolver;
        private final boolean validateOnly;
        private int position;

        private Parser(String text, Function<Long, BigDecimal> resolver, boolean validateOnly)
        {
            this.text = text;
            this.resolver = resolver;
            this.validateOnly = validateOnly;
        }

        private BigDecimal parseExpression()
        {
            BigDecimal value = parseTerm();
            while (true)
            {
                skipWhitespace();
                if (consume('+'))
                {
                    value = value.add(parseTerm(), MATH_CONTEXT);
                }
                else if (consume('-'))
                {
                    value = value.subtract(parseTerm(), MATH_CONTEXT);
                }
                else
                {
                    return value;
                }
            }
        }

        private BigDecimal parseTerm()
        {
            BigDecimal value = parseFactor();
            while (true)
            {
                skipWhitespace();
                if (consume('*'))
                {
                    value = value.multiply(parseFactor(), MATH_CONTEXT);
                }
                else if (consume('/'))
                {
                    BigDecimal divisor = parseFactor();
                    if (BigDecimal.ZERO.compareTo(divisor) == 0)
                    {
                        if (validateOnly)
                        {
                            value = BigDecimal.ZERO;
                            continue;
                        }
                        throw error("Division by zero");
                    }
                    value = value.divide(divisor, MATH_CONTEXT);
                }
                else
                {
                    return value;
                }
            }
        }

        private BigDecimal parseFactor()
        {
            skipWhitespace();
            if (consume('+'))
            {
                return parseFactor();
            }
            if (consume('-'))
            {
                return parseFactor().negate(MATH_CONTEXT);
            }
            if (consume('('))
            {
                BigDecimal value = parseExpression();
                skipWhitespace();
                if (!consume(')'))
                {
                    throw error("Missing closing parenthesis");
                }
                return value;
            }
            if (peek('V'))
            {
                position++;
                int start = position;
                while (!isEnd() && Character.isDigit(text.charAt(position)))
                {
                    position++;
                }
                if (start == position)
                {
                    throw error("Variable id is missing");
                }
                Long id;
                try
                {
                    id = Long.valueOf(text.substring(start, position));
                }
                catch (NumberFormatException e)
                {
                    throw error("Variable id is invalid");
                }
                BigDecimal value = resolver.apply(id);
                if (value == null)
                {
                    throw error("Variable V" + id + " has no numeric value");
                }
                return value;
            }
            return parseNumber();
        }

        private BigDecimal parseNumber()
        {
            skipWhitespace();
            int start = position;
            boolean dotSeen = false;
            while (!isEnd())
            {
                char ch = text.charAt(position);
                if (Character.isDigit(ch))
                {
                    position++;
                }
                else if (ch == '.' && !dotSeen)
                {
                    dotSeen = true;
                    position++;
                }
                else
                {
                    break;
                }
            }
            if (start == position || ".".equals(text.substring(start, position)))
            {
                throw error("Number or variable expected");
            }
            try
            {
                return new BigDecimal(text.substring(start, position), MATH_CONTEXT);
            }
            catch (NumberFormatException e)
            {
                throw error("Number is invalid");
            }
        }

        private void skipWhitespace()
        {
            while (!isEnd() && Character.isWhitespace(text.charAt(position)))
            {
                position++;
            }
        }

        private boolean consume(char expected)
        {
            if (!isEnd() && text.charAt(position) == expected)
            {
                position++;
                return true;
            }
            return false;
        }

        private boolean peek(char expected)
        {
            return !isEnd() && text.charAt(position) == expected;
        }

        private boolean isEnd()
        {
            return position >= text.length();
        }

        private IllegalArgumentException error(String message)
        {
            return new IllegalArgumentException(message + " at position " + position);
        }
    }
}
