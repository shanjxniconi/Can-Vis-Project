package com.canvis.lib.utility.util.formula;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Evaluates a formula previously accepted by {@link FormulaValidator}. The
 * parser is the same small arithmetic grammar; it never executes code and only
 * resolves variables from the supplied map.
 */
public final class FormulaEvaluator {

  private static final MathContext MC = MathContext.DECIMAL64;

  private FormulaEvaluator() {
  }

  public static BigDecimal evaluate(String formula, Map<String, BigDecimal> variables) {
    FormulaValidator.validate(formula);
    Map<String, BigDecimal> values = variables == null ? Map.of() : variables;
    Parser parser = new Parser(tokenize(formula), values);
    BigDecimal result = parser.parse();
    if (result == null) {
      throw new IllegalArgumentException("formula did not produce a value");
    }
    if (result.scale() < 0) {
      result = result.setScale(0);
    }
    return result;
  }

  private static List<Token> tokenize(String formula) {
    List<Token> tokens = new ArrayList<>();
    int length = formula.length();
    int index = 0;
    while (index < length) {
      char c = formula.charAt(index);
      if (c == ' ' || c == '\t') {
        index++;
        continue;
      }
      int start = index;
      if (isDigit(c) || (c == '.' && index + 1 < length && isDigit(formula.charAt(index + 1)))) {
        if (c == '.') {
          index++;
          while (index < length && isDigit(formula.charAt(index))) {
            index++;
          }
        } else {
          while (index < length && isDigit(formula.charAt(index))) {
            index++;
          }
          if (index < length && formula.charAt(index) == '.') {
            index++;
            while (index < length && isDigit(formula.charAt(index))) {
              index++;
            }
          }
        }
        if (index < length && (formula.charAt(index) == 'e' || formula.charAt(index) == 'E')) {
          index++;
          if (index < length && (formula.charAt(index) == '+' || formula.charAt(index) == '-')) {
            index++;
          }
          while (index < length && isDigit(formula.charAt(index))) {
            index++;
          }
        }
        tokens.add(new Token(TokenType.NUMBER, formula.substring(start, index)));
        continue;
      }
      if (isLetter(c) || c == '_') {
        index++;
        while (index < length) {
          char next = formula.charAt(index);
          if (!isLetter(next) && !isDigit(next) && next != '_') {
            break;
          }
          index++;
        }
        tokens.add(new Token(TokenType.IDENTIFIER, formula.substring(start, index)));
        continue;
      }
      TokenType type;
      switch (c) {
        case '+':
        case '-':
        case '*':
        case '/':
        case '%':
          type = TokenType.OPERATOR;
          break;
        case '(':
          type = TokenType.LPAREN;
          break;
        case ')':
          type = TokenType.RPAREN;
          break;
        case ',':
          type = TokenType.COMMA;
          break;
        default:
          throw new IllegalArgumentException("formula contains an invalid character at position " + index);
      }
      tokens.add(new Token(type, String.valueOf(c)));
      index++;
    }
    tokens.add(new Token(TokenType.EOF, ""));
    return tokens;
  }

  private static boolean isDigit(char c) {
    return c >= '0' && c <= '9';
  }

  private static boolean isLetter(char c) {
    return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
  }

  private enum TokenType {
    NUMBER,
    IDENTIFIER,
    OPERATOR,
    LPAREN,
    RPAREN,
    COMMA,
    EOF
  }

  private record Token(TokenType type, String text) {
  }

  private static final class Parser {

    private final List<Token> tokens;
    private final Map<String, BigDecimal> variables;
    private int index;

    private Parser(List<Token> tokens, Map<String, BigDecimal> variables) {
      this.tokens = tokens;
      this.variables = variables;
    }

    private BigDecimal parse() {
      BigDecimal value = parseExpression();
      if (peek().type != TokenType.EOF) {
        throw new IllegalArgumentException("formula has an unexpected token: " + peek().text);
      }
      return value;
    }

    private BigDecimal parseExpression() {
      BigDecimal value = parseTerm();
      while (matchOperator("+", "-")) {
        String op = tokens.get(index - 1).text;
        BigDecimal rhs = parseTerm();
        value = "+".equals(op) ? value.add(rhs, MC) : value.subtract(rhs, MC);
      }
      return value;
    }

    private BigDecimal parseTerm() {
      BigDecimal value = parseFactor();
      while (matchOperator("*", "/", "%")) {
        String op = tokens.get(index - 1).text;
        BigDecimal rhs = parseFactor();
        if ("*".equals(op)) {
          value = value.multiply(rhs, MC);
        } else if ("/".equals(op)) {
          if (rhs.signum() == 0) {
            throw new IllegalArgumentException("formula divides by zero");
          }
          value = value.divide(rhs, MC);
        } else {
          if (rhs.signum() == 0) {
            throw new IllegalArgumentException("formula divides by zero");
          }
          value = value.remainder(rhs, MC);
        }
      }
      return value;
    }

