package android.opengl;

public class GLES30 extends GLES20 {
    public static final int GL_COMPARE_REF_TO_TEXTURE = org.lwjgl.opengles.GLES30.GL_COMPARE_REF_TO_TEXTURE;
    public static final int GL_DEPTH_COMPONENT24 = org.lwjgl.opengles.GLES30.GL_DEPTH_COMPONENT24;
    public static final int GL_RGBA8 = org.lwjgl.opengles.GLES30.GL_RGBA8;
    public static final int GL_TEXTURE_COMPARE_FUNC = org.lwjgl.opengles.GLES30.GL_TEXTURE_COMPARE_FUNC;
    public static final int GL_TEXTURE_COMPARE_MODE = org.lwjgl.opengles.GLES30.GL_TEXTURE_COMPARE_MODE;

    public static void glBindVertexArray(int a) { org.lwjgl.opengles.GLES30.glBindVertexArray(a); }
    public static void glGenVertexArrays(int n, int[] out, int at) { org.lwjgl.opengles.GLES30.glGenVertexArrays(out); }
    public static void glDrawBuffers(int n, int[] v, int at) { org.lwjgl.opengles.GLES30.glDrawBuffers(v); }
}
