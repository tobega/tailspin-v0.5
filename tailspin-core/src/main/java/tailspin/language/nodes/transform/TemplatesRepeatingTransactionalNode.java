package tailspin.language.nodes.transform;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;
import static tailspin.language.nodes.transform.TemplatesRootNode.DEFINING_SCOPE_ARG;
import static tailspin.language.nodes.transform.TemplatesRootNode.TRY_FLAG;
import static tailspin.language.runtime.Templates.ARGS_SLOT;
import static tailspin.language.runtime.Templates.CV_SLOT;
import static tailspin.language.runtime.Templates.EMIT_SLOT;
import static tailspin.language.runtime.Templates.RESULT_SLOT;
import static tailspin.language.runtime.Templates.SCOPE_SLOT;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.dsl.Cached;
import com.oracle.truffle.api.dsl.GenerateInline;
import com.oracle.truffle.api.dsl.NodeChild;
import com.oracle.truffle.api.dsl.Specialization;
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
import tailspin.language.nodes.state.FreezeNode;
import tailspin.language.nodes.transform.TemplatesRepeatingTransactionalNodeFactory.CommitTransactionNodeGen;
import tailspin.language.nodes.transform.TemplatesRepeatingTransactionalNodeFactory.NewTransactionNodeGen;
import tailspin.language.nodes.transform.TemplatesRootNode.CreateScopeNode;
import tailspin.language.nodes.transform.TemplatesRootNode.ReadArgumentNode;
import tailspin.language.nodes.value.ReadContextValueNode;
import tailspin.language.runtime.DefiningScope;

public class TemplatesRepeatingTransactionalNode extends Node implements RepeatingNode {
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

  @SuppressWarnings("FieldMayBeFinal")
  @Child private CommitTransactionNode commitTransactionNode;

  TemplatesRepeatingTransactionalNode(FrameDescriptor scopeDescriptor, StatementNode body) {
    ValueNode getDefiningScopeNode = NewTransactionNode.create(new ReadArgumentNode(DEFINING_SCOPE_ARG, INTERNAL_CODE_SOURCE));
    commitTransactionNode = CommitTransactionNode.create();
    this.createScope = TemplatesRootNode.CreateScopeNode.create(scopeDescriptor, getDefiningScopeNode);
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
      DefiningScope scope = (DefiningScope) frame.getObjectStatic(SCOPE_SLOT);
      commitTransactionNode.execute(scope.getParentScope());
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

  @GenerateInline(value = false)
  @NodeChild(value = "definingScope", type = ValueNode.class)
  public static abstract class NewTransactionNode extends ValueNode {

    public NewTransactionNode() {
      super(INTERNAL_CODE_SOURCE);
    }

    public abstract DefiningScope execute(DefiningScope base);

    @Specialization(guards = "base == null")
    protected DefiningScope doNull(Object base) {
      return null;
    }

    @Specialization(guards = "base != null")
    protected DefiningScope createTransactionScope(DefiningScope base,
        @Cached(inline = true) FreezeNode freezer) {
      DefiningScope parent = execute(base.getParentScope());
      DefiningScope transactionScope = new DefiningScope(base.getFrame(), parent);
      Object state = base.getState();
      freezer.executeFreeze(this, state);
      transactionScope.setTransactionState(base, state);
      return transactionScope;
    }

    static NewTransactionNode create(ValueNode getDefiningScopeNode) {
      return NewTransactionNodeGen.create(getDefiningScopeNode);
    }
  }

  @GenerateInline(value = false)
  public static abstract class CommitTransactionNode extends Node {
    public abstract void execute(DefiningScope base);

    @Specialization(guards = "transaction == null")
    protected void doNull(DefiningScope transaction) {}

    @Specialization(guards = "transaction != null")
    protected void commitTransactionScope(DefiningScope transaction) {
      execute(transaction.getParentScope());
      transaction.tryCommit();
    }

    static CommitTransactionNode create() {
      return CommitTransactionNodeGen.create();
    }
  }
}