    private BigDecimal parseFactor() {
      Token token = peek();
      if (token.type == TokenType.OPERATOR
          && ("+".equals(token.text) || "-".equals(token.text))) {
        index++;
        BigDecimal value = parseFactor();
        return "-".equals(token.text) ? value.negate() : value;
      }
      return parsePrimary();
    }

    private BigDecimal parsePrimary() {
      Token token = peek();
      if (token.type == TokenType.NUMBER) {
        index++;
        return new BigDecimal(token.text);
      }
      if (token.type == TokenType.IDENTIFIER) {
        index++;
        if (peek().type == TokenType.LPAREN) {
          return parseFunctionCall(token);
        }
        BigDecimal value = variables.get(token.text);
        if (value == null) {
          throw new IllegalArgumentException("formula has no value for variable: " + token.text);
        }
        return value;
      }
      if (token.type == TokenType.LPAREN) {
        index++;
        BigDecimal value = parseExpression();
        expect(TokenType.RPAREN, "formula has an unclosed '('");
        return value;
      }
      throw new IllegalArgumentException("formula has an unexpected token: " + token.text);
    }

    private BigDecimal parseFunctionCall(Token name) {
      expect(TokenType.LPAREN, "formula has an unclosed '(' for function " + name.text);
      List<BigDecimal> args = new ArrayList<>();
      if (peek().type != TokenType.RPAREN) {
        args.add(parseExpression());
        while (peek().type == TokenType.COMMA) {
          index++;
          args.add(parseExpression());
        }
      }
      expect(TokenType.RPAREN, "formula has an unclosed '(' for function " + name.text);
      return applyFunction(name.text, args);
    }

    private BigDecimal applyFunction(String name, List<BigDecimal> args) {
      String fn = name.toLowerCase(Locale.ROOT);
      switch (fn) {
        case "abs":
          return args.get(0).abs();
        case "round":
          return args.get(0).setScale(0, RoundingMode.HALF_UP);
        case "floor":
          return args.get(0).setScale(0, RoundingMode.FLOOR);
        case "ceil":
          return args.get(0).setScale(0, RoundingMode.CEILING);
        case "min": {
          BigDecimal result = args.get(0);
          for (int i = 1; i < args.size(); i++) {
            result = result.min(args.get(i));
          }
          return result;
        }
        case "max": {
          BigDecimal result = args.get(0);
          for (int i = 1; i < args.size(); i++) {
            result = result.max(args.get(i));
          }
          return result;
        }
        case "pow":
          return finite(Math.pow(args.get(0).doubleValue(), args.get(1).doubleValue()), fn);
        case "atan2":
          return finite(Math.atan2(args.get(0).doubleValue(), args.get(1).doubleValue()), fn);
        default:
          return finite(unary(fn, args.get(0).doubleValue()), fn);
      }
    }

    private double unary(String fn, double value) {
      switch (fn) {
        case "sqrt":
          if (value < 0) {
            throw new IllegalArgumentException("formula sqrt argument must not be negative");
          }
          return Math.sqrt(value);
        case "sin":
          return Math.sin(value);
        case "cos":
          return Math.cos(value);
        case "tan":
          return Math.tan(value);
        case "asin":
          if (value < -1 || value > 1) {
            throw new IllegalArgumentException("formula asin argument must be between -1 and 1");
          }
          return Math.asin(value);
        case "acos":
          if (value < -1 || value > 1) {
            throw new IllegalArgumentException("formula acos argument must be between -1 and 1");
          }
          return Math.acos(value);
        case "atan":
          return Math.atan(value);
        case "exp":
          return Math.exp(value);
        case "log":
        case "ln":
          if (value <= 0) {
            throw new IllegalArgumentException("formula log argument must be positive");
          }
          return Math.log(value);
        case "log10":
          if (value <= 0) {
            throw new IllegalArgumentException("formula log10 argument must be positive");
          }
          return Math.log10(value);
        default:
          throw new IllegalArgumentException("formula uses an unsupported function: " + fn);
      }
    }

    private BigDecimal finite(double value, String fn) {
      if (Double.isNaN(value) || Double.isInfinite(value)) {
        throw new IllegalArgumentException("formula " + fn + " did not produce a finite value");
      }
      return BigDecimal.valueOf(value);
    }

    private boolean matchOperator(String... operators) {
      Token token = peek();
      if (token.type != TokenType.OPERATOR) {
        return false;
      }
      for (String operator : operators) {
        if (operator.equals(token.text)) {
          index++;
          return true;
        }
      }
      return false;
    }

    private Token peek() {
      return tokens.get(index);
    }

    private void expect(TokenType expected, String message) {
      if (peek().type != expected) {
        throw new IllegalArgumentException(message);
      }
      index++;
    }
  }
}
