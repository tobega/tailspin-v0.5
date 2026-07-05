package tailspin.language.nodes.value;

import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.nodes.ValueNode;

public class SourceArgValue extends ValueNode {

  public static final class SourceArg {
    public static final SourceArg INSTANCE = new SourceArg();
    private SourceArg() {}
  }

  public SourceArgValue(SourceSection sourceSection) {
    super(sourceSection);
  }

  @Override
  public Object executeGeneric(VirtualFrame frame) {
    return SourceArg.INSTANCE;
  }

  public static SourceArgValue create(SourceSection sourceSection) {
    return new SourceArgValue(sourceSection);
  }
}
