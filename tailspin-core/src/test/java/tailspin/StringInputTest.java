package tailspin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotAccess;
import org.junit.jupiter.api.Test;

public class StringInputTest {

  @Test
  void helloYou() {
    try (Context truffleContext = Context.newBuilder().allowPolyglotAccess(PolyglotAccess.ALL).build()) {
      truffleContext.getPolyglotBindings().putMember("input", "you");
      assertEquals("Hello you!", truffleContext.eval("tt", "'Hello $BINDINGS(input:);!' !").asString());
    }
  }

  @Test
  void stream() {
    try (Context truffleContext = Context.newBuilder().allowPolyglotAccess(PolyglotAccess.ALL).build()) {
      truffleContext.getPolyglotBindings().putMember("input", "abc");
      assertEquals("a, b, c", truffleContext.eval("tt", "$BINDINGS(input:)... !").toString());
    }
  }

  @Test
  void stringEqualsTailspin() {
    try (Context truffleContext = Context.newBuilder().allowPolyglotAccess(PolyglotAccess.ALL).build()) {
      truffleContext.getPolyglotBindings().putMember("input", "abc");
      assertEquals("yes", truffleContext.eval("tt", "$BINDINGS(input:) -> if <|='abc'> -> 'yes' !").toString());
    }
  }

  @Test
  void tailspinStringEquals() {
    try (Context truffleContext = Context.newBuilder().allowPolyglotAccess(PolyglotAccess.ALL).build()) {
      truffleContext.getPolyglotBindings().putMember("input", "abc");
      assertEquals("yes", truffleContext.eval("tt", "'abc' -> if <|=$BINDINGS(input:)> -> 'yes' !").toString());
    }
  }

  @Test
  void javaStringsEqual() {
    try (Context truffleContext = Context.newBuilder().allowPolyglotAccess(PolyglotAccess.ALL).build()) {
      truffleContext.getPolyglotBindings().putMember("input", "abc");
      truffleContext.getPolyglotBindings().putMember("match", "abc");
      assertEquals("yes", truffleContext.eval("tt", "$BINDINGS(input:) -> if <|=$BINDINGS(match:)> -> 'yes' !").toString());
    }
  }
}
