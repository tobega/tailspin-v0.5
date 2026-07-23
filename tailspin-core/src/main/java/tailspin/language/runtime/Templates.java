package tailspin.language.runtime;

import com.oracle.truffle.api.CallTarget;
import com.oracle.truffle.api.CompilerDirectives.CompilationFinal;
import com.oracle.truffle.api.frame.FrameDescriptor;
import com.oracle.truffle.api.frame.FrameSlotKind;

public class Templates {
  public static final int SCOPE_SLOT = 0;
  public static final int ARGS_SLOT = 1;
  public static final int CV_SLOT = 2;
  public static final int RESULT_SLOT = 3;
  public static final int EMIT_SLOT = 4;
  public static final int LENS_CONTEXT_SLOT = 5;

  public enum Type {
    templates,
    source,
    sink,
    matchers,
    type_def
  }

  public static FrameDescriptor.Builder createBasicFdb() {
    FrameDescriptor.Builder fdb = FrameDescriptor.newBuilder();
    assertSlot(SCOPE_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    assertSlot(ARGS_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    assertSlot(CV_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    assertSlot(RESULT_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    assertSlot(EMIT_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    assertSlot(LENS_CONTEXT_SLOT, fdb.addSlot(FrameSlotKind.Static, null, null));
    return fdb;
  }

  public static FrameDescriptor.Builder createScopeFdb() {
    FrameDescriptor.Builder fdb = FrameDescriptor.newBuilder();
    return fdb;
  }

  private static void assertSlot(int expected, int slot) {
    if (slot != expected) throw new AssertionError();
  }

  @CompilationFinal
  private CallTarget callTarget;

  @CompilationFinal
  private boolean needsScope = false;

  @CompilationFinal
  private boolean needsState = false;

  @CompilationFinal
  private int definitionLevel = -100;

  private Type type;

  public CallTarget getCallTarget() {
    return callTarget;
  }

  public void setCallTarget(CallTarget callTarget) {
    this.callTarget = callTarget;
  }

  public void setNeedsScope() {
    needsScope = true;
  }

  public boolean needsScope() {
    return needsScope;
  }

  public void setNeedsState() {
    needsState = true;
  }

  public boolean needsState() {
    return needsState;
  }

  public void setDefinitionLevel(int definitionLevel) {
    this.definitionLevel = definitionLevel;
  }

  public int getDefinitionLevel() {
    return definitionLevel;
  }

  public void setType(Type templateType) {
    type = templateType;
  }

  public Type getType() {
    return type;
  }
}
