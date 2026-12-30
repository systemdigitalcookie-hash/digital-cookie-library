package android.opengl;

import java.nio.*;

/** The part of Android's OpenGL class that the app uses, passed on to the computer's own OpenGL ES. */
public class GLES20 {
    public static final int GL_ARRAY_BUFFER = org.lwjgl.opengles.GLES20.GL_ARRAY_BUFFER;
    public static final int GL_BACK = org.lwjgl.opengles.GLES20.GL_BACK;
    public static final int GL_BLEND = org.lwjgl.opengles.GLES20.GL_BLEND;
    public static final int GL_CLAMP_TO_EDGE = org.lwjgl.opengles.GLES20.GL_CLAMP_TO_EDGE;
    public static final int GL_COMPILE_STATUS = org.lwjgl.opengles.GLES20.GL_COMPILE_STATUS;
    public static final int GL_CULL_FACE = org.lwjgl.opengles.GLES20.GL_CULL_FACE;
    public static final int GL_DEPTH_ATTACHMENT = org.lwjgl.opengles.GLES20.GL_DEPTH_ATTACHMENT;
    public static final int GL_DEPTH_BUFFER_BIT = org.lwjgl.opengles.GLES20.GL_DEPTH_BUFFER_BIT;
    public static final int GL_COLOR_BUFFER_BIT = org.lwjgl.opengles.GLES20.GL_COLOR_BUFFER_BIT;
    public static final int GL_DEPTH_COMPONENT = org.lwjgl.opengles.GLES20.GL_DEPTH_COMPONENT;
    public static final int GL_DEPTH_TEST = org.lwjgl.opengles.GLES20.GL_DEPTH_TEST;
    public static final int GL_ELEMENT_ARRAY_BUFFER = org.lwjgl.opengles.GLES20.GL_ELEMENT_ARRAY_BUFFER;
    public static final int GL_FLOAT = org.lwjgl.opengles.GLES20.GL_FLOAT;
    public static final int GL_FRAGMENT_SHADER = org.lwjgl.opengles.GLES20.GL_FRAGMENT_SHADER;
    public static final int GL_FRAMEBUFFER = org.lwjgl.opengles.GLES20.GL_FRAMEBUFFER;
    public static final int GL_FRAMEBUFFER_BINDING = org.lwjgl.opengles.GLES20.GL_FRAMEBUFFER_BINDING;
    public static final int GL_FRAMEBUFFER_COMPLETE = org.lwjgl.opengles.GLES20.GL_FRAMEBUFFER_COMPLETE;
    public static final int GL_FRONT = org.lwjgl.opengles.GLES20.GL_FRONT;
    public static final int GL_LEQUAL = org.lwjgl.opengles.GLES20.GL_LEQUAL;
    public static final int GL_LINEAR = org.lwjgl.opengles.GLES20.GL_LINEAR;
    public static final int GL_LINK_STATUS = org.lwjgl.opengles.GLES20.GL_LINK_STATUS;
    public static final int GL_NONE = org.lwjgl.opengles.GLES20.GL_NONE;
    public static final int GL_ONE_MINUS_SRC_ALPHA = org.lwjgl.opengles.GLES20.GL_ONE_MINUS_SRC_ALPHA;
    public static final int GL_POLYGON_OFFSET_FILL = org.lwjgl.opengles.GLES20.GL_POLYGON_OFFSET_FILL;
    public static final int GL_SRC_ALPHA = org.lwjgl.opengles.GLES20.GL_SRC_ALPHA;
    public static final int GL_STATIC_DRAW = org.lwjgl.opengles.GLES20.GL_STATIC_DRAW;
    public static final int GL_TEXTURE0 = org.lwjgl.opengles.GLES20.GL_TEXTURE0;
    public static final int GL_TEXTURE_2D = org.lwjgl.opengles.GLES20.GL_TEXTURE_2D;
    public static final int GL_TEXTURE_MAG_FILTER = org.lwjgl.opengles.GLES20.GL_TEXTURE_MAG_FILTER;
    public static final int GL_TEXTURE_MIN_FILTER = org.lwjgl.opengles.GLES20.GL_TEXTURE_MIN_FILTER;
    public static final int GL_TEXTURE_WRAP_S = org.lwjgl.opengles.GLES20.GL_TEXTURE_WRAP_S;
    public static final int GL_TEXTURE_WRAP_T = org.lwjgl.opengles.GLES20.GL_TEXTURE_WRAP_T;
    public static final int GL_TRIANGLES = org.lwjgl.opengles.GLES20.GL_TRIANGLES;
    public static final int GL_TRIANGLE_STRIP = org.lwjgl.opengles.GLES20.GL_TRIANGLE_STRIP;
    public static final int GL_UNSIGNED_INT = org.lwjgl.opengles.GLES20.GL_UNSIGNED_INT;
    public static final int GL_UNSIGNED_BYTE = org.lwjgl.opengles.GLES20.GL_UNSIGNED_BYTE;
    public static final int GL_VERTEX_SHADER = org.lwjgl.opengles.GLES20.GL_VERTEX_SHADER;
    public static final int GL_RGBA = org.lwjgl.opengles.GLES20.GL_RGBA;
    public static final int GL_COLOR_ATTACHMENT0 = org.lwjgl.opengles.GLES20.GL_COLOR_ATTACHMENT0;
    public static final int GL_RENDERBUFFER = org.lwjgl.opengles.GLES20.GL_RENDERBUFFER;

