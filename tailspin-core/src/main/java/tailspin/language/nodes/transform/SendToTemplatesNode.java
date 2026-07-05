package tailspin.language.nodes.transform;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;
import static tailspin.language.runtime.Templates.ARGS_SLOT;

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
import tailspin.language.nodes.TransformNode;
import tailspin.language.nodes.ValueNode;
import tailspin.language.nodes.state.GetDefiningScopeNode;
import tailspin.language.runtime.DefiningScope;
import tailspin.language.runtime.Templates;
import tailspin.language.runtime.stream.ListStream;

@NodeChild(value = "value", type = ValueNode.class)
public abstract class SendToTemplatesNode extends TransformNode {
  private final Templates templates;
  protected final int callLevel;
  private final boolean isTry;

  @CompilationFinal
  protected boolean isTailPosition = false;

  protected SendToTemplatesNode(boolean isTry, Templates templates, int callLevel, SourceSection sourceSection) {
    super(sourceSection);
    this.isTry =  isTry;
    this.callLevel = callLevel;
    this.templates = templates;
  }

  public void setTailPosition() {
    this.isTailPosition = true;
  }

  public static SendToTemplatesNode create(boolean isTry, ValueNode valueNode, int callLevel, Templates templates,
      SourceSection sourceSection) {
    return SendToTemplatesNodeGen.create(isTry, templates, callLevel, sourceSection, valueNode);
  }

  @Specialization(guards = "contextFrameLevel() >= 0")
  public void doScoped(VirtualFrame frame, Object value,
      @Cached(inline = true) GetDefiningScopeNode getScope,
      @Cached @Shared DispatchNode dispatchNode) {
    DefiningScope scope = getScope.execute(frame, this, contextFrameLevel());
    dispatchNode.executeDispatch(frame, isTry, templates, value, scope,
        getResultSlot(), isTailPosition);
  }

  @Idempotent
  int contextFrameLevel() {
    return templates.needsScope() || templates.needsState() ? callLevel - templates.getDefinitionLevel() : -1;
  }

  @Specialization(guards = "contextFrameLevel() < 0")
  public void doFree(@SuppressWarnings("unused") VirtualFrame frame, Object value,
       @Cached @Shared DispatchNode dispatchNode) {
    dispatchNode.executeDispatch(frame, isTry, templates, value, null, getResultSlot(), isTailPosition);
  }

  @GenerateInline(value = false)
  public static abstract class DispatchNode extends Node {
    public abstract void executeDispatch(VirtualFrame frame, boolean isTry, Templates templates, Object currentValue, DefiningScope definingScope,
        int resultSlot, boolean doTailCall);

    @Specialization(guards = "doTailCall")
    protected static void dispatchTail(
        VirtualFrame frame,
        boolean isTry,
        @SuppressWarnings("unused") Templates templates,
        Object currentValue,
        @SuppressWarnings("unused") DefiningScope definingScope,
        @SuppressWarnings("unused") int resultSlot,
        @SuppressWarnings("unused") boolean doTailCall) {
      ListStream pendingArguments = (ListStream) frame.getObjectStatic(ARGS_SLOT);
      pendingArguments.prepend(currentValue);
    }

    @Specialization(guards = "!doTailCall")
    protected static void dispatchDirectly(
        @SuppressWarnings("unused") VirtualFrame frame,
        boolean isTry,
        @SuppressWarnings("unused") Templates templates,
        Object currentValue,
        DefiningScope definingScope,
        int resultSlot,
        @SuppressWarnings("unused") boolean doTailCall,
        @Cached("create(templates.getCallTarget())") DirectCallNode directCallNode,
        @Cached(neverDefault = true) AppendResultNode appendResultNode) {
      Object result = directCallNode.call(isTry, definingScope, currentValue);
      appendResultNode.execute(frame, resultSlot, result);
    }
  }

  public static class RemoveValuesNode extends ValueNode {
    private final int slot;

    public RemoveValuesNode(int slot) {
      super(INTERNAL_CODE_SOURCE);
      this.slot = slot;
    }

    @Override
    public Object executeGeneric(VirtualFrame frame) {
      Object values = frame.getObjectStatic(slot);
      frame.setObjectStatic(slot, null);
      return values;
    }

    public static RemoveValuesNode create(int slot) {
      return new RemoveValuesNode(slot);
    }
  }
}
