package tailspin.language;

import com.oracle.truffle.api.nodes.ControlFlowException;

public final class TailCallException extends ControlFlowException {
  public static final TailCallException INSTANCE = new TailCallException();
}