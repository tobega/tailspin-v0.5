package tailspin.language.nodes.transform;

import static tailspin.language.runtime.Templates.CV_SLOT;
import static tailspin.language.runtime.Templates.EMIT_SLOT;
import static tailspin.language.runtime.Templates.IN_STREAM_SLOT;

import com.oracle.truffle.api.CompilerDirectives.CompilationFinal;
import com.oracle.truffle.api.dsl.Cached;
import com.oracle.truffle.api.dsl.Cached.Shared;
import com.oracle.truffle.api.dsl.GenerateInline;
import com.oracle.truffle.api.dsl.Idempotent;
import com.oracle.truffle.api.dsl.NodeChild;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.DirectCallNode;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.TailCallException;
import tailspin.language.nodes.TransformNode;
import tailspin.language.nodes.ValueNode;
import tailspin.language.nodes.state.FreezeNode;
import tailspin.language.nodes.state.GetDefiningScopeNode;
import tailspin.language.runtime.DefiningScope;
import tailspin.language.runtime.Templates;

@NodeChild(value = "value", type = ValueNode.class)
public abstract class SendToTemplatesNode extends TransformNode {
  private final Templates templates;
  protected final int callLevel;
  protected final boolean noTransaction;

  @CompilationFinal
  protected boolean isTailPosition = false;

  protected SendToTemplatesNode(boolean noTransaction, Templates templates, int callLevel, SourceSection sourceSection) {
    super(sourceSection);
    this.callLevel = callLevel;
    this.templates = templates;
    this.noTransaction = noTransaction;
  }

  public void setTailPosition() {
    this.isTailPosition = true;
  }

  public static SendToTemplatesNode create(ValueNode valueNode, int callLevel, Templates templates,
      SourceSection sourceSection) {
    return SendToTemplatesNodeGen.create(templates.isAuxiliary() || !templates.needsState(), templates, callLevel, sourceSection, valueNode);
  }

  @Specialization(guards = {"contextFrameLevel() >= 0", "noTransaction"})
  public void doAuxiliaryDispatch(VirtualFrame frame, Object value,
      @Cached(inline = true) @Shared GetDefiningScopeNode getScope,
      @Cached @Shared DispatchNode dispatchNode) {
    DefiningScope scope = getScope.execute(frame, this, contextFrameLevel());
    Object resultBuilder = frame.getObjectStatic(getResultSlot());
    boolean doTailCall = isTailPosition && !frame.getBooleanStatic(IN_STREAM_SLOT);
    Object result = dispatchNode.executeDispatch(frame, templates, value, scope,
        resultBuilder, doTailCall);
    frame.setObjectStatic(getResultSlot(), result);
  }

  @Specialization(guards = {"contextFrameLevel() >= 0", "!noTransaction"})
  public void doTransactionDispatch(VirtualFrame frame, Object value,
      @Cached(inline = true) @Shared GetDefiningScopeNode getScope,
      @Cached @Shared DispatchNode dispatchNode,
      @Cached NewTransactionNode createTransaction,
      @Cached CommitTransactionNode commitTransaction) {
    DefiningScope scope = getScope.execute(frame, this, contextFrameLevel());
    scope = createTransaction.execute(scope);
    Object resultBuilder = frame.getObjectStatic(getResultSlot());
    Object result = dispatchNode.executeDispatch(frame, templates, value, scope,
        resultBuilder, false);
    frame.setObjectStatic(getResultSlot(), result);
    commitTransaction.execute(scope);
  }

  @Idempotent
  int contextFrameLevel() {
    return templates.needsScope() || templates.needsState() ? callLevel - templates.getDefinitionLevel() : -1;
  }

  @Specialization(guards = "contextFrameLevel() < 0")
  public void doFree(@SuppressWarnings("unused") VirtualFrame frame, Object value,
      @Cached @Shared DispatchNode dispatchNode) {
    Object resultBuilder = frame.getObjectStatic(getResultSlot());
    boolean doTailCall = isTailPosition && !frame.getBooleanStatic(IN_STREAM_SLOT);
    Object result = dispatchNode.executeDispatch(frame, templates, value, null, resultBuilder, doTailCall);
    frame.setObjectStatic(getResultSlot(), result);
  }

  @GenerateInline(value = false)
  public static abstract class DispatchNode extends Node {
    public abstract Object executeDispatch(VirtualFrame frame, Templates templates, Object currentValue, DefiningScope definingScope,
        Object resultBuilder, boolean doTailCall);

    @Specialization(guards = "doTailCall")
    protected static Object dispatchTail(
        VirtualFrame frame,
        @SuppressWarnings("unused") Templates templates,
        Object currentValue,
        DefiningScope definingScope,
        Object resultBuilder,
        @SuppressWarnings("unused") boolean doTailCall) {

      frame.setObjectStatic(CV_SLOT, currentValue);
      frame.setObjectStatic(EMIT_SLOT, resultBuilder);
      throw TailCallException.INSTANCE;
    }

    @Specialization(guards = "!doTailCall")    protected static Object dispatchDirectly(
        @SuppressWarnings("unused") VirtualFrame frame,
        @SuppressWarnings("unused") Templates templates,
        Object currentValue,
        DefiningScope definingScope,
        Object resultBuilder,
        @SuppressWarnings("unused") boolean doTailCall,
        @Cached("create(templates.getCallTarget())") DirectCallNode directCallNode) {
      return directCallNode.call(definingScope, currentValue, resultBuilder);
    }
  }

  @GenerateInline(value = false)
  public static abstract class NewTransactionNode extends Node {
    public abstract DefiningScope execute(DefiningScope base);

    @Specialization(guards = "base == null")
    protected DefiningScope doNull(DefiningScope base) {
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
  }
}
