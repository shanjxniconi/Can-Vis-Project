package com.canvis.lib.utility.util.formula;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Whitelist validation for the arithmetic formula language stored in
 * CV_EXTRA_FORMULA. The input is tokenized and parsed as a small expression
 * grammar instead of being evaluated as code:
 *
 * <pre>
 * expression := term (('+' | '-') term)*
 * term       := factor (('*' | '/' | '%') factor)*
 * factor     := ('+' | '-')? primary
 * primary    := NUMBER
 *             | IDENTIFIER ('(' expression (',' expression)* ')')?
 *             | '(' expression ')'
 * </pre>
 *
 * Only decimal numbers, safe identifiers, arithmetic operators, parentheses and
 * whitelisted math functions are accepted. Member access, strings, indexing,
 * assignment, comments and markup are rejected by construction.
 */
public final class FormulaValidator {

  public static final int MAX_EXPRESSION_LENGTH = 1024;
  private static final int MAX_DEPTH = 64;
  private static final int MAX_TOKENS = 1024;
  private static final int MAX_FUNCTION_ARGS = 16;

  private static final Pattern ALLOWED_CHARS =
      Pattern.compile("\\A[0-9A-Za-z_+\\-*/%()., \\t]+\\z");

  /**
   * Identifiers that must not be usable as variables. The parser never
   * evaluates the formula, but rejecting these names keeps later evaluators
   * from exposing prototype/reflection-style names by accident.
   */
  private static final Set<String> FORBIDDEN_IDENTIFIERS = Set.of(
      "__proto__", "constructor", "prototype", "eval", "function", "window",
      "document", "globalthis", "process", "this", "class", "new", "delete",
      "typeof", "void", "import", "export", "return", "let", "const", "var",
      "async", "await", "yield", "with", "debugger", "instanceof", "in",
      "getclass", "system", "runtime", "thread", "classloader", "reflect",
      "require", "module", "fetch", "tostring", "valueof", "hasownproperty",
      "isprototypeof", "propertyisenumerable", "arguments", "caller", "callee");

  /**
   * Supported functions and their inclusive argument-count bounds. The
   * expression evaluator must use the same whitelist and arity rules.
   */
  private static final Map<String, Arity> FUNCTIONS = Map.ofEntries(
      Map.entry("abs", new Arity(1, 1)),
      Map.entry("round", new Arity(1, 1)),
      Map.entry("floor", new Arity(1, 1)),
      Map.entry("ceil", new Arity(1, 1)),
      Map.entry("sqrt", new Arity(1, 1)),
      Map.entry("sin", new Arity(1, 1)),
      Map.entry("cos", new Arity(1, 1)),
      Map.entry("tan", new Arity(1, 1)),
      Map.entry("asin", new Arity(1, 1)),
      Map.entry("acos", new Arity(1, 1)),
      Map.entry("atan", new Arity(1, 1)),
      Map.entry("exp", new Arity(1, 1)),
      Map.entry("log", new Arity(1, 1)),
      Map.entry("ln", new Arity(1, 1)),
      Map.entry("log10", new Arity(1, 1)),
      Map.entry("pow", new Arity(2, 2)),
      Map.entry("atan2", new Arity(2, 2)),
      Map.entry("min", new Arity(2, MAX_FUNCTION_ARGS)),
      Map.entry("max", new Arity(2, MAX_FUNCTION_ARGS)));

  private FormulaValidator() {
  }

  /** Validate the syntax of a non-null, non-blank formula. */
  public static void validate(String formula) {
    validateInternal(formula, null, Set.of(), false, null);
  }

  /**
   * Validate a NORMAL extra formula whose input is the DBC rule calculation
   * result. {@code x} is the only variable that may appear and it must be used
   * at least once. It may appear in any position, for example {@code 2 * x},
   * {@code (x + 1) * 2} or {@code abs(x)}.
   */
  public static void validateXFormula(String formula) {
    validateInternal(
        formula, Set.of("x"), Set.of("x"), false,
        "formula must include the DBC result variable x");
  }

  /**
   * Validate a COUNTER extra formula. It may use {@code x} (the current DBC
   * calculation result), {@code c} (the signed wrap counter) and {@code span}
   * (one wrap span in x units), and must use at least one of them.
   */
  public static void validateCounterFormula(String formula) {
    validateInternal(
        formula, Set.of("x", "c", "span"), Set.of("x", "c", "span"), true,
        "formula must include at least one of x, c, span");
  }