    public static void glActiveTexture(int a) { org.lwjgl.opengles.GLES20.glActiveTexture(a); }
    public static void glAttachShader(int a,int b) { org.lwjgl.opengles.GLES20.glAttachShader(a,b); }
    public static void glBindBuffer(int a,int b) { org.lwjgl.opengles.GLES20.glBindBuffer(a,b); }
    public static void glBindFramebuffer(int a,int b) { org.lwjgl.opengles.GLES20.glBindFramebuffer(a,b); }
    public static void glBindTexture(int a,int b) { org.lwjgl.opengles.GLES20.glBindTexture(a,b); }
    public static void glBlendFunc(int a,int b) { org.lwjgl.opengles.GLES20.glBlendFunc(a,b); }
    public static void glClear(int a) { org.lwjgl.opengles.GLES20.glClear(a); }
    public static void glClearColor(float a,float b,float c,float d) { org.lwjgl.opengles.GLES20.glClearColor(a,b,c,d); }
    public static void glCompileShader(int a) { org.lwjgl.opengles.GLES20.glCompileShader(a); }
    public static void glCullFace(int a) { org.lwjgl.opengles.GLES20.glCullFace(a); }
    public static void glDepthMask(boolean a) { org.lwjgl.opengles.GLES20.glDepthMask(a); }
    public static void glDisable(int a) { org.lwjgl.opengles.GLES20.glDisable(a); }
    public static void glDrawArrays(int a,int b,int c) { org.lwjgl.opengles.GLES20.glDrawArrays(a,b,c); }
    public static void glEnable(int a) { org.lwjgl.opengles.GLES20.glEnable(a); }
    public static void glEnableVertexAttribArray(int a) { org.lwjgl.opengles.GLES20.glEnableVertexAttribArray(a); }
    public static void glFramebufferTexture2D(int a,int b,int c,int d,int e) { org.lwjgl.opengles.GLES20.glFramebufferTexture2D(a,b,c,d,e); }
    public static void glLinkProgram(int a) { org.lwjgl.opengles.GLES20.glLinkProgram(a); }
    public static void glPolygonOffset(float a,float b) { org.lwjgl.opengles.GLES20.glPolygonOffset(a,b); }
    public static void glShaderSource(int a,String b) { org.lwjgl.opengles.GLES20.glShaderSource(a,b); }
    public static void glTexParameteri(int a,int b,int c) { org.lwjgl.opengles.GLES20.glTexParameteri(a,b,c); }
    public static void glUniform1f(int a,float b) { org.lwjgl.opengles.GLES20.glUniform1f(a,b); }
    public static void glUniform1i(int a,int b) { org.lwjgl.opengles.GLES20.glUniform1i(a,b); }
    public static void glUniform3f(int a,float b,float c,float d) { org.lwjgl.opengles.GLES20.glUniform3f(a,b,c,d); }
    public static void glUniform4f(int a,float b,float c,float d,float e) { org.lwjgl.opengles.GLES20.glUniform4f(a,b,c,d,e); }
    public static void glUseProgram(int a) { org.lwjgl.opengles.GLES20.glUseProgram(a); }
    public static void glViewport(int a,int b,int c,int d) { org.lwjgl.opengles.GLES20.glViewport(a,b,c,d); }
    public static void glFramebufferRenderbuffer(int a,int b,int c,int d) { org.lwjgl.opengles.GLES20.glFramebufferRenderbuffer(a,b,c,d); }
    public static void glBindRenderbuffer(int a,int b) { org.lwjgl.opengles.GLES20.glBindRenderbuffer(a,b); }
    public static void glRenderbufferStorage(int a,int b,int c,int d) { org.lwjgl.opengles.GLES20.glRenderbufferStorage(a,b,c,d); }
    public static int glCheckFramebufferStatus(int a) { return org.lwjgl.opengles.GLES20.glCheckFramebufferStatus(a); }
    public static int glCreateProgram() { return org.lwjgl.opengles.GLES20.glCreateProgram(); }
    public static int glCreateShader(int a) { return org.lwjgl.opengles.GLES20.glCreateShader(a); }
    public static int glGetUniformLocation(int a,String b) { return org.lwjgl.opengles.GLES20.glGetUniformLocation(a,b); }
    public static String glGetShaderInfoLog(int a) { return org.lwjgl.opengles.GLES20.glGetShaderInfoLog(a); }
    public static String glGetProgramInfoLog(int a) { return org.lwjgl.opengles.GLES20.glGetProgramInfoLog(a); }
    public static void glBufferData(int a, int size, Buffer b, int c) {
        if (b instanceof FloatBuffer f) org.lwjgl.opengles.GLES20.glBufferData(a, f, c);
        else org.lwjgl.opengles.GLES20.glBufferData(a, (IntBuffer) b, c);
    }
    public static void glDrawElements(int a, int count, int type, int offset) { org.lwjgl.opengles.GLES20.glDrawElements(a, count, type, (long) offset); }
    public static void glVertexAttribPointer(int a, int b, int c, boolean d, int e, int offset) { org.lwjgl.opengles.GLES20.glVertexAttribPointer(a, b, c, d, e, (long) offset); }
    public static void glGenBuffers(int n, int[] out, int at) { org.lwjgl.opengles.GLES20.glGenBuffers(out); }
    public static void glGenTextures(int n, int[] out, int at) { org.lwjgl.opengles.GLES20.glGenTextures(out); }
    public static void glGenFramebuffers(int n, int[] out, int at) { org.lwjgl.opengles.GLES20.glGenFramebuffers(out); }
    public static void glGenRenderbuffers(int n, int[] out, int at) { org.lwjgl.opengles.GLES20.glGenRenderbuffers(out); }
    public static void glDeleteFramebuffers(int n, int[] v, int at) { org.lwjgl.opengles.GLES20.glDeleteFramebuffers(v); }
    public static void glDeleteRenderbuffers(int n, int[] v, int at) { org.lwjgl.opengles.GLES20.glDeleteRenderbuffers(v); }
    public static void glGetIntegerv(int a, int[] out, int at) { org.lwjgl.opengles.GLES20.glGetIntegerv(a, out); }
    public static void glGetShaderiv(int a, int b, int[] out, int at) { org.lwjgl.opengles.GLES20.glGetShaderiv(a, b, out); }
    public static void glGetProgramiv(int a, int b, int[] out, int at) { org.lwjgl.opengles.GLES20.glGetProgramiv(a, b, out); }
    public static void glUniformMatrix4fv(int a, int n, boolean t, float[] m, int at) { org.lwjgl.opengles.GLES20.glUniformMatrix4fv(a, t, m); }
    public static void glUniform3fv(int a, int n, float[] v, int at) { org.lwjgl.opengles.GLES20.glUniform3fv(a, v); }
    public static void glReadPixels(int x, int y, int w, int h, int f, int t, Buffer out) { org.lwjgl.opengles.GLES20.glReadPixels(x, y, w, h, f, t, (ByteBuffer) out); }
    public static void glTexImage2D(int a, int b, int c, int w, int h, int d, int f, int t, Buffer data) { org.lwjgl.opengles.GLES20.glTexImage2D(a, b, c, w, h, d, f, t, (ByteBuffer) data); }
}
