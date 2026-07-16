package tailspin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.PolyglotAccess;
import org.junit.jupiter.api.Test;

public class MapInputTest {
  @Test
  public void stringField() {
    try (Context truffleContext =
        Context.newBuilder()
            .allowPolyglotAccess(PolyglotAccess.ALL)
            .allowHostAccess(HostAccess.ALL)
            .build()) {
      truffleContext.getPolyglotBindings().putMember("stuff", Map.of("name", "a", "size", 10));
      assertEquals(
          "a", truffleContext.eval("tt", "$BINDINGS(stuff:) -> $(name:) !").toString());
    }
  }

  @Test
  public void longField() {
    try (Context truffleContext =
        Context.newBuilder()
            .allowPolyglotAccess(PolyglotAccess.ALL)
            .allowHostAccess(HostAccess.ALL)
            .build()) {
      truffleContext.getPolyglotBindings().putMember("stuff", Map.of("name", "a", "size", 10L));
      assertEquals(
          10L, truffleContext.eval("tt", "$BINDINGS(stuff:) -> $(size:) !").asLong());
    }
  }

  @Test
  public void asOneLens() {
    try (Context truffleContext =
        Context.newBuilder()
            .allowPolyglotAccess(PolyglotAccess.ALL)
            .allowHostAccess(HostAccess.ALL)
            .build()) {
      truffleContext.getPolyglotBindings().putMember("stuff", Map.of("name", "a", "size", 10));
      assertEquals(
          "a", truffleContext.eval("tt", "$BINDINGS(stuff:; name:) !").toString());
    }
  }
}
