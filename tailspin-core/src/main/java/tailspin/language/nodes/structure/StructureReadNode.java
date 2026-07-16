package tailspin.language.nodes.structure;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.dsl.Cached.Shared;
import com.oracle.truffle.api.dsl.NodeChild;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.interop.InteropLibrary;
import com.oracle.truffle.api.interop.UnknownIdentifierException;
import com.oracle.truffle.api.interop.UnknownKeyException;
import com.oracle.truffle.api.interop.UnsupportedMessageException;
import com.oracle.truffle.api.library.CachedLibrary;
import com.oracle.truffle.api.nodes.UnexpectedResultException;
import com.oracle.truffle.api.object.DynamicObjectLibrary;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.TypeError;
import tailspin.language.nodes.ValueNode;
import tailspin.language.runtime.Structure;
import tailspin.language.runtime.VocabularyType;
import tailspin.language.runtime.stream.ListStream;

@NodeChild(value = "structure", type = ValueNode.class)
public abstract class StructureReadNode extends ValueNode {
  final VocabularyType key;

  protected StructureReadNode(VocabularyType key, SourceSection sourceSection) {
    super(sourceSection);
    this.key = key;
  }

  public abstract Object executeDirect(Object target);

  @Specialization(rewriteOn = UnexpectedResultException.class)
  protected long doLong(Structure target, @CachedLibrary(limit = "2") @Shared DynamicObjectLibrary dynamicObjectLibrary)
      throws UnexpectedResultException {
    return dynamicObjectLibrary.getLongOrDefault(target, key, 0L);
  }

  @Specialization
  protected Object doRead(Structure target, @CachedLibrary(limit = "2") @Shared DynamicObjectLibrary dynamicObjectLibrary) {
    return dynamicObjectLibrary.getOrDefault(target, key, null);
  }

  @Specialization
  @SuppressWarnings("unchecked")
  protected Object doMultiSelect(ListStream multiple) {
    Object[] arrays = multiple.getArray();
    int size = multiple.size();
    for (int i = 0; i < size; i++) {
      arrays[i] = executeDirect(arrays[i]);
    }
    return multiple;
  }

  @Specialization(guards = "interopLibrary.isHashEntryReadable(target, key.toString())")
  protected Object doInteropLookup(Object target, @CachedLibrary(limit = "2") @Shared InteropLibrary interopLibrary) {
    try {
      return interopLibrary.readHashValue(target, key.toString());
    } catch (UnsupportedMessageException | UnknownKeyException e) {
      throw new TypeError(e.getMessage() + " reading " + key + " of " + target.getClass(), this);
    }
  }

  @Specialization(guards = "interopLibrary.isMemberReadable(target, key.toString())")
  protected Object doInteropRead(Object target, @CachedLibrary(limit = "2") @Shared InteropLibrary interopLibrary) {
    try {
      return interopLibrary.readMember(target, key.toString());
    } catch (UnsupportedMessageException | UnknownIdentifierException e) {
      throw new TypeError(e.getMessage() + " reading " + key + " of " + target.getClass(), this);
    }
  }

  @Specialization
  protected Object doIllegal(Object target) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    throw new TypeError(String.format("Cannot read %s by %s", target.getClass(), key), this);
  }

  public static StructureReadNode create(ValueNode target, VocabularyType key,
      SourceSection sourceSection) {
    return StructureReadNodeGen.create(key, sourceSection, target);
  }
}
