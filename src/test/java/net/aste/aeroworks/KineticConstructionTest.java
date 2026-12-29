package net.aste.aeroworks;

import net.aste.aeroworks.failure.FailureState;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import static org.objectweb.asm.Opcodes.*;

/** Execute the real compiled state accessor during a superclass's virtual constructor call. */
public final class KineticConstructionTest {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public abstract static class EarlyBehaviour {
        public final FailureState early;
        protected EarlyBehaviour(){
            // Same ordering as SmartBlockEntity -> behaviour -> Aviate getBlockDirection -> getSpeed.
            var speed=new CallbackInfoReturnable<Float>("getSpeed",true,1f);
            probeSpeed(speed);
            check(!speed.isCancelled()&&speed.getReturnValueF()==1f,"Actual getSpeed hook is safe before field initializers");
            early=aste_aeroworks$failureState();
            check(early!=null&&!early.failed(),"Fresh constructor-time speed query is operational");
            early.restore(true,17);
        }
        public abstract FailureState aste_aeroworks$failureState();
        public abstract void probeSpeed(CallbackInfoReturnable<Float> speed);
    }
    private static final class Loader extends ClassLoader {
        Loader(){super(KineticConstructionTest.class.getClassLoader());}
        Class<?> define(byte[] bytes){return defineClass(null,bytes,0,bytes.length);}
    }
    public static void main(String[] args)throws Exception {
        String original="net/aste/aeroworks/mixin/failure/KineticFailureMixin";
        var source=new ClassNode();
        try(var in=KineticConstructionTest.class.getClassLoader().getResourceAsStream(original+".class")){
            check(in!=null,"Compiled production mixin present");new ClassReader(in).accept(source,0);
        }
        String field="aste_aeroworks$failure";
        var state=source.fields.stream().filter(f->f.name.equals(field)).findFirst().orElseThrow();
        for(var method:source.methods)if(method.name.equals("<init>"))for(var i:method.instructions)
            check(!(i instanceof FieldInsnNode f&&f.getOpcode()==PUTFIELD&&f.name.equals(field)),
                    "Constructor must not overwrite state first accessed by a superclass");
        var accessor=source.methods.stream().filter(m->m.name.equals("aste_aeroworks$failureState")).findFirst().orElseThrow();
        String target="net/aste/aeroworks/ConstructionProbe";
        String parent=Type.getInternalName(EarlyBehaviour.class);
        var writer=new ClassWriter(ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS);
        writer.visit(V21,ACC_PUBLIC,target,null,parent,null);
        writer.visitField(ACC_PRIVATE,field,state.desc,null,null).visitEnd();
        for(var i:accessor.instructions)if(i instanceof FieldInsnNode f&&f.owner.equals(original))f.owner=target;
        // Annotations describe injection, not the executable state accessor under test.
        accessor.visibleAnnotations=null;accessor.invisibleAnnotations=null;
        accessor.accept(writer);
        var speedHook=source.methods.stream().filter(m->m.name.equals("aste_aeroworks$stoppedSpeed")).findFirst().orElseThrow();
        speedHook.name="probeSpeed";speedHook.access=ACC_PUBLIC;
        speedHook.visibleAnnotations=null;speedHook.invisibleAnnotations=null;
        for(var i:speedHook.instructions){
            if(i instanceof FieldInsnNode f&&f.owner.equals(original))f.owner=target;
            if(i instanceof MethodInsnNode m&&m.owner.equals(original))m.owner=target;
        }
        speedHook.accept(writer);
        var init=writer.visitMethod(ACC_PUBLIC,"<init>","()V",null,null);
        init.visitCode();init.visitVarInsn(ALOAD,0);init.visitMethodInsn(INVOKESPECIAL,parent,"<init>","()V",false);
        init.visitInsn(RETURN);init.visitMaxs(0,0);init.visitEnd();writer.visitEnd();
        var probe=(EarlyBehaviour)new Loader().define(writer.toByteArray()).getConstructor().newInstance();
        check(probe.early==probe.aste_aeroworks$failureState(),"Construction retains the same state instance");
        check(probe.early.failed()&&probe.early.graceTicks()==17,"Early state is not reset after superclass construction");
        probe.early.repair(9);
        check(!probe.aste_aeroworks$failureState().failed()&&probe.early.graceTicks()==9,"Repair still uses persistent state");
        System.out.println("Kinetic construction: compiled state accessor survives superclass virtual calls, retains identity and repair state");
    }
}
