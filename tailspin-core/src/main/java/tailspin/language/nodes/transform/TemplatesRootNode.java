package tailspin.language.nodes.transform;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;
import static tailspin.language.runtime.Templates.CV_SLOT;
import static tailspin.language.runtime.Templates.RESULT_SLOT;
import static tailspin.language.runtime.Templates.SCOPE_SLOT;

import com.oracle.truffle.api.CallTarget;
import com.oracle.truffle.api.Truffle;
import com.oracle.truffle.api.TruffleLanguage;
import com.oracle.truffle.api.dsl.NodeChild;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.FrameDescriptor;
import com.oracle.truffle.api.frame.MaterializedFrame;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.LoopNode;
import com.oracle.truffle.api.nodes.RepeatingNode;
import com.oracle.truffle.api.nodes.RootNode;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.nodes.StatementNode;
import tailspin.language.nodes.ValueNode;
import tailspin.language.nodes.transform.TemplatesRootNodeFactory.CreateScopeNodeGen;
import tailspin.language.nodes.value.SourceArgValue.SourceArg;
import tailspin.language.runtime.DefiningScope;

public class TemplatesRootNode extends RootNode {
  public enum TemplatesType {
    TRANSACTIONAL,
    AUXILIARY,
    MATCHER
  }

  public static final int TRY_FLAG = 0;
  public static final int DEFINING_SCOPE_ARG = 1;
  static final int CV_ARG = 2;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private ValueNode getFirstArgumentNode;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private LoopNode argLoopNode;

  private TemplatesRootNode(TruffleLanguage<?> language,
      TemplatesType type,
      FrameDescriptor frameDescriptor, FrameDescriptor scopeDescriptor, StatementNode body) {
    super(language, frameDescriptor);
    this.getFirstArgumentNode = TemplatesFirstArgNode.create();
    RepeatingNode repeatingNode = switch (type) {
      case TRANSACTIONAL -> new TemplatesRepeatingTransactionalNode(scopeDescriptor, body);
      case AUXILIARY ->  new TemplatesRepeatingAuxiliaryNode(scopeDescriptor, body);
      case MATCHER -> new TemplatesRepeatingMatcherNode(scopeDescriptor, body);
    };
    this.argLoopNode = Truffle.getRuntime().createLoopNode(repeatingNode);
  }

  @Override
  public Object execute(VirtualFrame frame) {
    Object firstArg = getFirstArgumentNode.executeGeneric(frame);
    if (firstArg == null) {
      return null;
    }
    if (firstArg != SourceArg.INSTANCE) {
      frame.setObjectStatic(CV_SLOT, firstArg);
    }
    argLoopNode.execute(frame);
    Object results = frame.getObjectStatic(RESULT_SLOT);
    frame.setObjectStatic(RESULT_SLOT, null);
    return results;
  }

  public static CallTarget create(TemplatesType type, FrameDescriptor frameDescriptor, FrameDescriptor scopeDescriptor, StatementNode body) {
    return new TemplatesRootNode(null, type, frameDescriptor, scopeDescriptor, body).getCallTarget();
  }

  public static class ReadArgumentNode extends ValueNode {
    final int argIndex;

    public ReadArgumentNode(int argIndex, SourceSection sourceSection) {
      super(sourceSection);
      this.argIndex = argIndex;
    }

    @Override
    public Object executeGeneric(VirtualFrame frame) {
      return frame.getArguments()[argIndex];
    }
  }

  @NodeChild(value = "definingScope", type = ValueNode.class)
  public static abstract class CreateScopeNode extends StatementNode {

    private static final Object[] EMPTY_ARGS = new Object[0];

    private final FrameDescriptor scopeDescriptor;

    CreateScopeNode(FrameDescriptor scopeDescriptor) {
      super(INTERNAL_CODE_SOURCE);
      this.scopeDescriptor = scopeDescriptor;
    }

    public static CreateScopeNode create(FrameDescriptor scopeDescriptor, ValueNode getDefiningScopeNode) {
      return CreateScopeNodeGen.create(scopeDescriptor, getDefiningScopeNode);
    }

    @Specialization
    public void doCreate(VirtualFrame frame, Object scopeArg) {
      DefiningScope parent = (DefiningScope) scopeArg;
      MaterializedFrame scope = Truffle.getRuntime().createMaterializedFrame(EMPTY_ARGS, scopeDescriptor);
      frame.setObjectStatic(SCOPE_SLOT, new DefiningScope(scope, parent));
    }
  }
}
