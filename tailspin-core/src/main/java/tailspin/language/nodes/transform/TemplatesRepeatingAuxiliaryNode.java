package tailspin.language.nodes.transform;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;
import static tailspin.language.nodes.transform.TemplatesRootNode.DEFINING_SCOPE_ARG;
import static tailspin.language.nodes.transform.TemplatesRootNode.TRY_FLAG;
import static tailspin.language.runtime.Templates.ARGS_SLOT;
import static tailspin.language.runtime.Templates.CV_SLOT;
import static tailspin.language.runtime.Templates.EMIT_SLOT;
import static tailspin.language.runtime.Templates.RESULT_SLOT;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.frame.FrameDescriptor;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.nodes.RepeatingNode;
import tailspin.language.PreconditionFailed;
import tailspin.language.TypeError;
import tailspin.language.nodes.StatementNode;
import tailspin.language.nodes.ValueNode;
import tailspin.language.nodes.iterate.ChainStageNode.SetChainCvNode;
import tailspin.language.nodes.iterate.EndOfStreamException;
import tailspin.language.nodes.iterate.EndOfSubIteratorException;
import tailspin.language.nodes.iterate.GetNextStreamValueNode;
import tailspin.language.nodes.transform.TemplatesRootNode.CreateScopeNode;
import tailspin.language.nodes.transform.TemplatesRootNode.ReadArgumentNode;
import tailspin.language.nodes.value.ReadContextValueNode;

public class TemplatesRepeatingAuxiliaryNode extends Node implements RepeatingNode {
  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private SetChainCvNode setCurrentValue;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private GetNextStreamValueNode getNextStreamValueNode;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private AppendResultNode appendResultNode;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  StatementNode body;

  @SuppressWarnings("FieldMayBeFinal")
  @Child private CreateScopeNode createScope;

  TemplatesRepeatingAuxiliaryNode(FrameDescriptor scopeDescriptor, StatementNode body) {
    ValueNode getDefiningScopeNode = new ReadArgumentNode(DEFINING_SCOPE_ARG, INTERNAL_CODE_SOURCE);
    this.createScope = CreateScopeNode.create(scopeDescriptor, getDefiningScopeNode);
    this.setCurrentValue = SetChainCvNode.create(CV_SLOT);
    this.getNextStreamValueNode = GetNextStreamValueNode.create(ReadContextValueNode.create(-1, ARGS_SLOT));
    this.appendResultNode = AppendResultNode.create();
    this.body = body;
  }

  @Override
  public boolean executeRepeating(VirtualFrame frame) {
    createScope.executeVoid(frame);
    frame.setObjectStatic(EMIT_SLOT, null);
    try {
      body.executeVoid(frame);
      appendResultNode.execute(frame, RESULT_SLOT, frame.getObjectStatic(EMIT_SLOT));
    } catch (PreconditionFailed pf) {
      boolean isTry = (boolean) frame.getArguments()[TRY_FLAG];
      if (!isTry) {
        CompilerDirectives.transferToInterpreterAndInvalidate();
        throw new TypeError(pf.getMessage(), pf.getLocation());
      }
    }
    return hasNext(frame);
  }

  boolean hasNext(VirtualFrame frame) {
    while (true) {
      try {
        setCurrentValue.execute(frame, getNextStreamValueNode.executeStream(frame));
        return true;
      } catch (EndOfSubIteratorException e) {
        // Just loop again naturally, no recursion!
        continue;
      } catch (EndOfStreamException e) {
        return false;
      }
    }
  }
}