  private static void validateInternal(
      String formula,
      Set<String> allowedVariables,
      Set<String> requiredVariables,
      boolean requireAny,
      String missingMessage) {
    if (formula == null || formula.trim().isEmpty()) {
      throw new IllegalArgumentException("formula is required");
    }
    if (formula.length() > MAX_EXPRESSION_LENGTH) {
      throw new IllegalArgumentException(
          "formula must be at most " + MAX_EXPRESSION_LENGTH + " characters");
    }
    if (!ALLOWED_CHARS.matcher(formula).matches()) {
      throw new IllegalArgumentException("formula contains an invalid character");
    }
    List<Token> tokens = tokenize(formula);
    if (tokens.size() > MAX_TOKENS) {
      throw new IllegalArgumentException("formula is too complex");
    }
    Parser parser = new Parser(tokens, allowedVariables);
    parser.parse();
    if (requiredVariables != null && !requiredVariables.isEmpty()) {
      boolean present = requireAny
          ? requiredVariables.stream().anyMatch(parser.usedVariables()::contains)
          : requiredVariables.stream().allMatch(parser.usedVariables()::contains);
      if (!present) {
        throw new IllegalArgumentException(missingMessage);
      }
    }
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
            int digitsStart = index;
            while (index < length && isDigit(formula.charAt(index))) {
              index++;
            }
            if (index == digitsStart) {
              throw invalidNumber(start);
            }
          }
        }
        if (index < length && (formula.charAt(index) == 'e' || formula.charAt(index) == 'E')) {
          index++;
          if (index < length && (formula.charAt(index) == '+' || formula.charAt(index) == '-')) {
            index++;
          }
          int digitsStart = index;
          while (index < length && isDigit(formula.charAt(index))) {
            index++;
          }
          if (index == digitsStart) {
            throw invalidNumber(start);
          }
        }
        tokens.add(new Token(TokenType.NUMBER, formula.substring(start, index), start));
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
        tokens.add(new Token(TokenType.IDENTIFIER, formula.substring(start, index), start));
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
          throw new IllegalArgumentException(
              "formula contains an invalid character at position " + index);
      }
      tokens.add(new Token(type, String.valueOf(c), index));
      index++;
    }
    tokens.add(new Token(TokenType.EOF, "", length));
    return tokens;
  }

  private static IllegalArgumentException invalidNumber(int position) {
    return new IllegalArgumentException("formula contains an invalid number at position " + position);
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

  private record Token(TokenType type, String text, int position) {
  }

  private record Arity(int min, int max) {
  }

  private static final class Parser {

    private final List<Token> tokens;
    private final Set<String> allowedVariables;
    private final Set<String> usedVariables = new HashSet<>();
    private int index;
    private int depth;

    private Parser(List<Token> tokens, Set<String> allowedVariables) {
      this.tokens = tokens;
      this.allowedVariables = allowedVariables;
    }

    private Set<String> usedVariables() {
      return usedVariables;
    }

    private void parse() {
      parseExpression();
      Token token = peek();
      if (token.type != TokenType.EOF) {
        throw unexpected(token);
      }
    }

    private void parseExpression() {
      parseTerm();
      while (matchOperator("+", "-")) {
        parseTerm();
      }
    }

    private void parseTerm() {
      parseFactor();
      while (matchOperator("*", "/", "%")) {
        parseFactor();
      }
    }

    private void parseFactor() {
      Token token = peek();
      if (token.type == TokenType.OPERATOR
          && ("+".equals(token.text) || "-".equals(token.text))) {
        index++;
      }
      parsePrimary();
    }

    private void parsePrimary() {
      Token token = peek();
      if (token.type == TokenType.NUMBER) {
        index++;
        return;
      }
      if (token.type == TokenType.IDENTIFIER) {
        index++;
        if (peek().type == TokenType.LPAREN) {
          parseFunctionCall(token);
        } else {
          checkIdentifier(token);
        }
        return;
      }
      if (token.type == TokenType.LPAREN) {
        index++;
        enter();
        parseExpression();
        expect(TokenType.RPAREN, "formula has an unclosed '('");
        exit();
        return;
      }
      throw unexpected(token);
    }

    private void parseFunctionCall(Token name) {
      Arity arity = FUNCTIONS.get(name.text);
      if (arity == null) {
        throw new IllegalArgumentException(
            "formula uses an unsupported function: " + name.text);
      }
      index++; // consume '('
      enter();
      int args = 0;
      if (peek().type != TokenType.RPAREN) {
        parseExpression();
        args++;
        while (peek().type == TokenType.COMMA) {
          index++;
          parseExpression();
          args++;
        }
      }
      expect(TokenType.RPAREN, "formula has an unclosed '(' for function " + name.text);
      exit();
      if (args < arity.min || args > arity.max) {
        throw new IllegalArgumentException(
            "formula function " + name.text + " expects "
                + (arity.min == arity.max ? String.valueOf(arity.min)
                    : arity.min + " to " + arity.max)
                + " arguments, got " + args);
      }
    }

    private void checkIdentifier(Token token) {
      if (allowedVariables != null && !allowedVariables.contains(token.text)) {
        throw new IllegalArgumentException(
            "formula may only use the variable(s) "
                + String.join(", ", allowedVariables)
                + ", found: " + token.text);
      }
      usedVariables.add(token.text);
      String lower = token.text.toLowerCase(Locale.ROOT);
      if (lower.startsWith("__") || FORBIDDEN_IDENTIFIERS.contains(lower)) {
        throw new IllegalArgumentException(
            "formula uses a reserved identifier: " + token.text);
      }
    }

    private void enter() {
      depth++;
      if (depth > MAX_DEPTH) {
        throw new IllegalArgumentException("formula is nested too deeply");
      }
    }

    private void exit() {
      depth--;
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

    private IllegalArgumentException unexpected(Token token) {
      String description = token.type == TokenType.EOF
          ? "end of formula" : "'" + token.text + "'";
      return new IllegalArgumentException(
          "formula has an unexpected token " + description + " at position " + token.position);
    }
  }
}
